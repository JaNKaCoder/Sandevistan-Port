package com.smi7i.sandevistan.mixin.client;

import com.smi7i.sandevistan.client.CyberwareModels;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.21.1 bakes {@code models/item/*.json} only for registered items. The cyberware attachment
 * models (mantis segments, gorilla gauntlets, monowire emitters, PLS arm segments and implant glow
 * models) are standalone item models selected by id at runtime, so register them as top-level
 * models before the bakery resolves parents.
 */
@Mixin(ModelBakery.class)
public abstract class ModelBakeryExtraModelsMixin {
    @Shadow
    private void loadItemModelAndDependencies(ResourceLocation id) {
        throw new AssertionError();
    }

    @Inject(
            method = "<init>",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/resources/model/ModelBakery;loadSpecialItemModelAndDependencies(Lnet/minecraft/client/resources/model/ModelResourceLocation;)V",
                    ordinal = 1,
                    shift = At.Shift.AFTER
            )
    )
    private void sandevistan$loadCyberwareModels(CallbackInfo ci) {
        for (ResourceLocation id : CyberwareModels.extraModelIds()) {
            this.loadItemModelAndDependencies(id);
        }
    }
}
