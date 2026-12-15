package com.gaigen.slatemessenger.platform;

import com.gaigen.slatemessenger.VoiceProtocol;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

public final class ClientNetwork {
    private static final Map<ResourceLocation, ClientReceiver> RECEIVERS = new HashMap<>();
    private static ClientPacketListener active;
    private ClientNetwork() {}

    static void init() {
        NeoWire.clientReceiver = packet -> {
            var client = Minecraft.getInstance();
            var handler = client.getConnection();
            var receiver = RECEIVERS.get(packet.type().id());
            if (receiver == null || handler == null) return;
            var buffer = packet.buffer();
            try { receiver.receive(client, handler, buffer); }
            finally { buffer.release(); }
        };
    }
    public static void join(BiConsumer<ClientPacketListener, Minecraft> callback) {
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn event) -> {
            if (!(event.getConnection().getPacketListener() instanceof ClientPacketListener handler)) return;
            active = handler;
            if (canSend(VoiceProtocol.AUDIO) && NetworkRegistry.hasChannel(handler, NeoWire.VoiceReady.TYPE.id())) {
                handler.send(new NeoWire.VoiceReady());
            }
            callback.accept(handler, Minecraft.getInstance());
        });
    }
    public static void disconnect(BiConsumer<ClientPacketListener, Minecraft> callback) {
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            var handler = active;
            active = null;
            if (handler != null) callback.accept(handler, Minecraft.getInstance());
        });
    }
    public static void receive(ResourceLocation channel, ClientReceiver receiver) { RECEIVERS.put(channel, receiver); }
    public static boolean canSend(ResourceLocation channel) {
        var handler = Minecraft.getInstance().getConnection();
        return handler != null && NetworkRegistry.hasChannel(handler, channel)
                && (!VoiceProtocol.AUDIO.equals(channel) || Environment.modLoaded("retroconsole_web"));
    }
    public static void send(ResourceLocation channel, FriendlyByteBuf buffer) {
        var handler = Minecraft.getInstance().getConnection();
        if (handler == null) { buffer.release(); return; }
        send(handler, channel, buffer);
    }
    public static void send(ClientPacketListener handler, ResourceLocation channel, FriendlyByteBuf buffer) {
        handler.send(WirePayload.copy(channel, buffer));
    }
}
