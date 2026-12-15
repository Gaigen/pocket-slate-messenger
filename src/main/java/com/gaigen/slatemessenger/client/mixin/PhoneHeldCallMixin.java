package com.gaigen.slatemessenger.client.mixin;

import com.gaigen.slatemessenger.client.CallPresentation;
import com.gaigen.slatemessenger.client.MessengerApps;
import com.google.gson.JsonElement;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(targets = "com.retroconsolemedia.client.PhoneBrowserSession$Handset", remap = false)
abstract class PhoneHeldCallMixin {
    @ModifyArg(method = "updateHeld",
            at = @At(value = "INVOKE", target = "Lcom/retroconsoleweb/BrowserSurface;sendLocalEvent(Ljava/lang/String;Lcom/google/gson/JsonElement;)V", ordinal = 1),
            index = 1)
    private JsonElement slateMessenger$prepareHeldCall(JsonElement layout) {
        layout.getAsJsonObject().add("slateCall", CallPresentation.webState());
        return layout;
    }

    @ModifyArg(method = "drawAppFrame",
            at = @At(value = "INVOKE", target = "Lcom/retroconsoleweb/BrowserSurface;sendLocalEvent(Ljava/lang/String;Lcom/google/gson/JsonElement;)V"),
            index = 1)
    private JsonElement slateMessenger$keepLauncherContent(JsonElement layout) {
        if (MessengerApps.ownsScreen(Minecraft.getInstance().screen)) {
            layout.getAsJsonObject().addProperty("slateMessengerFrame", true);
        }
        return layout;
    }
}
