package com.smi7i.sandevistan.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.smi7i.sandevistan.client.ClientSandevistanState;
import com.smi7i.sandevistan.client.SandevistanAfterimages;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Visor labels: afterimage clones never draw a name, and the local pilot's tag is hidden while the filter is active. */
@Mixin(EntityRenderer.class)
public abstract class AfterimageNameTagMixin {
    /**
     * 1.21.1 renders name tags (and NeoForge's RenderNameTagEvent, used by the voice chat icon)
     * from EntityRenderer.render's super call. Cancel that whole pass for render-only clones so
     * mods never draw nametag icons on afterimages.
     */
    @Inject(method = "render(Lnet/minecraft/world/entity/Entity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"), cancellable = true)
    private void sandevistan$noAfterimageNameRender(Entity entity, float yaw, float partial, PoseStack poseStack,
                                                    MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (entity instanceof SandevistanAfterimages.GhostPlayer
              || entity instanceof com.smi7i.sandevistan.client.mech.MechShowdownClient.StageFigure
              || (entity instanceof LocalPlayer && (ClientSandevistanState.active || ClientSandevistanState.psychosis())
                    && ClientSandevistanState.anyFilter(1.0F))) {
            ci.cancel();
        }
    }

    @Inject(method = "renderNameTag(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/network/chat/Component;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IF)V",
            at = @At("HEAD"), cancellable = true)
    private void sandevistan$noAfterimageNames(Entity entity, Component component, PoseStack poseStack,
                                                MultiBufferSource buffers, int light, float partial, CallbackInfo ci) {
        if (entity instanceof SandevistanAfterimages.GhostPlayer
              || entity instanceof com.smi7i.sandevistan.client.mech.MechShowdownClient.StageFigure
              || (entity instanceof LocalPlayer && (ClientSandevistanState.active || ClientSandevistanState.psychosis())
                    && ClientSandevistanState.anyFilter(1.0F))) {
            ci.cancel();
        }
    }
}
