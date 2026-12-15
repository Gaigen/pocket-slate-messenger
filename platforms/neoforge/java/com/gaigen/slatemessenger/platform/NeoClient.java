package com.gaigen.slatemessenger.platform;

import com.gaigen.slatemessenger.MessengerProtocol;
import com.gaigen.slatemessenger.client.MessengerApps;
import com.gaigen.slatemessenger.client.MessengerClient;
import com.retroconsolemedia.api.neoforge.RegisterPhoneModulesEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

final class NeoClient {
    private NeoClient() {}
    static void init(IEventBus modBus) {
        ClientNetwork.init();
        new MessengerClient().onInitializeClient();
        modBus.addListener((RegisterPhoneModulesEvent event) -> event.register(MessengerProtocol.MOD_ID, MessengerApps::new));
        modBus.addListener((RegisterKeyMappingsEvent event) -> ClientHooks.registerKeys(event::register));
        var bus = NeoForge.EVENT_BUS;
        bus.addListener((ClientTickEvent.Post event) -> ClientHooks.tick());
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
