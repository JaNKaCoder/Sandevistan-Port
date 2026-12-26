package com.smi7i.sandevistan.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.client.SandevistanAfterimages;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hides held items while piloting the mech: the pilot arms are hidden, so the vanilla in-hand
 * layer rendered selected hotbar items floating in the air next to the suit.
 */
@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandLayerMechMixin<T extends LivingEntity> {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void sandevistan$hideHeldItems(PoseStack poseStack, MultiBufferSource buffers, int light,
                                           T entity, float limbSwing, float limbSwingAmount, float partial,
                                           float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (entity instanceof Player player) {
            if (ModAttachments.hasMech(player)) {
                ci.cancel();
                return;
            }
            if (player instanceof SandevistanAfterimages.GhostPlayer ghost
                    && (ghost.mechGhost != null || ghost.firstPersonBody)) {
                ci.cancel();
            }
        }
    }
}
