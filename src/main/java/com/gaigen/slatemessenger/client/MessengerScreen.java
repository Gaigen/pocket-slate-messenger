package com.gaigen.slatemessenger.client;

import com.gaigen.slatemessenger.MessengerProtocol;
import com.gaigen.slatemessenger.NoticeProtocol;
import com.gaigen.slatemessenger.MessengerProtocol.Action;
import com.gaigen.slatemessenger.MessengerProtocol.Request;
import com.gaigen.slatemessenger.MessengerProtocol.Result;
import com.gaigen.slatemessenger.MessengerProtocol.State;
import com.gaigen.slatemessenger.PhoneNumber;
import com.retroconsolemedia.api.client.PhoneAppContext;
import com.retroconsolemedia.api.client.PhoneAppView;
import com.retroconsolemedia.api.client.PhoneAppWindow.Bounds;
import com.retroconsolemedia.api.client.PhoneOrientation;
import com.gaigen.slatemessenger.platform.ScreenCompat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.InteractionHand;
import org.lwjgl.glfw.GLFW;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

final class MessengerScreen extends Screen implements PhoneAppView, PhoneAppView.Glass, MessengerClient.Receiver {
    enum Page { CONTACTS, DIAL, CONTACT, EDIT, DELETE, INBOX, RECIPIENT, THREAD }

    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
    private static final int PAD = 8;
    private static final int TOP = 30;
    private static final int ROW = 24;
    private static final int BUTTON = 20;
    private static final int FOOT = 15;

    private final PhoneAppContext context;
    private final MessengerHandset handset;
    private final Page root;
    private final boolean landscape;
    private Page page;
    private Page contactBack = Page.CONTACTS;
    private Page editBack = Page.CONTACTS;
    private State state;
    private int peer;
    private int listOffset;
    private int threadOffset;
    private int lastId;
    private int elapsed = 100;
    private Action pending;
    private String pendingText;
    private Component status = Component.empty();
    private Bounds bounds;
    private double scale, originX, originY;
    private int panelWidth, panelHeight;
    private String nameValue = "", numberValue = "", draft = "";
    private boolean editing;
    private EditBox number, name, composer;

    MessengerScreen(PhoneAppContext context, Page root) {
        this(context, root, root, 0);
    }

    private MessengerScreen(PhoneAppContext context, Page root, Page page, int peer) {
        super(label(root == Page.INBOX ? "messages" : "phone"));
        this.context = context;
        handset = context.home() instanceof MessengerScreen parent ? parent.handset : new MessengerHandset(context);
        this.root = root;
        this.page = page;
        this.peer = peer;
        this.landscape = context.orientation() == PhoneOrientation.LANDSCAPE;
    }

    @Override
    protected void init() {
        panelWidth = landscape ? 294 : 220;
        panelHeight = landscape ? 158 : 339;
        var window = context.window();
        if (window == null) {
            int w = Math.min(width - 16, panelWidth);
            int h = Math.min(height - 16, panelHeight);
            bounds = new Bounds((width - w) / 2, (height - h) / 2, Math.max(w, 1), Math.max(h, 1));
        } else {
            bounds = window.viewport(width, height);
        }
        scale = Math.min((double) bounds.width() / panelWidth, (double) bounds.height() / panelHeight);
        scale = Math.max(0.01, scale);
        originX = bounds.x() + (bounds.width() - panelWidth * scale) / 2;
        originY = bounds.y() + (bounds.height() - panelHeight * scale) / 2;
        rebuild(false);
        if (state == null && pending == null) fetch();
    }

    private void rebuild(boolean focusField) {
        clearWidgets();
        setFocused(null);
        number = null;
        name = null;
        composer = null;
        button(PAD, 5, 22, "<", this::back, false);
        if (state == null || state.ownNumber() == 0) return;

        switch (page) {
            case CONTACTS -> contacts();
            case DIAL -> dial();
            case CONTACT -> contact();
            case EDIT -> edit();
            case DELETE -> {
                button(PAD, footerY(), half(), "cancel", () -> change(Page.CONTACT), false);
                button(PAD + half() + 4, footerY(), half(), "delete", this::delete, true);
            }
            case INBOX -> inbox();
            case RECIPIENT -> recipients();
            case THREAD -> threadControls();
        }
        if (focusField) {
            var input = name != null ? name : number != null ? number : composer;
            if (input != null) {
                setFocused(input);
                ScreenCompat.moveCursorToEnd(input);
            }
        }
    }

    private void contacts() {
        button(panelWidth - PAD - 67, 5, 67, "add", () -> editContact(0, Page.CONTACTS), true);
        button(panelWidth - PAD - 52, TOP, 52, "copy", () -> copy(state.ownNumber()), false);
        int startY = TOP + 31;
        var contacts = state.contacts();
        for (int i = listOffset; i < contacts.size() && startY + ROW <= footerY() - 3; i++, startY += ROW) {
            var contact = contacts.get(i);
            listButton(startY, Component.literal(contact.name()), formattedNumber(contact.number()),
                    () -> inspect(contact.number(), Page.CONTACTS));
        }
        phoneTabs();
    }

    private void dial() {
        int dialWidth = landscape ? 120 : panelWidth - PAD * 2;
        number = field(PAD, TOP, dialWidth, 20, "number", numberValue, 24, v -> numberValue = v);
        int keyX = landscape ? PAD + dialWidth + 12 : PAD;
        int keyY = landscape ? TOP : TOP + 35;
        int keyWidth = (panelWidth - PAD - keyX - 8) / 3;
        for (int i = 0; i < 12; i++) {
            String glyph = i < 9 ? Integer.toString(i + 1) : i == 9 ? "C" : i == 10 ? "0" : "⌫";
            button(keyX + (i % 3) * (keyWidth + 4), keyY + (i / 3) * 23, keyWidth, glyph, () -> digit(glyph), false);
        }
        int actionY = landscape ? TOP + 25 : keyY + 99;
        button(PAD, actionY, dialWidth, "save_contact", this::saveDialNumber, false);
        button(PAD, actionY + 24, dialWidth, "open_chat", this::messageDialNumber, true);
        phoneTabs();
    }

    private void phoneTabs() {
        button(PAD, footerY(), half(), "contacts", () -> change(Page.CONTACTS), page == Page.CONTACTS);
        button(PAD + half() + 4, footerY(), half(), "dial", () -> {
            numberValue = "";
            change(Page.DIAL);
        }, page == Page.DIAL);
    }

    private void contact() {
        button(panelWidth - PAD - 52, TOP + 23, 52, "copy", () -> copy(peer), false);
        button(PAD, TOP + 52, half(), "write", () -> openApp(Page.INBOX, Page.THREAD, peer), true);
        button(PAD + half() + 4, TOP + 52, half(), isSaved(peer) ? "edit_name" : "save_contact",
                () -> editContact(peer, Page.CONTACT), false);
        if (isSaved(peer)) button(PAD, footerY(), panelWidth - PAD * 2, "delete", () -> change(Page.DELETE), false);
    }

    private void edit() {
        name = field(PAD, TOP + 14, panelWidth - PAD * 2, 20, "name", nameValue, MessengerProtocol.MAX_NAME, v -> nameValue = v);
        int numberWidth = panelWidth - PAD * 2;
        number = field(PAD, TOP + 54, numberWidth, 20, "number", numberValue, 24, v -> numberValue = v);
        if (editing) number.setEditable(false);
        button(PAD, footerY(), numberWidth, "save", this::save, true);
    }

    private void inbox() {
        button(panelWidth - PAD - 62, 5, 62, "new_chat", () -> {
            numberValue = "";
            change(Page.RECIPIENT);
        }, true);
        int y = TOP;
        for (int i = listOffset; i < state.threads().size() && y + ROW <= panelHeight - FOOT; i++, y += ROW) {
            var thread = state.threads().get(i);
            String preview = thread.photo() && thread.preview().isEmpty()
                    ? Component.translatable("slate_messenger.photo").getString() : thread.preview();
            String title = displayName(thread.number());
            var notices = MessengerClient.notices();
            if (notices != null) {
                for (var unread : notices.messages()) {
                    if (unread.peer() == thread.number()) {
                        title += " (" + unread.count() + ")";
                        break;
                    }
                }
            }
            listButton(y, Component.literal(title), preview, () -> openThread(thread.number()));
        }
    }

    private void recipients() {
        number = field(PAD, TOP + 14, panelWidth - 2 * PAD, 19, "number", numberValue, 24, v -> numberValue = v);
        int y = TOP + 42;
        var contacts = state.contacts();
        for (int i = listOffset; i < contacts.size() && y + ROW <= footerY() - 3; i++, y += ROW) {
            var contact = contacts.get(i);
            listButton(y, Component.literal(contact.name()), formattedNumber(contact.number()),
                    () -> openThread(contact.number()));
        }
        button(PAD, footerY(), panelWidth - 2 * PAD, "open_chat", this::startByNumber, true);
    }

    private void threadControls() {
        button(panelWidth - PAD - 58, 5, 58, "details", () -> openApp(Page.CONTACTS, Page.CONTACT, peer), false);
        int sendWidth = 62;
        composer = field(PAD, footerY(), panelWidth - PAD * 2 - sendWidth - 4, 20, "message", draft,
                MessengerProtocol.MAX_MESSAGE, value -> draft = value);
        button(panelWidth - PAD - sendWidth, footerY(), sendWidth, "send", this::send, true);
    }

    private void digit(String digit) {
        String value = number.getValue();
        if (digit.equals("C")) value = "";
        else if (digit.equals("⌫")) {
            if (value.isEmpty()) return;
            value = value.substring(0, value.length() - 1);
        } else value += digit;
        number.setValue(value);
        ScreenCompat.moveCursorToEnd(number);
        status = Component.empty();
    }

    private void inspect(int target, Page from) {
        peer = target;
        contactBack = from;
        change(Page.CONTACT);
    }

    private void saveDialNumber() {
        int target = enteredNumber();
        if (target > 0) {
            if (isSaved(target)) inspect(target, Page.DIAL);
            else editContact(target, Page.DIAL);
        }
    }

    private void startByNumber() {
        int target = enteredNumber();
        if (target > 0) openThread(target);
    }

    private void messageDialNumber() {
        int target = enteredNumber();
        if (target > 0) openApp(Page.INBOX, Page.THREAD, target);
    }

    private int enteredNumber() {
        int target = PhoneNumber.parse(numberValue, prefix()).orElse(0);
        if (target == 0) status = result(Result.INVALID_NUMBER);
        else if (state != null && target == state.ownNumber()) {
            status = result(Result.SELF);
            target = 0;
        }
        return target;
    }

    private void editContact(int target, Page from) {
        editBack = from;
        if (from != Page.CONTACT) contactBack = from;
        peer = target;
        editing = isSaved(target);
        nameValue = editing ? displayName(target) : "";
        numberValue = target == 0 ? "" : formattedNumber(target);
        change(Page.EDIT);
        rebuild(true);
    }

    private void save() {
        int target = enteredNumber();
        if (target == 0) return;
        if (nameValue.isBlank()) {
            status = result(Result.INVALID_NAME);
            return;
        }
        // Opening an existing contact before editing avoids replacing its alias by accident.
        if (!editing && isSaved(target)) {
            status = label("exists");
            return;
        }
        peer = target;
        request(Action.SAVE_CONTACT, target, nameValue);
    }

    private void delete() {
        request(Action.DELETE_CONTACT, peer, "");
    }

    private void openThread(int target) {
        peer = target;
        draft = "";
        change(Page.THREAD);
    }

    private void send() {
        if (draft.isBlank()) return;
        request(Action.SEND, peer, draft);
    }

    private void copy(int target) {
        minecraft.keyboardHandler.setClipboard(PhoneNumber.clipboard(target, prefix()));
        status = label("copied");
    }

    private void openApp(Page app, Page target, int number) {
        if (pending != null && pending != Action.VIEW) return;
        if (context.home() instanceof MessengerScreen parent && parent.root == app
                && parent.page == target && parent.peer == number) {
            minecraft.setScreen(parent);
        } else {
            minecraft.setScreen(new MessengerScreen(context.withHome(this), app, target, number));
        }
    }

    private int viewTarget() {
        return switch (page) {
            case CONTACT, THREAD -> peer;
            default -> 0;
        };
    }

    private void fetch() {
        request(Action.VIEW, viewTarget(), "");
    }

    private void request(Action action, int target, String value) {
        if (pending != null) return;
        if (!MessengerClient.available()) {
            status = label("unavailable");
            return;
        }
        lastId = MessengerClient.nextId();
        pending = action;
        pendingText = value;
        elapsed = 0;
        MessengerClient.send(new Request(lastId, action, target, value));
    }

    @Override
    public void accept(State update) {
        if (update.requestId() != lastId || pending == null) return;
        var action = pending;
        pending = null;
        var previous = state;
        state = update;
        if (update.result() != Result.OK) {
            status = result(update.result());
            return;
        }
        if (page == Page.THREAD && update.thread() == peer && threadOffset == 0 && update.readThrough() > 0) {
            MessengerClient.notice(NoticeProtocol.Action.THREAD_SEEN, peer, update.readThrough());
        }
        switch (action) {
            case SAVE_CONTACT -> change(Page.CONTACT);
            case DELETE_CONTACT -> change(contactBack);
            case SEND -> {
                if (draft.equals(pendingText)) draft = "";
                threadOffset = 0;
                status = Component.empty();
                rebuild(true);
            }
            case VIEW -> {
                if (previous == null || page == Page.CONTACTS && !previous.contacts().equals(update.contacts())
                        || page == Page.INBOX && (!previous.threads().equals(update.threads()) || !previous.contacts().equals(update.contacts()))) {
                    clampList();
                    rebuild(false);
                }
                if (status.equals(label("timeout")) || status.equals(label("unavailable"))) status = Component.empty();
            }
        }
    }

    void refreshNotices() {
        if (page == Page.INBOX && state != null) rebuild(false);
    }

    @Override
    public void tick() {
        elapsed++;
        if (pending != null && elapsed >= 100) {
            pending = null;
            status = label("timeout");
        }
        if (pending == null && elapsed >= 35 && (state == null || page == Page.INBOX || page == Page.THREAD)) fetch();
    }

    private void change(Page next) {
        if (pending != null && pending != Action.VIEW) return;
        pending = null;
        status = Component.empty();
        page = next;
        listOffset = 0;
        threadOffset = 0;
        rebuild(false);
        if (next == Page.THREAD || next == Page.INBOX) fetch();
    }

    private void back() {
        if (pending != null && pending != Action.VIEW) return;
        switch (page) {
            case CONTACTS, INBOX -> onClose();
            case DIAL -> change(root);
            case CONTACT -> change(contactBack);
            case EDIT -> change(editBack);
            case DELETE -> change(Page.CONTACT);
            case THREAD, RECIPIENT -> change(Page.INBOX);
        }
    }

    private int footerY() {
        return panelHeight - FOOT - BUTTON;
    }

    private int half() {
        return (panelWidth - PAD * 2 - 4) / 2;
    }

    private boolean isSaved(int number) {
        return state != null && state.contacts().stream().anyMatch(row -> row.number() == number);
    }

    private String displayName(int target) {
        return state == null ? formattedNumber(target) : state.contacts().stream()
                .filter(row -> row.number() == target).map(MessengerProtocol.Contact::name)
                .findFirst().orElseGet(() -> formattedNumber(target));
    }

    private String prefix() {
        return state == null ? PhoneNumber.DEFAULT_PREFIX : state.prefix();
    }

    private String formattedNumber(int number) {
        return PhoneNumber.display(number, prefix());
    }

    private EditBox field(int x, int y, int w, int h, String description, String value, int limit,
                          java.util.function.Consumer<String> listener) {
        var input = new EditBox(font, x, y, w, h, label(description));
        input.setMaxLength(limit);
        input.setValue(value);
        input.setHint(label(description));
        input.setResponder(listener);
        return addRenderableWidget(input);
    }

    private void button(int x, int y, int w, String key, Runnable action, boolean primary) {
        var title = key.length() == 1 ? Component.literal(key) : label(key);
        addRenderableWidget(new PhoneButton(x, y, w, BUTTON, title, action, primary, null));
    }

    private void listButton(int y, Component title, String sub, Runnable action) {
        addRenderableWidget(new PhoneButton(PAD, y, panelWidth - PAD * 2, ROW - 2, title, action, false, sub));
    }

    private final class PhoneButton extends Button {
        private final boolean primary;
        private final String sub;

        PhoneButton(int x, int y, int w, int h, Component title, Runnable press, boolean primary, String sub) {
            super(x, y, w, h, title, button -> press.run(), Supplier::get);
            this.primary = primary;
            this.sub = sub;
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            var theme = context.theme();
            var surface = theme.content();
            var control = theme.primary();
            int fill = primary ? (isHoveredOrFocused() ? control.hover() : control.fill())
                    : (isHoveredOrFocused() ? surface.subdued() : surface.card());
            int x = getX(), y = getY();
            panel(graphics, x, y, getWidth(), getHeight(), fill);
            if (isFocused()) graphics.renderOutline(x, y, getWidth(), getHeight(), control.focus());
            int ink = primary ? control.text() : surface.text();
            if (sub == null) {
                var text = font.substrByWidth(getMessage(), getWidth() - 6);
                graphics.drawCenteredString(font, Language.getInstance().getVisualOrder(text), x + getWidth() / 2, y + 6, ink);
            } else {
                draw(graphics, getMessage(), x + 7, y + 3, getWidth() - 15, ink);
                draw(graphics, Component.literal(sub), x + 7, y + 12, getWidth() - 15, surface.mutedText());
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        var window = context.window();
        if (window == null) ScreenCompat.renderBackground(this, graphics, mouseX, mouseY, delta);
        else if (!handset.draw(graphics, width, height, delta, true)) return;
        var surface = context.theme().content();
        graphics.fill(bounds.x(), bounds.y(), bounds.right(), bounds.bottom(), surface.background());
        graphics.pose().pushPose();
        graphics.pose().translate(originX, originY, 0);
        graphics.pose().scale((float) scale, (float) scale, 1);
        draw(graphics, title(), PAD + 28, 11, panelWidth - PAD * 2 - 96, surface.text());
        graphics.fill(PAD, 27, panelWidth - PAD, 28, surface.subdued());

        if (state == null) draw(graphics, label("loading"), PAD, TOP + 5, panelWidth - PAD * 2, surface.mutedText());
        else renderContent(graphics);
        draw(graphics, status, PAD, panelHeight - 11, panelWidth - PAD * 2, surface.mutedText());
        super.render(graphics, (int) toPanelX(mouseX), (int) toPanelY(mouseY), delta);
        graphics.pose().popPose();
    }

    private void renderContent(GuiGraphics graphics) {
        var surface = context.theme().content();
        int max = panelWidth - PAD * 2;
        switch (page) {
            case CONTACTS -> {
                draw(graphics, label("own"), PAD, TOP + 1, max - 60, surface.mutedText());
                draw(graphics, Component.literal(formattedNumber(state.ownNumber())), PAD, TOP + 12, max - 60, surface.text());
                if (state.contacts().isEmpty()) draw(graphics, label("no_contacts"), PAD, TOP + 39, max, surface.mutedText());
            }
            case INBOX -> {
                if (state.threads().isEmpty()) draw(graphics, label("no_threads"), PAD, TOP + 8, max, surface.mutedText());
            }
            case CONTACT -> {
                draw(graphics, Component.literal(displayName(peer)), PAD, TOP + 7, max, surface.text());
                draw(graphics, Component.literal(formattedNumber(peer)), PAD, TOP + 29, max - 57, surface.mutedText());
            }
            case EDIT -> {
                draw(graphics, label("name"), PAD, TOP + 3, max, surface.mutedText());
                draw(graphics, label("number"), PAD, TOP + 43, max, surface.mutedText());
            }
            case DELETE -> {
                draw(graphics, Component.literal(displayName(peer)), PAD, TOP + 7, max, surface.text());
                drawWrapped(graphics, label("delete_info"), PAD, TOP + 25, max, surface.mutedText());
            }
            case RECIPIENT -> {
                draw(graphics, label("number"), PAD, TOP + 3, max, surface.mutedText());
            }
            case THREAD -> renderThread(graphics);
            default -> {}
        }
    }

    private void renderThread(GuiGraphics graphics) {
        var theme = context.theme();
        var surface = theme.content();
        if (state.thread() != peer || !state.reachable()) {
            var hint = state.thread() == peer ? label("result.unknown_number") : label("loading");
            drawWrapped(graphics, hint, PAD, TOP + 8, panelWidth - PAD * 2, surface.mutedText());
            return;
        }
        if (state.lines().isEmpty()) draw(graphics, label("empty_thread"), PAD, TOP + 8, panelWidth - PAD * 2, surface.mutedText());

        var lines = visualLines();
        int end = Math.max(0, lines.size() - threadOffset);
        for (int y = footerY() - 15, i = end - 1; i >= 0 && y >= TOP + 1; i--, y -= 13) {
            var line = lines.get(i);
            int w = Math.min(panelWidth - 30, font.width(line.text) + 10);
            int x = line.outgoing ? panelWidth - PAD - w : PAD;
            int color = line.outgoing ? theme.primary().fill() : surface.card();
            panel(graphics, x, y, w, 12, color);
            graphics.drawString(font, line.text, x + 5, y + 2,
                    line.outgoing ? theme.primary().text() : surface.text(), false);
        }
    }

    private List<VisualLine> visualLines() {
        List<VisualLine> lines = new ArrayList<>();
        if (state == null || state.thread() != peer) return lines;
        for (var message : state.lines()) {
            var clock = CLOCK.format(Instant.ofEpochMilli(message.timestamp()).atZone(ZoneId.systemDefault()));
            var body = Component.empty();
            if (message.reply() != null) {
                var quote = message.reply();
                var preview = quote.preview().isEmpty() && quote.photo()
                        ? label("photo") : Component.literal(quote.preview());
                body.append(Component.literal("↳ ").append(preview).withStyle(net.minecraft.ChatFormatting.ITALIC))
                        .append(Component.literal("\n"));
            }
            if (message.photo() != null) {
                body.append(Component.translatable("slate_messenger.photo_open_web"));
                if (!message.text().isEmpty()) body.append(Component.literal(" "));
            }
            body.append(Component.literal(message.text())).append(Component.literal("  " + clock).withStyle(net.minecraft.ChatFormatting.ITALIC));
            for (var line : font.split(body, panelWidth - 40)) lines.add(new VisualLine(message.outgoing(), line));
        }
        return lines;
    }

    private record VisualLine(boolean outgoing, FormattedCharSequence text) {}

    private Component title() {
        return switch (page) {
            case CONTACTS -> label("contacts");
            case DIAL -> label("dial");
            case CONTACT -> label("contact");
            case EDIT -> label(editing ? "edit_name" : "add");
            case DELETE -> label("delete_title");
            case INBOX -> label("messages");
            case RECIPIENT -> label("new_chat");
            case THREAD -> Component.literal(displayName(peer));
        };
    }

    private void drawWrapped(GuiGraphics graphics, Component text, int x, int y, int width, int color) {
        graphics.drawWordWrap(font, text, x, y, width, color);
    }

    private void draw(GuiGraphics graphics, Component text, int x, int y, int width, int color) {
        graphics.drawString(font, Language.getInstance().getVisualOrder(font.substrByWidth(text, width)), x, y, color, false);
    }

    private static void panel(GuiGraphics graphics, int x, int y, int w, int h, int color) {
        graphics.fill(x + 2, y, x + w - 2, y + h, color);
        graphics.fill(x, y + 2, x + w, y + h - 2, color);
    }

    private double toPanelX(double x) { return (x - originX) / scale; }
    private double toPanelY(double y) { return (y - originY) / scale; }

    @Override
    public void mouseMoved(double x, double y) {
        super.mouseMoved(toPanelX(x), toPanelY(y));
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        var window = context.window();
        if (button == 0 && window != null && window.homeGesture(width, height, x, y)) {
            onClose();
            return true;
        }
        return bounds.contains(x, y) && super.mouseClicked(toPanelX(x), toPanelY(y), button);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        return super.mouseReleased(toPanelX(x), toPanelY(y), button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        return super.mouseDragged(toPanelX(x), toPanelY(y), button, dx / scale, dy / scale);
    }

    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        return mouseScrolled(x, y, vertical);
    }

    public boolean mouseScrolled(double x, double y, double direction) {
        if (!bounds.contains(x, y) || direction == 0 || state == null) return false;
        int delta = direction > 0 ? 1 : -1;
        switch (page) {
            case CONTACTS, INBOX, RECIPIENT -> {
                listOffset -= delta;
                clampList();
                rebuild(false);
                return true;
            }
            case THREAD -> {
                int visible = Math.max(1, (footerY() - TOP - 1) / 13);
                int maxOffset = Math.max(0, visualLines().size() - visible);
                threadOffset = Math.max(0, Math.min(maxOffset, threadOffset + 2 * delta));
                return true;
            }
            default -> { return false; }
        }
    }

    private void clampList() {
        if (state == null) return;
        int rows = switch (page) {
            case CONTACTS -> (footerY() - 3 - TOP - 31) / ROW;
            case RECIPIENT -> (footerY() - 3 - TOP - 42) / ROW;
            default -> (panelHeight - FOOT - TOP) / ROW;
        };
        int size = page == Page.INBOX ? state.threads().size() : state.contacts().size();
        listOffset = Math.min(Math.max(0, size - Math.max(1, rows)), Math.max(0, listOffset));
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if ((key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) && getFocused() instanceof EditBox) {
            switch (page) {
                case EDIT -> save();
                case THREAD -> send();
                case RECIPIENT -> startByNumber();
                case DIAL -> saveDialNumber();
                default -> { return super.keyPressed(key, scanCode, modifiers); }
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            back();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override public InteractionHand sharedHand() { return context.hand(); }
    @Override public Bounds sharedGlass() { return null; }
    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void onClose() {
        if (pending == null || pending == Action.VIEW) minecraft.setScreen(context.home());
    }

    private static Component label(String key, Object... args) {
        return Component.translatable("slate_messenger." + key, args);
    }

    private static Component result(Result result) {
        return label("result." + result.name().toLowerCase(Locale.ROOT));
    }
}
