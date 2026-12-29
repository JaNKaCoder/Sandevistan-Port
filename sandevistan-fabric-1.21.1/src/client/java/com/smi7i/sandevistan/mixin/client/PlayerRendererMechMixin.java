package com.smi7i.sandevistan.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.smi7i.sandevistan.client.PsychosisDeathClient;
import com.smi7i.sandevistan.client.SandevistanAfterimages;
import com.smi7i.sandevistan.client.mech.MechWornRenderer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.21.1 port of the original {@code AvatarRendererMechLiftMixin}: seats the pilot's player model
 * in the mech chest via {@code MechWornLayer.pilotTransform}.
 */
@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererMechMixin {
    @org.spongepowered.asm.mixin.Unique
    private float sandevistan$savedBodyRot;
    @org.spongepowered.asm.mixin.Unique
    private float sandevistan$savedBodyRotO;
    @org.spongepowered.asm.mixin.Unique
    private boolean sandevistan$bodyRotPatched;

    /**
     * Original MechMotion.apply overwrote AvatarRenderState.bodyRot/yRot so the pilot's body faced
     * the mech steering direction instead of the vanilla movement direction. Apply the same body
     * yaw override around the player renderer for 1.21.1.
     */
    @org.spongepowered.asm.mixin.injection.Redirect(
            method = "setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/AbstractClientPlayer;getSwimAmount(F)F"))
    private float sandevistan$noMechSwimRot(AbstractClientPlayer player, float partial) {
        if (com.smi7i.sandevistan.ModAttachments.hasMech(player)) {
            return 0.0F;
        }
        return player.getSwimAmount(partial);
    }

    /** Tilts the whole player model during the cyberpsychosis collapse. */
    @Inject(method = "setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V",
            at = @At("TAIL"))
    private void sandevistan$psychosisDeathFall(AbstractClientPlayer player, PoseStack poseStack, float ageInTicks,
                                                float rotationYaw, float partialTicks, float scale, CallbackInfo ci) {
        float t = PsychosisDeathClient.ageSeconds(player, partialTicks);
        if (t < 0.0F) {
            return;
        }
        float conv = 1.0F - smooth(t / 0.9F);
        float fall = smooth((t - 1.4F) / 1.4F);
        float shake = conv * Mth.sin(t * 34.0F) * 4.0F;
        poseStack.mulPose(Axis.ZP.rotationDegrees(-fall * 82.0F + shake * 0.6F));
        poseStack.mulPose(Axis.XP.rotationDegrees(fall * 16.0F + shake));
    }

    private static float smooth(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    @Inject(method = "render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"))
    private void sandevistan$mechBodyYawStart(AbstractClientPlayer player, float yaw, float partial,
                                              PoseStack poseStack, net.minecraft.client.renderer.MultiBufferSource buffers,
                                              int light, CallbackInfo ci) {
        this.sandevistan$bodyRotPatched = false;
        if (!(player instanceof SandevistanAfterimages.GhostPlayer) && com.smi7i.sandevistan.ModAttachments.hasMech(player)) {
            this.sandevistan$savedBodyRot = player.yBodyRot;
            this.sandevistan$savedBodyRotO = player.yBodyRotO;
            float body = com.smi7i.sandevistan.client.mech.MechMotion.bodyYaw(player, partial);
            player.yBodyRot = body;
            player.yBodyRotO = body;
            this.sandevistan$bodyRotPatched = true;
        }
    }

    @Inject(method = "render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("RETURN"))
    private void sandevistan$mechBodyYawEnd(AbstractClientPlayer player, float yaw, float partial,
                                            PoseStack poseStack, net.minecraft.client.renderer.MultiBufferSource buffers,
                                            int light, CallbackInfo ci) {
        if (this.sandevistan$bodyRotPatched) {
            player.yBodyRot = this.sandevistan$savedBodyRot;
            player.yBodyRotO = this.sandevistan$savedBodyRotO;
            this.sandevistan$bodyRotPatched = false;
        }
    }

    @Inject(method = "scale(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;F)V",
            at = @At("TAIL"))
    private void sandevistan$liftPilot(AbstractClientPlayer player, PoseStack poseStack, float partial, CallbackInfo ci) {
        if (player instanceof SandevistanAfterimages.GhostPlayer ghost && ghost.mechGhost != null) {
            MechWornRenderer.liftGhostPilot(poseStack, ghost.mechGhost);
            return;
        }
        MechWornRenderer.liftPilot(player, poseStack, partial);
    }
}
