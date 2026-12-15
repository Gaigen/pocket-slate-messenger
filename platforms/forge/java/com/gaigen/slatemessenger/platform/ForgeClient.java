package com.gaigen.slatemessenger.platform;

import com.gaigen.slatemessenger.MessengerProtocol;
import com.gaigen.slatemessenger.client.MessengerApps;
import com.gaigen.slatemessenger.client.MessengerClient;
import com.retroconsolemedia.api.forge.RegisterPhoneModulesEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;

final class ForgeClient {
    private ForgeClient() {}
    static void init(IEventBus modBus) {
        ClientNetwork.init();
        new MessengerClient().onInitializeClient();
        modBus.addListener((RegisterPhoneModulesEvent event) -> event.register(MessengerProtocol.MOD_ID, MessengerApps::new));
        modBus.addListener((RegisterKeyMappingsEvent event) -> ClientHooks.registerKeys(event::register));
        var bus = MinecraftForge.EVENT_BUS;
        bus.addListener((TickEvent.ClientTickEvent event) -> { if (event.phase == TickEvent.Phase.END) ClientHooks.tick(); });
        bus.addListener((ScreenEvent.Init.Post event) -> ClientHooks.init(event.getScreen()));
        bus.addListener((ScreenEvent.Render.Post event) ->
                ClientHooks.render(event.getScreen(), event.getGuiGraphics(), event.getMouseX(), event.getMouseY(), event.getPartialTick()));
        bus.addListener((ScreenEvent.MouseButtonPressed.Pre event) -> {
            if (!ClientHooks.allowMouse(event.getScreen(), event.getMouseX(), event.getMouseY(), event.getButton())) event.setCanceled(true);
        });
        bus.addListener((ScreenEvent.KeyPressed.Pre event) -> {
            if (!ClientHooks.allowKey(event.getScreen(), event.getKeyCode(), event.getScanCode(), event.getModifiers())) event.setCanceled(true);
        });
    }
}
