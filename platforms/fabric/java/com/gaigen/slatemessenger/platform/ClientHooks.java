package com.gaigen.slatemessenger.platform;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
public final class ClientHooks {
    private ClientHooks() {}
    public static void endTick(Consumer<Minecraft> callback) { ClientTickEvents.END_CLIENT_TICK.register(callback::accept); }
    public static KeyMapping registerKey(KeyMapping key) { return KeyBindingHelper.registerKeyBinding(key); }
    public static void afterInit(ScreenEvents.AfterInit callback) { ScreenEvents.AFTER_INIT.register(callback); }
    public static void afterRender(Screen screen, ScreenEvents.AfterRender callback) { ScreenEvents.afterRender(screen).register(callback); }
    public static void allowMouseClick(Screen screen, ScreenMouseEvents.AllowMouseClick callback) { ScreenMouseEvents.allowMouseClick(screen).register(callback); }
    public static void allowKeyPress(Screen screen, ScreenKeyboardEvents.AllowKeyPress callback) { ScreenKeyboardEvents.allowKeyPress(screen).register(callback); }
}
