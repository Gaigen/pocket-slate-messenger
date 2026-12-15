package com.gaigen.slatemessenger.platform;

import com.gaigen.slatemessenger.MessengerMod;
import com.gaigen.slatemessenger.MessengerProtocol;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(MessengerProtocol.MOD_ID)
public final class ForgeMain {
    public ForgeMain() {
        var modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ForgeWire.register();
        new MessengerMod().onInitialize();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ForgeClient.init(modBus));
    }
}
