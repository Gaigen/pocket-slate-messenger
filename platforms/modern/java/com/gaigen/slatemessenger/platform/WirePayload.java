package com.gaigen.slatemessenger.platform;
import com.gaigen.slatemessenger.CallProtocol;
import com.gaigen.slatemessenger.MessengerProtocol;
import com.gaigen.slatemessenger.NoticeProtocol;
import com.gaigen.slatemessenger.VoiceProtocol;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
public record WirePayload(Type<WirePayload> type, byte[] bytes) implements CustomPacketPayload {
    public static final List<ResourceLocation> TO_SERVER = List.of(MessengerProtocol.REQUEST, MessengerProtocol.REQUEST_V3,
            MessengerProtocol.REQUEST_V4, MessengerProtocol.REQUEST_V5, NoticeProtocol.REQUEST, CallProtocol.REQUEST,
            VoiceProtocol.AUDIO, MessengerProtocol.PHOTO_REQUEST);
    public static final List<ResourceLocation> TO_CLIENT = List.of(MessengerProtocol.STATE, MessengerProtocol.STATE_V3,
            MessengerProtocol.STATE_V4, MessengerProtocol.STATE_V5, NoticeProtocol.UPDATE, CallProtocol.UPDATE,
            VoiceProtocol.AUDIO, MessengerProtocol.PHOTO_REPLY);
    private static final Map<ResourceLocation, Type<WirePayload>> TYPES = makeTypes();
    private static Map<ResourceLocation, Type<WirePayload>> makeTypes() {
        var all = new HashMap<ResourceLocation, Type<WirePayload>>();
        TO_SERVER.forEach(id -> all.put(id, new Type<>(id)));
        TO_CLIENT.forEach(id -> all.computeIfAbsent(id, Type::new));
        return Map.copyOf(all);
    }
    public static Type<WirePayload> type(ResourceLocation id) { return TYPES.get(id); }
    public static StreamCodec<FriendlyByteBuf, WirePayload> codec(ResourceLocation id) {
        return StreamCodec.of((buf, payload) -> buf.writeBytes(payload.bytes), buf -> {
            int length = buf.readableBytes();
            if (length > 100_000) throw new DecoderException("Oversized Pocket Slate Messenger payload");
            byte[] data = new byte[length];
            buf.readBytes(data);
            return new WirePayload(type(id), data);
        });
    }
    public static WirePayload copy(ResourceLocation id, FriendlyByteBuf buffer) {
        try {
            byte[] bytes = new byte[buffer.readableBytes()];
            buffer.readBytes(bytes);
            return new WirePayload(type(id), bytes);
        } finally { buffer.release(); }
    }
    public FriendlyByteBuf buffer() { return new FriendlyByteBuf(Unpooled.wrappedBuffer(bytes)); }
}
