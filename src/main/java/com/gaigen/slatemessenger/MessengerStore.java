package com.gaigen.slatemessenger;

import com.gaigen.slatemessenger.MessengerProtocol.Contact;
import com.gaigen.slatemessenger.MessengerProtocol.Line;
import com.gaigen.slatemessenger.MessengerProtocol.Request;
import com.gaigen.slatemessenger.MessengerProtocol.Reply;
import com.gaigen.slatemessenger.MessengerProtocol.Result;
import com.gaigen.slatemessenger.MessengerProtocol.State;
import com.gaigen.slatemessenger.MessengerProtocol.ThreadRow;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** World-wide state. Call only from the server thread. */
final class MessengerStore extends SavedData {
    private static final String STORAGE_NAME = "slate_messenger";
    private static final int PHOTO_MAIL_LIMIT = 48;
    private static final long SEND_DELAY_NANOS = 500_000_000L;
    private static final long PHOTO_DELAY_NANOS = 3_000_000_000L;

    private final Map<UUID, Account> owners = new HashMap<>();
    private final Map<Integer, Account> numbers = new HashMap<>();
    private NumberingConfig numbering = NumberingConfig.DEFAULT;
    private int nextNumber = numbering.firstNumber();

    static MessengerStore get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                MessengerStore::load, MessengerStore::new, STORAGE_NAME);
    }

    State apply(UUID player, Request request, long nowMillis, long nowNanos) {
        return apply(player, null, request, nowMillis, nowNanos);
    }

    State apply(UUID player, String username, Request request, long nowMillis, long nowNanos) {
        return apply(player, username, request, nowMillis, nowNanos, true);
    }

    State apply(UUID player, String username, Request request, long nowMillis, long nowNanos, boolean includeUnread) {
        var account = account(player, username);
        if (account == null) {
            return new State(request.id(), Result.NUMBERS_EXHAUSTED, numbering.prefix(), 0, 0, false,
                    List.of(), List.of(), List.of(), 0);
        }

        int target = request.target();
        Result result = switch (request.action()) {
            case VIEW -> Result.OK;
            case SAVE_CONTACT -> saveContact(account, target, request.value());
            case DELETE_CONTACT -> deleteContact(account, target);
            case SEND, SEND_PHOTO -> send(account, request, nowMillis, nowNanos);
        };
        return snapshot(account, request.id(), target, result, includeUnread);
    }

    void configure(NumberingConfig next) {
        if (!numbering.equals(next)) {
            numbering = next;
            nextNumber = next.firstNumber();
        }
    }

    void registerPlayer(UUID owner, String username) {
        account(owner, username);
    }

    UUID ownerOf(int number) {
        var account = numbers.get(number);
        return account == null ? null : account.owner;
    }

    int numberOf(UUID owner) {
        var account = owners.get(owner);
        return account == null ? 0 : account.number;
    }

    String prefix() {
        return numbering.prefix();
    }

    private Account account(UUID owner, String username) {
        var existing = owners.get(owner);
        if (existing != null) return existing;
        Integer reserved = numbering.reservation(owner, username);
        if (reserved != null && !numbers.containsKey(reserved)) return createAccount(owner, reserved);
        while (nextNumber <= numbering.lastNumber()
                && (numbers.containsKey(nextNumber) || numbering.reservedValues().contains(nextNumber))) nextNumber++;
        if (nextNumber > numbering.lastNumber()) return null;
        return createAccount(owner, nextNumber++);
    }

    private Account createAccount(UUID owner, int number) {
        var created = new Account(owner, number);
        owners.put(owner, created);
        numbers.put(created.number, created);
        setDirty();
        return created;
    }

    private Result saveContact(Account account, int target, String input) {
        if (!PhoneNumber.valid(target)) return Result.INVALID_NUMBER;
        if (target == account.number) return Result.SELF;
        String name = input.strip();
        if (name.isEmpty() || name.length() > MessengerProtocol.MAX_NAME
                || name.codePoints().anyMatch(Character::isISOControl)) return Result.INVALID_NAME;
        if (account.contacts.size() >= MessengerProtocol.MAX_CONTACTS && !account.contacts.containsKey(target)) {
            return Result.TOO_MANY_CONTACTS;
        }
        account.contacts.put(target, name);
        setDirty();
        return Result.OK;
    }

    private Result deleteContact(Account account, int target) {
        if (!PhoneNumber.valid(target)) return Result.INVALID_NUMBER;
        if (account.contacts.remove(target) != null) setDirty();
        return Result.OK;
    }

    private Result send(Account from, Request request, long nowMillis, long nowNanos) {
        int target = request.target();
        boolean attaching = request.action() == MessengerProtocol.Action.SEND_PHOTO;
        if (!PhoneNumber.valid(target)) return Result.INVALID_NUMBER;
        if (target == from.number) return Result.SELF;
        var to = numbers.get(target);
        if (to == null) return Result.UNKNOWN_NUMBER;
        String text = request.value().strip();
        if ((!attaching && text.isEmpty()) || text.length() > MessengerProtocol.MAX_MESSAGE
                || text.codePoints().anyMatch(Character::isISOControl)) return Result.INVALID_MESSAGE;
        Reply reply = null;
        if (request.replyTo() != null) {
            for (var message : from.mail) {
                if (message.peer == target && message.id.equals(request.replyTo())) {
                    reply = new Reply(message.id, message.outgoing ? from.number : target, preview(message.text), message.photo != null);
                    break;
                }
            }
            if (reply == null) return Result.REPLY_MISSING;
        }
        if (from.lastSend != null && nowNanos - from.lastSend < SEND_DELAY_NANOS) return Result.TOO_FAST;

        from.lastSend = nowNanos;
        Photo photo = null;
        if (attaching) {
            if (from.lastPhoto != null && nowNanos - from.lastPhoto < PHOTO_DELAY_NANOS) return Result.TOO_FAST;
            from.lastPhoto = nowNanos;
            if (!MessengerPhoto.valid(request.photo())) return Result.INVALID_PHOTO;
            photo = new Photo(UUID.randomUUID(), request.photo());
        }
        UUID id = UUID.randomUUID();
        from.append(new Mail(target, true, text, nowMillis, photo, 0, id, reply));
        to.append(new Mail(from.number, false, text, nowMillis, photo, ++to.sequence, id, reply));
        setDirty();
        return Result.OK;
    }

    byte[] photo(UUID owner, UUID id) {
        var account = owners.get(owner);
        if (account == null) return null;
        for (var message : account.mail) {
            if (message.photo != null && id.equals(message.photo.id)) return message.photo.bytes;
        }
        return null;
    }

    void logCall(UUID owner, UUID call, int peer, CallProtocol.Phase phase, boolean outgoing, long time) {
        var account = owners.get(owner);
        if (account == null) return;
        var entry = new NoticeProtocol.CallEntry(call, peer, phase, outgoing, time,
                !outgoing && phase == CallProtocol.Phase.MISSED);
        account.appendCall(new LoggedCall(++account.sequence, entry));
        setDirty();
    }

    void markSeen(UUID owner, NoticeProtocol.Request request) {
        var account = owners.get(owner);
        if (account == null || request.through() <= 0) return;
        switch (request.action()) {
            case SYNC -> {}
            case THREAD_SEEN -> {
                for (var message : account.mail) {
                    if (message.peer == request.peer() && message.sequence > 0 && message.sequence <= request.through()) {
                        message.sequence = 0;
                        setDirty();
                    }
                }
            }
            case CALLS_SEEN -> {
                var latest = account.calls.peekLast();
                if (latest == null) return;
                long through = Math.min(latest.sequence, request.through());
                if (through > account.callsSeen) {
                    account.callsSeen = through;
                    setDirty();
                }
            }
        }
    }

    NoticeProtocol.State notices(UUID owner) {
        var account = owners.get(owner);
        if (account == null) return new NoticeProtocol.State(List.of(), List.of(), 0, 0);
        var byPeer = new java.util.TreeMap<Integer, Integer>();
        for (var message : account.mail) {
            if (message.sequence > 0) byPeer.merge(message.peer, 1, Integer::sum);
        }
        var messages = byPeer.entrySet().stream().map(row -> new NoticeProtocol.Unread(row.getKey(), row.getValue())).toList();
        var calls = new ArrayList<NoticeProtocol.CallEntry>();
        int missed = 0;
        for (var iterator = account.calls.descendingIterator(); iterator.hasNext();) {
            var log = iterator.next();
            var entry = log.entry;
            boolean unread = entry.unread() && log.sequence > account.callsSeen;
            if (unread) missed++;
            calls.add(new NoticeProtocol.CallEntry(entry.call(), entry.peer(), entry.phase(), entry.outgoing(), entry.time(), unread));
        }
        var latest = account.calls.peekLast();
        return new NoticeProtocol.State(messages, List.copyOf(calls), latest == null ? 0 : latest.sequence, missed);
    }

    private State snapshot(Account account, int requestId, int target, Result result, boolean includeUnread) {
        var contacts = account.contacts.entrySet().stream()
                .map(entry -> new Contact(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparing(Contact::name, String.CASE_INSENSITIVE_ORDER).thenComparingInt(Contact::number))
                .toList();

        List<ThreadRow> threads = new ArrayList<>();
        List<Line> lines = new ArrayList<>();
        long readThrough = 0;
        var unreadPeers = new java.util.HashSet<Integer>();
        var visited = new java.util.HashSet<Integer>();
        for (var iterator = account.mail.descendingIterator(); iterator.hasNext();) {
            var message = iterator.next();
            if (includeUnread && message.sequence > 0) unreadPeers.add(message.peer);
            if ((includeUnread || threads.size() < MessengerProtocol.MAX_THREADS) && visited.add(message.peer)) {
                threads.add(new ThreadRow(message.peer, preview(message.text), message.photo != null));
            }
            if (message.peer == target) {
                readThrough = Math.max(readThrough, message.sequence);
                if (lines.size() < MessengerProtocol.MESSAGES_PER_PAGE) {
                    lines.add(new Line(message.outgoing, message.text, message.timestamp,
                            message.photo == null ? null : message.photo.id, message.id, message.reply));
                }
            }
        }
        int threadLimit = MessengerProtocol.MAX_THREADS;
        if (threads.size() > threadLimit) {
            if (threads.stream().skip(threadLimit).anyMatch(row -> unreadPeers.contains(row.number()))) {
                threads.sort(Comparator.comparing(row -> !unreadPeers.contains(row.number())));
            }
            threads = threads.subList(0, threadLimit);
        }
        java.util.Collections.reverse(lines);
        return new State(requestId, result, numbering.prefix(), account.number, target, target != account.number && numbers.containsKey(target),
                contacts, List.copyOf(threads), List.copyOf(lines), readThrough);
    }

    private static String preview(String text) {
        int end = Math.min(text.length(), MessengerProtocol.PREVIEW_LENGTH);
        if (end < text.length() && Character.isHighSurrogate(text.charAt(end - 1))) end--;
        return text.substring(0, end);
    }

    private static Reply readReply(CompoundTag tag, int owner, int peer) {
        int author = tag.getInt("Author");
        if (!tag.hasUUID("Id") || (author != owner && author != peer)) return null;
        return new Reply(tag.getUUID("Id"), author, preview(tag.getString("Preview")), tag.getBoolean("Photo"));
    }

    static MessengerStore load(CompoundTag root) {
        var store = new MessengerStore();
        var photos = new HashMap<UUID, Photo>();
        for (Tag entry : root.getList("Photos", Tag.TAG_COMPOUND)) {
            var tag = (CompoundTag) entry;
            byte[] bytes = tag.getByteArray("Jpeg");
            if (tag.hasUUID("Id") && bytes.length > 0 && bytes.length <= MessengerPhoto.MAX_BYTES) {
                var id = tag.getUUID("Id");
                photos.put(id, new Photo(id, bytes));
            }
        }
        for (Tag entry : root.getList("Accounts", Tag.TAG_COMPOUND)) {
            var saved = (CompoundTag) entry;
            if (!saved.hasUUID("Owner")) continue;
            var owner = saved.getUUID("Owner");
            int number = saved.getInt("Number");
            if (!PhoneNumber.valid(number) || store.numbers.containsKey(number) || store.owners.containsKey(owner)) {
                continue;
            }
            var account = new Account(owner, number);
            account.sequence = Math.max(0, saved.getLong("NoticeSequence"));
            account.callsSeen = Math.max(0, saved.getLong("CallsSeen"));
            for (Tag contactEntry : saved.getList("Contacts", Tag.TAG_COMPOUND)) {
                var contact = (CompoundTag) contactEntry;
                int peer = contact.getInt("Number");
                String name = contact.getString("Name");
                if (PhoneNumber.valid(peer) && !name.isBlank() && name.length() <= MessengerProtocol.MAX_NAME
                        && account.contacts.size() < MessengerProtocol.MAX_CONTACTS) account.contacts.put(peer, name);
            }
            for (Tag mailEntry : saved.getList("Mailbox", Tag.TAG_COMPOUND)) {
                var mail = (CompoundTag) mailEntry;
                int peer = mail.getInt("Peer");
                String text = mail.getString("Text");
                var photo = mail.hasUUID("Photo") ? photos.get(mail.getUUID("Photo")) : null;
                if (PhoneNumber.valid(peer) && (!text.isBlank() || photo != null)
                        && text.length() <= MessengerProtocol.MAX_MESSAGE) {
                    boolean outgoing = mail.getBoolean("Outgoing");
                    long sequence = outgoing ? 0 : Math.max(0, mail.getLong("UnreadSequence"));
                    account.sequence = Math.max(account.sequence, sequence);
                    long sent = mail.getLong("Sent");
                    int from = outgoing ? number : peer;
                    int to = outgoing ? peer : number;
                    // Matching legacy copies derive the same ID even when loaded in different sessions.
                    UUID id = mail.hasUUID("Id") ? mail.getUUID("Id") : UUID.nameUUIDFromBytes(
                            (from + ":" + to + ":" + sent + ":" + text).getBytes(StandardCharsets.UTF_8));
                    var reply = readReply(mail.getCompound("Reply"), number, peer);
                    account.append(new Mail(peer, outgoing, text, sent, photo, sequence, id, reply));
                }
            }
            for (Tag callEntry : saved.getList("Calls", Tag.TAG_COMPOUND)) {
                var call = (CompoundTag) callEntry;
                int peer = call.getInt("Peer");
                long sequence = call.getLong("Sequence");
                if (sequence <= 0 || !PhoneNumber.valid(peer) || !call.hasUUID("Id")) continue;
                try {
                    var phase = CallProtocol.Phase.valueOf(call.getString("Phase"));
                    boolean outgoing = call.getBoolean("Outgoing");
                    var row = new NoticeProtocol.CallEntry(call.getUUID("Id"), peer, phase, outgoing,
                            call.getLong("Time"), !outgoing && phase == CallProtocol.Phase.MISSED);
                    account.appendCall(new LoggedCall(sequence, row));
                    account.sequence = Math.max(account.sequence, sequence);
                } catch (IllegalArgumentException ignored) {
                    // Skip unknown states from future versions.
                }
            }
            store.numbers.put(number, account);
            store.owners.put(owner, account);
        }
        return store;
    }

    @Override
    public CompoundTag save(CompoundTag root) {
        var accounts = new ListTag();
        var photos = new ListTag();
        var savedPhotos = new java.util.HashSet<UUID>();
        for (var entry : owners.entrySet()) {
            var account = entry.getValue();
            var saved = new CompoundTag();
            saved.putUUID("Owner", entry.getKey());
            saved.putInt("Number", account.number);
            saved.putLong("NoticeSequence", account.sequence);
            saved.putLong("CallsSeen", account.callsSeen);
            var contacts = new ListTag();
            account.contacts.forEach((number, name) -> {
                var tag = new CompoundTag();
                tag.putInt("Number", number);
                tag.putString("Name", name);
                contacts.add(tag);
            });
            saved.put("Contacts", contacts);
            var mailbox = new ListTag();
            for (var mail : account.mail) {
                var tag = new CompoundTag();
                tag.putInt("Peer", mail.peer);
                tag.putBoolean("Outgoing", mail.outgoing);
                tag.putString("Text", mail.text);
                tag.putLong("Sent", mail.timestamp);
                tag.putUUID("Id", mail.id);
                if (mail.reply != null) {
                    var reply = new CompoundTag();
                    reply.putUUID("Id", mail.reply.id());
                    reply.putInt("Author", mail.reply.author());
                    reply.putString("Preview", mail.reply.preview());
                    reply.putBoolean("Photo", mail.reply.photo());
                    tag.put("Reply", reply);
                }
                if (mail.sequence > 0) tag.putLong("UnreadSequence", mail.sequence);
                if (mail.photo != null) {
                    tag.putUUID("Photo", mail.photo.id);
                    if (savedPhotos.add(mail.photo.id)) {
                        var photoTag = new CompoundTag();
                        photoTag.putUUID("Id", mail.photo.id);
                        photoTag.putByteArray("Jpeg", mail.photo.bytes);
                        photos.add(photoTag);
                    }
                }
                mailbox.add(tag);
            }
            saved.put("Mailbox", mailbox);
            var calls = new ListTag();
            for (var call : account.calls) {
                var tag = new CompoundTag();
                tag.putLong("Sequence", call.sequence);
                tag.putUUID("Id", call.entry.call());
                tag.putInt("Peer", call.entry.peer());
                tag.putString("Phase", call.entry.phase().name());
                tag.putBoolean("Outgoing", call.entry.outgoing());
                tag.putLong("Time", call.entry.time());
                calls.add(tag);
            }
            saved.put("Calls", calls);
            accounts.add(saved);
        }
        root.put("Accounts", accounts);
        root.put("Photos", photos);
        return root;
    }

    private static final class Account {
        final UUID owner;
        final int number;
        final Map<Integer, String> contacts = new LinkedHashMap<>();
        final ArrayDeque<Mail> mail = new ArrayDeque<>();
        final ArrayDeque<LoggedCall> calls = new ArrayDeque<>();
        long sequence;
        long callsSeen;
        Long lastSend;
        Long lastPhoto;
        int photoCount;

        Account(UUID owner, int number) {
            this.owner = owner;
            this.number = number;
        }

        void append(Mail message) {
            mail.addLast(message);
            if (message.photo != null) photoCount++;
            if (mail.size() > NoticeProtocol.MAIL_LIMIT && mail.removeFirst().photo != null) photoCount--;
            if (photoCount > PHOTO_MAIL_LIMIT) {
                var firstPhoto = mail.iterator();
                while (firstPhoto.next().photo == null) {
                    // A plain message does not count towards the photo limit.
                }
                firstPhoto.remove();
                photoCount--;
            }
        }

        void appendCall(LoggedCall call) {
            calls.addLast(call);
            if (calls.size() > NoticeProtocol.CALL_LIMIT) calls.removeFirst();
        }
    }

    private static final class Mail {
        final int peer;
        final boolean outgoing;
        final String text;
        final long timestamp;
        final Photo photo;
        final UUID id;
        final Reply reply;
        long sequence;

        Mail(int peer, boolean outgoing, String text, long timestamp, Photo photo, long sequence, UUID id, Reply reply) {
            this.peer = peer;
            this.outgoing = outgoing;
            this.text = text;
            this.timestamp = timestamp;
            this.photo = photo;
            this.sequence = sequence;
            this.id = id;
            this.reply = reply;
        }
    }

    private record LoggedCall(long sequence, NoticeProtocol.CallEntry entry) {}
    private record Photo(UUID id, byte[] bytes) {}
}
