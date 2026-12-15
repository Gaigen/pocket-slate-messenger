package com.gaigen.slatemessenger;

import com.gaigen.slatemessenger.MessengerProtocol.Action;
import com.gaigen.slatemessenger.MessengerProtocol.Request;
import com.gaigen.slatemessenger.MessengerProtocol.Result;
import com.gaigen.slatemessenger.client.MessengerGalleryCheck;
import com.gaigen.slatemessenger.client.VoiceCheck;
import io.netty.buffer.Unpooled;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.UUID;

/** Checks the real world storage and wire representation without a live Minecraft client. */
public final class MessengerStoreCheck {
    public static void main(String[] args) throws IOException {
        var store = new MessengerStore();
        var sender = UUID.randomUUID();
        var receiver = UUID.randomUUID();
        var unrelated = UUID.randomUUID();
        int from = store.apply(sender, request(Action.VIEW, 0, ""), 0, 0).ownNumber();
        int to = store.apply(receiver, request(Action.VIEW, 0, ""), 0, 0).ownNumber();
        check(from != to && PhoneNumber.valid(from) && PhoneNumber.valid(to), "Unique phone numbers");
        equal(from, PhoneNumber.parse(PhoneNumber.display(from)).orElseThrow(), "Displayed number parses");
        equal(to, PhoneNumber.parse(PhoneNumber.clipboard(to)).orElseThrow(), "Clipboard number parses");
        check(PhoneNumber.parse("+7 999 123 12 12").isEmpty(), "Ordinary telephone numbers are invalid");

        var saved = store.apply(sender, request(Action.SAVE_CONTACT, to, "  Кедр  "), 1, 0);
        equal("Кедр", saved.contacts().get(0).name(), "Contact saved");
        var renamed = store.apply(sender, request(Action.SAVE_CONTACT, to, "Друг"), 2, 0);
        equal("Друг", renamed.contacts().get(0).name(), "Contact renamed");
        var blocked = store.apply(sender, request(Action.SEND, from, "Self"), 2, 0);
        equal(Result.SELF, blocked.result(), "Self message rejected");
        equal(Result.UNKNOWN_NUMBER, store.apply(sender, request(Action.SEND, 2_500_000, "Missing"), 2, 0).result(),
                "Unknown number rejected");

        String text = "Проверка Minecraft 🌲";
        var wireRequest = new FriendlyByteBuf(Unpooled.buffer());
        try {
            var expected = request(Action.SEND, to, text);
            expected.write(wireRequest);
            equal(expected, Request.read(wireRequest), "Request wire format");
        } finally {
            wireRequest.release();
        }

        equal(Result.OK, store.apply(sender, request(Action.SEND, to, text), 3, 0).result(), "First send");
        equal(Result.TOO_FAST, store.apply(sender, request(Action.SEND, to, "Spam"), 4, 10).result(), "Send cap");
        var privateView = store.apply(unrelated, request(Action.VIEW, to, ""), 5, 0);
        check(privateView.lines().isEmpty() && privateView.threads().isEmpty(), "Third party cannot read another chat");

        store = MessengerStore.load(store.save(new CompoundTag()));
        var inbox = store.apply(receiver, request(Action.VIEW, from, ""), 6, 0);
        equal(text, inbox.lines().get(0).text(), "Offline delivery survives save and load");
        check(!inbox.lines().get(0).outgoing(), "Incoming message belongs to receiver");
        equal(to, inbox.ownNumber(), "Receiver's number survives reload");
        check(inbox.contacts().isEmpty(), "Contact aliases are private");

        var wireState = new FriendlyByteBuf(Unpooled.buffer());
        try {
            inbox.write(wireState, false);
            var legacy = MessengerProtocol.State.read(wireState, false);
            equal(text, legacy.lines().get(0).text(), "Legacy client receives the same text");
            check(legacy.lines().get(0).id() == null, "Legacy packets keep the previous line layout");
            equal(0L, legacy.readThrough(), "Legacy packets have no read watermark");
        } finally {
            wireState.release();
        }
        var deleted = store.apply(sender, request(Action.DELETE_CONTACT, to, ""), 7, 0);
        check(deleted.contacts().isEmpty(), "Contact removed");
        equal(text, deleted.lines().get(0).text(), "Deleting contact preserves chat");
        check(deleted.lines().get(0).outgoing(), "Sent message belongs to sender");
        equal(from, deleted.ownNumber(), "Sender's number survives reload");

        checkNumbering();
        checkPhotos();
        checkCallWire(to);
        checkNotices();
        checkReplies();
        checkHiddenUnread();
        MessengerGalleryCheck.verify();
        VoiceCheck.verify();
        System.out.println("Slate Messenger storage and protocol checks passed");
    }

    private static void checkReplies() {
        var store = new MessengerStore();
        var a = UUID.randomUUID();
        var b = UUID.randomUUID();
        var c = UUID.randomUUID();
        int from = store.apply(a, request(Action.VIEW, 0, ""), 0, 0).ownNumber();
        int to = store.apply(b, request(Action.VIEW, 0, ""), 0, 0).ownNumber();
        int outsider = store.apply(c, request(Action.VIEW, 0, ""), 0, 0).ownNumber();
        store.apply(a, request(Action.SEND, to, "Сообщение для ответа"), 5, 0);
        var saved = store.save(new CompoundTag());
        for (var entry : saved.getList("Accounts", 10)) {
            for (var message : ((CompoundTag) entry).getList("Mailbox", 10)) ((CompoundTag) message).remove("Id");
        }
        store = MessengerStore.load(saved);
        var original = store.apply(b, request(Action.VIEW, from, ""), 6, 0).lines().get(0);
        equal(original.id(), store.apply(a, request(Action.VIEW, to, ""), 6, 0).lines().get(0).id(),
                "Each copy of a legacy message has the same stable ID");
        var reply = new Request(1, Action.SEND, from, "Ответ", null, original.id());
        var wire = new FriendlyByteBuf(Unpooled.buffer());
        try {
            reply.write(wire, true);
            equal(reply, Request.read(wire, true), "Reply request round-trips");
            equal(Result.REPLY_MISSING, store.apply(b,
                    new Request(1, Action.SEND, outsider, "Ответ", null, original.id()), 7, 0).result(),
                    "A quote cannot be forwarded from another chat");
            equal(Result.REPLY_MISSING, store.apply(c, reply, 7, 0).result(),
                    "A third party cannot quote a private conversation");
            equal(Result.OK, store.apply(b, reply, 7, 0).result(), "Answer sent");
            store = MessengerStore.load(store.save(new CompoundTag()));
            var view = store.apply(a, request(Action.VIEW, to, ""), 8, 0);
            var received = view.lines().get(1);
            equal(original.id(), received.reply().id(), "Quote points to the original message after a restart");
            equal(original.text(), received.reply().preview(), "Quoted text survives offline delivery");
            equal(from, received.reply().author(), "Quote identifies the original author");
            view.write(wire, true, true, true);
            equal(view, MessengerProtocol.State.read(wire, true, true, true), "Reply state round-trips");
            view.write(wire, true, true);
            var previous = MessengerProtocol.State.read(wire, true, true);
            equal("Ответ", previous.lines().get(1).text(), "Previous clients still receive the reply text");
            check(previous.lines().get(1).reply() == null, "Previous clients keep their wire layout");
        } finally {
            wire.release();
        }
    }

    private static void checkHiddenUnread() {
        var store = new MessengerStore();
        var owner = UUID.randomUUID();
        var oldest = UUID.randomUUID();
        int ownNumber = store.apply(owner, request(Action.VIEW, 0, ""), 0, 0).ownNumber();
        int oldNumber = store.apply(oldest, request(Action.VIEW, 0, ""), 0, 0).ownNumber();
        store.apply(oldest, request(Action.SEND, ownNumber, "Old unread"), 1, 0);
        for (int i = 0; i < MessengerProtocol.MAX_THREADS; i++) {
            int peer = store.apply(UUID.randomUUID(), request(Action.VIEW, 0, ""), 0, 0).ownNumber();
            store.apply(owner, request(Action.SEND, peer, "Recent sent"), i + 2, i * 500_000_000L);
        }
        var recent = store.apply(owner, request(Action.VIEW, 0, ""), 100, 0).threads();
        equal(MessengerProtocol.MAX_THREADS, recent.size(), "The inbox remains bounded");
        equal(oldNumber, recent.get(0).number(), "Old unread conversation cannot be hidden behind the inbox limit");
        long through = store.apply(owner, request(Action.VIEW, oldNumber, ""), 100, 0).readThrough();
        store.markSeen(owner, new NoticeProtocol.Request(NoticeProtocol.Action.THREAD_SEEN, oldNumber, through));
        check(store.apply(owner, request(Action.VIEW, 0, ""), 100, 0).threads().stream()
                .noneMatch(thread -> thread.number() == oldNumber), "Normal recency returns after reading the old thread");
    }

    private static void checkNotices() {
        var sender = UUID.randomUUID();
        var receiver = UUID.randomUUID();
        var other = UUID.randomUUID();
        var store = new MessengerStore();
        int from = store.apply(sender, request(Action.VIEW, 0, ""), 0, 0).ownNumber();
        int to = store.apply(receiver, request(Action.VIEW, 0, ""), 0, 0).ownNumber();
        int otherNumber = store.apply(other, request(Action.VIEW, 0, ""), 0, 0).ownNumber();
        store.apply(sender, request(Action.SEND, to, "first"), 1, 0);
        long through = store.apply(receiver, request(Action.VIEW, from, ""), 1, 0).readThrough();
        store.apply(sender, request(Action.SEND, to, "newer"), 1, 500_000_000L);
        store.apply(other, request(Action.SEND, to, "other thread"), 1, 0);
        var missed = UUID.randomUUID();
        store.logCall(receiver, missed, from, CallProtocol.Phase.MISSED, false, 1);
        store.logCall(receiver, UUID.randomUUID(), otherNumber, CallProtocol.Phase.DECLINED, false, 2);
        store.logCall(sender, missed, to, CallProtocol.Phase.OFFLINE, true, 1);

        store = MessengerStore.load(store.save(new CompoundTag()));
        var flags = store.notices(receiver);
        equal(3, flags.messages().stream().mapToInt(NoticeProtocol.Unread::count).sum(), "Unread survives reload");
        equal(2, flags.calls().size(), "Call history survives reload");
        equal(1, flags.missed(), "Only missed incoming calls count");
        equal(0, store.notices(sender).missed(), "Outgoing attempts never increment a missed badge");
        check(store.notices(sender).messages().isEmpty(), "Sending does not add unread to the sender");

        store.markSeen(receiver, new NoticeProtocol.Request(NoticeProtocol.Action.THREAD_SEEN, from, through));
        flags = store.notices(receiver);
        equal(2, flags.messages().size(), "Reading a thread leaves the other unread intact");
        equal(1, flags.messages().stream().filter(entry -> entry.peer() == from).findFirst().orElseThrow().count(),
                "A message arriving after a rendered snapshot remains unread even with the same timestamp");
        equal(1, flags.missed(), "Reading messages cannot clear missed calls");
        long callThrough = flags.callThrough();
        store.logCall(receiver, UUID.randomUUID(), from, CallProtocol.Phase.MISSED, false, 3);
        store.markSeen(receiver, new NoticeProtocol.Request(NoticeProtocol.Action.CALLS_SEEN, 0, callThrough));
        store = MessengerStore.load(store.save(new CompoundTag()));
        flags = store.notices(receiver);
        equal(1, flags.missed(), "A newer missed call remains unread");
        equal(3, flags.calls().size(), "Clearing badge keeps call history");

        var wire = new FriendlyByteBuf(Unpooled.buffer());
        try {
            flags.write(wire);
            equal(flags, NoticeProtocol.State.read(wire), "Notice counts and history round-trip");
            var snapshot = store.apply(receiver, request(Action.VIEW, from, ""), 4, 0);
            snapshot.write(wire, true, true);
            var previous = MessengerProtocol.State.read(wire, true, true);
            equal(snapshot.readThrough(), previous.readThrough(), "V4 state includes the watermark");
        } finally {
            wire.release();
        }
    }

    private static void checkCallWire(int peer) {
        var call = UUID.randomUUID();
        var wire = new FriendlyByteBuf(Unpooled.buffer());
        try {
            var answer = new CallProtocol.Request(CallProtocol.Action.ANSWER, 0, call);
            answer.write(wire);
            equal(answer, CallProtocol.Request.read(wire), "An answer identifies a specific call");
            var update = new CallProtocol.Update(true, call, CallProtocol.Phase.RINGING, peer, false, 1, "771");
            update.write(wire);
            equal(update, CallProtocol.Update.read(wire), "Incoming call and caller number round-trip");
        } finally {
            wire.release();
        }
    }

    private static void checkPhotos() throws IOException {
        var sender = UUID.randomUUID();
        var receiver = UUID.randomUUID();
        var outsider = UUID.randomUUID();
        var store = new MessengerStore();
        int from = store.apply(sender, request(Action.VIEW, 0, ""), 0, 0).ownNumber();
        int to = store.apply(receiver, request(Action.VIEW, 0, ""), 0, 0).ownNumber();
        store.apply(outsider, request(Action.VIEW, 0, ""), 0, 0);
        var image = new BufferedImage(80, 60, BufferedImage.TYPE_INT_RGB);
        var output = new ByteArrayOutputStream();
        ImageIO.write(image, "JPEG", output);
        byte[] jpeg = output.toByteArray();
        var attachment = new Request(2, Action.SEND_PHOTO, to, "", jpeg);
        var wire = new FriendlyByteBuf(Unpooled.buffer());
        try {
            attachment.write(wire);
            var decoded = Request.read(wire);
            check(Arrays.equals(jpeg, decoded.photo()), "Photo request survives the wire format");
            equal(Result.OK, store.apply(sender, decoded, 100, 0).result(), "Photo without a caption is accepted");
            var inbox = store.apply(receiver, request(Action.VIEW, from, ""), 101, 0);
            check(inbox.threads().get(0).photo(), "Conversation shows a photo preview");
            var id = inbox.lines().get(0).photo();
            inbox.write(wire, true);
            equal(inbox.lines().get(0).photo(), MessengerProtocol.State.read(wire, true).lines().get(0).photo(),
                    "Photo metadata survives v3 protocol");
            inbox.write(wire, false);
            var legacy = MessengerProtocol.State.read(wire, false);
            equal("[Photo]", legacy.lines().get(0).text(), "Legacy client sees an attachment placeholder");
            check(legacy.lines().get(0).photo() == null, "Legacy client can still decode the conversation");

            var persisted = store.save(new CompoundTag());
            equal(1, persisted.getList("Photos", 10).size(), "A photo is stored once for both accounts");
            store = MessengerStore.load(persisted);
            check(Arrays.equals(jpeg, store.photo(sender, id)), "Sender retains access after reload");
            check(Arrays.equals(jpeg, store.photo(receiver, id)), "Receiver can fetch a photo after offline delivery");
            check(store.photo(outsider, id) == null, "An unrelated account cannot fetch the photo by ID");
            var invalid = new Request(3, Action.SEND_PHOTO, to, "caption", new byte[]{1, 2, 3});
            equal(Result.INVALID_PHOTO, store.apply(sender, invalid, 102, 3_000_000_000L).result(),
                    "Malformed attachment is rejected");
            equal(1, store.apply(receiver, request(Action.VIEW, from, ""), 103, 0).lines().size(),
                    "Rejected photo does not write a message");
            for (int i = 1; i <= 48; i++) {
                var captioned = new Request(4, Action.SEND_PHOTO, to, "Кадр " + i, jpeg);
                equal(Result.OK, store.apply(sender, captioned, 103 + i, 3_000_000_000L * (i + 1)).result(),
                        "A photo can include a caption");
            }
            equal(48, store.save(new CompoundTag()).getList("Photos", 10).size(), "Oldest photo is pruned");
            check(store.photo(receiver, id) == null, "Pruned photo cannot be fetched");
        } finally {
            wire.release();
        }
    }

    private static void checkNumbering() {
        var store = new MessengerStore();
        var owner = UUID.randomUUID();
        var guest = UUID.randomUUID();
        var configured = NumberingConfig.parse("""
                {"prefix":"771","firstNumber":"0012300","lastNumber":"0012301",
                 "reservedNumbers":{"SlateA":"0012300","%s":"9876543"}}
                """.formatted(owner));
        store.configure(configured);
        var first = store.apply(guest, "Guest", request(Action.VIEW, 0, ""), 0, 0);
        equal(12_301, first.ownNumber(), "Automatic numbering skips named reservations");
        equal("771", first.prefix(), "Server's prefix is in the snapshot");
        equal("+7710012301", PhoneNumber.clipboard(first.ownNumber(), first.prefix()), "Leading zeroes survive copy");
        equal(first.ownNumber(), PhoneNumber.parse("+771 001 23 01", first.prefix()).orElseThrow(), "Custom prefix parses");
        equal(12_300, store.apply(UUID.randomUUID(), "slatea", request(Action.VIEW, 0, ""), 0, 0).ownNumber(),
                "Username reservation is case insensitive");
        equal(9_876_543, store.apply(owner, "OtherName", request(Action.VIEW, 0, ""), 0, 0).ownNumber(),
                "UUID can reserve a number outside the automatic range");
        equal(Result.NUMBERS_EXHAUSTED, store.apply(UUID.randomUUID(), request(Action.VIEW, 0, ""), 0, 0).result(),
                "Automatic allocation respects the upper limit");

        var restored = MessengerStore.load(store.save(new CompoundTag()));
        restored.configure(NumberingConfig.parse("""
                {"firstNumber":"9000000","lastNumber":"9000001","reservedNumbers":{"Guest":"2222222"}}
                """));
        equal(first.ownNumber(), restored.apply(guest, "Guest", request(Action.VIEW, 0, ""), 0, 0).ownNumber(),
                "Changing the configuration does not reassign existing accounts");
        equal(9_000_000, restored.apply(UUID.randomUUID(), request(Action.VIEW, 0, ""), 0, 0).ownNumber(),
                "New range applies after restart");
    }

    private static Request request(Action action, int target, String value) {
        return new Request(1, action, target, value);
    }

    private static void equal(Object expected, Object actual, String description) {
        if (!expected.equals(actual)) throw new AssertionError(description + ": " + actual);
    }

    private static void check(boolean passed, String description) {
        if (!passed) throw new AssertionError(description);
    }
}
