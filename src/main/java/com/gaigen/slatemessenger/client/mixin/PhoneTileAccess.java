package com.gaigen.slatemessenger.client.mixin;

import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "com.retroconsolemedia.client.PhoneTileButton", remap = false)
public interface PhoneTileAccess {
    @Accessor("icon")
    ResourceLocation slateMessenger$icon();

    @Accessor("showLabel")
    boolean slateMessenger$showLabel();
}
