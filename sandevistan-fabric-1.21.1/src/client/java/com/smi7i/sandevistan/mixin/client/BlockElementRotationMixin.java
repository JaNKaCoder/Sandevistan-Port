package com.smi7i.sandevistan.mixin.client;

import com.google.gson.JsonObject;
import net.minecraft.util.GsonHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The mod's arm and spine models use free rotation angles (allowed since 26.x).
 * 1.21.1 rejects anything but 0, +-22.5 and +-45, so the check is skipped.
 */
@Mixin(targets = "net.minecraft.client.renderer.block.model.BlockElement$Deserializer")
public class BlockElementRotationMixin {
    @Inject(method = "getAngle", at = @At("HEAD"), cancellable = true)
    private void sandevistan$anyAngle(JsonObject json, CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(GsonHelper.getAsFloat(json, "angle"));
    }
}
