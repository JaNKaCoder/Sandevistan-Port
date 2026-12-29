package com.smi7i.sandevistan.mixin.client;

import com.smi7i.sandevistan.MantisBladesServer;
import com.smi7i.sandevistan.MonowireServer;
import com.smi7i.sandevistan.client.CyberdeckClient;
import com.smi7i.sandevistan.client.KiroshiClient;
import com.smi7i.sandevistan.client.PlayerFreeze;
import com.smi7i.sandevistan.client.PsychosisController;
import com.smi7i.sandevistan.client.PsychosisDeathClient;
import com.smi7i.sandevistan.client.PsychosisSoul;
import com.smi7i.sandevistan.client.mech.MechCutscene;
import com.smi7i.sandevistan.client.mech.MechShowdownClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 1.21.1 port of the original {@code MouseHandlerMixin}. */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMechMixin {
    @Shadow
    private Minecraft minecraft;
    @Shadow
    private double accumulatedDX;
    @Shadow
    private double accumulatedDY;

    @Inject(method = "turnPlayer", at = @At("HEAD"), cancellable = true)
    private void sandevistan$psychosisLook(double frameSeconds, CallbackInfo ci) {
        if (!MechCutscene.active() && !MechShowdownClient.locked()) {
            if (PsychosisDeathClient.dying(this.minecraft.player)) {
                ci.cancel();
                return;
            }
            if (PlayerFreeze.isSlowed()) {
                double lookScale = Math.max(0.22, PlayerFreeze.timeScale() * 1.15);
                this.accumulatedDX *= lookScale;
                this.accumulatedDY *= lookScale;
            }
            float zoom = KiroshiClient.getCurrentZoom();
            if (zoom > 1.01F) {
                this.accumulatedDX /= zoom;
                this.accumulatedDY /= zoom;
            } else if (CyberdeckClient.isScannerModeActive()) {
                this.accumulatedDX *= 0.72;
                this.accumulatedDY *= 0.72;
            }
            if (PsychosisController.isControlling()) {
                PsychosisController.turnFrame(frameSeconds);
                if (PsychosisSoul.active()) {
                    double ss = this.minecraft.options.sensitivity().get() * 0.6 + 0.2;
                    double sens = ss * ss * ss * 8.0;
                    double dx = this.accumulatedDX * sens;
                    double dy = this.accumulatedDY * sens;
                    PsychosisSoul.turn(dx, this.minecraft.options.invertYMouse().get() ? -dy : dy);
                }
                ci.cancel();
            }
        } else {
            ci.cancel();
        }
    }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void sandevistan$kiroshiZoomScroll(long window, double xOffset, double yOffset, CallbackInfo ci) {
        if (this.minecraft.screen == null) {
            if (CyberdeckClient.onQuickhackScroll(yOffset)) {
                ci.cancel();
            } else if (KiroshiClient.onZoomScroll(yOffset)) {
                ci.cancel();
            } else if (this.minecraft.player != null
                    && (MantisBladesServer.isDeployed(this.minecraft.player) || MonowireServer.isDeployed(this.minecraft.player))) {
                ci.cancel();
            }
        }
    }
}
