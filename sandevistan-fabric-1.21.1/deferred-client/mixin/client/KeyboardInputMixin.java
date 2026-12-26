package com.smi7i.sandevistan.mixin.client;

import com.smi7i.sandevistan.client.FortifiedAnklesClient;
import com.smi7i.sandevistan.client.PsychosisController;
import com.smi7i.sandevistan.client.mech.MechClient;
import com.smi7i.sandevistan.client.mech.MechCutscene;
import com.smi7i.sandevistan.client.mech.MechShowdownClient;
import com.smi7i.sandevistan.mech.MechManager;
import com.smi7i.sandevistan.mech.MechPush;
import com.smi7i.sandevistan.mech.MechSingularity;
import com.smi7i.sandevistan.mech.MechVortex;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin {
   @Inject(method = "tick", at = @At("TAIL"))
   private void sandevistan$psychosisInput(CallbackInfo ci) {
      ClientInput self = (ClientInput)this;
      Input cut = MechCutscene.forcedInput();
      if (cut == null && MechShowdownClient.locked()) {
         cut = new Input(false, false, false, false, false, false, false);
      }

      if (cut != null) {
         self.keyPresses = cut;
         ((ClientInputAccessor)self).sandevistan$setMoveVector(new Vec2(0.0F, MechCutscene.forwardAmount()));
      } else {
         Input forced = PsychosisController.forcedInput();
         if (forced == null && MechClient.localInMech()) {
            Input in = self.keyPresses;
            if (MechClient.localAttacking()
               || MechManager.isEquipping(Minecraft.getInstance().player)
               || MechVortex.isActive(Minecraft.getInstance().player)
               || MechSingularity.isActive(Minecraft.getInstance().player)
               || MechPush.isActive(Minecraft.getInstance().player)) {
               self.keyPresses = new Input(false, false, false, false, false, false, false);
               ((ClientInputAccessor)self).sandevistan$setMoveVector(Vec2.ZERO);
            } else if (in.shift() || in.jump()) {
               self.keyPresses = new Input(in.forward(), in.backward(), in.left(), in.right(), false, false, in.sprint());
            }
         } else {
            if (forced == null && FortifiedAnklesClient.shouldSuppressVanillaJump()) {
               Input in = self.keyPresses;
               if (in.jump()) {
                  self.keyPresses = new Input(in.forward(), in.backward(), in.left(), in.right(), false, in.shift(), in.sprint());
               }
            }

            if (forced != null) {
               self.keyPresses = forced;
               float forward = forced.forward() == forced.backward() ? 0.0F : (forced.forward() ? 1.0F : -1.0F);
               float left = forced.left() == forced.right() ? 0.0F : (forced.left() ? 1.0F : -1.0F);
               ((ClientInputAccessor)self).sandevistan$setMoveVector(new Vec2(left, forward).normalized());
            }
         }
      }
   }
}
