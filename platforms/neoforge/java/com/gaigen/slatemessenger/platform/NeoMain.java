package com.gaigen.slatemessenger.platform;

import com.gaigen.slatemessenger.MessengerMod;
import com.gaigen.slatemessenger.MessengerProtocol;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

@Mod(MessengerProtocol.MOD_ID)
public final class NeoMain {
    public NeoMain(IEventBus modBus) {
        modBus.addListener(NeoWire::register);
        new MessengerMod().onInitialize();
        if (FMLEnvironment.dist == Dist.CLIENT) NeoClient.init(modBus);
    }
}
