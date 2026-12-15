package com.gaigen.slatemessenger.platform;

import com.gaigen.slatemessenger.VoiceProtocol;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.Collections;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

public final class ServerPlatform {
    private static final Map<ResourceLocation, ServerReceiver> RECEIVERS = new HashMap<>();
    private static final Set<ServerGamePacketListenerImpl> VOICE = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private ServerPlatform() {}

    public static void starting(Consumer<MinecraftServer> callback) {
        NeoForge.EVENT_BUS.addListener((ServerStartingEvent event) -> callback.accept(event.getServer()));
    }
    public static void stopping(Consumer<MinecraftServer> callback) {
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent event) -> callback.accept(event.getServer()));
    }
    public static void endTick(Consumer<MinecraftServer> callback) {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> callback.accept(event.getServer()));
    }
    public static void join(BiConsumer<ServerPlayer, MinecraftServer> callback) {
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) callback.accept(player, player.getServer());
        });
    }
    public static void disconnect(BiConsumer<ServerPlayer, MinecraftServer> callback) {
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                VOICE.remove(player.connection);
                callback.accept(player, player.getServer());
            }
        });
    }
    public static void receive(ResourceLocation channel, ServerReceiver receiver) { RECEIVERS.put(channel, receiver); }

    static void accept(ServerPlayer player, WirePayload packet) {
        var receiver = RECEIVERS.get(packet.type().id());
        if (receiver == null) return;
        var buffer = packet.buffer();
        try { receiver.receive(player.getServer(), player, player.connection, buffer); }
        finally { buffer.release(); }
    }
    static void voiceReady(ServerPlayer player) { VOICE.add(player.connection); }
    public static boolean canSend(ServerPlayer player, ResourceLocation channel) {
        return NetworkRegistry.hasChannel(player.connection, channel)
                && (!VoiceProtocol.AUDIO.equals(channel) || VOICE.contains(player.connection));
    }
    public static void send(ServerPlayer player, ResourceLocation channel, FriendlyByteBuf buffer) {
        send(player.connection, channel, buffer);
    }
    public static void send(ServerGamePacketListenerImpl handler, ResourceLocation channel, FriendlyByteBuf buffer) {
        handler.send(WirePayload.copy(channel, buffer));
    }
}
