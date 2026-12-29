package com.smi7i.sandevistan.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.smi7i.sandevistan.client.SandevistanAfterimages;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native 1.21.1 equivalent of the original LivingEntityRenderer afterimage hooks.
 *
 * <p>26.2 passed the afterimage tint through AvatarRenderState and returned an emissive render type.
 * In 1.21.1 both are supplied here: the model is drawn through a translucent emissive player
 * texture, and the snapshot ARGB becomes the model vertex colour.</p>
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererGhostMixin<T extends LivingEntity, M extends EntityModel<T>> {
    @Shadow
    protected M model;

    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
    private void sandevistan$ghostRenderType(T entity, boolean visible, boolean translucent, boolean glowing,
                                             CallbackInfoReturnable<RenderType> cir) {
        if (entity instanceof SandevistanAfterimages.GhostPlayer ghost && !ghost.firstPersonBody && !ghost.solid) {
            cir.setReturnValue(SandevistanAfterimages.ghostRenderType(ghost));
        }
    }

    @Redirect(
        method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V")
    )
    private void sandevistan$ghostTint(M model, PoseStack poseStack, VertexConsumer consumer,
                                        int light, int overlay, int color) {
        int ghostTint = SandevistanAfterimages.currentGhostTint;
        // ARGB tints with alpha >= 128 are negative Java ints; only -1 is the "not a ghost" sentinel.
        model.renderToBuffer(poseStack, consumer, light, overlay, ghostTint != -1 ? ghostTint : color);
    }

    /**
     * 1.21.1 equivalent of the original afterimage layer filter: vanilla render layers (armor,
     * held items, elytra, cape, head overlays...) are skipped for afterimage clones. They draw
     * with their own textures/vertex colours and are not tinted by the ghost colour, which
     * produced untinted multicoloured patches on top of the palette-tinted silhouette.
     */
    @WrapOperation(
        method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/layers/RenderLayer;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/Entity;FFFFFF)V")
    )
    private void sandevistan$skipGhostLayers(RenderLayer<?, ?> layer, PoseStack poseStack, MultiBufferSource buffers,
                                             int light, Entity entity, float a, float b, float c, float d, float e,
                                             float f, Operation<Void> original) {
        if (!(entity instanceof SandevistanAfterimages.GhostPlayer ghost) || ghost.solid) {
            original.call(layer, poseStack, buffers, light, entity, a, b, c, d, e, f);
        }
    }
}
