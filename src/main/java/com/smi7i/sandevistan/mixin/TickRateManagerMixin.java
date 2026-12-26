package com.smi7i.sandevistan.mixin;

import com.smi7i.sandevistan.TimeDilation;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TickRateManager.class)
public abstract class TickRateManagerMixin {
   @Inject(method = "isEntityFrozen", at = @At("RETURN"), cancellable = true)
   private void sandevistan$zoneSlowdown(Entity entity, CallbackInfoReturnable<Boolean> cir) {
      if (!(Boolean)cir.getReturnValue() && TimeDilation.isZoneFrozen(entity)) {
         cir.setReturnValue(true);
      }
   }
}
