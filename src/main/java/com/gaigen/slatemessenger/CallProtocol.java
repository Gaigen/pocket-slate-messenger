package com.gaigen.slatemessenger;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

public final class CallProtocol {
    public static final ResourceLocation REQUEST = new ResourceLocation(MessengerProtocol.MOD_ID, "call_request");
    public static final ResourceLocation UPDATE = new ResourceLocation(MessengerProtocol.MOD_ID, "call_update");

    private CallProtocol() {}

    public enum Action { STATUS, DIAL, ANSWER, END }
    public enum Phase {
        IDLE, RINGING, CONNECTED, DECLINED, CANCELLED, MISSED, ENDED, OFFLINE, BUSY, VOICE_REQUIRED, IN_VOICE_GROUP
    }

    public record Request(Action action, int target, UUID call) {
        public void write(FriendlyByteBuf buffer) {
            buffer.writeEnum(action);
            buffer.writeVarInt(target);
            buffer.writeNullable(call, FriendlyByteBuf::writeUUID);
        }

        public static Request read(FriendlyByteBuf buffer) {
            return new Request(buffer.readEnum(Action.class), buffer.readVarInt(),
                    buffer.readNullable(FriendlyByteBuf::readUUID));
        }
    }

    public record Update(boolean ready, UUID call, Phase phase, int peer, boolean outgoing, long time, String prefix) {
        public void write(FriendlyByteBuf buffer) {
            buffer.writeBoolean(ready);
            buffer.writeNullable(call, FriendlyByteBuf::writeUUID);
            buffer.writeEnum(phase);
            buffer.writeVarInt(peer);
            buffer.writeBoolean(outgoing);
            buffer.writeLong(time);
            buffer.writeUtf(prefix, 3);
        }

        public static Update read(FriendlyByteBuf buffer) {
            return new Update(buffer.readBoolean(), buffer.readNullable(FriendlyByteBuf::readUUID),
                    buffer.readEnum(Phase.class), buffer.readVarInt(), buffer.readBoolean(),
                    buffer.readLong(), buffer.readUtf(3));
        }
    }
}
