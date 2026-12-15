package com.gaigen.slatemessenger.client.mixin;

import com.gaigen.slatemessenger.client.LauncherBadges;
import com.gaigen.slatemessenger.client.CallPresentation;
import com.gaigen.slatemessenger.client.LauncherMessenger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.CompletionStage;
import java.util.function.Predicate;

@Mixin(targets = "com.retroconsolemedia.client.PhoneWebApps", remap = false)
abstract class PhoneBadgeQueryMixin {
    @Shadow @Final private Predicate<Screen> ownsScreen;

    @Inject(method = "query", at = @At("HEAD"), cancellable = true)
    private void slateMessenger$badgeCounts(String message, CallbackInfoReturnable<CompletionStage<String>> result) {
        if ("{\"action\":\"slate_messenger.badges\"}".equals(message)) {
            result.setReturnValue(Minecraft.getInstance().submit(() -> LauncherBadges.webCounts().toString()));
        } else if (message.length() <= 5_500 && message.startsWith("{\"action\":\"" + LauncherMessenger.ACTION + "\"")) {
            result.setReturnValue(LauncherMessenger.query(message, ownsScreen));
        } else if (message.length() <= 1_500 && message.startsWith("{\"action\":\"" + CallPresentation.WEB_ACTION + "\"")) {
            result.setReturnValue(Minecraft.getInstance().submit(() -> CallPresentation.webQuery(message))
                    .thenCompose(reply -> reply));
        }
    }
}
