package com.smi7i.sandevistan.mixin.client;

import com.smi7i.sandevistan.ModAttachments;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The player cannot fly while wearing the mech suit: creative double-jump flight is disabled for
 * the tick and an already active flight is cancelled, otherwise the grounded gait/footsteps looked
 * wrong while hovering.
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMechMixin {
    @Unique
    private static final ThreadLocal<Boolean> SANDEVISTAN_SAVED_MAYFLY = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Inject(method = "aiStep", at = @At("HEAD"))
    private void sandevistan$noMechFlightStart(CallbackInfo ci) {
        LocalPlayer self = (LocalPlayer)(Object)this;
        boolean flyingDisabled = false;
        if (ModAttachments.hasMech(self) && !self.isSpectator()) {
            boolean mayfly = self.getAbilities().mayfly;
            SANDEVISTAN_SAVED_MAYFLY.set(mayfly);
            self.getAbilities().mayfly = false;
            if (self.getAbilities().flying) {
                self.getAbilities().flying = false;
            }
            flyingDisabled = true;
        }
        if (!flyingDisabled) {
            SANDEVISTAN_SAVED_MAYFLY.set(false);
        }
    }

    @Inject(method = "aiStep", at = @At("RETURN"))
    private void sandevistan$noMechFlightEnd(CallbackInfo ci) {
        if (SANDEVISTAN_SAVED_MAYFLY.get()) {
            LocalPlayer self = (LocalPlayer)(Object)this;
            self.getAbilities().mayfly = true;
            SANDEVISTAN_SAVED_MAYFLY.set(false);
        }
    }
}
