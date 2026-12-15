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
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.network.NetworkDirection;

public final class ServerPlatform {
    private static final Map<ResourceLocation, ServerReceiver> RECEIVERS = new HashMap<>();
    private static final Set<ServerGamePacketListenerImpl> VOICE = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private ServerPlatform() {}

    public static void starting(Consumer<MinecraftServer> callback) {
        MinecraftForge.EVENT_BUS.addListener((ServerStartingEvent event) -> callback.accept(event.getServer()));
    }
    public static void stopping(Consumer<MinecraftServer> callback) {
        MinecraftForge.EVENT_BUS.addListener((ServerStoppingEvent event) -> callback.accept(event.getServer()));
    }
    public static void endTick(Consumer<MinecraftServer> callback) {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) callback.accept(event.getServer());
        });
    }
    public static void join(BiConsumer<ServerPlayer, MinecraftServer> callback) {
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) callback.accept(player, player.getServer());
        });
    }
    public static void disconnect(BiConsumer<ServerPlayer, MinecraftServer> callback) {
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                VOICE.remove(player.connection);
                callback.accept(player, player.getServer());
            }
        });
    }
    public static void receive(ResourceLocation channel, ServerReceiver receiver) { RECEIVERS.put(channel, receiver); }

    static void accept(ServerPlayer player, ForgeWire.ToServer packet) {
        if (packet.id().equals(ForgeWire.VOICE_READY)) {
            if (packet.bytes().length == 0) VOICE.add(player.connection);
            return;
        }
        var receiver = RECEIVERS.get(packet.id());
        if (receiver == null) return;
        var buffer = ForgeWire.buffer(packet.bytes());
        try { receiver.receive(player.getServer(), player, player.connection, buffer); }
        finally { buffer.release(); }
    }

    public static boolean canSend(ServerPlayer player, ResourceLocation channel) {
        return ForgeWire.available(player.connection.connection) && (!VoiceProtocol.AUDIO.equals(channel) || VOICE.contains(player.connection));
    }
    public static void send(ServerPlayer player, ResourceLocation channel, FriendlyByteBuf buffer) {
        send(player.connection, channel, buffer);
    }
    public static void send(ServerGamePacketListenerImpl handler, ResourceLocation channel, FriendlyByteBuf buffer) {
        var packet = new ForgeWire.ToClient(channel, ForgeWire.copy(buffer));
        handler.send(ForgeWire.CHANNEL.toVanillaPacket(packet, NetworkDirection.PLAY_TO_CLIENT));
    }
}
