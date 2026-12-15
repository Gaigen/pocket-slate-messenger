package com.gaigen.slatemessenger;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.UUID;

public final class MessengerProtocol {
    public static final String MOD_ID = "slate_messenger";
    public static final ResourceLocation REQUEST = ResourceLocation.tryParse(MOD_ID + ":" + "request_v2");
    public static final ResourceLocation STATE = ResourceLocation.tryParse(MOD_ID + ":" + "state_v2");
    public static final ResourceLocation REQUEST_V3 = ResourceLocation.tryParse(MOD_ID + ":" + "request_v3");
    public static final ResourceLocation STATE_V3 = ResourceLocation.tryParse(MOD_ID + ":" + "state_v3");
    public static final ResourceLocation REQUEST_V4 = ResourceLocation.tryParse(MOD_ID + ":" + "request_v4");
    public static final ResourceLocation STATE_V4 = ResourceLocation.tryParse(MOD_ID + ":" + "state_v4");
    public static final ResourceLocation REQUEST_V5 = ResourceLocation.tryParse(MOD_ID + ":" + "request_v5");
    public static final ResourceLocation STATE_V5 = ResourceLocation.tryParse(MOD_ID + ":" + "state_v5");
    public static final ResourceLocation PHOTO_REQUEST = ResourceLocation.tryParse(MOD_ID + ":" + "photo_request");
    public static final ResourceLocation PHOTO_REPLY = ResourceLocation.tryParse(MOD_ID + ":" + "photo_reply");
    public static final int MAX_NAME = 32;
    public static final int MAX_MESSAGE = 400;
    public static final int MAX_CONTACTS = 100;
    public static final int MAX_THREADS = 40;
    public static final int MESSAGES_PER_PAGE = 48;
    public static final int PREVIEW_LENGTH = 72;

    private MessengerProtocol() {}

    public enum Action { VIEW, SAVE_CONTACT, DELETE_CONTACT, SEND, SEND_PHOTO }

    public enum Result { OK, INVALID_NUMBER, SELF, UNKNOWN_NUMBER, INVALID_NAME, TOO_MANY_CONTACTS,
        INVALID_MESSAGE, TOO_FAST, NUMBERS_EXHAUSTED, INVALID_PHOTO, REPLY_MISSING }

    public record Request(int id, Action action, int target, String value, byte[] photo, UUID replyTo) {
        public Request(int id, Action action, int target, String value) {
            this(id, action, target, value, null, null);
        }

        public Request(int id, Action action, int target, String value, byte[] photo) {
            this(id, action, target, value, photo, null);
        }

        public void write(FriendlyByteBuf buf) {
            write(buf, false);
        }

        public void write(FriendlyByteBuf buf, boolean replies) {
            buf.writeVarInt(id);
            buf.writeEnum(action);
            buf.writeVarInt(target);
            buf.writeUtf(value, limit(action));
            if (action == Action.SEND_PHOTO) buf.writeByteArray(photo);
            if (replies && sendsMessage(action)) buf.writeNullable(replyTo, (output, value) -> output.writeUUID(value));
        }

        public static Request read(FriendlyByteBuf buf) {
            return read(buf, false);
        }

        public static Request read(FriendlyByteBuf buf, boolean replies) {
            int id = buf.readVarInt();
            var action = buf.readEnum(Action.class);
            int target = buf.readVarInt();
            String value = buf.readUtf(limit(action));
            byte[] photo = action == Action.SEND_PHOTO ? buf.readByteArray(MessengerPhoto.MAX_BYTES) : null;
            UUID replyTo = replies && sendsMessage(action) ? buf.readNullable(input -> input.readUUID()) : null;
            return new Request(id, action, target, value, photo, replyTo);
        }

        private static boolean sendsMessage(Action action) {
            return action == Action.SEND || action == Action.SEND_PHOTO;
        }

        private static int limit(Action action) {
            return switch (action) {
                case SEND, SEND_PHOTO -> MAX_MESSAGE;
                case SAVE_CONTACT -> MAX_NAME;
                default -> 0;
            };
        }
    }

    public record Contact(int number, String name) {
        private void write(FriendlyByteBuf buf) {
            buf.writeVarInt(number);
            buf.writeUtf(name, MAX_NAME);
        }

        private static Contact read(FriendlyByteBuf buf) {
            return new Contact(buf.readVarInt(), buf.readUtf(MAX_NAME));
        }
    }

    public record ThreadRow(int number, String preview, boolean photo) {
        private void write(FriendlyByteBuf buf, boolean media) {
            buf.writeVarInt(number);
            buf.writeUtf(!media && photo && preview.isEmpty() ? "[Photo]" : preview, PREVIEW_LENGTH);
            if (media) buf.writeBoolean(photo);
        }

        private static ThreadRow read(FriendlyByteBuf buf, boolean media) {
            return new ThreadRow(buf.readVarInt(), buf.readUtf(PREVIEW_LENGTH), media && buf.readBoolean());
        }
    }

    public record Reply(UUID id, int author, String preview, boolean photo) {
        private void write(FriendlyByteBuf buf) {
            buf.writeUUID(id);
            buf.writeVarInt(author);
            buf.writeUtf(preview, PREVIEW_LENGTH);
            buf.writeBoolean(photo);
        }

        private static Reply read(FriendlyByteBuf buf) {
            return new Reply(buf.readUUID(), buf.readVarInt(), buf.readUtf(PREVIEW_LENGTH), buf.readBoolean());
        }
    }

    public record Line(boolean outgoing, String text, long timestamp, UUID photo, UUID id, Reply reply) {
        public Line(boolean outgoing, String text, long timestamp, UUID photo) {
            this(outgoing, text, timestamp, photo, null, null);
        }

        private void write(FriendlyByteBuf buf, boolean media, boolean replies) {
            buf.writeBoolean(outgoing);
            buf.writeUtf(!media && photo != null && text.isEmpty() ? "[Photo]" : text, MAX_MESSAGE);
            buf.writeLong(timestamp);
            if (media) buf.writeNullable(photo, (output, value) -> output.writeUUID(value));
            if (replies) {
                buf.writeNullable(id, (output, value) -> output.writeUUID(value));
                buf.writeNullable(reply, (out, quote) -> quote.write(out));
            }
        }

        private static Line read(FriendlyByteBuf buf, boolean media, boolean replies) {
            return new Line(buf.readBoolean(), buf.readUtf(MAX_MESSAGE), buf.readLong(),
                    media ? buf.readNullable(input -> input.readUUID()) : null,
                    replies ? buf.readNullable(input -> input.readUUID()) : null,
                    replies ? buf.readNullable(Reply::read) : null);
        }
    }

    public record State(int requestId, Result result, String prefix, int ownNumber, int thread, boolean reachable,
                        List<Contact> contacts, List<ThreadRow> threads, List<Line> lines, long readThrough) {
        public void write(FriendlyByteBuf buf, boolean media) {
            write(buf, media, false);
        }

        public void write(FriendlyByteBuf buf, boolean media, boolean notices) {
            write(buf, media, notices, false);
        }

        public void write(FriendlyByteBuf buf, boolean media, boolean notices, boolean replies) {
            buf.writeVarInt(requestId);
            buf.writeEnum(result);
            buf.writeUtf(prefix, 3);
            buf.writeVarInt(ownNumber);
            buf.writeVarInt(thread);
            buf.writeBoolean(reachable);
            buf.writeCollection(contacts, (out, contact) -> contact.write(out));
            buf.writeCollection(threads, (out, row) -> row.write(out, media));
            buf.writeCollection(lines, (out, line) -> line.write(out, media, replies));
            if (notices) buf.writeVarLong(readThrough);
        }

        public static State read(FriendlyByteBuf buf, boolean media) {
            return read(buf, media, false);
        }

        public static State read(FriendlyByteBuf buf, boolean media, boolean notices) {
            return read(buf, media, notices, false);
        }

        public static State read(FriendlyByteBuf buf, boolean media, boolean notices, boolean replies) {
            int id = buf.readVarInt();
            var result = buf.readEnum(Result.class);
            String prefix = buf.readUtf(3);
            if (!PhoneNumber.validPrefix(prefix)) throw new IllegalArgumentException("Invalid phone prefix");
            return new State(id, result, prefix, buf.readVarInt(), buf.readVarInt(),
                    buf.readBoolean(), readList(buf, MAX_CONTACTS, Contact::read),
                    readList(buf, MAX_THREADS, in -> ThreadRow.read(in, media)),
                    readList(buf, MESSAGES_PER_PAGE, in -> Line.read(in, media, replies)), notices ? buf.readVarLong() : 0L);
        }
    }

    private static <T> List<T> readList(FriendlyByteBuf buf, int limit,
                                        java.util.function.Function<FriendlyByteBuf, T> reader) {
        int count = buf.readVarInt();
        if (count < 0 || count > limit) throw new IllegalArgumentException("Invalid phone list size");
        var list = new java.util.ArrayList<T>(count);
        for (int i = 0; i < count; i++) list.add(reader.apply(buf));
        return List.copyOf(list);
    }
}
