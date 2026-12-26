package com.smi7i.sandevistan.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.player.PlayerModelType;

public class GorillaArmsLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
   public static final RenderStateDataKey<Boolean> EQUIPPED = RenderStateDataKey.create(() -> "sandevistan:gorilla_equipped");
   public static final RenderStateDataKey<Float> CHARGE = RenderStateDataKey.create(() -> "sandevistan:gorilla_charge");
   public static final RenderStateDataKey<Float> PULSE = RenderStateDataKey.create(() -> "sandevistan:gorilla_pulse");
   public static final RenderStateDataKey<ItemStackRenderState> GAUNTLET = RenderStateDataKey.create(() -> "sandevistan:gorilla_gauntlet");
   public static final RenderStateDataKey<ItemStackRenderState> GAUNTLET_GLOW = RenderStateDataKey.create(() -> "sandevistan:gorilla_gauntlet_glow");

   public GorillaArmsLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
      super(parent);
   }

   public static void init() {
      LivingEntityRenderLayerRegistrationCallback.EVENT.register((LivingEntityRenderLayerRegistrationCallback)(type, renderer, helper, context) -> {
         if (renderer instanceof AvatarRenderer<?> avatar) {
            RenderLayerParent<AvatarRenderState, PlayerModel> parent = (RenderLayerParent<AvatarRenderState, PlayerModel>)avatar;
            helper.register(new GorillaArmsLayer(parent));
         }
      });
   }

   public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
      if (Boolean.TRUE.equals(state.getData(EQUIPPED))) {
         boolean isAfterimage = state instanceof AfterimageRenderState;
         if (!state.isInvisible || isAfterimage) {
            ItemStackRenderState gauntlet = (ItemStackRenderState)state.getData(GAUNTLET);
            ItemStackRenderState glow = (ItemStackRenderState)state.getData(GAUNTLET_GLOW);
            if (!isAfterimage || glow != null && !glow.isEmpty()) {
               float charge = (Float)state.getDataOrDefault(CHARGE, 0.0F);
               float pulse = (Float)state.getDataOrDefault(PULSE, 0.0F);
               float afterimageAlpha = isAfterimage ? (((AfterimageRenderState)state).afterimageColor >>> 24 & 0xFF) / 255.0F : 1.0F;
               boolean slimArms = state.skin != null && state.skin.model() == PlayerModelType.SLIM;
               PlayerModel model = (PlayerModel)this.getParentModel();
               if (model.rightArm.visible) {
                  poseStack.pushPose();
                  model.rightArm.translateAndRotate(poseStack);
                  GorillaArmsRenderer.renderOnArm(
                     poseStack, collector, light, state.outlineColor, gauntlet, glow, true, slimArms, charge, pulse, isAfterimage, afterimageAlpha
                  );
                  poseStack.popPose();
               }

               if (model.leftArm.visible) {
                  poseStack.pushPose();
                  model.leftArm.translateAndRotate(poseStack);
                  GorillaArmsRenderer.renderOnArm(
                     poseStack, collector, light, state.outlineColor, gauntlet, glow, false, slimArms, charge, pulse, isAfterimage, afterimageAlpha
                  );
                  poseStack.popPose();
               }
            }
         }
      }
   }
}
