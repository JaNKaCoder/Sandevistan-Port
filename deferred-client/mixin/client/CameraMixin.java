package com.smi7i.sandevistan.mixin.client;

import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.client.ClientSandevistanState;
import com.smi7i.sandevistan.client.CyberdeckClient;
import com.smi7i.sandevistan.client.PsychosisSoul;
import com.smi7i.sandevistan.client.mech.MechCutscene;
import com.smi7i.sandevistan.client.mech.MechPoses;
import com.smi7i.sandevistan.client.mech.MechShowdownClient;
import com.smi7i.sandevistan.client.mech.MechSingularityClient;
import com.smi7i.sandevistan.mech.MechManager;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class CameraMixin {
   @Shadow
   private Entity entity;
   @Shadow
   private boolean detached;
   private static final float THIRD_PERSON_DISTANCE = 4.0F;
   private static final float EQUIP_EYE_DROP = 0.7F;

   @Shadow
   protected abstract void setRotation(float var1, float var2);

   @Shadow
   protected abstract void setPosition(Vec3 var1);

   @Shadow
   protected abstract void move(float var1, float var2, float var3);

   @Shadow
   protected abstract float getMaxZoom(float var1);

   @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
   private void sandevistan$fov(float partialTicks, CallbackInfoReturnable<Float> cir) {
      Float cine = MechCutscene.fov();
      if (cine == null) {
         cine = MechShowdownClient.cutsceneFov();
      }

      if (cine != null) {
         cir.setReturnValue(cine);
      } else if (MechShowdownClient.running(Minecraft.getInstance().player)) {
         cir.setReturnValue((Float)cir.getReturnValue() + 0.0F);
      } else {
         float boost = ClientSandevistanState.fovBoost();
         float fov = (Float)cir.getReturnValue() + boost;
         float scanFocus = CyberdeckClient.getScannerFocus(partialTicks);
         if (scanFocus > 0.002F) {
            fov /= 1.0F + 0.2F * scanFocus;
         }

         if (boost > 0.0F || scanFocus > 0.002F) {
            cir.setReturnValue(fov);
         }
      }
   }

   @Inject(method = "alignWithEntity", at = @At("TAIL"))
   private void sandevistan$soulCamera(float partialTicks, CallbackInfo ci) {
      double[] cut = MechCutscene.camera(partialTicks);
      if (cut == null) {
         cut = MechShowdownClient.cutsceneCamera(partialTicks);
      }

      if (cut == null) {
         cut = MechShowdownClient.runCamera(partialTicks);
      }

      if (cut == null) {
         cut = MechSingularityClient.riseCamera(Minecraft.getInstance(), partialTicks);
      }

      if (cut != null) {
         this.setRotation((float)cut[3], (float)cut[4]);
         this.setPosition(new Vec3(cut[0], cut[1], cut[2]));
      } else {
         if (!this.detached && this.entity instanceof Player player && MechManager.isEquipping(player)) {
            long start = (Long)player.getAttachedOrElse(ModAttachments.MECH_EQUIP_START, 0L);
            float t = ((float)(player.level().getGameTime() - start) + partialTicks) / 20.0F;
            float k = MechPoses.climb(t);
            float hop = MechPoses.climbHop(k) / 16.0F * 0.9375F;
            this.setPosition(((Camera)this).position().add(0.0, -(1.0F - k) * 0.7F + hop, 0.0));
         }

         if (PsychosisSoul.active() && this.entity == PsychosisSoul.soul()) {
            float yaw = PsychosisSoul.yaw();
            float pitch = PsychosisSoul.pitch();
            CameraType type = Minecraft.getInstance().options.getCameraType();
            if (this.detached && type.isMirrored()) {
               yaw += 180.0F;
               pitch = -pitch;
            }

            this.setRotation(yaw, pitch);
            this.setPosition(PsychosisSoul.eyePosition(partialTicks));
            if (this.detached) {
               this.move(-this.getMaxZoom(4.0F), 0.0F, 0.0F);
            }
         }
      }
   }
}
