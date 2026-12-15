package com.gaigen.slatemessenger.client;

import com.gaigen.slatemessenger.MessengerProtocol.State;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.retroconsolemedia.api.client.PhoneAppContext;
import com.retroconsolemedia.api.client.PhoneAppView;
import com.retroconsolemedia.api.client.PhoneAppWindow.Bounds;
import com.retroconsolemedia.api.client.PhoneOrientation;
import com.retroconsoleweb.BrowserSurface;
import com.retroconsoleweb.ChromiumRuntime;
import net.minecraft.client.Minecraft;
import com.gaigen.slatemessenger.platform.ScreenCompat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import org.lwjgl.glfw.GLFW;
import org.slf4j.LoggerFactory;

import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

/** Draws only the app viewport. Pocket Slate supplies the entire handset and its indicators. */
final class WebMessengerScreen extends Screen implements PhoneAppView, PhoneAppView.Glass, MessengerClient.Receiver {
    private static final Gson JSON = new Gson();
    private static final String DOCUMENT = "https://slate-messenger.invalid/";
    private static final String ROOT = "/assets/slate_messenger/web/";
    private static final org.slf4j.Logger LOG = LoggerFactory.getLogger("slate-messenger");

    private final PhoneAppContext context;
    private final MessengerHandset handset;
    private final MessengerScreen.Page root;
    private final int webWidth;
    private final int webHeight;
    private BrowserSurface browser;
    private Bounds bounds;
    private boolean closed;
    private boolean mouseDown;
    private boolean layoutReady;
    private boolean showedWebFrame;
    private boolean webFrameVisible;
    private int loadingTicks;
    private final MessengerWebSession session;

    static Screen open(PhoneAppContext context, MessengerScreen.Page root) {
        if (ChromiumRuntime.needsPreparation()) return new MessengerScreen(context, root);
        return new WebMessengerScreen(context, root);
    }

    private WebMessengerScreen(PhoneAppContext context, MessengerScreen.Page root) {
        super(Component.translatable(root == MessengerScreen.Page.INBOX ? "slate_messenger.messages" : "slate_messenger.phone"));
        this.context = context;
        handset = new MessengerHandset(context);
        this.root = root;
        session = new MessengerWebSession(root);
        boolean landscape = context.orientation() == PhoneOrientation.LANDSCAPE;
        webWidth = landscape ? 532 : 272;
        webHeight = landscape ? 237 : 453;
    }

    @Override
    protected void init() {
        var window = context.window();
        if (window == null) {
            double scale = Math.min((width - 16d) / webWidth, (height - 16d) / webHeight);
            int w = Math.max(1, (int) Math.floor(webWidth * scale));
            int h = Math.max(1, (int) Math.floor(webHeight * scale));
            bounds = new Bounds((width - w) / 2, (height - h) / 2, w, h);
        } else bounds = window.viewport(width, height);

        if (browser == null) {
            try {
                String html = read("index.html")
                        .replace("/*APP_STYLE*/", read("messenger.css"))
                        .replace("/*APP_SCRIPT*/", "window.slateMessengerInitial = " + boot() + ";\n" + read("messenger.js"))
                        .replace("<!--HANDSET_CALL-->", CallPresentation.initialWebMarkup());
                browser = BrowserSurface.openDocument(DOCUMENT, html, webWidth, webHeight, 2, this::query);
            } catch (IOException | RuntimeException | LinkageError error) {
                LOG.warn("Unable to open the Messenger web app", error);
                fallback();
            }
        }
    }

    static String read(String path) throws IOException {
        try (var stream = WebMessengerScreen.class.getResourceAsStream(ROOT + path)) {
            if (stream == null) throw new IOException("Missing " + ROOT + path);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private CompletionStage<String> query(String message) {
        if (message.length() > 5_000) return CompletableFuture.completedFuture(MessengerWebSession.error("invalid_request"));
        var result = new CompletableFuture<String>();
        Minecraft.getInstance().execute(() -> {
            try {
                if (closed || minecraft.screen != this) {
                    result.complete(MessengerWebSession.error("unavailable"));
                    return;
                }
                handle(JsonParser.parseString(message).getAsJsonObject(), result);
            } catch (RuntimeException invalid) {
                result.complete(MessengerWebSession.error("invalid_request"));
            }
        });
        return result;
    }

    private void handle(JsonObject query, CompletableFuture<String> response) {
        switch (query.get("action").getAsString()) {
            case "boot" -> response.complete(boot());
            case "layoutReady" -> {
                if (!layoutReady) {
                    browser.invalidateFrame();
                    layoutReady = true;
                }
                response.complete("{}");
            }
            case "close" -> {
                response.complete("{}");
                onClose();
            }
            default -> session.handle(query, response);
        }
    }

    void refreshCall() {
        if (browser != null && !closed) {
            browser.sendLocalEvent("slate-call", MessengerWebSession.callData());
        }
    }

    void refreshNotices() {
        if (browser != null && !closed) browser.sendLocalEvent("slate-notices", JSON.toJsonTree(MessengerClient.notices()));
    }

    void acceptPhoto(UUID id, byte[] photo) { session.acceptPhoto(id, photo); }
    @Override public void accept(State update) { session.accept(update); }

    private String boot() {
        return JSON.toJson(MessengerWebSession.boot(root, context.theme()));
    }

    @Override
    public void tick() {
        if (browser == null || closed) return;
        session.tick();
        if (browser.failed()) {
            fallback();
        } else if (!showedWebFrame && !(layoutReady && browser.ready()) && ++loadingTicks >= 180) {
            fallback();
        }
    }

    private void fallback() {
        if (!closed && minecraft != null && minecraft.screen == this) {
            minecraft.setScreen(new MessengerScreen(context, root));
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        if (browser != null) browser.updateTexture();
        boolean ready = layoutReady && browser != null && browser.ready();
        if (context.window() == null) {
            ScreenCompat.renderBackground(this, graphics, mouseX, mouseY, delta);
            webFrameVisible = ready;
        } else {
            webFrameVisible = handset.draw(graphics, width, height, delta, ready);
        }
        if (!webFrameVisible) return;
        graphics.fill(bounds.x(), bounds.y(), bounds.right(), bounds.bottom(), context.theme().display().background());
        browser.draw(graphics, bounds.x(), bounds.y(), bounds.width(), bounds.height());
        if (!showedWebFrame) {
            showedWebFrame = true;
            LOG.debug("Rendered Messenger layout in the Pocket Slate viewport");
        }
    }

    private int webX(double x) { return (int) Math.floor((x - bounds.x()) * webWidth / bounds.width()); }
    private int webY(double y) { return (int) Math.floor((y - bounds.y()) * webHeight / bounds.height()); }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        var window = context.window();
        if (button == 0 && window != null && window.homeGesture(width, height, x, y)) {
            onClose();
            return true;
        }
        if (button != 0 || !webFrameVisible || browser == null || !bounds.contains(x, y)) return false;
        mouseDown = true;
        browser.focus(true);
        browser.mouse(MouseEvent.MOUSE_PRESSED, webX(x), webY(y), MouseEvent.BUTTON1, InputEvent.BUTTON1_DOWN_MASK);
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (button != 0 || !mouseDown || browser == null) return false;
        mouseDown = false;
        browser.mouse(MouseEvent.MOUSE_RELEASED, webX(x), webY(y), MouseEvent.BUTTON1, 0);
        return true;
    }

    @Override
    public void mouseMoved(double x, double y) {
        if (!mouseDown && webFrameVisible && browser != null && bounds.contains(x, y)) {
            browser.mouse(MouseEvent.MOUSE_MOVED, webX(x), webY(y), MouseEvent.NOBUTTON, 0);
        }
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (button != 0 || !mouseDown || !webFrameVisible || browser == null) return false;
        browser.mouse(MouseEvent.MOUSE_DRAGGED, webX(x), webY(y), MouseEvent.NOBUTTON, InputEvent.BUTTON1_DOWN_MASK);
        return true;
    }

    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        return mouseScrolled(x, y, vertical);
    }

    public boolean mouseScrolled(double x, double y, double direction) {
        if (!webFrameVisible || browser == null || !bounds.contains(x, y) || direction == 0) return false;
        var scroll = new JsonObject();
        scroll.addProperty("x", webX(x));
        scroll.addProperty("y", webY(y));
        scroll.addProperty("dy", -direction * 36);
        browser.sendLocalEvent("slate-scroll", scroll);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        if (!webFrameVisible || browser == null) return false;
        if (key == GLFW.GLFW_KEY_A && (modifiers & GLFW.GLFW_MOD_CONTROL) != 0
                && (modifiers & (GLFW.GLFW_MOD_ALT | GLFW.GLFW_MOD_SUPER)) == 0) {
            browser.sendLocalEvent("slate-select-all", new JsonPrimitive(true));
            return true;
        }
        if (key == GLFW.GLFW_KEY_V && (modifiers & GLFW.GLFW_MOD_CONTROL) != 0) {
            String clipboard = minecraft.keyboardHandler.getClipboard();
            browser.sendLocalEvent("slate-paste", new JsonPrimitive(clipboard.substring(0, Math.min(clipboard.length(), 5_000))));
            return true;
        }
        sendKey(key, modifiers, true);
        return true;
    }

    @Override
    public boolean keyReleased(int key, int scanCode, int modifiers) {
        if (!webFrameVisible || browser == null) return false;
        sendKey(key, modifiers, false);
        return true;
    }

    @Override
    public boolean charTyped(char character, int modifiers) {
        if (!webFrameVisible || browser == null) return false;
        browser.key(KeyEvent.KEY_TYPED, KeyEvent.VK_UNDEFINED, character, awtModifiers(modifiers));
        return true;
    }

    private void sendKey(int key, int modifiers, boolean pressed) {
        int awt = awtModifiers(modifiers);
        String navigation = switch (key) {
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> "Enter";
            case GLFW.GLFW_KEY_TAB -> "Tab";
            case GLFW.GLFW_KEY_LEFT -> "ArrowLeft";
            case GLFW.GLFW_KEY_RIGHT -> "ArrowRight";
            case GLFW.GLFW_KEY_UP -> "ArrowUp";
            case GLFW.GLFW_KEY_DOWN -> "ArrowDown";
            case GLFW.GLFW_KEY_BACKSPACE -> "Backspace";
            case GLFW.GLFW_KEY_DELETE -> "Delete";
            case GLFW.GLFW_KEY_HOME -> "Home";
            case GLFW.GLFW_KEY_END -> "End";
            default -> null;
        };
        if (navigation != null) {
            int code = switch (navigation) {
                case "Enter" -> 0x0D;
                case "Tab" -> KeyEvent.VK_TAB;
                case "ArrowLeft" -> KeyEvent.VK_LEFT;
                case "ArrowRight" -> KeyEvent.VK_RIGHT;
                case "ArrowUp" -> KeyEvent.VK_UP;
                case "ArrowDown" -> KeyEvent.VK_DOWN;
                case "Backspace" -> KeyEvent.VK_BACK_SPACE;
                case "Delete" -> 0x2E;
                case "Home" -> KeyEvent.VK_HOME;
                default -> KeyEvent.VK_END;
            };
            browser.navigationKey(navigation, code, awt, pressed);
        } else {
            int code = key >= 32 && key <= 96 ? key : KeyEvent.VK_UNDEFINED;
            browser.key(pressed ? KeyEvent.KEY_PRESSED : KeyEvent.KEY_RELEASED, code, KeyEvent.CHAR_UNDEFINED, awt);
        }
    }

    private static int awtModifiers(int glfw) {
        return ((glfw & GLFW.GLFW_MOD_SHIFT) == 0 ? 0 : InputEvent.SHIFT_DOWN_MASK)
                | ((glfw & GLFW.GLFW_MOD_CONTROL) == 0 ? 0 : InputEvent.CTRL_DOWN_MASK)
                | ((glfw & GLFW.GLFW_MOD_ALT) == 0 ? 0 : InputEvent.ALT_DOWN_MASK);
    }

    @Override
    public void removed() {
        closed = true;
        session.close();
        if (browser != null) {
            browser.close();
            browser = null;
        }
    }

    @Override public InteractionHand sharedHand() { return context.hand(); }
    @Override public Bounds sharedGlass() { return null; }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.setScreen(context.home()); }
}
