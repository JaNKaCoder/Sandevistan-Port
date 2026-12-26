package com.smi7i.sandevistan.mixin.client;

import com.smi7i.sandevistan.MantisBladesServer;
import com.smi7i.sandevistan.MonowireServer;
import com.smi7i.sandevistan.client.CyberdeckClient;
import com.smi7i.sandevistan.client.PsychosisController;
import com.smi7i.sandevistan.client.mech.MechCutscene;
import com.smi7i.sandevistan.client.mech.MechShowdownClient;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
   @Inject(method = "handleKeybinds", at = @At("HEAD"), cancellable = true)
   private void sandevistan$blockKeys(CallbackInfo ci) {
      if (!PsychosisController.isControlling() && !MechCutscene.active() && !MechShowdownClient.locked()) {
         Minecraft self = (Minecraft)this;
         if (self.player != null && CyberdeckClient.isScannerModeActive()) {
            while (self.options.keySwapOffhand.consumeClick()) {
            }
         }

         if (self.player != null && (MantisBladesServer.isDeployed(self.player) || MonowireServer.isDeployed(self.player))) {
            for (KeyMapping hotbarKey : self.options.keyHotbarSlots) {
               while (hotbarKey.consumeClick()) {
               }
            }

            while (self.options.keySwapOffhand.consumeClick()) {
            }

            while (self.options.keyPickItem.consumeClick()) {
            }

            while (self.options.keyDrop.consumeClick()) {
            }
         }
      } else {
         PsychosisController.swallowKeyPresses();
         ci.cancel();
      }
   }
}
