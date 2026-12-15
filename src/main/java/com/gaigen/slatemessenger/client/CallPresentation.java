package com.gaigen.slatemessenger.client;

import com.gaigen.slatemessenger.CallProtocol;
import com.gaigen.slatemessenger.PhoneNumber;
import com.google.gson.JsonNull;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.retroconsolemedia.api.client.PhoneAppView;
import com.retroconsolemedia.api.client.PhoneAppWindow.Bounds;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public final class CallPresentation {
    public static final String WEB_ACTION = "slate_messenger.call";
    private static final Gson JSON = new Gson();
    private static UUID minimized;
    private static UUID nativeSettings;
    private static UUID devicesCall;
    private static CallAudio.Choices devices;

    private CallPresentation() {}

    static boolean incoming(CallProtocol.Update call) {
        return ringing(call) && !call.outgoing();
    }

    private static boolean ringing(CallProtocol.Update call) {
        return call != null && call.phase() == CallProtocol.Phase.RINGING;
    }

    static void sync(CallProtocol.Update call) {
        if (!connected(call) || !call.call().equals(minimized)) minimized = null;
        if (!connected(call) || !call.call().equals(nativeSettings)) nativeSettings = null;
        if (!connected(call) || !call.call().equals(devicesCall)) {
            devicesCall = null;
            devices = null;
        }
    }

    static boolean minimized() {
        return minimized != null;
    }

    private static void nativeCommand(String command, UUID id) {
        if (command.equals("settings")) {
            nativeSettings = id;
            loadDevices(id);
        } else if (command.equals("back")) {
            nativeSettings = null;
        } else if (command.startsWith("device:")) {
            cycleDevice(CallAudio.DeviceKind.valueOf(command.substring("device:".length())));
        } else {
            control(command, id);
        }
    }

    private static void cycleDevice(CallAudio.DeviceKind kind) {
        if (devices == null) return;
        var choices = kind == CallAudio.DeviceKind.MICROPHONE ? devices.microphones() : devices.outputs();
        var ids = new ArrayList<String>(choices.size() + 1);
        ids.add("");
        for (var choice : choices) ids.add(choice.id());
        int next = (ids.indexOf(selectedDevice(kind)) + 1) % ids.size();
        MessengerClient.audio().select(kind, ids.get(next));
    }

    private static String selectedDevice(CallAudio.DeviceKind kind) {
        var selected = MessengerClient.audio().selectedDevices();
        return switch (kind) {
            case MICROPHONE -> selected.microphone();
            case OUTPUT -> selected.output();
            case SPEAKER -> selected.speaker();
        };
    }

    static boolean control(String action, UUID callId) {
        var call = MessengerClient.call();
        if (callId == null || call == null || !callId.equals(call.call())) return false;
        return switch (action) {
            case "answer" -> incoming(call) && MessengerClient.call(
                    new CallProtocol.Request(CallProtocol.Action.ANSWER, 0, callId));
            case "end" -> (call.phase() == CallProtocol.Phase.RINGING || connected(call)) && MessengerClient.call(
                    new CallProtocol.Request(CallProtocol.Action.END, 0, callId));
            case "mute" -> connected(call) && MessengerClient.audio().toggleMute();
            case "speaker" -> connected(call) && MessengerClient.audio().toggleSpeaker();
            case "minimize", "expand" -> {
                if (!connected(call)) yield false;
                minimized = action.equals("minimize") ? callId : null;
                if (Minecraft.getInstance().screen instanceof WebMessengerScreen screen) screen.refreshCall();
                yield true;
            }
            default -> false;
        };
    }

    private static boolean connected(CallProtocol.Update call) {
        return call != null && call.phase() == CallProtocol.Phase.CONNECTED;
    }

    public static CompletionStage<String> webQuery(String message) {
        try {
            var request = JsonParser.parseString(message).getAsJsonObject();
            if (request.has("command")) {
                String command = request.get("command").getAsString();
                UUID callId = UUID.fromString(request.get("id").getAsString());
                if (command.equals("devices")) return loadDevices(callId);
                if (command.equals("selectDevice")) return CompletableFuture.completedFuture(selectDevice(callId, request));
                control(command, callId);
            }
        } catch (RuntimeException invalid) {
            return CompletableFuture.completedFuture("{}");
        }
        return CompletableFuture.completedFuture(webState().toString());
    }

    public static JsonObject webState() {
        var result = new JsonObject();
        var call = MessengerClient.call();
        if (!ringing(call) && !connected(call)) {
            result.add("call", JsonNull.INSTANCE);
        } else {
            var audio = MessengerClient.audio().state();
            var info = new JsonObject();
            info.addProperty("id", call.call().toString());
            info.addProperty("incoming", incoming(call));
            info.addProperty("outgoing", ringing(call) && call.outgoing());
            info.addProperty("name", MessengerClient.contactName(call.peer()));
            info.addProperty("number", PhoneNumber.display(call.peer(), call.prefix()));
            info.addProperty("muted", audio.muted());
            info.addProperty("canMute", audio.active());
            info.addProperty("speaker", audio.speaker());
            info.addProperty("micError", audio.micError());
            info.addProperty("outputError", audio.outputError());
            info.addProperty("minimized", minimized());
            info.addProperty("elapsedMillis", audio.elapsedMillis());
            result.add("call", info);
        }
        result.addProperty("language", Minecraft.getInstance().getLanguageManager().getSelected());
        return result;
    }

    private static boolean currentConnection(UUID id) {
        var call = MessengerClient.call();
        return connected(call) && id.equals(call.call());
    }

    private static CompletionStage<String> loadDevices(UUID callId) {
        if (!currentConnection(callId)) return CompletableFuture.completedFuture("{\"error\":true}");
        var selected = MessengerClient.audio().selectedDevices();
        var client = Minecraft.getInstance();
        return CompletableFuture.supplyAsync(() -> CallAudio.choices(selected), Util.ioPool())
                .handleAsync((choices, failure) -> {
                    if (failure != null || !currentConnection(callId)) return "{\"error\":true}";
                    devicesCall = callId;
                    devices = choices;
                    return JSON.toJson(choices);
                }, client);
    }

    private static String selectDevice(UUID callId, JsonObject request) {
        if (!currentConnection(callId) || !callId.equals(devicesCall) || devices == null) return "{\"error\":true}";
        var kind = CallAudio.DeviceKind.valueOf(request.get("kind").getAsString());
        String id = request.get("device").getAsString();
        if (!devices.supports(kind, id)) return "{\"error\":true}";
        MessengerClient.audio().select(kind, id);
        return "{}";
    }

    static String webMarkup() {
        return Markup.HTML;
    }

    static String initialWebMarkup() {
        var state = webState().toString().replace("<", "\\u003c");
        return webMarkup().replace("/*HANDSET_CALL_INITIAL*/null", state);
    }

    private static final class Markup {
        static final String HTML = load();

        private static String load() {
            try {
                return read("phone-call.html").replace("/*HANDSET_CALL_STYLE*/", read("phone-call.css"));
            } catch (IOException error) {
                org.slf4j.LoggerFactory.getLogger("slate-messenger").warn("Could not load handset call markup", error);
                return "";
            }
        }

        private static String read(String name) throws IOException {
            try (var stream = CallPresentation.class.getResourceAsStream("/assets/slate_messenger/web/" + name)) {
                if (stream == null) throw new IOException("Missing " + name);
                return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
    }

    static void registerNative() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof PhoneAppView.Glass glass) || screen instanceof WebMessengerScreen
                    || screen.getClass().getName().equals("com.retroconsolemedia.client.PhoneBrowserScreen")) return;
            ScreenEvents.afterRender(screen).register((current, graphics, x, y, delta) ->
                    renderNative(client.font, graphics, glass.sharedGlass(), x, y));
            ScreenMouseEvents.allowMouseClick(screen).register((current, x, y, button) ->
                    allowNativeClick(current, glass.sharedGlass(), x, y, button));
        });
    }

    private static void renderNative(Font font, GuiGraphics graphics, Bounds glass, int x, int y) {
        var panel = nativePanel(glass);
        if (panel == null) return;
        var call = MessengerClient.call();
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 220);
        fill(graphics, panel.area, panel.layout == NativeLayout.COMPACT ? 0xff23463c : 0xff172c26);
        String number = PhoneNumber.display(call.peer(), call.prefix());
        String name = MessengerClient.contactName(call.peer());
        if (panel.layout == NativeLayout.INCOMING || panel.layout == NativeLayout.FULL) {
            int middle = panel.area.x() + panel.area.width() / 2;
            int top = panel.area.y() + (panel.layout == NativeLayout.INCOMING ? panel.area.height() / 5 : 28);
            var title = panel.layout == NativeLayout.INCOMING ? text("incoming") : text("connected");
            graphics.drawCenteredString(font, title, middle, top, 0xffb6d2c4);
            graphics.drawCenteredString(font, font.plainSubstrByWidth(name.isEmpty() ? number : name, panel.area.width() - 12),
                    middle, top + 16, 0xfff0f8f2);
            if (!name.isEmpty() && top + 39 < panel.area.bottom() - 53) {
                graphics.drawCenteredString(font, number, middle, top + 31, 0xffb6d2c4);
            }
        }
        for (var item : panel.buttons) button(graphics, font, item.bounds, item.label, item.color, x, y);
        graphics.pose().popPose();
    }

    private static boolean allowNativeClick(Screen screen, Bounds glass, double x, double y, int button) {
        var panel = nativePanel(glass);
        if (panel == null || Minecraft.getInstance().screen != screen || !panel.area.contains(x, y)) return true;
        if (button == 0) {
            for (var item : panel.buttons) {
                if (!item.bounds.contains(x, y)) continue;
                nativeCommand(item.command, MessengerClient.call().call());
                break;
            }
        }
        return false;
    }

    private static NativePanel nativePanel(Bounds glass) {
        var call = MessengerClient.call();
        boolean ringing = incoming(call);
        if (glass == null || glass.width() < 96 || glass.height() < 120 || (!ringing && !connected(call))) return null;
        int top = glass.y() + 22;
        int normal = 0xff345a4d;
        int danger = 0xffb64247;
        var area = new Bounds(glass.x(), top, glass.width(), glass.height() - 22);
        int width = Math.min(82, area.width() / 2 - 7);
        int middle = area.x() + area.width() / 2;
        int bottom = area.bottom() - 23;
        if (ringing) {
            return new NativePanel(area, NativeLayout.INCOMING, List.of(
                    new NativeButton("end", new Bounds(middle - width - 4, bottom - 4, width, 20), text("decline"), danger),
                    new NativeButton("answer", new Bounds(middle + 4, bottom - 4, width, 20), text("answer"), 0xff237756)));
        }
        var audio = MessengerClient.audio().state();
        var mute = text(audio.muted() ? "unmute" : "mute");
        if (minimized()) {
            var strip = new Bounds(glass.x() + 4, top, glass.width() - 8, 24);
            var name = MessengerClient.contactName(call.peer());
            if (name.isEmpty()) name = PhoneNumber.display(call.peer(), call.prefix());
            return new NativePanel(strip, NativeLayout.COMPACT, List.of(
                    new NativeButton("expand", new Bounds(strip.x() + 2, top + 2, strip.width() - 48, 20),
                            Component.literal(name + " ↑"), normal),
                    new NativeButton("mute", new Bounds(strip.right() - 44, top + 2, 22, 20),
                            Component.literal(audio.muted() ? "♪×" : "♪"), normal),
                    new NativeButton("end", new Bounds(strip.right() - 20, top + 2, 18, 20), Component.literal("×"), danger)));
        }
        if (call.call().equals(nativeSettings)) {
            var buttons = new ArrayList<NativeButton>();
            buttons.add(new NativeButton("back", new Bounds(area.x() + 4, top + 3, area.width() - 8, 18), text("back"), normal));
            int row = top + 25;
            if (devices != null && call.call().equals(devicesCall)) {
                for (var kind : CallAudio.DeviceKind.values()) {
                    var selected = selectedDevice(kind);
                    var choices = kind == CallAudio.DeviceKind.MICROPHONE ? devices.microphones() : devices.outputs();
                    var current = choices.stream().filter(device -> device.id().equals(selected))
                            .map(CallAudio.Device::label).findFirst().orElse(selected.isEmpty() ? text("default").getString() : selected);
                    var label = text(kind.name().toLowerCase(java.util.Locale.ROOT)).copy().append(" · ").append(current);
                    buttons.add(new NativeButton("device:" + kind.name(),
                            new Bounds(area.x() + 4, row, area.width() - 8, 18), label, normal));
                    row += 20;
                }
            }
            return new NativePanel(area, NativeLayout.SETTINGS, buttons);
        }
        return new NativePanel(area, NativeLayout.FULL, List.of(
                new NativeButton("minimize", new Bounds(area.x() + 4, top + 3, width, 18), text("minimize"), normal),
                new NativeButton("settings", new Bounds(area.right() - width - 4, top + 3, width, 18), text("settings"), normal),
                new NativeButton("mute", new Bounds(middle - width - 4, bottom - 21, width, 18), mute, normal),
                new NativeButton("speaker", new Bounds(middle + 4, bottom - 21, width, 18), text("speaker"),
                        audio.speaker() ? 0xff237756 : normal),
                new NativeButton("end", new Bounds(middle - width / 2, bottom, width, 18), text("end"), danger)));
    }

    private static Component text(String key) {
        return Component.translatable("slate_messenger.call." + key);
    }

    private static void fill(GuiGraphics graphics, Bounds area, int color) {
        graphics.fill(area.x(), area.y(), area.right(), area.bottom(), color);
    }

    private static void button(GuiGraphics graphics, Font font, Bounds area, Component label, int color, int x, int y) {
        fill(graphics, area, color);
        if (area.contains(x, y)) fill(graphics, area, 0x22ffffff);
        String fitted = font.plainSubstrByWidth(label.getString(), area.width() - 3);
        graphics.drawCenteredString(font, fitted, area.x() + area.width() / 2, area.y() + (area.height() - 8) / 2, 0xfff0f8f2);
    }

    private enum NativeLayout { INCOMING, FULL, COMPACT, SETTINGS }

    private record NativePanel(Bounds area, NativeLayout layout, List<NativeButton> buttons) {}

    private record NativeButton(String command, Bounds bounds, Component label, int color) {}
}
