package com.gaigen.slatemessenger.platform;

import com.gaigen.slatemessenger.VoiceProtocol;
import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.HandlerThread;

final class NeoWire {
    static Consumer<WirePayload> clientReceiver = payload -> {};
    private NeoWire() {}

    record VoiceReady() implements CustomPacketPayload {
        static final Type<VoiceReady> TYPE = new Type<>(ResourceLocation.tryParse("slate_messenger:voice_ready"));
        static final StreamCodec<FriendlyByteBuf, VoiceReady> CODEC =
                StreamCodec.of((buf, value) -> {}, buf -> new VoiceReady());
        @Override public Type<VoiceReady> type() { return TYPE; }
    }

    static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1").optional().executesOn(HandlerThread.NETWORK);
        for (var id : WirePayload.TO_SERVER) {
            if (id.equals(VoiceProtocol.AUDIO)) continue;
            registrar.playToServer(WirePayload.type(id), WirePayload.codec(id), (packet, context) -> {
                if (context.player() instanceof ServerPlayer player) ServerPlatform.accept(player, packet);
            });
        }
        for (var id : WirePayload.TO_CLIENT) {
            if (id.equals(VoiceProtocol.AUDIO)) continue;
            registrar.playToClient(WirePayload.type(id), WirePayload.codec(id), (packet, context) -> clientReceiver.accept(packet));
        }
        registrar.playBidirectional(WirePayload.type(VoiceProtocol.AUDIO), WirePayload.codec(VoiceProtocol.AUDIO), (packet, context) -> {
            if (context.flow() == PacketFlow.CLIENTBOUND) clientReceiver.accept(packet);
            else if (context.player() instanceof ServerPlayer player) ServerPlatform.accept(player, packet);
        });
        registrar.playToServer(VoiceReady.TYPE, VoiceReady.CODEC, (packet, context) -> {
            if (context.player() instanceof ServerPlayer player) ServerPlatform.voiceReady(player);
        });
    }
}
