package com.smi7i.sandevistan.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.smi7i.sandevistan.PlsVariant;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

public final class PlsArmsRenderer {
    private PlsArmsRenderer() {
    }

    public static ResourceLocation segmentModel(PlsVariant variant, String part, boolean glow) {
        return ResourceLocation.fromNamespaceAndPath("sandevistan", "pls_arm_" + variantKey(variant) + "_" + part + (glow ? "_glow" : ""));
    }

    private static String variantKey(PlsVariant variant) {
        return switch (variant) {
            case PHYSICAL -> "physical";
            case THERMAL -> "thermal";
            case ELECTRIC -> "electric";
            case MAINE -> "maine";
        };
    }

    public static void renderFirstPerson(
            PoseStack poseStack,
            MultiBufferSource buffers,
            int light,
            LivingEntity entity,
            PlsVariant variant,
            boolean isRight,
            float deploy,
            float charge,
            float recoil
    ) {
        boolean slim = entity instanceof AbstractClientPlayer acp && acp.getSkin().model() == PlayerSkin.Model.SLIM;
        poseStack.pushPose();
        poseStack.translate(isRight ? -0.3125F : 0.3125F, 0.125F, 0.0F);
        poseStack.mulPose(Axis.ZP.rotation(isRight ? 0.1F : -0.1F));
        boolean barrel = deploy > 0.02F;
        renderOnArm(
                poseStack, buffers, light,
                segmentModel(variant, "base", false), segmentModel(variant, "base", true),
                segmentModel(variant, "hatch", false), segmentModel(variant, "hatch", true),
                barrel ? segmentModel(variant, "barrel", false) : null,
                barrel ? segmentModel(variant, "barrel", true) : null,
                variant, isRight, slim, deploy, charge, recoil, false, 1.0F
        );
        poseStack.popPose();
    }

    public static void renderOnArm(
            PoseStack poseStack,
            MultiBufferSource buffers,
            int light,
            @Nullable ResourceLocation base,
            @Nullable ResourceLocation baseGlow,
            @Nullable ResourceLocation hatch,
            @Nullable ResourceLocation hatchGlow,
            @Nullable ResourceLocation barrel,
            @Nullable ResourceLocation barrelGlow,
            PlsVariant variant,
            boolean isRight,
            boolean slimArms,
            float deploy,
            float charge,
            float recoil,
            boolean afterimage,
            float afterimageAlpha
    ) {
        float centerX = (slimArms ? 0.5F : 1.0F) / 16.0F;
        float sx = slimArms ? 0.78F : 1.0F;
        boolean maine = variant == PlsVariant.MAINE;
        float glowStrength = computeGlow(deploy, charge, recoil, afterimage, afterimageAlpha);
        poseStack.pushPose();
        poseStack.translate(isRight ? -centerX : centerX, 0.3875F, 0.0F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
        poseStack.scale(sx, 1.0F, 1.0F);
        submitPart(poseStack, buffers, light, base, baseGlow, glowStrength, afterimage);
        float hatchT = easeOutCubic(Mth.clamp(deploy / 0.55F, 0.0F, 1.0F));
        poseStack.pushPose();
        if (hatchT > 0.001F) {
            float hy = (maine ? 2.75F : 2.6F) / 16.0F;
            float hz = (maine ? -3.05F : -2.9F) / 16.0F;
            poseStack.translate(0.0F, hy, hz);
            poseStack.translate(0.0F, 0.028125F * hatchT, -0.015625F * hatchT);
            poseStack.mulPose(Axis.XP.rotationDegrees((maine ? 78.0F : 72.0F) * hatchT));
            poseStack.translate(0.0F, -hy, -hz);
        }

        submitPart(poseStack, buffers, light, hatch, hatchGlow, glowStrength, afterimage);
        poseStack.popPose();
        if (deploy > 0.05F) {
            float barrelT = easeOutBack(Mth.clamp((deploy - 0.16F) / 0.84F, 0.0F, 1.0F));
            float barrelScale = smoothstep(Mth.clamp((deploy - 0.06F) / 0.24F, 0.0F, 1.0F));
            float by = (maine ? 2.55F : 2.4F) / 16.0F;
            float bz = (maine ? -2.75F : -2.6F) / 16.0F;
            poseStack.pushPose();
            poseStack.translate(0.0F, by, bz);
            float outZ = (maine ? -1.05F : -0.82F) / 16.0F * barrelT;
            float slideY = -0.03125F * barrelT + 0.109375F * recoil;
            poseStack.translate(0.0F, slideY, outZ);
            poseStack.mulPose(Axis.XP.rotationDegrees((maine ? 13.0F : 10.0F) * barrelT + 6.5F * recoil));
            poseStack.scale(1.0F, barrelScale, barrelScale);
            poseStack.translate(0.0F, -by, -bz);
            submitPart(poseStack, buffers, light, barrel, barrelGlow, glowStrength, afterimage);
            float chargeIntensity = Mth.clamp(charge * 0.95F + recoil * 0.85F, 0.0F, 1.0F) * barrelScale;
            if (chargeIntensity > 0.03F) {
                float time = (float)System.currentTimeMillis() / 1000.0F;
                float alphaMult = afterimage ? afterimageAlpha * 0.85F : 1.0F;
                float pulse = 1.0F + 0.18F * Mth.sin(time * 28.0F) * (charge >= 0.98F ? 1.35F : 0.65F);
                float r = (maine ? 0.078F : 0.058F) * (0.5F + 0.65F * chargeIntensity) * pulse;
                float yMuzzle = (maine ? -4.9F : -3.9F) / 16.0F;
                float zMuzzle = (maine ? -3.45F : -3.2F) / 16.0F;
                int auraCol = HoloUi.argb(0.55F * chargeIntensity * alphaMult, variant.primaryColor);
                int coreCol = HoloUi.argb(0.92F * chargeIntensity * alphaMult, variant.glowColor);
                Pose pose = poseStack.last();
                VertexConsumer buf = buffers.getBuffer(GlowRender.eyes());
                drawGlowBox(buf, pose, -r, yMuzzle - r * 1.1F, zMuzzle - r, r, yMuzzle + r * 0.8F, zMuzzle + r, auraCol);
                drawGlowBox(buf, pose, -r * 0.55F, yMuzzle - r * 0.6F, zMuzzle - r * 0.55F, r * 0.55F, yMuzzle + r * 0.45F, zMuzzle + r * 0.55F, coreCol);
            }
            poseStack.popPose();
        }

        poseStack.popPose();
    }

    private static void submitPart(
            PoseStack poseStack,
            MultiBufferSource buffers,
            int light,
            @Nullable ResourceLocation part,
            @Nullable ResourceLocation glow,
            float glowStrength,
            boolean afterimage
    ) {
        if (!afterimage && part != null) {
            CyberwareModels.submit(part, poseStack, buffers, light, OverlayTexture.NO_OVERLAY);
        }
        if (glow != null && glowStrength > 0.02F) {
            CyberwareModels.submitEmissive(glow, poseStack, buffers, glowStrength);
        }
    }

    private static float computeGlow(float deploy, float charge, float recoil, boolean afterimage, float afterimageAlpha) {
        float time = (float)System.currentTimeMillis() / 1000.0F;
        float pulse = charge >= 0.99F ? 0.76F + 0.24F * Mth.sin(time * 18.0F) : 0.9F + 0.1F * Mth.sin(time * 6.0F);
        float base = (0.55F + 0.45F * deploy + 1.95F * charge + 1.15F * recoil) * pulse;
        float cfg = SandevistanConfig.get().glowStrength;
        return afterimage ? base * afterimageAlpha * 1.35F * cfg : base * cfg;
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

    private static void drawGlowBox(VertexConsumer b, Pose p, float x0, float y0, float z0, float x1, float y1, float z1, int col) {
        quad(b, p, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, col);
        quad(b, p, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, col);
        quad(b, p, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, col);
        quad(b, p, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, col);
        quad(b, p, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, col);
        quad(b, p, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, col);
    }

    private static void quad(VertexConsumer b, Pose p, float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, int col) {
        GlowRender.vertex(b, p, x0, y0, z0, col);
        GlowRender.vertex(b, p, x1, y1, z1, col);
        GlowRender.vertex(b, p, x2, y2, z2, col);
        GlowRender.vertex(b, p, x3, y3, z3, col);
    }
}
