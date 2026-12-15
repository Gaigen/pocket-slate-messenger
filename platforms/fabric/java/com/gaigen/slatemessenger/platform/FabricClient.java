package com.gaigen.slatemessenger.platform;
import com.gaigen.slatemessenger.client.MessengerClient;
import net.fabricmc.api.ClientModInitializer;
public final class FabricClient implements ClientModInitializer {
    @Override public void onInitializeClient() { new MessengerClient().onInitializeClient(); }
}
