package com.smi7i.sandevistan.client.mech;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.smi7i.sandevistan.mech.MechSuitEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;

public class MechSuitRenderer extends EntityRenderer<MechSuitEntity, MechSuitRenderer.State> {
   public MechSuitRenderer(Context context) {
      super(context);
      this.shadowRadius = 1.0F;
   }

   public MechSuitRenderer.State createRenderState() {
      return new MechSuitRenderer.State();
   }

   public void extractRenderState(MechSuitEntity entity, MechSuitRenderer.State state, float partialTicks) {
      super.extractRenderState(entity, state, partialTicks);
      state.yaw = entity.getYRot();
      state.age = ((float)(entity.level().getGameTime() - entity.getSpawnTime()) + partialTicks) / 20.0F;
      long board = entity.getBoardTime();
      state.boardAge = board > 0L ? (float)(entity.level().getGameTime() - board) + partialTicks : -1.0F;
   }

   private static MechModel.Pose pose(MechSuitRenderer.State state) {
      MechModel.Pose p = MechPoses.standing(state.age);
      float grabStart = 57.0F;
      if (state.boardAge >= grabStart - 3.0F) {
         MechModel.Anim grab = MechModel.get().anim("grab");
         if (grab != null) {
            float time = Math.max(0.0F, Math.min(grab.length(), (state.boardAge - grabStart) / 20.0F));
            float w = Math.max(0.0F, Math.min(1.0F, (state.boardAge - (grabStart - 3.0F)) / 3.0F));
            p.blend(grab, time, w);
         }
      }

      return p;
   }

   public void submit(MechSuitRenderer.State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
      poseStack.pushPose();
      poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - state.yaw));
      poseStack.scale(0.05859375F, 0.05859375F, 0.05859375F);
      MechModel.get().submit(pose(state), poseStack, collector, state.lightCoords);
      poseStack.popPose();
      super.submit(state, poseStack, collector, camera);
   }

   protected AABB getBoundingBoxForCulling(MechSuitEntity entity) {
      AABB box = super.getBoundingBoxForCulling(entity);
      long age = entity.level().getGameTime() - entity.getSpawnTime();
      return age < 60L ? box.expandTowards(0.0, 26.0, 0.0) : box;
   }

   public static class State extends EntityRenderState {
      public float yaw;
      public float age;
      public float boardAge = -1.0F;
   }
}
