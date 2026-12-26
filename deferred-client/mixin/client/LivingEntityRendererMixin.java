package com.smi7i.sandevistan.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.smi7i.sandevistan.client.AfterimageRenderState;
import com.smi7i.sandevistan.client.GorillaArmsLayer;
import com.smi7i.sandevistan.client.ImplantBackLayer;
import com.smi7i.sandevistan.client.MantisBladesLayer;
import com.smi7i.sandevistan.client.MonowireLayer;
import com.smi7i.sandevistan.client.SandevistanAfterimages;
import com.smi7i.sandevistan.client.mech.MechWornLayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
   @Shadow
   public abstract ResourceLocation getTextureLocation(LivingEntityRenderState var1);

   @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
   private void sandevistan$afterimageRenderType(
      LivingEntityRenderState state, boolean isBodyVisible, boolean forceTransparent, boolean appearGlowing, CallbackInfoReturnable<RenderType> cir
   ) {
      if (state instanceof AfterimageRenderState afterimage) {
         if (!SandevistanAfterimages.canRenderAfterimage(afterimage)) {
            cir.setReturnValue(null);
            return;
         }

         cir.setReturnValue(RenderTypes.entityTranslucentEmissive(this.getTextureLocation(state)));
      }
   }

   @WrapOperation(
      method = "submit",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/entity/layers/RenderLayer;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/EntityRenderState;FF)V"
      )
   )
   private void sandevistan$onlyImplantOnAfterimage(
      RenderLayer<?, ?> layer,
      PoseStack poseStack,
      SubmitNodeCollector collector,
      int light,
      EntityRenderState state,
      float yRot,
      float xRot,
      Operation<Void> original
   ) {
      if (state instanceof AfterimageRenderState afterimage) {
         if (!SandevistanAfterimages.canRenderAfterimage(afterimage)) {
            return;
         }

         if (!(layer instanceof ImplantBackLayer)
            && !(layer instanceof MantisBladesLayer)
            && !(layer instanceof GorillaArmsLayer)
            && !(layer instanceof MonowireLayer)
            && !(layer instanceof MechWornLayer)) {
            return;
         }
      }

      if (!(
         state instanceof AvatarRenderState avatar
            && MechWornLayer.inMech(avatar)
            && !(layer instanceof MechWornLayer)
            && !(layer instanceof ImplantBackLayer)
            && !(layer instanceof CustomHeadLayer)
      )) {
         if (!(state instanceof AvatarRenderState avatar && MechWornLayer.firstPerson(avatar) && layer instanceof CustomHeadLayer)) {
            if (!(
               state instanceof AvatarRenderState avatar
                  && (
                     (Float)avatar.getDataOrDefault(MantisBladesLayer.DEPLOY, 0.0F) > 0.05F
                        || (Float)avatar.getDataOrDefault(MonowireLayer.DEPLOY, 0.0F) > 0.05F
                  )
                  && layer instanceof ItemInHandLayer
            )) {
               original.call(new Object[]{layer, poseStack, collector, light, state, yRot, xRot});
            }
         }
      }
   }

   @Inject(method = "getModelTint", at = @At("HEAD"), cancellable = true)
   private void sandevistan$afterimageTint(LivingEntityRenderState state, CallbackInfoReturnable<Integer> cir) {
      if (state instanceof AfterimageRenderState afterimage) {
         cir.setReturnValue(afterimage.afterimageColor);
      }
   }
}
