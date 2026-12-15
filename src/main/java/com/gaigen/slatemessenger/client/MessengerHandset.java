package com.gaigen.slatemessenger.client;

import com.retroconsolemedia.api.client.PhoneAppContext;
import com.retroconsolemedia.api.client.PhoneAppWindow;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

/** Keeps the launcher visible until Pocket Slate can supply its Inlay frame. */
final class MessengerHandset {
    private static final String BROWSER_SCREEN = "com.retroconsolemedia.client.PhoneBrowserScreen";

    private final PhoneAppWindow window;
    private final Screen launcher;
    private boolean appFrameVisible;

    MessengerHandset(PhoneAppContext context) {
        window = context.window();
        var home = context.home();
        launcher = home != null && home.getClass().getName().equals(BROWSER_SCREEN) ? home : null;
    }

    boolean draw(GuiGraphics graphics, int width, int height, float delta, boolean contentReady) {
        if (launcher == null) {
            if (!window.drawAppLayout(graphics, width, height)) window.draw(graphics, width, height);
            return contentReady;
        }

        if (contentReady && (appFrameVisible || prepareAppFrame(graphics, width, height))) {
            appFrameVisible = window.drawAppLayout(graphics, width, height);
            if (appFrameVisible) return true;
        }

        launcher.render(graphics, -1, -1, delta);
        return false;
    }

    private boolean prepareAppFrame(GuiGraphics graphics, int width, int height) {
        // The layout request is part of the draw call. Keep its temporary backdrop off screen.
        graphics.enableScissor(0, 0, 0, 0);
        try {
            return window.drawAppLayout(graphics, width, height);
        } finally {
            graphics.disableScissor();
        }
    }
}
