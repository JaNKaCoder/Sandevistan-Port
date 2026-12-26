package com.smi7i.sandevistan.mixin.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.21.1 keeps only one KeyMapping per key in its internal MAP, so when two bindings share a
 * key (e.g. mod defaults X for both Mech magnet and PLS fire, or persisted user options), only
 * the last registered mapping received clicks. Dispatch click/set to every mapping bound to the key.
 */
@Mixin(KeyMapping.class)
public abstract class KeyMappingConflictMixin {
    @Shadow
    @Final
    private static Map<String, KeyMapping> ALL;

    @Shadow
    private int clickCount;

    @Unique
    private void sandevistan$bumpClick() {
        this.clickCount++;
    }

    @Inject(method = "click", at = @At("HEAD"), cancellable = true)
    private static void sandevistan$clickAll(InputConstants.Key key, CallbackInfo ci) {
        if (ALL == null || ALL.isEmpty()) {
            return;
        }
        boolean matched = false;
        for (KeyMapping mapping : ALL.values()) {
            if (mapping.saveString().equals(key.getName())) {
                ((KeyMappingConflictMixin)(Object)mapping).sandevistan$bumpClick();
                matched = true;
            }
        }
        if (matched) {
            ci.cancel();
        }
    }

    @Inject(method = "set", at = @At("HEAD"), cancellable = true)
    private static void sandevistan$setAll(InputConstants.Key key, boolean pressed, CallbackInfo ci) {
        if (ALL == null || ALL.isEmpty()) {
            return;
        }
        boolean matched = false;
        for (KeyMapping mapping : ALL.values()) {
            if (mapping.saveString().equals(key.getName())) {
                mapping.setDown(pressed);
                matched = true;
            }
        }
        if (matched) {
            ci.cancel();
        }
    }
}
