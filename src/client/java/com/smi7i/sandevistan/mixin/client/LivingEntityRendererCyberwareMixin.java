package com.smi7i.sandevistan.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.smi7i.sandevistan.client.CyberwareLayers;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.21.1 replacement for the 26.2 {@code LivingEntityRenderLayerRegistrationCallback} layers
 * (ImplantBackLayer, MantisBladesLayer, GorillaArmsLayer, MonowireLayer, PlsArmsLayer). The hook
 * runs right after the player model is drawn, while the pose stack is still at the posed model
 * root, so each attachment can translate/rotate with its parent ModelPart exactly like the
 * original render layers did.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererCyberwareMixin {
    @Inject(
            method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V",
                    shift = At.Shift.AFTER
            ),
            require = 0
    )
    private void sandevistan$renderCyberwareLayers(LivingEntity entity, float yaw, float partial,
                                                   PoseStack poseStack, MultiBufferSource buffers, int light,
                                                   CallbackInfo ci) {
        if (entity instanceof AbstractClientPlayer player) {
            Object model = ((LivingEntityRenderer<?, ?>)(Object)this).getModel();
            if (model instanceof PlayerModel playerModel) {
                CyberwareLayers.render(player, playerModel, poseStack, buffers, light, partial);
            }
        }
    }
}
