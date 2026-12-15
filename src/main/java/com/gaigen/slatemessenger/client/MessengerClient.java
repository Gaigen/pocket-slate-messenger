package com.gaigen.slatemessenger.client;

import com.gaigen.slatemessenger.CallProtocol;
import com.gaigen.slatemessenger.MessengerPhoto;
import com.gaigen.slatemessenger.MessengerProtocol;
import com.gaigen.slatemessenger.MessengerProtocol.Request;
import com.gaigen.slatemessenger.MessengerProtocol.State;
import com.gaigen.slatemessenger.NoticeProtocol;
import com.gaigen.slatemessenger.PhoneNumber;
import com.gaigen.slatemessenger.VoiceProtocol;
import com.google.gson.Gson;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayDeque;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

public final class MessengerClient implements ClientModInitializer {
    private static final AtomicInteger REQUEST_IDS = new AtomicInteger(1);
    private static final Gson JSON = new Gson();
    private static final CallAudio AUDIO = new CallAudio();
    private static final CallConsent CONSENT = new CallConsent();
    private static CallProtocol.Update call;
    private static NoticeProtocol.State notices;
    private static State overview;
    private static final ArrayDeque<CallProtocol.Update> RECENT_CALLS = new ArrayDeque<>();

    @Override
    public void onInitializeClient() {
        LauncherBadges.registerNative();
        CallPresentation.registerNative();
        LauncherMessenger.register();
        new CallControls().register();
        register(MessengerProtocol.STATE, false, false, false);
        register(MessengerProtocol.STATE_V3, true, false, false);
        register(MessengerProtocol.STATE_V4, true, true, false);
        register(MessengerProtocol.STATE_V5, true, true, true);
        AUDIO.load(FabricLoader.getInstance().getConfigDir().resolve("slate-messenger-audio.properties"));
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            overview = null;
            if (available()) send(new Request(nextId(), MessengerProtocol.Action.VIEW, 0, ""));
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
            if (client.getConnection() != null && client.getConnection() != handler) return;
            AUDIO.stop();
            CONSENT.clear();
            call = null;
            CallPresentation.sync(null);
            CallRingtone.sync(null);
            notices = null;
            overview = null;
            RECENT_CALLS.clear();
        }));
        ClientPlayNetworking.registerGlobalReceiver(NoticeProtocol.UPDATE, (client, handler, buffer, sender) -> {
            if (buffer.readableBytes() > 8_000) return;
            final NoticeProtocol.State update;
            try {
                update = NoticeProtocol.State.read(buffer);
                if (buffer.isReadable()) return;
            } catch (RuntimeException malformedPacket) {
                return;
            }
            client.execute(() -> {
                if (client.getConnection() != handler) return;
                var previous = notices;
                notices = update;
                if (client.screen instanceof WebMessengerScreen app) app.refreshNotices();
                else if (client.screen instanceof MessengerScreen app
                        && (previous == null || !previous.messages().equals(update.messages()))) app.refreshNotices();
                else LauncherMessenger.publish("slate-notices", JSON.toJsonTree(update));
            });
        });
        if (FabricLoader.getInstance().isModLoaded("retroconsole_web")) {
            ClientPlayNetworking.registerGlobalReceiver(VoiceProtocol.AUDIO, (client, handler, buffer, sender) -> {
                if (buffer.readableBytes() == VoiceProtocol.PACKET_BYTES) AUDIO.receive(VoiceProtocol.Frame.read(buffer));
            });
        }
        ClientPlayNetworking.registerGlobalReceiver(CallProtocol.UPDATE, (client, handler, buffer, sender) -> {
            if (buffer.readableBytes() > 45) return;
            final CallProtocol.Update update;
            try {
                update = CallProtocol.Update.read(buffer);
                if (buffer.isReadable() || !PhoneNumber.validPrefix(update.prefix())) return;
                if ((update.phase() == CallProtocol.Phase.RINGING || update.phase() == CallProtocol.Phase.CONNECTED)
                        && (update.call() == null || !PhoneNumber.valid(update.peer()))) return;
            } catch (RuntimeException malformedPacket) {
                return;
            }
            client.execute(() -> {
                if (client.getConnection() != handler || client.player == null
                        || !ClientPlayNetworking.canSend(VoiceProtocol.AUDIO)) return;
                call = update;
                CallPresentation.sync(update);
                CallRingtone.sync(update);
                if (CONSENT.update(update, System.nanoTime())) {
                    AUDIO.start(update.call(), frame -> {
                        var packet = PacketByteBufs.create();
                        frame.write(packet);
                        handler.send(ClientPlayNetworking.createC2SPacket(VoiceProtocol.AUDIO, packet));
                    }, () -> client.execute(() -> refreshCall(client)));
                } else {
                    AUDIO.stop();
                }
                switch (update.phase()) {
                    case IDLE, CONNECTED, RINGING -> {}
                    default -> {
                        if (update.call() != null) {
                            RECENT_CALLS.addFirst(update);
                            if (RECENT_CALLS.size() > 20) RECENT_CALLS.removeLast();
                        }
                    }
                }
                refreshCall(client);
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(MessengerProtocol.PHOTO_REPLY, (client, handler, buffer, sender) -> {
            if (buffer.readableBytes() < 17 || buffer.readableBytes() > MessengerPhoto.MAX_BYTES + 20) return;
            UUID id = buffer.readUUID();
            final byte[] photo;
            try {
                photo = buffer.readByteArray(MessengerPhoto.MAX_BYTES);
                if (buffer.isReadable()) return;
            } catch (RuntimeException malformedPacket) {
                return;
            }
            client.execute(() -> {
                if (client.getConnection() != handler) return;
                if (client.screen instanceof WebMessengerScreen app) app.acceptPhoto(id, photo);
                else {
                    var session = LauncherMessenger.session();
                    if (session != null) session.acceptPhoto(id, photo);
                }
            });
        });
    }

    private static void refreshCall(Minecraft client) {
        if (client.screen instanceof WebMessengerScreen app) app.refreshCall();
        else LauncherMessenger.publish("slate-call", MessengerWebSession.callData());
    }

    private void register(ResourceLocation channel, boolean media, boolean noticesSupported, boolean replies) {
        ClientPlayNetworking.registerGlobalReceiver(channel, (client, handler, buffer, sender) -> {
            if (buffer.readableBytes() > (replies ? 99_000 : 84_000)) return;
            final State state;
            try {
                state = State.read(buffer, media, noticesSupported, replies);
                if (buffer.isReadable()) return;
            } catch (RuntimeException malformedPacket) {
                return;
            }
            client.execute(() -> {
                if (client.getConnection() != handler) return;
                if (state.result() == MessengerProtocol.Result.OK) {
                    overview = state.thread() == 0 ? state : new State(state.requestId(), state.result(), state.prefix(),
                            state.ownNumber(), 0, false, state.contacts(), state.threads(), List.of(), 0);
                }
                if (client.screen instanceof Receiver app) app.accept(state);
                else {
                    var session = LauncherMessenger.session();
                    if (session != null) session.accept(state);
                }
            });
        });
    }

    interface Receiver {
        void accept(State state);
    }

    static int nextId() {
        return REQUEST_IDS.getAndIncrement();
    }

    static boolean available() {
        return repliesAvailable() || ClientPlayNetworking.canSend(MessengerProtocol.REQUEST_V4)
                || ClientPlayNetworking.canSend(MessengerProtocol.REQUEST_V3)
                || ClientPlayNetworking.canSend(MessengerProtocol.REQUEST);
    }

    static boolean photosAvailable() {
        return (repliesAvailable() || ClientPlayNetworking.canSend(MessengerProtocol.REQUEST_V4)
                || ClientPlayNetworking.canSend(MessengerProtocol.REQUEST_V3))
                && ClientPlayNetworking.canSend(MessengerProtocol.PHOTO_REQUEST);
    }

    static boolean repliesAvailable() {
        return ClientPlayNetworking.canSend(MessengerProtocol.REQUEST_V5);
    }

    static CallProtocol.Update call() {
        return call;
    }

    static String contactName(int number) {
        if (overview == null) return "";
        return overview.contacts().stream().filter(contact -> contact.number() == number)
                .map(MessengerProtocol.Contact::name).findFirst().orElse("");
    }

    static State overview() {
        return overview;
    }

    static List<CallProtocol.Update> recentCalls() {
        return List.copyOf(RECENT_CALLS);
    }

    static NoticeProtocol.State notices() {
        return notices;
    }

    static void notice(NoticeProtocol.Action action, int peer, long through) {
        if (!ClientPlayNetworking.canSend(NoticeProtocol.REQUEST)) return;
        var buffer = PacketByteBufs.create();
        new NoticeProtocol.Request(action, peer, through).write(buffer);
        ClientPlayNetworking.send(NoticeProtocol.REQUEST, buffer);
    }

    static CallAudio audio() {
        return AUDIO;
    }

    static boolean call(CallProtocol.Request request) {
        if (!ClientPlayNetworking.canSend(CallProtocol.REQUEST)
                || !ClientPlayNetworking.canSend(VoiceProtocol.AUDIO)) return false;
        switch (request.action()) {
            case STATUS -> {}
            case DIAL -> {
                if (call != null && (call.phase() == CallProtocol.Phase.RINGING
                        || call.phase() == CallProtocol.Phase.CONNECTED)) return false;
                if (!CONSENT.dial(request.target(), System.nanoTime())) return false;
            }
            case ANSWER -> {
                if (call == null || call.outgoing() || call.phase() != CallProtocol.Phase.RINGING
                        || !request.call().equals(call.call())) return false;
                CONSENT.answer(request.call());
                CallRingtone.silence(request.call());
            }
            case END -> {
                if (call == null || !request.call().equals(call.call())) return false;
                CONSENT.clear();
                AUDIO.stop();
                CallRingtone.silence(request.call());
            }
        }
        var buffer = PacketByteBufs.create();
        request.write(buffer);
        ClientPlayNetworking.send(CallProtocol.REQUEST, buffer);
        return true;
    }

    static void requestPhoto(UUID id) {
        var buffer = PacketByteBufs.create();
        buffer.writeUUID(id);
        ClientPlayNetworking.send(MessengerProtocol.PHOTO_REQUEST, buffer);
    }

    static void send(Request request) {
        var buffer = PacketByteBufs.create();
        boolean replies = repliesAvailable();
        request.write(buffer, replies);
        ResourceLocation channel = MessengerProtocol.REQUEST;
        if (replies) channel = MessengerProtocol.REQUEST_V5;
        else if (ClientPlayNetworking.canSend(MessengerProtocol.REQUEST_V4)) channel = MessengerProtocol.REQUEST_V4;
        else if (ClientPlayNetworking.canSend(MessengerProtocol.REQUEST_V3)) channel = MessengerProtocol.REQUEST_V3;
        ClientPlayNetworking.send(channel, buffer);
    }
}
