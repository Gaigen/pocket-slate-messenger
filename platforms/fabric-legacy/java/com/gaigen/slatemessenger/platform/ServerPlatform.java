package com.gaigen.slatemessenger.platform;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
public final class ServerPlatform {
    private ServerPlatform() {}
    public static void registerTypes() {}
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
        ServerPlayNetworking.registerGlobalReceiver(channel, (server, player, handler, buffer, sender) ->
                receiver.receive(server, player, handler, buffer));
    }
    public static boolean canSend(ServerPlayer player, ResourceLocation channel) { return ServerPlayNetworking.canSend(player, channel); }
    public static void send(ServerPlayer player, ResourceLocation channel, FriendlyByteBuf buffer) {
        ServerPlayNetworking.send(player, channel, buffer);
    }
    public static void send(ServerGamePacketListenerImpl handler, ResourceLocation channel, FriendlyByteBuf buffer) {
        handler.send(ServerPlayNetworking.createS2CPacket(channel, buffer));
    }
}
