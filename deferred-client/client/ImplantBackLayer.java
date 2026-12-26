package com.smi7i.sandevistan.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.math.Axis;
import com.smi7i.sandevistan.mixin.client.ItemStackRenderStateAccessor;
import com.smi7i.sandevistan.mixin.client.LayerRenderStateInvoker;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class ImplantBackLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
   public static final RenderStateDataKey<ItemStackRenderState> IMPLANT_ITEM = RenderStateDataKey.create(() -> "sandevistan:implant_item");
   public static final RenderStateDataKey<ItemStackRenderState> IMPLANT_GLOW = RenderStateDataKey.create(() -> "sandevistan:implant_glow");
   public static final RenderStateDataKey<Float> CYBERDECK_RAM_RATIO = RenderStateDataKey.create(() -> "sandevistan:cyberdeck_ram_ratio");
   private static final float OFFSET_DOWN = 0.25F;
   private static final float OFFSET_BACK = 0.13F;
   private static final float OFFSET_BACK_ARMOR = 0.2F;
   private static final float GLOW_IDLE = 0.35F;
   private static final float GLOW_ACTIVE = 4.5F;
   private static final float PULSE_DEPTH = 0.5F;
   private static final float PULSE_SPEED = 11.0F;
   private static final float GLOW_AFTERIMAGE = 2.0F;
   private static final int FULL_BRIGHT = 15728880;

   public ImplantBackLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
      super(parent);
   }

   public static void init() {
      LivingEntityRenderLayerRegistrationCallback.EVENT.register((LivingEntityRenderLayerRegistrationCallback)(type, renderer, helper, context) -> {
         if (renderer instanceof AvatarRenderer<?> avatar) {
            RenderLayerParent<AvatarRenderState, PlayerModel> parent = (RenderLayerParent<AvatarRenderState, PlayerModel>)avatar;
            helper.register(new ImplantBackLayer(parent));
         }
      });
   }

   public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
      ItemStackRenderState item = (ItemStackRenderState)state.getData(IMPLANT_ITEM);
      if (item != null && !item.isEmpty() && (!state.isInvisible || state instanceof AfterimageRenderState)) {
         boolean armor = !state.chestEquipment.isEmpty();
         poseStack.pushPose();
         ((PlayerModel)this.getParentModel()).body.translateAndRotate(poseStack);
         poseStack.translate(0.0F, 0.25F, armor ? 0.2F : 0.13F);
         poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
         ItemStackRenderState glow = (ItemStackRenderState)state.getData(IMPLANT_GLOW);
         if (state instanceof AfterimageRenderState afterimage) {
            float alpha = (afterimage.afterimageColor >>> 24 & 0xFF) / 255.0F;
            float fromBehind = backFacingCamera(afterimage);
            if (glow != null && !glow.isEmpty() && fromBehind > 0.01F) {
               submitGlow(poseStack, collector, glow, alpha * 2.0F * fromBehind);
            }
         } else {
            item.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
            if (glow != null && !glow.isEmpty()) {
               submitGlow(poseStack, collector, glow, glowStrength(state));
            }
         }

         poseStack.popPose();
      }
   }

   private static float backFacingCamera(AvatarRenderState state) {
      Vec3 cam = Minecraft.getInstance().gameRenderer.mainCamera().position();
      double dx = cam.x - state.x;
      double dz = cam.z - state.z;
      double len = Math.sqrt(dx * dx + dz * dz);
      if (len < 1.0E-4) {
         return 0.0F;
      }

      float rad = state.bodyRot * (float) (Math.PI / 180.0);
      double backX = Mth.sin(rad);
      double backZ = -Mth.cos(rad);
      float dot = (float)((dx * backX + dz * backZ) / len);
      float k = Mth.clamp((dot - 0.15F) / 0.45F, 0.0F, 1.0F);
      return k * k * (3.0F - 2.0F * k);
   }

   private static float glowStrength(AvatarRenderState state) {
      return glowStrengthRaw(state) * SandevistanConfig.get().glowStrength;
   }

   private static float glowStrengthRaw(AvatarRenderState state) {
      float ramRatio = (Float)state.getDataOrDefault(CYBERDECK_RAM_RATIO, -1.0F);
      if (ramRatio >= 0.0F) {
         float wave = 0.78F + 0.22F * Mth.sin((float)System.currentTimeMillis() / 1000.0F * 4.5F);
         return (0.45F + 1.55F * ramRatio) * wave;
      }

      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && state.id == mc.player.getId()) {
         float g = ClientSandevistanState.glowForFrame(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
         float k = Mth.clamp((g - 0.18F) / 0.82F, 0.0F, 1.0F);
         float strength = 0.35F + 4.15F * k;
         if (ClientSandevistanState.active || ClientSandevistanState.psychosis()) {
            float wave = 0.5F + 0.5F * Mth.sin((float)System.currentTimeMillis() / 1000.0F * 11.0F);
            strength *= 0.5F + 0.5F * wave;
         }

         return strength;
      } else {
         if (!ClientZones.isActive(state.id)) {
            return 0.35F;
         }

         float wave = 0.5F + 0.5F * Mth.sin((float)System.currentTimeMillis() / 1000.0F * 11.0F);
         return 4.5F * (0.5F + 0.5F * wave);
      }
   }

   private static void submitGlow(PoseStack poseStack, SubmitNodeCollector collector, ItemStackRenderState glow, float strength) {
      ItemStackRenderStateAccessor access = (ItemStackRenderStateAccessor)glow;
      LayerRenderState[] layers = access.sandevistan$layers();
      int count = access.sandevistan$activeLayerCount();

      for (int i = 0; i < count; i++) {
         LayerRenderState layer = layers[i];
         List<BakedQuad> quads = layer.prepareQuadList();
         if (!quads.isEmpty()) {
            poseStack.pushPose();
            ((LayerRenderStateInvoker)layer).sandevistan$applyTransform(poseStack.last());
            RenderType renderType = RenderTypes.eyes(quads.get(0).materialInfo().sprite().atlasLocation());

            for (float left = strength; left > 0.01F; left--) {
               int c = Math.round(Mth.clamp(left, 0.0F, 1.0F) * 255.0F);
               QuadInstance instance = new QuadInstance();
               instance.setColor(0xFF000000 | c << 16 | c << 8 | c);
               instance.setLightCoords(15728880);
               instance.setOverlayCoords(OverlayTexture.NO_OVERLAY);
               collector.submitCustomGeometry(poseStack, renderType, (pose, buffer) -> {
                  for (BakedQuad quad : quads) {
                     buffer.putBakedQuad(pose, quad, instance);
                  }
               });
            }

            poseStack.popPose();
         }
      }
   }
}
