package com.smi7i.sandevistan.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.smi7i.sandevistan.GorillaVariant;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

public final class GorillaArmsRenderer {
    private GorillaArmsRenderer() {
    }

    public static void renderFirstPerson(
            PoseStack poseStack,
            MultiBufferSource buffers,
            int light,
            LivingEntity entity,
            GorillaVariant variant,
            boolean isRight,
            float chargeRatio,
            float impactPulse
    ) {
        boolean slim = entity instanceof AbstractClientPlayer acp && acp.getSkin().model() == PlayerSkin.Model.SLIM;
        poseStack.pushPose();
        poseStack.translate(isRight ? -0.3125F : 0.3125F, 0.125F, 0.0F);
        poseStack.mulPose(Axis.ZP.rotation(isRight ? 0.1F : -0.1F));
        renderOnArm(
                poseStack, buffers, light, variant.gauntletModel,
                variant.hasGlow ? variant.gauntletGlowModel : null,
                isRight, slim, chargeRatio, impactPulse, false, 1.0F
        );
        poseStack.popPose();
    }

    public static void renderOnArm(
            PoseStack poseStack,
            MultiBufferSource buffers,
            int light,
            @Nullable ResourceLocation gauntlet,
            @Nullable ResourceLocation glow,
            boolean isRight,
            boolean slimArms,
            float chargeRatio,
            float impactPulse,
            boolean glowOnlyAfterimage,
            float afterimageAlpha
    ) {
        float centerX = (slimArms ? 0.5F : 1.0F) / 16.0F;
        float sx = slimArms ? 0.78F : 1.0F;
        poseStack.pushPose();
        poseStack.translate(isRight ? -centerX : centerX, 0.3875F, 0.0F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
        poseStack.scale(sx, 1.0F, 1.0F);
        if (!glowOnlyAfterimage && gauntlet != null) {
            CyberwareModels.submit(gauntlet, poseStack, buffers, light, OverlayTexture.NO_OVERLAY);
        }

        if (glow != null) {
            float strength = computeGlow(chargeRatio, impactPulse, glowOnlyAfterimage, afterimageAlpha);
            if (strength > 0.02F) {
                CyberwareModels.submitEmissive(glow, poseStack, buffers, strength);
            }
        }

        poseStack.popPose();
    }

    private static float computeGlow(float chargeRatio, float impactPulse, boolean afterimage, float afterimageAlpha) {
        float time = (float)System.currentTimeMillis() / 1000.0F;
        float pulse = chargeRatio >= 0.99F ? 0.78F + 0.22F * Mth.sin(time * 18.0F) : 0.9F + 0.1F * Mth.sin(time * 6.5F);
        float base = (0.65F + 2.35F * chargeRatio + 1.15F * impactPulse) * pulse;
        float cfg = SandevistanConfig.get().glowStrength;
        return afterimage ? base * afterimageAlpha * 1.4F * cfg : base * cfg;
    }
}
