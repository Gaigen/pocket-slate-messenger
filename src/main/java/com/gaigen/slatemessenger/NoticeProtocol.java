package com.gaigen.slatemessenger;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class NoticeProtocol {
    public static final ResourceLocation REQUEST = ResourceLocation.tryParse(MessengerProtocol.MOD_ID + ":" + "notice_request");
    public static final ResourceLocation UPDATE = ResourceLocation.tryParse(MessengerProtocol.MOD_ID + ":" + "notice_update");
    public static final int CALL_LIMIT = 50;
    static final int MAIL_LIMIT = 512;

    private NoticeProtocol() {}

    public enum Action { SYNC, THREAD_SEEN, CALLS_SEEN }

    public record Request(Action action, int peer, long through) {
        public void write(FriendlyByteBuf buf) {
            buf.writeEnum(action);
            buf.writeVarInt(peer);
            buf.writeVarLong(through);
        }

        public static Request read(FriendlyByteBuf buf) {
            return new Request(buf.readEnum(Action.class), buf.readVarInt(), buf.readVarLong());
        }
    }

    public record Unread(int peer, int count) {}

    public record CallEntry(UUID call, int peer, CallProtocol.Phase phase, boolean outgoing, long time, boolean unread) {}

    public record State(List<Unread> messages, List<CallEntry> calls, long callThrough, int missed) {
        public void write(FriendlyByteBuf buf) {
            buf.writeCollection(messages, (out, item) -> {
                out.writeVarInt(item.peer);
                out.writeVarInt(item.count);
            });
            buf.writeCollection(calls, (out, call) -> {
                out.writeUUID(call.call);
                out.writeVarInt(call.peer);
                out.writeEnum(call.phase);
                out.writeBoolean(call.outgoing);
                out.writeLong(call.time);
                out.writeBoolean(call.unread);
            });
            buf.writeVarLong(callThrough);
            buf.writeVarInt(missed);
        }

        public static State read(FriendlyByteBuf buf) {
            var messages = new ArrayList<Unread>();
            int size = count(buf, MAIL_LIMIT);
            for (int i = 0; i < size; i++) messages.add(new Unread(number(buf), count(buf, MAIL_LIMIT)));
            var calls = new ArrayList<CallEntry>();
            size = count(buf, CALL_LIMIT);
            for (int i = 0; i < size; i++) {
                calls.add(new CallEntry(buf.readUUID(), number(buf), buf.readEnum(CallProtocol.Phase.class),
                        buf.readBoolean(), buf.readLong(), buf.readBoolean()));
            }
            return new State(List.copyOf(messages), List.copyOf(calls), buf.readVarLong(), count(buf, CALL_LIMIT));
        }

        private static int count(FriendlyByteBuf buf, int limit) {
            int value = buf.readVarInt();
            if (value < 0 || value > limit) throw new IllegalArgumentException("Invalid notification count");
            return value;
        }

        private static int number(FriendlyByteBuf buf) {
            int number = buf.readVarInt();
            if (!PhoneNumber.valid(number)) throw new IllegalArgumentException("Invalid notification number");
            return number;
        }
    }
}
