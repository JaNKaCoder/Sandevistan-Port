package com.smi7i.sandevistan.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.smi7i.sandevistan.ArasakaCaseBlock;
import com.smi7i.sandevistan.ArasakaCaseBlockEntity;
import com.smi7i.sandevistan.Sandevistan;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class ArasakaCaseRenderer implements BlockEntityRenderer<ArasakaCaseBlockEntity, ArasakaCaseRenderer.State> {
   public static final ResourceLocation TEXTURE = Sandevistan.id("textures/entity/arasaka_case.png");
   private final ModelPart base;
   private final ModelPart lid;

   public ArasakaCaseRenderer(Context context) {
      ModelPart root = createLayer().bakeRoot();
      this.base = root.getChild("base");
      this.lid = root.getChild("lid");
   }

   private static LayerDefinition createLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition basePart = root.addOrReplaceChild(
         "base",
         CubeListBuilder.create()
            .texOffs(0, 32)
            .addBox(-14.0F, -9.0F, -11.0F, 28.0F, 9.0F, 22.0F)
            .texOffs(0, 68)
            .addBox(-5.0F, -6.0F, 11.0F, 10.0F, 2.0F, 2.0F)
            .texOffs(0, 74)
            .addBox(-6.0F, -6.0F, 10.5F, 1.0F, 2.0F, 2.5F)
            .texOffs(10, 74)
            .addBox(5.0F, -6.0F, 10.5F, 1.0F, 2.0F, 2.5F),
         PartPose.ZERO
      );
      basePart.addOrReplaceChild(
         "bumpers",
         CubeListBuilder.create()
            .texOffs(26, 68)
            .addBox(-14.4F, -8.5F, -11.4F, 4.0F, 8.0F, 4.0F)
            .texOffs(26, 68)
            .addBox(10.4F, -8.5F, -11.4F, 4.0F, 8.0F, 4.0F)
            .texOffs(26, 68)
            .addBox(-14.4F, -8.5F, 7.4F, 4.0F, 8.0F, 4.0F)
            .texOffs(26, 68)
            .addBox(10.4F, -8.5F, 7.4F, 4.0F, 8.0F, 4.0F),
         PartPose.ZERO
      );
      root.addOrReplaceChild(
         "lid",
         CubeListBuilder.create().texOffs(0, 0).addBox(-14.0F, -5.0F, 0.0F, 28.0F, 5.0F, 22.0F).texOffs(46, 68).addBox(-3.0F, -2.5F, 21.5F, 6.0F, 3.0F, 1.0F),
         PartPose.offset(0.0F, -9.0F, -11.0F)
      );
      return LayerDefinition.create(mesh, 128, 128);
   }

   public ArasakaCaseRenderer.State createRenderState() {
      return new ArasakaCaseRenderer.State();
   }

   public void extractRenderState(
      ArasakaCaseBlockEntity be, ArasakaCaseRenderer.State state, float partialTick, Vec3 cameraPos, @Nullable CrumblingOverlay breakOverlay
   ) {
      BlockEntityRenderState.extractBase(be, state, breakOverlay);
      state.facing = be.getBlockState().hasProperty(ArasakaCaseBlock.FACING)
         ? (Direction)be.getBlockState().getValue(ArasakaCaseBlock.FACING)
         : Direction.NORTH;
      state.openness = be.getOpenNess(partialTick);
   }

   public void submit(ArasakaCaseRenderer.State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
      poseStack.pushPose();
      poseStack.translate(0.5F, 0.0F, 0.5F);

      float yaw = switch (state.facing) {
         case SOUTH -> 0.0F;
         case WEST -> -90.0F;
         case NORTH -> 180.0F;
         case EAST -> 90.0F;
         default -> 0.0F;
      };
      poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
      poseStack.scale(-0.5F, -0.5F, 0.5F);
      float open = 1.0F - state.openness;
      open = 1.0F - open * open * open;
      this.lid.xRot = open * 1.48F;
      RenderType renderType = RenderTypes.entityCutout(TEXTURE);
      collector.submitModelPart(this.base, poseStack, renderType, state.lightCoords, OverlayTexture.NO_OVERLAY, null);
      collector.submitModelPart(this.lid, poseStack, renderType, state.lightCoords, OverlayTexture.NO_OVERLAY, null);
      poseStack.popPose();
   }

   public static final class State extends BlockEntityRenderState {
      public Direction facing = Direction.NORTH;
      public float openness = 0.0F;
   }
}
