package com.smi7i.sandevistan.mixin.client;

import com.smi7i.sandevistan.client.mech.MechClient;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.21.1 draws its HUD from a single Gui layer list. Fabric's newer per-element replacement API is
 * unavailable here, so suppress the vanilla combat HUD that the native mech cockpit replaces.
 */
@Mixin(Gui.class)
public abstract class GuiMechHudMixin {
    @Inject(method = "renderHotbarAndDecorations", at = @At("HEAD"), cancellable = true)
    private void sandevistan$hideVanillaBarsInMech(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
        if (MechClient.localInMech()) {
            ci.cancel();
        }
    }

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void sandevistan$hideCrosshairInMech(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
        if (MechClient.localInMech()) {
            ci.cancel();
        }
    }

    @Inject(method = "renderEffects", at = @At("HEAD"), cancellable = true)
    private void sandevistan$hidePotionIconsInMech(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
        if (MechClient.localInMech()) {
            ci.cancel();
        }
    }
}
