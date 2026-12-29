package com.smi7i.sandevistan.mixin.client;

import com.smi7i.sandevistan.client.FortifiedAnklesClient;
import com.smi7i.sandevistan.client.PsychosisController;
import com.smi7i.sandevistan.client.PsychosisDeathClient;
import com.smi7i.sandevistan.client.mech.MechClient;
import com.smi7i.sandevistan.client.mech.MechCutscene;
import com.smi7i.sandevistan.client.mech.MechShowdownClient;
import com.smi7i.sandevistan.mech.MechManager;
import com.smi7i.sandevistan.mech.MechPush;
import com.smi7i.sandevistan.mech.MechSingularity;
import com.smi7i.sandevistan.mech.MechVortex;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.21.1 port of the original {@code KeyboardInputMixin}: forced movement during the boarding
 * cutscene, input lock during the Last Stand sequence, mech attack/skill root lock, psychosis
 * control and Fortified Ankles charge-jump suppression.
 */
@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void sandevistan$psychosisInput(boolean slow, float scale, CallbackInfo ci) {
        Input self = (Input)(Object)this;
        Input cut = MechCutscene.forcedInput();
        if (cut == null && MechShowdownClient.locked()) {
            cut = new Input();
        }
        if (cut != null) {
            copy(cut, self);
            self.leftImpulse = 0.0F;
            self.forwardImpulse = MechCutscene.forwardAmount();
            return;
        }
        if (PsychosisDeathClient.dying(Minecraft.getInstance().player)) {
            copy(new Input(), self);
            return;
        }
        Input forced = PsychosisController.forcedInput();
        if (forced == null && MechClient.localInMech()) {
            if (MechClient.localAttacking()
                    || MechManager.isEquipping(Minecraft.getInstance().player)
                    || MechVortex.isActive(Minecraft.getInstance().player)
                    || MechSingularity.isActive(Minecraft.getInstance().player)
                    || MechPush.isActive(Minecraft.getInstance().player)) {
                copy(new Input(), self);
            } else if (self.shiftKeyDown || self.jumping) {
                self.jumping = false;
                self.shiftKeyDown = false;
            }
        } else {
            if (forced == null && FortifiedAnklesClient.shouldSuppressVanillaJump() && self.jumping) {
                self.jumping = false;
            }
            if (forced != null) {
                copy(forced, self);
            }
        }
    }

    private static void copy(Input src, Input dst) {
        dst.up = src.up;
        dst.down = src.down;
        dst.left = src.left;
        dst.right = src.right;
        dst.jumping = src.jumping;
        dst.shiftKeyDown = src.shiftKeyDown;
        dst.forwardImpulse = src.forwardImpulse;
        dst.leftImpulse = src.leftImpulse;
    }
}
