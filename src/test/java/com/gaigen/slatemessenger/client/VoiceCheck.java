package com.gaigen.slatemessenger.client;

import com.gaigen.slatemessenger.CallProtocol.Phase;
import com.gaigen.slatemessenger.CallProtocol.Update;
import com.gaigen.slatemessenger.VoiceProtocol;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.UUID;

public final class VoiceCheck {
    private VoiceCheck() {}

    public static void verify() {
        consent();
        pcmAndWire();
    }

    private static void consent() {
        int peer = 2_471_609;
        long now = 1_000_000_000L;
        var id = UUID.randomUUID();
        var incoming = new Update(true, id, Phase.RINGING, peer, false, 0, "999");
        var connected = new Update(true, id, Phase.CONNECTED, peer, false, 0, "999");
        var consent = new CallConsent();
        check(!consent.update(incoming, now), "Incoming ring does not enable the microphone");
        check(!consent.update(connected, now), "An unsolicited connected packet does not enable the microphone");
        consent.answer(id);
        check(consent.update(connected, now), "Explicitly answering enables that call");
        check(!consent.update(new Update(true, UUID.randomUUID(), Phase.CONNECTED, peer, false, 0, "999"), now),
                "Another call cannot use the microphone");
        consent.clear();
        check(!consent.update(connected, now), "Late updates after local hangup cannot reopen the microphone");

        check(consent.dial(peer, now), "Outgoing call can be requested");
        check(!consent.dial(peer + 1, now), "A second request cannot replace a pending outgoing call");
        consent.update(new Update(true, null, Phase.IDLE, 0, true, 0, "999"), now);
        consent.update(new Update(true, id, Phase.RINGING, peer, true, 0, "999"), now);
        check(consent.update(new Update(true, id, Phase.CONNECTED, peer, true, 0, "999"), now),
                "A status reply cannot clear the consent for a pending outgoing call");
        consent.clear();

        check(consent.dial(peer, now), "A fresh outgoing call is allowed");
        consent.update(new Update(true, id, Phase.RINGING, peer, true, 0, "999"), now + 11_000_000_000L);
        check(!consent.update(connected, now), "An expired dialing gesture cannot enable the microphone");
    }

    private static void pcmAndWire() {
        var input = ByteBuffer.allocate(960 * 2 * Short.BYTES).order(ByteOrder.LITTLE_ENDIAN);
        while (input.hasRemaining()) input.putShort((short) -4000).putShort((short) 1000);
        byte[] pcm = VoicePcm.toWire(input.array(), 2);
        check(pcm.length == VoiceProtocol.PCM_BYTES, "One fixed-size wire frame");
        var samples = ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN);
        while (samples.hasRemaining()) check(samples.getShort() == -1500, "Stereo is averaged without losing sign");

        byte[] output = new byte[882 * 2 * Short.BYTES];
        VoicePcm.toOutput(pcm, output, 2, 65);
        var normal = ByteBuffer.wrap(output).order(ByteOrder.LITTLE_ENDIAN);
        while (normal.hasRemaining()) check(normal.getShort() == -975, "Regular volume and both output channels");
        VoicePcm.toOutput(pcm, output, 2, 100);
        check(ByteBuffer.wrap(output).order(ByteOrder.LITTLE_ENDIAN).getShort() == -1500, "Speaker uses full level");

        var wire = new FriendlyByteBuf(Unpooled.buffer());
        try {
            var id = UUID.randomUUID();
            new VoiceProtocol.Frame(id, pcm).write(wire);
            check(wire.readableBytes() == VoiceProtocol.PACKET_BYTES, "Voice packet size is bounded");
            var decoded = VoiceProtocol.Frame.read(wire);
            check(id.equals(decoded.call()) && Arrays.equals(pcm, decoded.pcm()), "PCM survives network framing");
            wire.writeZero(VoiceProtocol.PACKET_BYTES + 1);
            try {
                VoiceProtocol.Frame.read(wire);
                throw new AssertionError("Oversized voice frame was accepted");
            } catch (IllegalArgumentException expected) {
                // Voice packets contain exactly one frame.
            }
        } finally {
            wire.release();
        }
    }

    private static void check(boolean passed, String description) {
        if (!passed) throw new AssertionError(description);
    }
}
