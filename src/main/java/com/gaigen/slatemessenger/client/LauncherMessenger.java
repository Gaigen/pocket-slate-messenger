package com.gaigen.slatemessenger.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.function.Predicate;

public final class LauncherMessenger {
    public static final String ACTION = "slate_messenger.app";
    private static OpenApp opened;

    public interface Surface {
        void slateMessenger$send(String event, JsonElement value);
    }

    private record OpenApp(Screen owner, String token, MessengerWebSession session) {}

    private LauncherMessenger() {}

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (opened == null) return;
            if (client.screen != opened.owner()) close();
            else opened.session().tick();
        });
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof Surface) {
                ScreenKeyboardEvents.allowKeyPress(screen).register(LauncherMessenger::allowKey);
            }
        });
    }

    private static boolean allowKey(Screen screen, int key, int scanCode, int modifiers) {
        if (opened == null || opened.owner() != screen) return true;
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            publish("slate-embedded-close", new JsonPrimitive(true));
            close();
            return false;
        }
        if ((modifiers & GLFW.GLFW_MOD_CONTROL) == 0
                || (modifiers & (GLFW.GLFW_MOD_ALT | GLFW.GLFW_MOD_SUPER)) != 0) return true;
        if (key == GLFW.GLFW_KEY_A) {
            publish("slate-select-all", new JsonPrimitive(true));
            return false;
        }
        if (key == GLFW.GLFW_KEY_V) {
            String text = Minecraft.getInstance().keyboardHandler.getClipboard();
            publish("slate-paste", new JsonPrimitive(text.substring(0, Math.min(text.length(), 5_000))));
            return false;
        }
        return true;
    }

    public static CompletionStage<String> query(String message, Predicate<Screen> ownsScreen) {
        var result = new CompletableFuture<String>();
        var client = Minecraft.getInstance();
        client.execute(() -> {
            try {
                var screen = client.screen;
                if (!(screen instanceof Surface) || !ownsScreen.test(screen)) {
                    result.complete(MessengerWebSession.error("unavailable"));
                    return;
                }
                var request = JsonParser.parseString(message).getAsJsonObject();
                String action = request.get("op").getAsString();
                if (action.equals("preview")) {
                    result.complete(MessengerWebSession.boot(MessengerScreen.Page.CONTACTS, null).toString());
                    return;
                }
                String token = request.get("token").getAsString();
                if (action.equals("open")) {
                    var page = switch (request.get("mode").getAsString()) {
                        case "phone" -> MessengerScreen.Page.CONTACTS;
                        case "messages" -> MessengerScreen.Page.INBOX;
                        default -> throw new IllegalArgumentException("Unknown Messenger app");
                    };
                    close();
                    opened = new OpenApp(screen, token, new MessengerWebSession(page));
                    result.complete(MessengerWebSession.boot(page, null).toString());
                } else if (opened == null || opened.owner() != screen || !opened.token().equals(token)) {
                    result.complete(MessengerWebSession.error("unavailable"));
                } else if (action.equals("close")) {
                    close();
                    result.complete("{}");
                } else if (action.equals("request")) {
                    opened.session().handle(request.getAsJsonObject("request"), result);
                } else {
                    result.complete(MessengerWebSession.error("invalid_request"));
                }
            } catch (RuntimeException invalid) {
                result.complete(MessengerWebSession.error("invalid_request"));
            }
        });
        return result;
    }

    static MessengerWebSession session() {
        return opened != null && opened.owner() == Minecraft.getInstance().screen ? opened.session() : null;
    }

    static void publish(String action, JsonElement value) {
        if (Minecraft.getInstance().screen instanceof Surface surface) surface.slateMessenger$send(action, value);
    }

    private static void close() {
        if (opened == null) return;
        opened.session().close();
        opened = null;
    }
}
