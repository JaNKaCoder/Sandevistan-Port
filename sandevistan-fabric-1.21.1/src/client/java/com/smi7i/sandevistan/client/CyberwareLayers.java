package com.smi7i.sandevistan.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.smi7i.sandevistan.GorillaVariant;
import com.smi7i.sandevistan.MantisVariant;
import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.MonowireVariant;
import com.smi7i.sandevistan.PlsVariant;
import com.smi7i.sandevistan.SandevistanManager;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * 1.21.1 port of the 26.2 cyberware avatar render layers: back implant, mantis blades, gorilla
 * arms, monowire emitter/filament and the PLS arm. Original layers received these values through
 * {@code AvatarRenderState} data keys; on 1.21.1 the values are sampled directly while rendering
 * inside {@code LivingEntityRenderer.render} (after the player model has been posed).
 */
public final class CyberwareLayers {
    private static final ResourceLocation BACK_MODEL = ResourceLocation.fromNamespaceAndPath("sandevistan", "sandevistan");
    private static final ResourceLocation BACK_GLOW = ResourceLocation.fromNamespaceAndPath("sandevistan", "sandevistan_glow");
    private static final ResourceLocation BACK_DAVID_MODEL = ResourceLocation.fromNamespaceAndPath("sandevistan", "sandevistan_david");
    private static final ResourceLocation BACK_DAVID_GLOW = ResourceLocation.fromNamespaceAndPath("sandevistan", "sandevistan_david_glow");

    private CyberwareLayers() {
    }

    public static void render(AbstractClientPlayer player, PlayerModel model, PoseStack poseStack,
                              MultiBufferSource buffers, int light, float partial) {
        if (player.isSpectator()) {
            return;
        }
        SandevistanAfterimages.GhostPlayer ghost = player instanceof SandevistanAfterimages.GhostPlayer g ? g : null;
        if (ghost != null && (ghost.mechGhost != null || ghost.firstPersonBody)) {
            return;
        }
        if (ModAttachments.hasMech(player)) {
            return;
        }
        boolean isAfterimage = ghost != null && ghost.afterimageColor != -1;
        if (player.isInvisible() && !isAfterimage) {
            return;
        }

        float afterimageAlpha = isAfterimage ? ((ghost.afterimageColor >>> 24) & 0xFF) / 255.0F : 1.0F;
        boolean slim = player.getSkin().model() == PlayerSkin.Model.SLIM;
        boolean local = player == Minecraft.getInstance().player;

        renderBackImplant(player, model, poseStack, buffers, light, partial, isAfterimage, afterimageAlpha);
        renderMantis(player, model, poseStack, buffers, light, partial, slim, local, isAfterimage, afterimageAlpha);
        renderGorilla(player, model, poseStack, buffers, light, partial, slim, local, isAfterimage, afterimageAlpha);
        renderMonowire(player, model, poseStack, buffers, light, partial, slim, local, isAfterimage, afterimageAlpha);
        renderPls(player, model, poseStack, buffers, light, partial, slim, local, isAfterimage, afterimageAlpha);
    }

    private static void renderBackImplant(AbstractClientPlayer player, PlayerModel model, PoseStack poseStack,
                                          MultiBufferSource buffers, int light, float partial,
                                          boolean isAfterimage, float afterimageAlpha) {
        ItemStack implant = player.getAttached(ModAttachments.IMPLANT);
        if (implant == null || implant.isEmpty() || !SandevistanManager.isAnySandevistan(implant)) {
            return;
        }
        boolean david = SandevistanManager.isDavidSandevistan(implant);
        ResourceLocation base = david ? BACK_DAVID_MODEL : BACK_MODEL;
        ResourceLocation glow = david ? BACK_DAVID_GLOW : BACK_GLOW;
        boolean armor = !player.getItemBySlot(EquipmentSlot.CHEST).isEmpty();
        poseStack.pushPose();
        model.body.translateAndRotate(poseStack);
        poseStack.translate(0.0F, 0.25F, armor ? 0.2F : 0.13F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
        if (isAfterimage) {
            float fromBehind = backFacingCamera(player);
            if (fromBehind > 0.01F) {
                CyberwareModels.submitEmissive(glow, poseStack, buffers, afterimageAlpha * 2.0F * fromBehind);
            }
        } else {
            CyberwareModels.submit(base, poseStack, buffers, light, OverlayTexture.NO_OVERLAY);
            float strength = glowStrength(player, partial);
            if (strength > 0.02F) {
                CyberwareModels.submitEmissive(glow, poseStack, buffers, strength);
            }
        }
        poseStack.popPose();
    }

    private static void renderMantis(AbstractClientPlayer player, PlayerModel model, PoseStack poseStack,
                                     MultiBufferSource buffers, int light, float partial, boolean slim, boolean local,
                                     boolean isAfterimage, float afterimageAlpha) {
        MantisVariant variant = MantisVariant.fromStack(player.getAttached(ModAttachments.ARMS_IMPLANT));
        if (variant == null) {
            return;
        }
        float deploy = MantisBladesClient.getDeployProgress(player, partial);
        if (isAfterimage && deploy <= 0.05F) {
            return;
        }
        float charge = local ? MantisBladesClient.getLungeCharge(partial) : 0.0F;
        float heat = local ? MantisBladesClient.getHeatBoost(partial) : 0.0F;
        ResourceLocation glow = variant.hasGlow ? variant.edgeGlowModel : null;
        if (model.rightArm.visible) {
            poseStack.pushPose();
            model.rightArm.translateAndRotate(poseStack);
            MantisBladesRenderer.renderThirdPerson(poseStack, buffers, light, variant.baseModel, variant.armModel, variant.edgeModel, glow,
                    true, slim, deploy, charge, heat, isAfterimage, afterimageAlpha);
            poseStack.popPose();
        }
        if (model.leftArm.visible) {
            poseStack.pushPose();
            model.leftArm.translateAndRotate(poseStack);
            MantisBladesRenderer.renderThirdPerson(poseStack, buffers, light, variant.baseModel, variant.armModel, variant.edgeModel, glow,
                    false, slim, deploy, charge, heat, isAfterimage, afterimageAlpha);
            poseStack.popPose();
        }
    }

    private static void renderGorilla(AbstractClientPlayer player, PlayerModel model, PoseStack poseStack,
                                      MultiBufferSource buffers, int light, float partial, boolean slim, boolean local,
                                      boolean isAfterimage, float afterimageAlpha) {
        GorillaVariant variant = GorillaVariant.fromStack(player.getAttached(ModAttachments.ARMS_IMPLANT));
        if (variant == null) {
            return;
        }
        ResourceLocation glow = variant.hasGlow ? variant.gauntletGlowModel : null;
        if (isAfterimage && glow == null) {
            return;
        }
        float charge = local ? GorillaArmsClient.getChargeRatio(partial) : ModAttachments.gorillaCharge(player) / 100.0F;
        float pulse = local ? GorillaArmsClient.getImpactPulse(partial) : 0.0F;
        if (model.rightArm.visible) {
            poseStack.pushPose();
            model.rightArm.translateAndRotate(poseStack);
            GorillaArmsRenderer.renderOnArm(poseStack, buffers, light, variant.gauntletModel, glow,
                    true, slim, charge, pulse, isAfterimage, afterimageAlpha);
            poseStack.popPose();
        }
        if (model.leftArm.visible) {
            poseStack.pushPose();
            model.leftArm.translateAndRotate(poseStack);
            GorillaArmsRenderer.renderOnArm(poseStack, buffers, light, variant.gauntletModel, glow,
                    false, slim, charge, pulse, isAfterimage, afterimageAlpha);
            poseStack.popPose();
        }
    }

    private static void renderMonowire(AbstractClientPlayer player, PlayerModel model, PoseStack poseStack,
                                       MultiBufferSource buffers, int light, float partial, boolean slim, boolean local,
                                       boolean isAfterimage, float afterimageAlpha) {
        MonowireVariant variant = MonowireVariant.fromStack(player.getAttached(ModAttachments.ARMS_IMPLANT));
        if (variant == null) {
            return;
        }
        float deploy = MonowireClient.getDeployProgress(player, partial);
        if (isAfterimage && deploy <= 0.05F) {
            return;
        }
        float charge = local ? MonowireClient.getChargeRatio(partial) : ModAttachments.monowireCharge(player) / 100.0F;
        Matrix4f invRoot = new Matrix4f(poseStack.last().pose()).invert();
        Vec3 rightWristLocal = null;
        Vec3 leftWristLocal = null;
        if (model.rightArm.visible) {
            poseStack.pushPose();
            model.rightArm.translateAndRotate(poseStack);
            Vec3 worldPt = MonowireRenderer.renderOnArm(poseStack, buffers, light, variant.emitterModel, variant.emitterGlowModel,
                    true, slim, deploy, charge, isAfterimage, afterimageAlpha, deploy > 0.05F);
            if (worldPt != null) {
                rightWristLocal = toLocal(invRoot, worldPt);
            }
            poseStack.popPose();
        }
        if (model.leftArm.visible) {
            poseStack.pushPose();
            model.leftArm.translateAndRotate(poseStack);
            Vec3 worldPt = MonowireRenderer.renderOnArm(poseStack, buffers, light, variant.emitterModel, variant.emitterGlowModel,
                    false, slim, deploy, charge, isAfterimage, afterimageAlpha, deploy > 0.05F);
            if (worldPt != null) {
                leftWristLocal = toLocal(invRoot, worldPt);
            }
            poseStack.popPose();
        }
        if (deploy > 0.05F && (rightWristLocal != null || leftWristLocal != null)) {
            MonowireRenderer.renderThirdPersonFilament(poseStack, buffers, variant, leftWristLocal, rightWristLocal,
                    deploy, charge, isAfterimage, afterimageAlpha);
        }
    }

    private static void renderPls(AbstractClientPlayer player, PlayerModel model, PoseStack poseStack,
                                  MultiBufferSource buffers, int light, float partial, boolean slim, boolean local,
                                  boolean isAfterimage, float afterimageAlpha) {
        PlsVariant variant = PlsVariant.fromStack(player.getAttached(ModAttachments.ARMS_IMPLANT));
        if (variant == null) {
            return;
        }
        boolean isRight = player.getMainArm() == HumanoidArm.RIGHT;
        ModelPart arm = isRight ? model.rightArm : model.leftArm;
        if (!arm.visible) {
            return;
        }
        float deploy = PlsClient.getDeployProgress(player, partial);
        float charge = local ? PlsClient.getChargeProgress(partial) : 0.0F;
        float recoil = local ? PlsClient.getRecoil(partial) : 0.0F;
        boolean barrel = deploy > 0.02F;
        poseStack.pushPose();
        arm.translateAndRotate(poseStack);
        PlsArmsRenderer.renderOnArm(
                poseStack, buffers, light,
                PlsArmsRenderer.segmentModel(variant, "base", false),
                PlsArmsRenderer.segmentModel(variant, "base", true),
                PlsArmsRenderer.segmentModel(variant, "hatch", false),
                PlsArmsRenderer.segmentModel(variant, "hatch", true),
                barrel ? PlsArmsRenderer.segmentModel(variant, "barrel", false) : null,
                barrel ? PlsArmsRenderer.segmentModel(variant, "barrel", true) : null,
                variant, isRight, slim, deploy, charge, recoil, isAfterimage, afterimageAlpha
        );
        poseStack.popPose();
    }

    private static Vec3 toLocal(Matrix4f invRoot, Vec3 pt) {
        Vector4f v = new Vector4f((float)pt.x, (float)pt.y, (float)pt.z, 1.0F).mul(invRoot);
        return new Vec3(v.x, v.y, v.z);
    }

    private static float backFacingCamera(AbstractClientPlayer player) {
        Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double dx = cam.x - player.getX();
        double dz = cam.z - player.getZ();
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 1.0E-4) {
            return 0.0F;
        }
        float rad = player.yBodyRot * (float)(Math.PI / 180.0);
        double backX = Mth.sin(rad);
        double backZ = -Mth.cos(rad);
        float dot = (float)((dx * backX + dz * backZ) / len);
        float k = Mth.clamp((dot - 0.15F) / 0.45F, 0.0F, 1.0F);
        return k * k * (3.0F - 2.0F * k);
    }

    private static float glowStrength(AbstractClientPlayer player, float partial) {
        return glowStrengthRaw(player, partial) * SandevistanConfig.get().glowStrength;
    }

    private static float glowStrengthRaw(AbstractClientPlayer player, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && player.getId() == mc.player.getId()) {
            float g = ClientSandevistanState.glowForFrame(partial);
            float k = Mth.clamp((g - 0.18F) / 0.82F, 0.0F, 1.0F);
            float strength = 0.10F + 2.40F * k;
            if (ClientSandevistanState.active || ClientSandevistanState.psychosis()) {
                float wave = 0.5F + 0.5F * Mth.sin((float)System.currentTimeMillis() / 1000.0F * 11.0F);
                strength *= 0.45F + 0.55F * wave;
            }
            return strength;
        }
        if (!ClientZones.isActive(player.getId())) {
            return 0.10F;
        }
        float wave = 0.5F + 0.5F * Mth.sin((float)System.currentTimeMillis() / 1000.0F * 11.0F);
        return 2.6F * (0.45F + 0.55F * wave);
    }
}
