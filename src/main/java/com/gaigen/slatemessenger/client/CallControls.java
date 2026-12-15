package com.gaigen.slatemessenger.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** The player can answer, mute and hang up while playing with the phone put away. */
final class CallControls {
    private static final String CATEGORY = "key.categories.slate_messenger";
    private final KeyMapping answer = key("answer", GLFW.GLFW_KEY_J);
    private final KeyMapping hangUp = key("hang_up", GLFW.GLFW_KEY_K);
    private final KeyMapping mute = key("mute", GLFW.GLFW_KEY_U);

    void register() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private static KeyMapping key(String action, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping("key.slate_messenger." + action, code, CATEGORY));
    }

    private void tick(Minecraft client) {
        boolean wantsAnswer = clicked(answer);
        boolean wantsHangUp = clicked(hangUp);
        boolean wantsMute = clicked(mute);
        var call = MessengerClient.call();
        if (client.screen != null || client.player == null || call == null) return;
        if (wantsHangUp) {
            CallPresentation.control("end", call.call());
        } else if (wantsAnswer) {
            CallPresentation.control("answer", call.call());
        } else if (wantsMute) {
            CallPresentation.control("mute", call.call());
        }
    }

    private static boolean clicked(KeyMapping key) {
        boolean pressed = false;
        while (key.consumeClick()) pressed = true;
        return pressed;
    }

}
