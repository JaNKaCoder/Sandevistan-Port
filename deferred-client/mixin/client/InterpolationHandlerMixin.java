package com.smi7i.sandevistan.mixin.client;

import com.smi7i.sandevistan.TimeDilation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InterpolationHandler.class)
public abstract class InterpolationHandlerMixin {
   @Shadow
   @Final
   private Entity entity;
   @Shadow
   private int interpolationSteps;
   @Unique
   private int sandevistan$savedSteps = -1;

   @Inject(method = "interpolateTo", at = @At("HEAD"))
   private void sandevistan$oneStepInZone(Vec3 position, float yRot, float xRot, CallbackInfo ci) {
      if (this.interpolationSteps > 1 && this.entity.level().isClientSide() && TimeDilation.clientInZone.test(this.entity)) {
         this.sandevistan$savedSteps = this.interpolationSteps;
         this.interpolationSteps = 1;
      }
   }

   @Inject(method = "interpolateTo", at = @At("RETURN"))
   private void sandevistan$restoreSteps(Vec3 position, float yRot, float xRot, CallbackInfo ci) {
      if (this.sandevistan$savedSteps >= 0) {
         this.interpolationSteps = this.sandevistan$savedSteps;
         this.sandevistan$savedSteps = -1;
      }
   }
}
