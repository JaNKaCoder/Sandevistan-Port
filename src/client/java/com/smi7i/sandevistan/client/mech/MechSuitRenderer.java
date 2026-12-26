package com.smi7i.sandevistan.client.mech;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.smi7i.sandevistan.mech.MechSuitEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;

/** Native 1.21.1 mech-suit renderer driving the existing animated MechModel. */
public class MechSuitRenderer extends EntityRenderer<MechSuitEntity> {
   private static final ResourceLocation FALLBACK = MechModel.TEXTURE;

   public MechSuitRenderer(Context context) {
      super(context);
      this.shadowRadius = 1.0F;
   }

   @Override
   public void render(MechSuitEntity entity, float entityYaw, float partialTicks, PoseStack poseStack,
                      MultiBufferSource bufferSource, int packedLight) {
      State state = new State();
      state.yaw = entity.getYRot();
      state.age = ((float)(entity.level().getGameTime() - entity.getSpawnTime()) + partialTicks) / 20.0F;
      long board = entity.getBoardTime();
      state.boardAge = board > 0L ? (float)(entity.level().getGameTime() - board) + partialTicks : -1.0F;
      state.lightCoords = packedLight;
      poseStack.pushPose();
      poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - state.yaw));
      poseStack.scale(0.05859375F, 0.05859375F, 0.05859375F);
      MechModel.get().submit(pose(state), poseStack, new SubmitNodeCollector(bufferSource), packedLight);
      poseStack.popPose();
      super.render(entity, entityYaw, partialTicks, poseStack, bufferSource, packedLight);
   }

   private static MechModel.Pose pose(State state) {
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

   @Override
   public ResourceLocation getTextureLocation(MechSuitEntity entity) {
      return FALLBACK;
   }

   public static class State {
      public float yaw;
      public float age;
      public float boardAge = -1.0F;
      public int lightCoords;
   }
}
