package com.gaigen.slatemessenger.platform;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.resources.ResourceLocation;
public final class ClientNetwork {
    private ClientNetwork() {}
    public static void join(BiConsumer<ClientPacketListener, Minecraft> callback) {
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> callback.accept(handler, client));
    }
    public static void disconnect(BiConsumer<ClientPacketListener, Minecraft> callback) {
        ClientPlayConnectionEvents.DISCONNECT.register(callback::accept);
    }
    public static void receive(ResourceLocation channel, ClientReceiver receiver) {
        ClientPlayNetworking.registerGlobalReceiver(WirePayload.type(channel), (payload, context) -> {
            var buffer = payload.buffer();
            try { receiver.receive(context.client(), context.player().connection, buffer); }
            finally { buffer.release(); }
        });
    }
    public static boolean canSend(ResourceLocation channel) { return ClientPlayNetworking.canSend(channel); }
    public static void send(ResourceLocation channel, FriendlyByteBuf buffer) {
        ClientPlayNetworking.send(WirePayload.copy(channel, buffer));
    }
    public static void send(ClientPacketListener handler, ResourceLocation channel, FriendlyByteBuf buffer) {
        handler.send(new ServerboundCustomPayloadPacket(WirePayload.copy(channel, buffer)));
    }
}
