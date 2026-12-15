package com.gaigen.slatemessenger;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/** One 20 ms frame of 16-bit, little-endian mono PCM at 16 kHz. */
public final class VoiceProtocol {
    public static final ResourceLocation AUDIO = ResourceLocation.tryParse(MessengerProtocol.MOD_ID + ":" + "voice_frame_v1");
    public static final int RATE = 16_000;
    public static final int FRAME_MILLIS = 20;
    public static final int SAMPLES = RATE * FRAME_MILLIS / 1000;
    public static final int PCM_BYTES = SAMPLES * Short.BYTES;
    public static final int PACKET_BYTES = 16 + PCM_BYTES;

    private VoiceProtocol() {}

    public record Frame(UUID call, byte[] pcm) {
        public void write(FriendlyByteBuf buffer) {
            if (pcm.length != PCM_BYTES) throw new IllegalArgumentException("Invalid PCM frame length");
            buffer.writeUUID(call);
            buffer.writeBytes(pcm);
        }

        public static Frame read(FriendlyByteBuf buffer) {
            if (buffer.readableBytes() != PACKET_BYTES) throw new IllegalArgumentException("Invalid voice packet length");
            var id = buffer.readUUID();
            var pcm = new byte[PCM_BYTES];
            buffer.readBytes(pcm);
            return new Frame(id, pcm);
        }
    }
}
