package com.gaigen.slatemessenger.platform;

import com.gaigen.slatemessenger.MessengerProtocol;
import io.netty.buffer.Unpooled;
import java.util.function.Consumer;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

final class ForgeWire {
    static final ResourceLocation VOICE_READY = ResourceLocation.tryParse("slate_messenger:voice_ready");
    private static final String VERSION = "1";
    static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.tryParse(MessengerProtocol.MOD_ID + ":main"), () -> VERSION,
            NetworkRegistry.acceptMissingOr(VERSION), NetworkRegistry.acceptMissingOr(VERSION));
    static Consumer<ToClient> clientReceiver = packet -> {};
    record ToClient(ResourceLocation id, byte[] bytes) {}
    record ToServer(ResourceLocation id, byte[] bytes) {}

    private ForgeWire() {}
    static boolean available(Connection connection) { return connection != null && CHANNEL.isRemotePresent(connection); }

    static void register() {
        CHANNEL.messageBuilder(ToServer.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder((msg, buf) -> buf.writeResourceLocation(msg.id()).writeByteArray(msg.bytes()))
                .decoder(buf -> new ToServer(buf.readResourceLocation(), buf.readByteArray(100_000)))
                .consumerNetworkThread((msg, origin) -> {
                    var context = origin.get();
                    var player = context.getSender();
                    if (player != null) ServerPlatform.accept(player, msg);
                    context.setPacketHandled(true);
                }).add();
        CHANNEL.messageBuilder(ToClient.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((msg, buf) -> buf.writeResourceLocation(msg.id()).writeByteArray(msg.bytes()))
                .decoder(buf -> new ToClient(buf.readResourceLocation(), buf.readByteArray(100_000)))
                .consumerNetworkThread((msg, origin) -> {
                    clientReceiver.accept(msg);
                    origin.get().setPacketHandled(true);
                }).add();
    }

    static byte[] copy(FriendlyByteBuf buffer) {
        try {
            byte[] data = new byte[buffer.readableBytes()];
            buffer.readBytes(data);
            return data;
        } finally { buffer.release(); }
    }

    static FriendlyByteBuf buffer(byte[] bytes) { return new FriendlyByteBuf(Unpooled.wrappedBuffer(bytes)); }
}
