package com.smi7i.sandevistan.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.smi7i.sandevistan.client.ClientSandevistanState;
import com.smi7i.sandevistan.client.PsychosisSoul;
import com.smi7i.sandevistan.client.SandevistanWorldPass;
import com.smi7i.sandevistan.client.mech.MechClient;
import com.smi7i.sandevistan.client.mech.MechShake;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.GameRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
   @Shadow
   private Minecraft minecraft;
   @Shadow
   private GameRenderState gameRenderState;
   @Shadow
   private FeatureRenderDispatcher featureRenderDispatcher;
   @Shadow
   private SubmitNodeStorage handAndScreenSubmitNodeStorage;
   private static final float SWAY_ROLL = 6.0F;
   private static final float SWAY_PITCH = 2.5F;
   private static final float SWAY_YAW = 2.5F;

   @Inject(method = "bobHurt", at = @At("RETURN"))
   private void sandevistan$overheatSway(CameraRenderState cameraState, PoseStack poseStack, CallbackInfo ci) {
      if (!PsychosisSoul.active()) {
         MechShake.apply(poseStack);
         float amount = ClientSandevistanState.overheat * (0.35F + 0.65F * ClientSandevistanState.overheatFreshness());
         if (!(amount <= 0.002F)) {
            float time = (float)(Util.getMillis() % 1000000L) / 1000.0F;
            poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(time * 1.9F) * 6.0F * amount));
            poseStack.mulPose(Axis.XP.rotationDegrees(Mth.sin(time * 1.3F + 1.0F) * 2.5F * amount));
            poseStack.mulPose(Axis.YP.rotationDegrees(Mth.sin(time * 0.9F + 2.0F) * 2.5F * amount));
         }
      }
   }

   @Inject(method = "bobView", at = @At("HEAD"), cancellable = true)
   private void sandevistan$noBobForSoul(CameraRenderState cameraState, PoseStack poseStack, CallbackInfo ci) {
      if (PsychosisSoul.active()) {
         ci.cancel();
      }
   }

   @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
   private void sandevistan$noHurtBobForSoul(CameraRenderState cameraState, PoseStack poseStack, CallbackInfo ci) {
      if (PsychosisSoul.active()) {
         ci.cancel();
      }
   }

   @Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
   private void sandevistan$noHandsForSoul(CameraRenderState cameraState, float partialTick, Matrix4fc modelView, CallbackInfo ci) {
      if (PsychosisSoul.active() || MechClient.localInMech()) {
         ci.cancel();
      }
   }

   @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/Projection;setupPerspective(FFFFF)V"))
   private void sandevistan$afterWorld(DeltaTracker deltaTracker, CallbackInfo ci) {
      SandevistanWorldPass.render(
         this.minecraft,
         this.gameRenderState.levelRenderState.cameraRenderState,
         deltaTracker,
         this.featureRenderDispatcher,
         this.handAndScreenSubmitNodeStorage
      );
   }
}
