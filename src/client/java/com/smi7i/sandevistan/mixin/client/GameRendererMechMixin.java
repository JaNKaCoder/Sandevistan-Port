package com.smi7i.sandevistan.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.smi7i.sandevistan.client.ClientSandevistanState;
import com.smi7i.sandevistan.client.CyberdeckClient;
import com.smi7i.sandevistan.client.KiroshiClient;
import com.smi7i.sandevistan.client.PsychosisSoul;
import com.smi7i.sandevistan.client.mech.MechClient;
import com.smi7i.sandevistan.client.mech.MechCutscene;
import com.smi7i.sandevistan.client.mech.MechShake;
import net.minecraft.util.Mth;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The original renderer hid the first-person hands while piloting the worn suit or in soul form. */
@Mixin(GameRenderer.class)
public abstract class GameRendererMechMixin {
    /**
     * Port of the original calculateFov hook. Sandevistan accelerates the nervous system and widens
     * the field of view; scanner focus narrows it again and Kiroshi zoom is optical, not speed based.
     */
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void sandevistan$dynamicFov(Camera camera, float partialTick, boolean useFovSetting,
                                         CallbackInfoReturnable<Double> cir) {
        Float cinematic = MechCutscene.fov();
        if (cinematic == null) {
            cinematic = com.smi7i.sandevistan.client.mech.MechShowdownClient.cutsceneFov();
        }
        if (cinematic != null) {
            cir.setReturnValue(cinematic.doubleValue());
            return;
        }
        double fov = cir.getReturnValueD();
        float boost = ClientSandevistanState.fovBoost();
        float scanFocus = CyberdeckClient.getScannerFocus(partialTick);
        float zoom = KiroshiClient.getZoomFactor(partialTick);
        if (boost > 0.001F || scanFocus > 0.002F || zoom > 1.001F) {
            fov += boost;
            if (scanFocus > 0.002F) {
                fov /= 1.0F + 0.2F * scanFocus;
            }
            if (zoom > 1.001F) {
                fov /= zoom;
            }
            cir.setReturnValue(fov);
        }
    }

    @Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
    private void sandevistan$hideHandsInMech(Camera camera, float partialTick, Matrix4f modelView, CallbackInfo ci) {
        if (MechClient.localInMech() || PsychosisSoul.active()) {
            ci.cancel();
        }
    }

    /**
     * Port of the original bobHurt RETURN hook: overheat makes the view sway, while held step
     * impacts from {@link MechShake} are applied to the camera even outside the suit.
     */
    @Inject(method = "bobHurt", at = @At("RETURN"))
    private void sandevistan$overheatSway(PoseStack poseStack, float partialTick, CallbackInfo ci) {
        if (PsychosisSoul.active()) {
            return;
        }
        MechShake.apply(poseStack);
        float amount = ClientSandevistanState.overheatForFrame(partialTick)
                * (0.35F + 0.65F * ClientSandevistanState.overheatFreshness());
        if (!(amount <= 0.002F)) {
            float time = (float)(Util.getMillis() % 1000000L) / 1000.0F;
            poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(time * 1.9F) * 6.0F * amount));
            poseStack.mulPose(Axis.XP.rotationDegrees(Mth.sin(time * 1.3F + 1.0F) * 2.5F * amount));
            poseStack.mulPose(Axis.YP.rotationDegrees(Mth.sin(time * 0.9F + 2.0F) * 2.5F * amount));
        }
    }

    @Inject(method = "bobView", at = @At("HEAD"), cancellable = true)
    private void sandevistan$soulCameraNoBob(PoseStack poseStack, float partialTick, CallbackInfo ci) {
        if (PsychosisSoul.active()) {
            ci.cancel();
        }
    }

    @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
    private void sandevistan$soulCameraNoHurtBob(PoseStack poseStack, float partialTick, CallbackInfo ci) {
        if (PsychosisSoul.active()) {
            ci.cancel();
        }
    }
}
