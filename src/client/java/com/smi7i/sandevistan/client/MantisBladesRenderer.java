package com.smi7i.sandevistan.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.smi7i.sandevistan.MantisVariant;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

public final class MantisBladesRenderer {
    private MantisBladesRenderer() {
    }

    public static void renderFirstPerson(
            PoseStack poseStack,
            MultiBufferSource buffers,
            int light,
            LivingEntity entity,
            MantisVariant variant,
            boolean isRight,
            float deploy,
            float crossWeight,
            float lungeCharge,
            float heatBoost
    ) {
        ResourceLocation base = variant.baseModel;
        ResourceLocation arm = variant.armModel;
        ResourceLocation edge = variant.edgeModel;
        ResourceLocation edgeGlow = variant.hasGlow ? variant.edgeGlowModel : null;

        float armT = easeOutBack(Mth.clamp(deploy / 0.65F, 0.0F, 1.0F));
        float bladeT = easeOutCubic(Mth.clamp((deploy - 0.2F) / 0.8F, 0.0F, 1.0F));
        float bladeScale = smoothstep(Mth.clamp((deploy - 0.06F) / 0.28F, 0.0F, 1.0F));
        float bracketAngle = -42.0F * armT - 4.0F * lungeCharge;
        float bladeAngle = Mth.lerp(bladeT, -18.0F, 28.0F - 8.0F * lungeCharge + 6.0F * crossWeight);
        float toeIn = (isRight ? 28.0F - 14.0F * lungeCharge + 22.0F * crossWeight : -(28.0F - 14.0F * lungeCharge + 22.0F * crossWeight)) * bladeT;
        poseStack.pushPose();
        poseStack.translate(isRight ? -0.3125F : 0.3125F, 0.125F, 0.0F);
        poseStack.translate(isRight ? -0.175F : 0.175F, 0.5125F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(isRight ? -82.0F : 82.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
        float scale = 0.66F;
        poseStack.scale(scale, scale, scale);
        submitSegments(
                poseStack, buffers, light,
                base, arm, edge, edgeGlow,
                deploy, bracketAngle, bladeAngle, toeIn, bladeScale,
                Math.max(lungeCharge, crossWeight * 0.7F), heatBoost,
                false, 1.0F
        );
        poseStack.popPose();
    }

    public static void renderThirdPerson(
            PoseStack poseStack,
            MultiBufferSource buffers,
            int light,
            @Nullable ResourceLocation base,
            @Nullable ResourceLocation arm,
            @Nullable ResourceLocation edge,
            @Nullable ResourceLocation edgeGlow,
            boolean isRight,
            boolean slimArms,
            float deploy,
            float lungeCharge,
            float heatBoost,
            boolean glowOnlyAfterimage,
            float afterimageAlpha
    ) {
        float armT = easeOutBack(Mth.clamp(deploy / 0.68F, 0.0F, 1.0F));
        float bladeT = easeOutCubic(Mth.clamp((deploy - 0.2F) / 0.8F, 0.0F, 1.0F));
        float bladeScale = smoothstep(Mth.clamp((deploy - 0.08F) / 0.3F, 0.0F, 1.0F));
        float bracketAngle = -28.0F * armT - 5.0F * lungeCharge;
        float targetBladeAngle = -bracketAngle;
        float bladeAngle = Mth.lerp(bladeT, -12.0F, targetBladeAngle);
        float outerX = slimArms ? 0.1125F : 0.16875F;
        poseStack.pushPose();
        poseStack.translate(isRight ? -outerX : outerX, 0.5375F, 0.021875F);
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
        float scale = 0.62F;
        poseStack.scale(scale, scale, scale);
        submitSegments(
                poseStack, buffers, light,
                base, arm, edge, edgeGlow,
                deploy, bracketAngle, bladeAngle, 0.0F, bladeScale,
                lungeCharge, heatBoost, glowOnlyAfterimage, afterimageAlpha
        );
        poseStack.popPose();
    }

    private static void submitSegments(
            PoseStack poseStack,
            MultiBufferSource buffers,
            int light,
            @Nullable ResourceLocation base,
            @Nullable ResourceLocation arm,
            @Nullable ResourceLocation edge,
            @Nullable ResourceLocation edgeGlow,
            float deploy,
            float bracketAngle,
            float bladeAngle,
            float bladeYaw,
            float bladeScale,
            float lungeCharge,
            float heatBoost,
            boolean glowOnlyAfterimage,
            float afterimageAlpha
    ) {
        if (!glowOnlyAfterimage && base != null) {
            CyberwareModels.submit(base, poseStack, buffers, light, OverlayTexture.NO_OVERLAY);
        }

        if (deploy > 0.02F) {
            poseStack.pushPose();
            poseStack.translate(0.0F, 0.034375F, -0.065625F);
            poseStack.mulPose(Axis.XP.rotationDegrees(bracketAngle));
            if (!glowOnlyAfterimage && arm != null) {
                CyberwareModels.submit(arm, poseStack, buffers, light, OverlayTexture.NO_OVERLAY);
            }

            if (bladeScale > 0.02F) {
                poseStack.pushPose();
                poseStack.translate(0.0F, 0.025F, 0.5125F);
                poseStack.mulPose(Axis.XP.rotationDegrees(bladeAngle));
                if (bladeYaw != 0.0F) {
                    poseStack.mulPose(Axis.YP.rotationDegrees(bladeYaw));
                }

                poseStack.scale(1.0F, 1.0F, bladeScale);
                if (!glowOnlyAfterimage && edge != null) {
                    CyberwareModels.submit(edge, poseStack, buffers, light, OverlayTexture.NO_OVERLAY);
                }

                if (edgeGlow != null) {
                    float glowStrength = computeEmissiveGlow(deploy, lungeCharge, heatBoost, glowOnlyAfterimage, afterimageAlpha);
                    if (glowStrength > 0.02F) {
                        CyberwareModels.submitEmissive(edgeGlow, poseStack, buffers, glowStrength);
                    }
                }

                poseStack.popPose();
            }

            poseStack.popPose();
        }
    }

    private static float computeEmissiveGlow(float deploy, float lungeCharge, float heatBoost, boolean afterimage, float afterimageAlpha) {
        float time = (float)System.currentTimeMillis() / 1000.0F;
        float pulse = 0.88F + 0.12F * Mth.sin(time * 9.5F);
        float baseStrength = (1.55F + 1.35F * lungeCharge + 0.95F * heatBoost) * pulse * deploy;
        float cfg = SandevistanConfig.get().glowStrength;
        return afterimage ? baseStrength * afterimageAlpha * 1.4F * cfg : baseStrength * cfg;
    }

    private static float smoothstep(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    private static float easeOutCubic(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F);
        float inv = 1.0F - x;
        return 1.0F - inv * inv * inv;
    }

    private static float easeOutBack(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F);
        float c1 = 1.25F;
        float c3 = c1 + 1.0F;
        float t = x - 1.0F;
        return 1.0F + c3 * t * t * t + c1 * t * t;
    }
}
