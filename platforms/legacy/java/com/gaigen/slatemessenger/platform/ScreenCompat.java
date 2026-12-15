package com.gaigen.slatemessenger.platform;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
public final class ScreenCompat {
    private ScreenCompat() {}
    public static void renderBackground(Screen screen, GuiGraphics graphics, int x, int y, float tick) {
        screen.renderBackground(graphics);
    }

    public static void moveCursorToEnd(EditBox input) {
        input.moveCursorToEnd();
    }
}
