package com.gaigen.slatemessenger.client;

import com.gaigen.slatemessenger.CallProtocol;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

import java.util.Objects;
import java.util.UUID;

/** One local ringtone with the pause baked in, stopped as soon as the call is answered or dismissed. */
final class CallRingtone {
    private static final ResourceLocation SOUND = ResourceLocation.tryParse("slate_messenger" + ":" + "incoming_ring");
    private static UUID ringing;
    private static SimpleSoundInstance instance;

    private CallRingtone() {}

    static void sync(CallProtocol.Update call) {
        UUID incoming = CallPresentation.incoming(call) ? call.call() : null;
        if (Objects.equals(ringing, incoming)) return;
        stop();
        ringing = incoming;
        if (ringing == null) return;
        instance = new SimpleSoundInstance(SOUND, SoundSource.MASTER, 0.8f, 1f, RandomSource.create(),
                true, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true);
        Minecraft.getInstance().getSoundManager().play(instance);
    }

    static void silence(UUID call) {
        if (Objects.equals(ringing, call)) stop();
    }

    private static void stop() {
        if (instance == null) return;
        Minecraft.getInstance().getSoundManager().stop(instance);
        instance = null;
    }
}
