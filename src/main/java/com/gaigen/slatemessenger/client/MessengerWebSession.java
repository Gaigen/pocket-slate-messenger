package com.gaigen.slatemessenger.client;

import com.gaigen.slatemessenger.CallProtocol;
import com.gaigen.slatemessenger.MessengerProtocol;
import com.gaigen.slatemessenger.MessengerProtocol.Action;
import com.gaigen.slatemessenger.MessengerProtocol.Request;
import com.gaigen.slatemessenger.MessengerProtocol.State;
import com.gaigen.slatemessenger.NoticeProtocol;
import com.gaigen.slatemessenger.PhoneNumber;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.retroconsolemedia.api.client.PhoneTheme;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

final class MessengerWebSession implements MessengerClient.Receiver {
    private static final Gson JSON = new Gson();
    private static final int TIMEOUT = 100;
    private static final org.slf4j.Logger LOG = LoggerFactory.getLogger("slate-messenger");

    private final Minecraft minecraft = Minecraft.getInstance();
    private final MessengerScreen.Page root;
    private boolean closed;
    private Pending pending;
    private List<MessengerGallery.Item> gallery = List.of();
    private final LinkedHashMap<UUID, byte[]> selections = new LinkedHashMap<>();
    private boolean readingGallery;
    private CallAudio.Choices audioChoices;
    private PendingPhoto pendingPhoto;
    private int photoTicks;
    private String prefix = PhoneNumber.DEFAULT_PREFIX;

    private record Pending(int id, int ticks, CompletableFuture<String> answer) {
        Pending advance() {
            return new Pending(id, ticks + 1, answer);
        }
    }

    private record PendingPhoto(UUID id, CompletableFuture<String> answer) {}

    MessengerWebSession(MessengerScreen.Page root) {
        this.root = root;
        var overview = MessengerClient.overview();
        if (overview != null) prefix = overview.prefix();
    }

    void handle(JsonObject query, CompletableFuture<String> response) {
        String mode = query.get("action").getAsString();
        int target = query.has("target") ? query.get("target").getAsInt() : 0;
        switch (mode) {
            case CallPresentation.WEB_ACTION -> CallPresentation.webQuery(query.toString()).thenAccept(response::complete);
            case "copy" -> {
                if (!PhoneNumber.valid(target)) {
                    response.complete(error("invalid_number"));
                    return;
                }
                minecraft.keyboardHandler.setClipboard(PhoneNumber.clipboard(target, prefix));
                response.complete("{}");
            }
            case "view" -> submit(Action.VIEW, target, "", response);
            case "save" -> submit(Action.SAVE_CONTACT, target, query.get("value").getAsString(), response);
            case "delete" -> submit(Action.DELETE_CONTACT, target, "", response);
            case "send" -> submit(Action.SEND, target, query.get("value").getAsString(), null, quotedMessage(query), response);
            case "gallery" -> gallery(query.get("offset").getAsInt(), response);
            case "selectPhoto" -> selectPhoto(UUID.fromString(query.get("photo").getAsString()), response);
            case "sendPhoto" -> {
                var photo = selections.get(UUID.fromString(query.get("photo").getAsString()));
                if (!MessengerClient.photosAvailable()) response.complete(error("unavailable"));
                else if (photo == null) response.complete(error("select_photo_again"));
                else submit(Action.SEND_PHOTO, target, query.get("value").getAsString(), photo, quotedMessage(query), response);
            }
            case "getPhoto" -> getPhoto(UUID.fromString(query.get("photo").getAsString()), response);
            case "callStatus" -> {
                MessengerClient.call(new CallProtocol.Request(CallProtocol.Action.STATUS, 0, null));
                response.complete(JSON.toJson(callData()));
            }
            case "notices" -> {
                MessengerClient.notice(NoticeProtocol.Action.SYNC, 0, 0);
                response.complete(JSON.toJson(MessengerClient.notices()));
            }
            case "threadSeen", "callsSeen" -> {
                var action = mode.equals("threadSeen") ? NoticeProtocol.Action.THREAD_SEEN : NoticeProtocol.Action.CALLS_SEEN;
                MessengerClient.notice(action, target, query.get("through").getAsLong());
                response.complete("{}");
            }
            case "dial" -> call(CallProtocol.Action.DIAL, target, null, response);
            case "audioDevices" -> audioDevices(response);
            case "audioDevice" -> selectAudioDevice(query, response);
            default -> response.complete(error("invalid_request"));
        }
    }

    private void audioDevices(CompletableFuture<String> answer) {
        if (root == MessengerScreen.Page.INBOX) {
            answer.complete(error("invalid_request"));
            return;
        }
        var selected = MessengerClient.audio().selectedDevices();
        CompletableFuture.supplyAsync(() -> CallAudio.choices(selected), Util.ioPool())
                .whenComplete((choices, failure) -> minecraft.execute(() -> {
                    if (closed || failure != null) {
                        answer.complete(error("audio_devices_error"));
                        return;
                    }
                    audioChoices = choices;
                    answer.complete(JSON.toJson(choices));
                }));
    }

    private void selectAudioDevice(JsonObject query, CompletableFuture<String> answer) {
        if (root == MessengerScreen.Page.INBOX || audioChoices == null) {
            answer.complete(error("invalid_request"));
            return;
        }
        var kind = CallAudio.DeviceKind.valueOf(query.get("kind").getAsString());
        String id = query.get("device").getAsString();
        if (!audioChoices.supports(kind, id)) {
            answer.complete(error("audio_devices_error"));
            return;
        }
        MessengerClient.audio().select(kind, id);
        answer.complete(JSON.toJson(callData()));
    }

    private void call(CallProtocol.Action action, int target, UUID id, CompletableFuture<String> answer) {
        if (root == MessengerScreen.Page.INBOX) {
            answer.complete(error("invalid_request"));
            return;
        }
        boolean available = MessengerClient.call(new CallProtocol.Request(action, target, id));
        answer.complete(available ? "{}" : error("voice_required"));
    }

    static JsonObject callData() {
        var data = new JsonObject();
        data.add("current", JSON.toJsonTree(MessengerClient.call()));
        data.add("recent", JSON.toJsonTree(MessengerClient.recentCalls()));
        data.add("presentation", CallPresentation.webState());
        return data;
    }

    private void gallery(int offset, CompletableFuture<String> answer) {
        if (offset < 0 || offset % MessengerGallery.PAGE_SIZE != 0) {
            answer.complete(error("invalid_request"));
            return;
        }
        var directory = minecraft.gameDirectory.toPath();
        var previous = gallery;
        galleryWork(answer, () -> {
            List<MessengerGallery.Item> items;
            try {
                items = offset == 0 ? MessengerGallery.list(directory) : previous;
            } catch (IOException unreadable) {
                return error("gallery_error");
            }
            int end = (int) Math.min(items.size(), (long) offset + MessengerGallery.PAGE_SIZE);
            var photos = new JsonArray();
            for (int i = offset; i < end; i++) {
                var item = items.get(i);
                try {
                    var row = new JsonObject();
                    row.addProperty("src", MessengerGallery.dataUri(MessengerGallery.thumbnail(item)));
                    row.addProperty("id", item.id().toString());
                    row.addProperty("taken", item.taken());
                    row.addProperty("drawing", item.drawing());
                    photos.add(row);
                } catch (IOException | RuntimeException unreadable) {
                    LOG.debug("Skipping an unreadable Pocket Slate gallery photo", unreadable);
                }
            }
            var reply = new JsonObject();
            reply.add("photos", photos);
            reply.addProperty("next", end < items.size() ? end : 0);
            minecraft.execute(() -> gallery = items);
            return JSON.toJson(reply);
        });
    }

    private void selectPhoto(UUID id, CompletableFuture<String> answer) {
        var item = gallery.stream().filter(entry -> entry.id().equals(id)).findFirst().orElse(null);
        if (item == null) {
            answer.complete(error("select_photo_again"));
            return;
        }
        galleryWork(answer, () -> {
            try {
                byte[] photo = MessengerGallery.attachment(item);
                minecraft.execute(() -> {
                    if (closed) return;
                    selections.put(id, photo);
                    if (selections.size() > 16) selections.remove(selections.keySet().iterator().next());
                });
                return photoReply(photo);
            } catch (IOException unreadable) {
                return error("invalid_photo");
            }
        });
    }

    private void galleryWork(CompletableFuture<String> answer, Supplier<String> work) {
        if (readingGallery) {
            answer.complete(error("busy"));
            return;
        }
        readingGallery = true;
        CompletableFuture.supplyAsync(work, Util.ioPool()).whenComplete((reply, failure) -> minecraft.execute(() -> {
            readingGallery = false;
            answer.complete(closed ? error("unavailable") : failure == null ? reply : error("gallery_error"));
        }));
    }

    private void getPhoto(UUID id, CompletableFuture<String> answer) {
        if (!MessengerClient.photosAvailable()) answer.complete(error("unavailable"));
        else if (pendingPhoto != null) answer.complete(error("busy"));
        else {
            pendingPhoto = new PendingPhoto(id, answer);
            photoTicks = 0;
            MessengerClient.requestPhoto(id);
        }
    }

    void acceptPhoto(UUID id, byte[] photo) {
        if (pendingPhoto == null || !pendingPhoto.id().equals(id)) return;
        var answer = pendingPhoto.answer();
        pendingPhoto = null;
        answer.complete(photo.length == 0 ? error("photo_missing") : photoReply(photo));
    }

    private static String photoReply(byte[] photo) {
        var reply = new JsonObject();
        reply.addProperty("src", MessengerGallery.dataUri(photo));
        return JSON.toJson(reply);
    }

    static JsonObject boot(MessengerScreen.Page root, PhoneTheme theme) {
        var info = new JsonObject();
        info.addProperty("mode", root == MessengerScreen.Page.INBOX ? "messages" : "phone");
        info.addProperty("locale", Minecraft.getInstance().options.languageCode);
        info.addProperty("photos", MessengerClient.photosAvailable());
        info.addProperty("replies", MessengerClient.repliesAvailable());
        info.add("notices", JSON.toJsonTree(MessengerClient.notices()));
        if (root != MessengerScreen.Page.INBOX) info.add("callStatus", callData());
        if (theme == null) {
            info.add("state", JSON.toJsonTree(MessengerClient.overview()));
            return info;
        }
        var palette = new JsonObject();
        color(palette, "background", theme.display().background());
        color(palette, "card", theme.content().card());
        color(palette, "subdued", theme.content().subdued());
        color(palette, "ink", theme.content().text());
        color(palette, "muted", theme.content().mutedText());
        color(palette, "accent", theme.primary().fill());
        color(palette, "accentInk", theme.primary().text());
        info.add("palette", palette);
        return info;
    }

    private static void color(JsonObject palette, String key, int argb) {
        palette.addProperty(key, "#" + HexFormat.of().toHexDigits(argb).substring(2));
    }

    private void submit(Action action, int target, String input, CompletableFuture<String> answer) {
        submit(action, target, input, null, null, answer);
    }

    private static UUID quotedMessage(JsonObject query) {
        return query.has("replyTo") ? UUID.fromString(query.get("replyTo").getAsString()) : null;
    }

    private void submit(Action action, int target, String input, byte[] photo, UUID replyTo, CompletableFuture<String> answer) {
        if (!MessengerClient.available()) {
            answer.complete(error("unavailable"));
            return;
        }
        if (pending != null) {
            answer.complete(error("busy"));
            return;
        }
        if (replyTo != null && !MessengerClient.repliesAvailable()) {
            answer.complete(error("replies_unavailable"));
            return;
        }
        boolean message = action == Action.SEND || action == Action.SEND_PHOTO;
        int limit = message ? MessengerProtocol.MAX_MESSAGE
                : action == Action.SAVE_CONTACT ? MessengerProtocol.MAX_NAME : 0;
        String value = input.strip();
        if (value.length() > limit) {
            answer.complete(error(message ? "invalid_message" : "invalid_name"));
            return;
        }
        int id = MessengerClient.nextId();
        pending = new Pending(id, 0, answer);
        MessengerClient.send(new Request(id, action, target, value, photo, replyTo));
    }

    static String error(String code) {
        var reply = new JsonObject();
        reply.addProperty("error", code);
        return JSON.toJson(reply);
    }

    @Override
    public void accept(State update) {
        if (pending == null || update.requestId() != pending.id()) return;
        var answer = pending.answer();
        pending = null;
        prefix = update.prefix();
        var reply = new JsonObject();
        reply.add("state", JSON.toJsonTree(update));
        answer.complete(JSON.toJson(reply));
    }

    void tick() {
        if (pending != null) {
            pending = pending.advance();
            if (pending.ticks() >= TIMEOUT) {
                pending.answer().complete(error("timeout"));
                pending = null;
            }
        }
        if (pendingPhoto != null && ++photoTicks >= TIMEOUT) {
            pendingPhoto.answer().complete(error("timeout"));
            pendingPhoto = null;
        }
    }

    void close() {
        closed = true;
        if (pending != null) {
            pending.answer().complete(error("unavailable"));
            pending = null;
        }
        if (pendingPhoto != null) {
            pendingPhoto.answer().complete(error("unavailable"));
            pendingPhoto = null;
        }
    }
}
