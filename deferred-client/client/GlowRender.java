package com.smi7i.sandevistan.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public final class GlowRender {
   private static final int FULL_BRIGHT = 15728880;
   private static ResourceLocation whiteId;
   private static RenderType eyes;
   private static RenderType solid;
   public static final boolean USE_EYES_WITH_SHADERS = false;

   private GlowRender() {
   }

   public static RenderType type() {
      return RenderTypes.lightning();
   }

   public static RenderType eyes() {
      return eyesType();
   }

   public static RenderType solid() {
      if (solid == null) {
         solid = RenderTypes.entitySolid(whiteTexture());
      }

      return solid;
   }

   private static ResourceLocation whiteTexture() {
      if (whiteId == null) {
         whiteId = ResourceLocation.fromNamespaceAndPath("sandevistan", "dynamic/glow_white");
         NativeImage img = new NativeImage(4, 4, false);

         for (int x = 0; x < 4; x++) {
            for (int y = 0; y < 4; y++) {
               img.setPixel(x, y, -1);
            }
         }

         Minecraft.getInstance().getTextureManager().register(whiteId, new DynamicTexture(() -> "sandevistan glow white", img));
      }

      return whiteId;
   }

   private static RenderType eyesType() {
      if (eyes == null) {
         eyes = RenderTypes.eyes(whiteTexture());
      }

      return eyes;
   }

   public static void vertex(VertexConsumer b, Pose pose, float x, float y, float z, int argb) {
      b.addVertex(pose, x, y, z).setColor(argb).setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(15728880).setNormal(pose, 0.0F, 1.0F, 0.0F);
   }

   public static void litVertex(VertexConsumer b, Pose pose, float x, float y, float z, int argb, int light, float nx, float ny, float nz) {
      b.addVertex(pose, x, y, z).setColor(argb).setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
   }
}
