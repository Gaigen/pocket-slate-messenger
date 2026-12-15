package com.gaigen.slatemessenger.platform;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
public final class ServerPlatform {
    private ServerPlatform() {}
    public static void registerTypes() {
        WirePayload.TO_SERVER.forEach(id -> PayloadTypeRegistry.playC2S().register(WirePayload.type(id), WirePayload.codec(id)));
        WirePayload.TO_CLIENT.forEach(id -> PayloadTypeRegistry.playS2C().register(WirePayload.type(id), WirePayload.codec(id)));
    }
    public static void starting(Consumer<MinecraftServer> callback) { ServerLifecycleEvents.SERVER_STARTING.register(callback::accept); }
    public static void stopping(Consumer<MinecraftServer> callback) { ServerLifecycleEvents.SERVER_STOPPING.register(callback::accept); }
    public static void endTick(Consumer<MinecraftServer> callback) { ServerTickEvents.END_SERVER_TICK.register(callback::accept); }
    public static void join(BiConsumer<ServerPlayer, MinecraftServer> callback) {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> callback.accept(handler.getPlayer(), server));
    }
    public static void disconnect(BiConsumer<ServerPlayer, MinecraftServer> callback) {
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> callback.accept(handler.getPlayer(), server));
    }
    public static void receive(ResourceLocation channel, ServerReceiver receiver) {
        ServerPlayNetworking.registerGlobalReceiver(WirePayload.type(channel), (payload, context) -> {
            var player = context.player();
            var buffer = payload.buffer();
            try { receiver.receive(context.server(), player, player.connection, buffer); }
            finally { buffer.release(); }
        });
    }
    public static boolean canSend(ServerPlayer player, ResourceLocation channel) { return ServerPlayNetworking.canSend(player, channel); }
    public static void send(ServerPlayer player, ResourceLocation channel, FriendlyByteBuf buffer) {
        ServerPlayNetworking.send(player, WirePayload.copy(channel, buffer));
    }
    public static void send(ServerGamePacketListenerImpl handler, ResourceLocation channel, FriendlyByteBuf buffer) {
        handler.send(new ClientboundCustomPayloadPacket(WirePayload.copy(channel, buffer)));
    }
}
