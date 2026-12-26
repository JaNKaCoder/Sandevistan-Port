package com.smi7i.sandevistan.mixin.client;

import com.smi7i.sandevistan.client.mech.MechCutscene;
import com.smi7i.sandevistan.client.mech.MechWornLayer;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
public abstract class PlayerModelMechMixin {
   @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
   private void sandevistan$mechPilot(AvatarRenderState state, CallbackInfo ci) {
      PlayerModel self = (PlayerModel)this;
      boolean mech = MechWornLayer.inMech(state) && MechWornLayer.climb(state) > 0.92F;
      self.leftArm.visible = !mech;
      self.rightArm.visible = !mech;
      self.leftLeg.visible = !mech;
      self.rightLeg.visible = !mech;
      self.head.visible = !MechWornLayer.firstPerson(state);
      if (Boolean.TRUE.equals(state.getData(MechWornLayer.STAGE_SIT))) {
         self.rightArm.xRot = 0.12F;
         self.rightArm.yRot = 0.0F;
         self.rightArm.zRot = 0.2F;
         self.leftArm.xRot = 0.12F;
         self.leftArm.yRot = 0.0F;
         self.leftArm.zRot = -0.2F;
         self.rightLeg.xRot = -1.07F;
         self.rightLeg.yRot = 0.12F;
         self.rightLeg.zRot = 0.0F;
         self.leftLeg.xRot = -1.07F;
         self.leftLeg.yRot = -0.12F;
         self.leftLeg.zRot = 0.0F;
      }

      if (Boolean.TRUE.equals(state.getData(MechWornLayer.GLIDE))) {
         self.head.xRot -= 0.28F;
      }

      if (Boolean.TRUE.equals(state.getData(MechWornLayer.SHOWDOWN_GLITCH))) {
         float t = state.ageInTicks;
         self.head.xRot = self.head.xRot + (0.18F * Mth.sin(t * 9.1F) + 0.1F * Mth.sin(t * 23.7F));
         self.head.yRot = self.head.yRot + (0.22F * Mth.sin(t * 7.3F + 1.0F) + 0.12F * Mth.sin(t * 19.1F));
         self.head.zRot = self.head.zRot + 0.12F * Mth.sin(t * 11.3F + 2.0F);
      }

      Float death = (Float)state.getData(MechWornLayer.DEATH_TIME);
      if (death != null && death >= 0.0F && MechWornLayer.inMech(state)) {
         float t = death;
         float jerk = (float)Math.exp(-Math.pow((t - 0.28) / 0.14, 2.0));
         float shake = t < 1.3F ? 0.08F * Mth.sin(t * 41.0F) : 0.0F;
         float slump = smooth((t - 2.4F) / 1.8F);
         self.head.xRot = Mth.lerp(slump, self.head.xRot - 0.55F * jerk + shake, 0.95F);
         self.head.yRot = Mth.lerp(slump, self.head.yRot, 0.25F);
         self.head.zRot = Mth.lerp(smooth((t - 3.3F) / 1.5F), self.head.zRot, 0.3F);
         self.body.xRot = Mth.lerp(slump, self.body.xRot, 0.25F);
      }

      float board = MechWornLayer.boardTime(state);
      if (board >= 0.0F) {
         MechCutscene.knockPose(self, board);
      }
   }

   private static float smooth(float x) {
      x = Math.max(0.0F, Math.min(1.0F, x));
      return x * x * (3.0F - 2.0F * x);
   }
}
