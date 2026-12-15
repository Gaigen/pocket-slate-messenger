package com.gaigen.slatemessenger.client;

import com.gaigen.slatemessenger.MessengerProtocol;
import com.retroconsolemedia.api.client.PhoneApp;
import com.retroconsolemedia.api.client.PhoneAppRegistrar;
import com.retroconsolemedia.api.client.PhoneModule;
import com.gaigen.slatemessenger.platform.Environment;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public final class MessengerApps implements PhoneModule {
    public static boolean ownsScreen(Screen screen) {
        return screen instanceof WebMessengerScreen || screen instanceof MessengerScreen;
    }

    @Override
    public void registerApps(PhoneAppRegistrar apps) {
        register(apps, "phone", MessengerScreen.Page.CONTACTS);
        register(apps, "messages", MessengerScreen.Page.INBOX);
    }

    private void register(PhoneAppRegistrar apps, String path, MessengerScreen.Page root) {
        String namespace = MessengerProtocol.MOD_ID;
        apps.register(new PhoneApp(ResourceLocation.tryParse(namespace + ":" + path),
                Component.translatable("slate_messenger." + path),
                ResourceLocation.tryParse(namespace + ":" + "textures/gui/" + path + ".png"),
                context -> Environment.modLoaded("retroconsole_web")
                        ? WebMessengerScreen.open(context, root)
                        : new MessengerScreen(context, root)));
    }
}
