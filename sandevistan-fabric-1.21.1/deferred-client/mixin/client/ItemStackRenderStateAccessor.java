package com.smi7i.sandevistan.mixin.client;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemStackRenderState.class)
public interface ItemStackRenderStateAccessor {
   @Accessor("layers")
   LayerRenderState[] sandevistan$layers();

   @Accessor("activeLayerCount")
   int sandevistan$activeLayerCount();
}
