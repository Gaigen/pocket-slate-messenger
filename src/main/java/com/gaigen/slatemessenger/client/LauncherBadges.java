package com.gaigen.slatemessenger.client;

import com.gaigen.slatemessenger.client.mixin.PhoneTileAccess;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public final class LauncherBadges {
    private static final String OPEN_MODULE = "changed(\"module.open\", { app: apps[view].addon }).catch(reportFailure);";
    private static final ResourceLocation PHONE = new ResourceLocation("slate_messenger", "textures/gui/phone.png");
    private static final ResourceLocation MESSAGES = new ResourceLocation("slate_messenger", "textures/gui/messages.png");
    private static final int BADGE = 0xffc43d49;
    private static final int OUTLINE = 0xff242e28;

    private LauncherBadges() {}

    public static JsonObject webCounts() {
        var notices = MessengerClient.notices();
        var result = new JsonObject();
        result.addProperty("messages", notices == null ? 0
                : notices.messages().stream().mapToInt(row -> row.count()).sum());
        result.addProperty("phone", notices == null ? 0 : notices.missed());
        return result;
    }

    public static CharSequence extendPage(CharSequence original) {
        String extra = PageMarkup.HTML;
        if (extra.isEmpty()) return original;
        String html = original.toString();
        String embedded = EmbeddedMarkup.HTML;
        if (!embedded.isEmpty() && html.contains(OPEN_MODULE)) {
            html = html.replace(OPEN_MODULE,
                    "if (!window.dispatchEvent(new CustomEvent('slate-messenger-open', {cancelable:true, detail:apps[view].addon}))) return;\n      "
                            + OPEN_MODULE);
        } else {
            embedded = "";
        }
        int body = html.lastIndexOf("</body>");
        if (body < 0) return original;
        return html.substring(0, body) + extra + embedded + CallPresentation.webMarkup() + html.substring(body);
    }

    public static void registerNative() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            String name = screen.getClass().getName();
            if (!name.equals("com.retroconsolemedia.client.PhoneHomeScreen")
                    && !name.equals("com.retroconsolemedia.client.PhoneScreen")) return;
            ScreenEvents.afterRender(screen).register((current, graphics, x, y, tickDelta) -> {
                var notices = MessengerClient.notices();
                if (notices == null) return;
                int messages = notices.messages().stream().mapToInt(row -> row.count()).sum();
                int missed = notices.missed();
                if (messages == 0 && missed == 0) return;
                for (var child : current.children()) {
                    if (!(child instanceof AbstractWidget button) || !button.visible
                            || !(child instanceof PhoneTileAccess tile)) continue;
                    ResourceLocation icon = tile.slateMessenger$icon();
                    int count = PHONE.equals(icon) ? missed : MESSAGES.equals(icon) ? messages : 0;
                    if (count > 0) drawBadge(graphics, client.font, button, tile.slateMessenger$showLabel(), count);
                }
            });
        });
    }

    private static void drawBadge(GuiGraphics graphics, Font font, AbstractWidget tile, boolean label, int count) {
        int size = Math.min(24, Math.min(tile.getWidth() - 5, tile.getHeight() - (label ? 11 : 3)));
        if (size < 8) return;
        String text = count > 99 ? "99+" : Integer.toString(count);
        float scale = 0.78f;
        int textWidth = (int) Math.ceil(font.width(text) * scale);
        int width = Math.max(10, textWidth + 4);
        int right = tile.getX() + (tile.getWidth() + size) / 2 + 3;
        int left = right - width;
        int y = tile.getY() + (tile.getHeight() - size - (label ? 10 : 0)) / 2 - 2;
        pill(graphics, left - 1, y - 1, right + 1, y + 11, OUTLINE);
        pill(graphics, left, y, right, y + 10, BADGE);
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(left + (width - font.width(text) * scale) / 2f, y + 2, 0);
        pose.scale(scale, scale, 1);
        graphics.drawString(font, text, 0, 0, 0xffffffff, false);
        pose.popPose();
    }

    private static void pill(GuiGraphics graphics, int left, int top, int right, int bottom, int color) {
        graphics.fill(left + 3, top, right - 3, bottom, color);
        graphics.fill(left + 1, top + 1, right - 1, bottom - 1, color);
        graphics.fill(left, top + 3, right, bottom - 3, color);
    }

    private static final class PageMarkup {
        static final String HTML = load();

        private static String load() {
            try (var input = LauncherBadges.class.getResourceAsStream("/assets/slate_messenger/web/launcher-badges.html")) {
                if (input == null) throw new IOException("Missing launcher badge resource");
                return new String(input.readAllBytes(), StandardCharsets.UTF_8)
                        .replace("__SLATE_PHONE_ART__", webIcon("phone"))
                        .replace("__SLATE_MESSAGES_ART__", webIcon("messages"));
            } catch (IOException error) {
                LoggerFactory.getLogger("slate-messenger").warn("Could not load Slate launcher badges", error);
                return "";
            }
        }

        private static String webIcon(String name) throws IOException {
            String path = "/assets/slate_messenger/textures/gui/" + name + "_glyph.png";
            try (var input = LauncherBadges.class.getResourceAsStream(path)) {
                if (input == null) throw new IOException("Missing " + path);
                return Base64.getEncoder().encodeToString(input.readAllBytes());
            }
        }
    }

    private static final class EmbeddedMarkup {
        static final String HTML = load();

        private static String load() {
            try {
                String app = WebMessengerScreen.read("index.html")
                        .replace("/*APP_STYLE*/", WebMessengerScreen.read("messenger.css"))
                        .replace("/*APP_SCRIPT*/", "const frame = parent.slateMessengerFrame(window, window.name);\n"
                                + "window.slateMessengerEmbedded = true;\n"
                                + "window.slateMessengerInitial = frame.config;\n"
                                + "window.slateMessengerBridge = frame.query;\n" + WebMessengerScreen.read("messenger.js"));
                return WebMessengerScreen.read("launcher-apps.html")
                        .replace("/*MESSENGER_FRAME*/null", new Gson().toJson(app));
            } catch (IOException error) {
                LoggerFactory.getLogger("slate-messenger").warn("Could not load the embedded Messenger interface", error);
                return "";
            }
        }
    }
}
