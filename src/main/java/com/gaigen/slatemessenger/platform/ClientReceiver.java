package com.gaigen.slatemessenger.platform;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.FriendlyByteBuf;
@FunctionalInterface
public interface ClientReceiver {
    void receive(Minecraft client, ClientPacketListener handler, FriendlyByteBuf buffer);
}
