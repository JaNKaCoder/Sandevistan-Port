package com.smi7i.sandevistan.mixin.client;

import com.smi7i.sandevistan.MantisBladesServer;
import com.smi7i.sandevistan.MonowireServer;
import com.smi7i.sandevistan.client.CyberdeckClient;
import com.smi7i.sandevistan.client.PsychosisController;
import com.smi7i.sandevistan.client.PsychosisDeathClient;
import com.smi7i.sandevistan.client.mech.MechCutscene;
import com.smi7i.sandevistan.client.mech.MechShowdownClient;
import com.smi7i.sandevistan.client.mech.ShowdownDeathScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.21.1 port of the original {@code MinecraftMixin} + death-screen hand-off from
 * {@code GuiDeathScreenMixin}: block vanilla keybinds during cutscenes / psychosis, swallow
 * hotbar-swap keys while arm cyberware is deployed, and swap the vanilla DeathScreen for the
 * custom Last Stand screen.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftMechMixin {
    @Inject(method = "handleKeybinds", at = @At("HEAD"), cancellable = true)
    private void sandevistan$blockKeys(CallbackInfo ci) {
        Minecraft self = (Minecraft)(Object)this;
        if (!PsychosisController.isControlling() && !PsychosisDeathClient.dying(self.player)
              && !MechCutscene.active() && !MechShowdownClient.locked()) {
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

    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void sandevistan$showdownDeathScreen(Screen screen, CallbackInfo ci) {
        if (MechShowdownClient.customDeathScreen()) {
            Minecraft self = (Minecraft)(Object)this;
            boolean death = screen instanceof DeathScreen
                    || (screen == null && self.player != null && self.player.isDeadOrDying());
            if (death) {
                ci.cancel();
                if (!(self.screen instanceof ShowdownDeathScreen)) {
                    self.setScreen(new ShowdownDeathScreen());
                }
            }
        }
    }
}
