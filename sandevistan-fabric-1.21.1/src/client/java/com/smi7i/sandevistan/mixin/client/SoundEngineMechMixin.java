package com.smi7i.sandevistan.mixin.client;

import com.smi7i.sandevistan.client.SandevistanConfig;
import com.smi7i.sandevistan.client.SlowMotionClient;
import com.smi7i.sandevistan.client.mech.MechCutscene;
import com.smi7i.sandevistan.client.mech.MechShowdownClient;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 1.21.1 port of the original {@code SoundEngineMixin} (cutscene silence + slow-world pitch). */
@Mixin(SoundEngine.class)
public abstract class SoundEngineMechMixin {
    @Inject(method = "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F", at = @At("RETURN"), cancellable = true)
    private void sandevistan$cutsceneSilence(SoundInstance sound, CallbackInfoReturnable<Float> cir) {
        if ("sandevistan".equals(sound.getLocation().getNamespace())) {
            cir.setReturnValue(cir.getReturnValue() * SandevistanConfig.get().soundVolume);
        } else {
            float s = Math.max(MechCutscene.silence(), MechShowdownClient.silence());
            if (s > 0.0F) {
                cir.setReturnValue(cir.getReturnValue() * (1.0F - 0.93F * s));
            }
        }
    }

    @Inject(method = "calculatePitch(Lnet/minecraft/client/resources/sounds/SoundInstance;)F", at = @At("RETURN"), cancellable = true)
    private void sandevistan$slowWorldSounds(SoundInstance sound, CallbackInfoReturnable<Float> cir) {
        if (SlowMotionClient.isSlowMotion()) {
            SoundSource source = sound.getSource();
            if (source != SoundSource.PLAYERS && source != SoundSource.MASTER && source != SoundSource.MUSIC
                    && source != SoundSource.VOICE) {
                if (SandevistanConfig.get().slowWorldSounds) {
                    cir.setReturnValue(Math.max(0.5F, cir.getReturnValue() * 0.5F));
                }
            }
        }
    }
}
