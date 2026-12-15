package com.gaigen.slatemessenger.platform;
import com.gaigen.slatemessenger.MessengerMod;
import net.fabricmc.api.ModInitializer;
public final class FabricMain implements ModInitializer {
    @Override public void onInitialize() {
        ServerPlatform.registerTypes();
        new MessengerMod().onInitialize();
    }
}
