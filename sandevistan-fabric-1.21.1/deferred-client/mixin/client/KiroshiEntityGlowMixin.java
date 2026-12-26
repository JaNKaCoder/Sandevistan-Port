package com.smi7i.sandevistan.mixin.client;

import com.smi7i.sandevistan.client.CapriRadarClient;
import com.smi7i.sandevistan.client.CyberdeckClient;
import com.smi7i.sandevistan.client.KiroshiClient;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class KiroshiEntityGlowMixin {
   @Inject(method = "isCurrentlyGlowing", at = @At("HEAD"), cancellable = true)
   private void sandevistan$kiroshiGlow(CallbackInfoReturnable<Boolean> cir) {
      Entity self = (Entity)this;
      if (self.level().isClientSide()
         && (CyberdeckClient.isCapriPriorityTarget(self) || KiroshiClient.isEntityHighlighted(self) || CapriRadarClient.isEntityHighlighted(self))) {
         cir.setReturnValue(true);
      }
   }

   @Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true, require = 0)
   private void sandevistan$kiroshiGlowColor(CallbackInfoReturnable<Integer> cir) {
      Entity self = (Entity)this;
      if (self.level().isClientSide() && self.getTeam() == null) {
         if (CyberdeckClient.isCapriPriorityTarget(self)) {
            int capriCol = System.currentTimeMillis() / 240L % 2L == 0L ? 16718908 : 16107576;
            cir.setReturnValue(capriCol);
         } else if (CapriRadarClient.isEntityHighlighted(self)) {
            cir.setReturnValue(CapriRadarClient.getEntityColor());
         } else {
            if (KiroshiClient.isEntityHighlighted(self)) {
               cir.setReturnValue(KiroshiClient.getHighlightColor(self));
            }
         }
      }
   }
}
