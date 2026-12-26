package com.smi7i.sandevistan.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.math.Axis;
import com.smi7i.sandevistan.GorillaVariant;
import com.smi7i.sandevistan.ModItems;
import com.smi7i.sandevistan.mixin.client.ItemStackRenderStateAccessor;
import com.smi7i.sandevistan.mixin.client.LayerRenderStateInvoker;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class GorillaArmsRenderer {
   private static final int FULL_BRIGHT = 15728880;
   private static final Map<ResourceLocation, ItemStack> TEMPLATE_STACKS = new HashMap<>();
   private static final ItemStackRenderState FP_GAUNTLET = new ItemStackRenderState();
   private static final ItemStackRenderState FP_GLOW = new ItemStackRenderState();

   private GorillaArmsRenderer() {
   }

   public static ItemStack templateStack(ResourceLocation modelId) {
      return TEMPLATE_STACKS.computeIfAbsent(modelId, id -> {
         ItemStack stack = new ItemStack(ModItems.GORILLA_ARMS);
         stack.set(DataComponents.ITEM_MODEL, id);
         return stack;
      });
   }

   public static void renderFirstPerson(
      PoseStack poseStack,
      SubmitNodeCollector collector,
      int light,
      LivingEntity entity,
      GorillaVariant variant,
      boolean isRight,
      float chargeRatio,
      float impactPulse
   ) {
      Minecraft mc = Minecraft.getInstance();
      mc.getItemModelResolver().updateForLiving(FP_GAUNTLET, templateStack(variant.gauntletModel), ItemDisplayContext.NONE, entity);
      if (variant.hasGlow && variant.gauntletGlowModel != null) {
         mc.getItemModelResolver().updateForLiving(FP_GLOW, templateStack(variant.gauntletGlowModel), ItemDisplayContext.NONE, entity);
      } else {
         FP_GLOW.clear();
      }

      boolean slim = entity instanceof AbstractClientPlayer acp && acp.getSkin().model() == PlayerModelType.SLIM;
      poseStack.pushPose();
      poseStack.translate(isRight ? -0.3125F : 0.3125F, 0.125F, 0.0F);
      poseStack.mulPose(Axis.ZP.rotation(isRight ? 0.1F : -0.1F));
      renderOnArm(poseStack, collector, light, 0, FP_GAUNTLET, variant.hasGlow ? FP_GLOW : null, isRight, slim, chargeRatio, impactPulse, false, 1.0F);
      poseStack.popPose();
   }

   public static void renderOnArm(
      PoseStack poseStack,
      SubmitNodeCollector collector,
      int light,
      int outlineColor,
      ItemStackRenderState gauntlet,
      @Nullable ItemStackRenderState glow,
      boolean isRight,
      boolean slimArms,
      float chargeRatio,
      float impactPulse,
      boolean glowOnlyAfterimage,
      float afterimageAlpha
   ) {
      float centerX = (slimArms ? 0.5F : 1.0F) / 16.0F;
      float sx = slimArms ? 0.78F : 1.0F;
      poseStack.pushPose();
      poseStack.translate(isRight ? -centerX : centerX, 0.3875F, 0.0F);
      poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
      poseStack.scale(sx, 1.0F, 1.0F);
      if (!glowOnlyAfterimage && gauntlet != null && !gauntlet.isEmpty()) {
         gauntlet.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, outlineColor);
      }

      if (glow != null && !glow.isEmpty()) {
         float strength = computeGlow(chargeRatio, impactPulse, glowOnlyAfterimage, afterimageAlpha);
         if (strength > 0.02F) {
            submitEmissive(poseStack, collector, glow, strength);
         }
      }

      poseStack.popPose();
   }

   private static float computeGlow(float chargeRatio, float impactPulse, boolean afterimage, float afterimageAlpha) {
      float time = (float)System.currentTimeMillis() / 1000.0F;
      float pulse = chargeRatio >= 0.99F ? 0.78F + 0.22F * Mth.sin(time * 18.0F) : 0.9F + 0.1F * Mth.sin(time * 6.5F);
      float base = (0.65F + 2.35F * chargeRatio + 1.15F * impactPulse) * pulse;
      float cfg = SandevistanConfig.get().glowStrength;
      return afterimage ? base * afterimageAlpha * 1.4F * cfg : base * cfg;
   }

   private static void submitEmissive(PoseStack poseStack, SubmitNodeCollector collector, ItemStackRenderState glow, float strength) {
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
