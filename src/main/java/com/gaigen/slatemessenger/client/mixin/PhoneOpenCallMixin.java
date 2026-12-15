package com.gaigen.slatemessenger.client.mixin;

import com.gaigen.slatemessenger.client.CallPresentation;
import com.gaigen.slatemessenger.client.LauncherMessenger;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.retroconsoleweb.BrowserSurface;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "com.retroconsolemedia.client.PhoneBrowserScreen", remap = false)
abstract class PhoneOpenCallMixin implements LauncherMessenger.Surface {
    @Shadow @Final private BrowserSurface surface;

    @Override
    public void slateMessenger$send(String event, JsonElement value) {
        surface.sendLocalEvent(event, value);
    }

    @Inject(method = "requestLayout", at = @At("RETURN"))
    private void slateMessenger$prepareCall(CallbackInfoReturnable<JsonObject> result) {
        result.getReturnValue().add("slateCall", CallPresentation.webState());
    }
}
