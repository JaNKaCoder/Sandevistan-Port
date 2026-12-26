package com.smi7i.sandevistan.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.smi7i.sandevistan.client.GlowRender;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;

public class MaelstromVisorLayer extends RenderLayer<CyberMobRenderState, HumanoidModel<CyberMobRenderState>> {
   public MaelstromVisorLayer(RenderLayerParent<CyberMobRenderState, HumanoidModel<CyberMobRenderState>> parent) {
      super(parent);
   }

   public void submit(PoseStack poseStack, SubmitNodeCollector collector, int packedLight, CyberMobRenderState state, float yRot, float xRot) {
      if (!state.isInvisible) {
         poseStack.pushPose();
         ((HumanoidModel)this.getParentModel()).head.translateAndRotate(poseStack);
         int metalDark = -15066078;
         int metalMid = -13354940;
         float pulse = 0.86F + 0.14F * Mth.sin(state.ageInTicks * 0.25F);
         int alpha = Math.round(255.0F * pulse);
         int redBright = alpha << 24 | 16719912;
         int redCore = -30096;
         collector.submitCustomGeometry(poseStack, GlowRender.solid(), (pose, buf) -> {
            drawLitBox(buf, pose, -0.22F, -0.35F, -0.295F, 0.22F, -0.17F, -0.248F, metalDark, packedLight);
            drawLitBox(buf, pose, -0.13F, -0.37F, -0.312F, 0.13F, -0.19F, -0.285F, metalMid, packedLight);
            drawLitBox(buf, pose, -0.265F, -0.3F, -0.25F, -0.22F, -0.22F, -0.05F, metalDark, packedLight);
            drawLitBox(buf, pose, 0.22F, -0.3F, -0.25F, 0.265F, -0.22F, -0.05F, metalDark, packedLight);
         });
         collector.submitCustomGeometry(poseStack, GlowRender.eyes(), (pose, buf) -> {
            drawGlowBox(buf, pose, -0.042F, -0.308F, -0.326F, 0.042F, -0.224F, -0.308F, redCore);
            drawGlowBox(buf, pose, -0.165F, -0.34F, -0.312F, -0.095F, -0.292F, -0.294F, redBright);
            drawGlowBox(buf, pose, 0.095F, -0.34F, -0.312F, 0.165F, -0.292F, -0.294F, redBright);
            drawGlowBox(buf, pose, -0.115F, -0.25F, -0.314F, -0.062F, -0.205F, -0.294F, redBright);
            drawGlowBox(buf, pose, 0.062F, -0.25F, -0.314F, 0.115F, -0.205F, -0.294F, redBright);
            drawGlowBox(buf, pose, -0.205F, -0.282F, -0.308F, -0.16F, -0.236F, -0.292F, redBright);
            drawGlowBox(buf, pose, 0.16F, -0.282F, -0.308F, 0.205F, -0.236F, -0.292F, redBright);
         });
         poseStack.popPose();
      }
   }

   private static void drawLitBox(VertexConsumer b, Pose p, float x0, float y0, float z0, float x1, float y1, float z1, int col, int light) {
      GlowRender.litVertex(b, p, x0, y0, z0, col, light, 0.0F, 0.0F, -1.0F);
      GlowRender.litVertex(b, p, x0, y1, z0, col, light, 0.0F, 0.0F, -1.0F);
      GlowRender.litVertex(b, p, x1, y1, z0, col, light, 0.0F, 0.0F, -1.0F);
      GlowRender.litVertex(b, p, x1, y0, z0, col, light, 0.0F, 0.0F, -1.0F);
      GlowRender.litVertex(b, p, x1, y0, z1, col, light, 0.0F, 0.0F, 1.0F);
      GlowRender.litVertex(b, p, x1, y1, z1, col, light, 0.0F, 0.0F, 1.0F);
      GlowRender.litVertex(b, p, x0, y1, z1, col, light, 0.0F, 0.0F, 1.0F);
      GlowRender.litVertex(b, p, x0, y0, z1, col, light, 0.0F, 0.0F, 1.0F);
      GlowRender.litVertex(b, p, x0, y0, z1, col, light, -1.0F, 0.0F, 0.0F);
      GlowRender.litVertex(b, p, x0, y1, z1, col, light, -1.0F, 0.0F, 0.0F);
      GlowRender.litVertex(b, p, x0, y1, z0, col, light, -1.0F, 0.0F, 0.0F);
      GlowRender.litVertex(b, p, x0, y0, z0, col, light, -1.0F, 0.0F, 0.0F);
      GlowRender.litVertex(b, p, x1, y0, z0, col, light, 1.0F, 0.0F, 0.0F);
      GlowRender.litVertex(b, p, x1, y1, z0, col, light, 1.0F, 0.0F, 0.0F);
      GlowRender.litVertex(b, p, x1, y1, z1, col, light, 1.0F, 0.0F, 0.0F);
      GlowRender.litVertex(b, p, x1, y0, z1, col, light, 1.0F, 0.0F, 0.0F);
      GlowRender.litVertex(b, p, x0, y1, z0, col, light, 0.0F, 1.0F, 0.0F);
      GlowRender.litVertex(b, p, x0, y1, z1, col, light, 0.0F, 1.0F, 0.0F);
      GlowRender.litVertex(b, p, x1, y1, z1, col, light, 0.0F, 1.0F, 0.0F);
      GlowRender.litVertex(b, p, x1, y1, z0, col, light, 0.0F, 1.0F, 0.0F);
      GlowRender.litVertex(b, p, x0, y0, z1, col, light, 0.0F, -1.0F, 0.0F);
      GlowRender.litVertex(b, p, x0, y0, z0, col, light, 0.0F, -1.0F, 0.0F);
      GlowRender.litVertex(b, p, x1, y0, z0, col, light, 0.0F, -1.0F, 0.0F);
      GlowRender.litVertex(b, p, x1, y0, z1, col, light, 0.0F, -1.0F, 0.0F);
   }

   private static void drawGlowBox(VertexConsumer b, Pose p, float x0, float y0, float z0, float x1, float y1, float z1, int col) {
      GlowRender.vertex(b, p, x0, y0, z0, col);
      GlowRender.vertex(b, p, x0, y1, z0, col);
      GlowRender.vertex(b, p, x1, y1, z0, col);
      GlowRender.vertex(b, p, x1, y0, z0, col);
      GlowRender.vertex(b, p, x0, y0, z1, col);
      GlowRender.vertex(b, p, x0, y1, z1, col);
      GlowRender.vertex(b, p, x0, y1, z0, col);
      GlowRender.vertex(b, p, x0, y0, z0, col);
      GlowRender.vertex(b, p, x1, y0, z0, col);
      GlowRender.vertex(b, p, x1, y1, z0, col);
      GlowRender.vertex(b, p, x1, y1, z1, col);
      GlowRender.vertex(b, p, x1, y0, z1, col);
      GlowRender.vertex(b, p, x0, y1, z0, col);
      GlowRender.vertex(b, p, x0, y1, z1, col);
      GlowRender.vertex(b, p, x1, y1, z1, col);
      GlowRender.vertex(b, p, x1, y1, z0, col);
      GlowRender.vertex(b, p, x0, y0, z1, col);
      GlowRender.vertex(b, p, x0, y0, z0, col);
      GlowRender.vertex(b, p, x1, y0, z0, col);
      GlowRender.vertex(b, p, x1, y0, z1, col);
   }
}
