package com.gaigen.slatemessenger.platform;

import com.gaigen.slatemessenger.VoiceProtocol;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.network.NetworkDirection;

public final class ClientNetwork {
    private static final Map<ResourceLocation, ClientReceiver> RECEIVERS = new HashMap<>();
    private static ClientPacketListener active;
    private ClientNetwork() {}

    static void init() {
        ForgeWire.clientReceiver = packet -> {
            var client = Minecraft.getInstance();
            var handler = client.getConnection();
            var receiver = RECEIVERS.get(packet.id());
            if (receiver == null || handler == null) return;
            var buffer = ForgeWire.buffer(packet.bytes());
            try { receiver.receive(client, handler, buffer); }
            finally { buffer.release(); }
        };
    }
    public static void join(BiConsumer<ClientPacketListener, Minecraft> callback) {
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn event) -> {
            if (!(event.getConnection().getPacketListener() instanceof ClientPacketListener handler)) return;
            active = handler;
            if (canSend(VoiceProtocol.AUDIO)) ForgeWire.CHANNEL.sendToServer(new ForgeWire.ToServer(ForgeWire.VOICE_READY, new byte[0]));
            callback.accept(handler, Minecraft.getInstance());
        });
    }
    public static void disconnect(BiConsumer<ClientPacketListener, Minecraft> callback) {
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            var handler = active;
            active = null;
            if (handler != null) callback.accept(handler, Minecraft.getInstance());
        });
    }
    public static void receive(ResourceLocation channel, ClientReceiver receiver) { RECEIVERS.put(channel, receiver); }
    public static boolean canSend(ResourceLocation channel) {
        var handler = Minecraft.getInstance().getConnection();
        return handler != null && ForgeWire.available(handler.getConnection())
                && (!VoiceProtocol.AUDIO.equals(channel) || Environment.modLoaded("retroconsole_web"));
    }
    public static void send(ResourceLocation channel, FriendlyByteBuf buffer) {
        var handler = Minecraft.getInstance().getConnection();
        if (handler == null) { buffer.release(); return; }
        send(handler, channel, buffer);
    }
    public static void send(ClientPacketListener handler, ResourceLocation channel, FriendlyByteBuf buffer) {
        var packet = new ForgeWire.ToServer(channel, ForgeWire.copy(buffer));
        handler.send(ForgeWire.CHANNEL.toVanillaPacket(packet, NetworkDirection.PLAY_TO_SERVER));
    }
}
