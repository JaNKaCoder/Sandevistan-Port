package com.smi7i.sandevistan.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack.Pose;
import net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LayerRenderState.class)
public interface LayerRenderStateInvoker {
   @Invoker("applyTransform")
   void sandevistan$applyTransform(Pose var1);
}
