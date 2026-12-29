package com.smi7i.sandevistan.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import com.smi7i.sandevistan.client.SlowMotionClient;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * 1.21.1 port of the original 26.2 {@code LevelExtractorMixin} slow-motion interpolation.
 *
 * <p>Entities inside a Sandevistan time-dilation zone only tick once every 20 ticks, so their
 * {@code xOld/x} pair stays fixed between step ticks. Feeding vanilla's per-tick partial tick to
 * the renderer makes each frozen entity sweep from the old to the new position and snap back
 * every tick (violent 20 Hz shaking while moving/being knocked back). Substitute the slow-motion
 * partial, which advances from 0 to 1 across the whole interval between step ticks.</p>
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererSlowMotionMixin {
    @ModifyVariable(
            method = "renderEntity(Lnet/minecraft/world/entity/Entity;DDDFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float sandevistan$slowMotionEntityPartial(float partial, @Local(argsOnly = true) Entity entity) {
        return SlowMotionClient.partialFor(entity, partial);
    }
}
