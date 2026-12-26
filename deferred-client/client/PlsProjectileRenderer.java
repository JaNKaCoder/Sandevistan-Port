package com.smi7i.sandevistan.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import com.smi7i.sandevistan.PlsProjectileEntity;
import com.smi7i.sandevistan.PlsVariant;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;

public class PlsProjectileRenderer extends EntityRenderer<PlsProjectileEntity, PlsProjectileRenderer.State> {
   public PlsProjectileRenderer(Context context) {
      super(context);
      this.shadowRadius = 0.0F;
   }

   public PlsProjectileRenderer.State createRenderState() {
      return new PlsProjectileRenderer.State();
   }

   public void extractRenderState(PlsProjectileEntity entity, PlsProjectileRenderer.State state, float partialTicks) {
      super.extractRenderState(entity, state, partialTicks);
      state.yaw = entity.getYRot();
      state.pitch = entity.getXRot();
      state.variant = entity.getVariant();
      state.charged = entity.isCharged();
      state.age = entity.tickCount + partialTicks;
   }

   public void submit(PlsProjectileRenderer.State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
      poseStack.pushPose();
      poseStack.mulPose(Axis.YP.rotationDegrees(state.yaw));
      poseStack.mulPose(Axis.XP.rotationDegrees(-state.pitch));
      poseStack.mulPose(Axis.ZP.rotationDegrees(state.age * 22.0F));
      float scale = (state.variant == PlsVariant.MAINE ? 1.38F : 1.05F) * (state.charged ? 1.2F : 1.0F);
      poseStack.scale(scale, scale, scale);
      boolean maine = state.variant == PlsVariant.MAINE;
      int hullDark = maine ? -14150116 : -14275788;
      int hullMetal = maine ? -11787734 : -11906206;
      int warheadMetal = maine ? -4709320 : -9735038;
      int finMetal = maine ? -2841556 : -12959154;
      int light = state.lightCoords;
      collector.submitCustomGeometry(poseStack, GlowRender.solid(), (pose, buf) -> {
         drawLitBox(buf, pose, -0.068F, -0.068F, -0.22F, 0.068F, 0.068F, 0.16F, hullDark, light);
         drawLitBox(buf, pose, -0.076F, -0.076F, -0.06F, 0.076F, 0.076F, 0.08F, hullMetal, light);
         drawLitBox(buf, pose, -0.056F, -0.056F, 0.16F, 0.056F, 0.056F, 0.25F, warheadMetal, light);
         drawLitBox(buf, pose, -0.038F, -0.038F, 0.25F, 0.038F, 0.038F, 0.33F, warheadMetal, light);
         drawLitBox(buf, pose, -0.018F, -0.018F, 0.33F, 0.018F, 0.018F, 0.39F, -2300692, light);
         drawLitBox(buf, pose, -0.052F, -0.052F, -0.28F, 0.052F, 0.052F, -0.22F, hullMetal, light);
         drawLitBox(buf, pose, 0.062F, -0.012F, -0.26F, 0.148F, 0.012F, -0.1F, finMetal, light);
         drawLitBox(buf, pose, 0.062F, -0.012F, -0.1F, 0.108F, 0.012F, -0.04F, finMetal, light);
         drawLitBox(buf, pose, -0.148F, -0.012F, -0.26F, -0.062F, 0.012F, -0.1F, finMetal, light);
         drawLitBox(buf, pose, -0.108F, -0.012F, -0.1F, -0.062F, 0.012F, -0.04F, finMetal, light);
         drawLitBox(buf, pose, -0.012F, 0.062F, -0.26F, 0.012F, 0.148F, -0.1F, finMetal, light);
         drawLitBox(buf, pose, -0.012F, 0.062F, -0.1F, 0.012F, 0.108F, -0.04F, finMetal, light);
         drawLitBox(buf, pose, -0.012F, -0.148F, -0.26F, 0.012F, -0.062F, -0.1F, finMetal, light);
         drawLitBox(buf, pose, -0.012F, -0.108F, -0.1F, 0.012F, -0.062F, -0.04F, finMetal, light);
      });
      float pulse = 0.85F + 0.15F * Mth.sin(state.age * 2.1F);
      float flameLen = (state.charged ? 0.56F : 0.4F) * (0.85F + 0.25F * Mth.sin(state.age * 3.4F));
      int coreCol = HoloUi.argb(0.98F, state.variant.glowColor);
      int bandCol = HoloUi.argb(0.92F * pulse, state.variant.primaryColor);
      int plumeOuter = HoloUi.argb(0.58F * pulse, state.variant.primaryColor);
      int plumeInner = HoloUi.argb(0.95F, state.variant.glowColor);
      collector.submitCustomGeometry(poseStack, GlowRender.eyes(), (pose, buf) -> {
         drawGlowBox(buf, pose, -0.082F, -0.082F, 0.1F, 0.082F, 0.082F, 0.17F, bandCol);
         drawGlowBox(buf, pose, -0.024F, -0.024F, 0.36F, 0.024F, 0.024F, 0.42F, coreCol);
         drawGlowBox(buf, pose, -0.036F, -0.036F, -0.28F - flameLen * 0.55F, 0.036F, 0.036F, -0.26F, plumeInner);
         drawGlowBox(buf, pose, -0.056F, -0.056F, -0.28F - flameLen * 0.6F, 0.056F, 0.056F, -0.27F, plumeOuter);
         drawGlowBox(buf, pose, -0.03F, -0.03F, -0.28F - flameLen, 0.03F, 0.03F, -0.28F - flameLen * 0.55F, plumeOuter);
      });
      poseStack.popPose();
      super.submit(state, poseStack, collector, camera);
   }

   private static void drawLitBox(VertexConsumer b, Pose p, float x0, float y0, float z0, float x1, float y1, float z1, int col, int light) {
      litQuad(b, p, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, col, light, 0.0F, 0.0F, 1.0F);
      litQuad(b, p, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, col, light, 0.0F, 0.0F, -1.0F);
      litQuad(b, p, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, col, light, -1.0F, 0.0F, 0.0F);
      litQuad(b, p, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, col, light, 1.0F, 0.0F, 0.0F);
      litQuad(b, p, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, col, light, 0.0F, 1.0F, 0.0F);
      litQuad(b, p, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, col, light, 0.0F, -1.0F, 0.0F);
   }

   private static void litQuad(
      VertexConsumer b,
      Pose p,
      float x0,
      float y0,
      float z0,
      float x1,
      float y1,
      float z1,
      float x2,
      float y2,
      float z2,
      float x3,
      float y3,
      float z3,
      int col,
      int light,
      float nx,
      float ny,
      float nz
   ) {
      GlowRender.litVertex(b, p, x0, y0, z0, col, light, nx, ny, nz);
      GlowRender.litVertex(b, p, x1, y1, z1, col, light, nx, ny, nz);
      GlowRender.litVertex(b, p, x2, y2, z2, col, light, nx, ny, nz);
      GlowRender.litVertex(b, p, x3, y3, z3, col, light, nx, ny, nz);
   }

   private static void drawGlowBox(VertexConsumer b, Pose p, float x0, float y0, float z0, float x1, float y1, float z1, int col) {
      glowQuad(b, p, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, col);
      glowQuad(b, p, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, col);
      glowQuad(b, p, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, col);
      glowQuad(b, p, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, col);
      glowQuad(b, p, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, col);
      glowQuad(b, p, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, col);
   }

   private static void glowQuad(
      VertexConsumer b, Pose p, float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, int col
   ) {
      GlowRender.vertex(b, p, x0, y0, z0, col);
      GlowRender.vertex(b, p, x1, y1, z1, col);
      GlowRender.vertex(b, p, x2, y2, z2, col);
      GlowRender.vertex(b, p, x3, y3, z3, col);
   }

   public static class State extends EntityRenderState {
      public float yaw;
      public float pitch;
      public PlsVariant variant = PlsVariant.PHYSICAL;
      public boolean charged;
      public float age;
   }
}
