package com.gaigen.slatemessenger.platform;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
public final class ClientHooks {
    private static final List<KeyMapping> KEYS = new ArrayList<>();
    private static final List<Consumer<Minecraft>> TICKS = new ArrayList<>();
    private static final List<Init> INITIALIZERS = new ArrayList<>();
    private static final List<Render> RENDERS = new ArrayList<>();
    private static final List<Mouse> MOUSE = new ArrayList<>();
    private static final List<Key> KEY_INPUT = new ArrayList<>();
    private static Screen active;

    private ClientHooks() {}
    @FunctionalInterface public interface Init { void accept(Minecraft client, Screen screen, int width, int height); }
    @FunctionalInterface public interface Render { void accept(Screen screen, GuiGraphics graphics, int x, int y, float tick); }
    @FunctionalInterface public interface Mouse { boolean allow(Screen screen, double x, double y, int button); }
    @FunctionalInterface public interface Key { boolean allow(Screen screen, int key, int scanCode, int modifiers); }

    public static KeyMapping registerKey(KeyMapping key) { KEYS.add(key); return key; }
    public static void endTick(Consumer<Minecraft> callback) { TICKS.add(callback); }
    public static void afterInit(Init callback) { INITIALIZERS.add(callback); }
    public static void afterRender(Screen screen, Render callback) { if (screen == active) RENDERS.add(callback); }
    public static void allowMouseClick(Screen screen, Mouse callback) { if (screen == active) MOUSE.add(callback); }
    public static void allowKeyPress(Screen screen, Key callback) { if (screen == active) KEY_INPUT.add(callback); }

    static void registerKeys(Consumer<KeyMapping> callback) { KEYS.forEach(callback); }
    static void tick() { TICKS.forEach(callback -> callback.accept(Minecraft.getInstance())); }
    static void init(Screen screen) {
        active = screen;
        RENDERS.clear();
        MOUSE.clear();
        KEY_INPUT.clear();
        INITIALIZERS.forEach(callback -> callback.accept(Minecraft.getInstance(), screen, screen.width, screen.height));
    }
    static void render(Screen screen, GuiGraphics graphics, int x, int y, float tick) {
        if (screen == active) RENDERS.forEach(callback -> callback.accept(screen, graphics, x, y, tick));
    }
    static boolean allowMouse(Screen screen, double x, double y, int button) {
        return screen != active || MOUSE.stream().allMatch(callback -> callback.allow(screen, x, y, button));
    }
    static boolean allowKey(Screen screen, int key, int scan, int mods) {
        return screen != active || KEY_INPUT.stream().allMatch(callback -> callback.allow(screen, key, scan, mods));
    }
}
