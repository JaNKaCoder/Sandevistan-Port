package com.smi7i.sandevistan.client.mob;

import com.smi7i.sandevistan.Sandevistan;
import com.smi7i.sandevistan.mob.MaelstromGangerEntity;
import com.smi7i.sandevistan.mob.MobArmImplant;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;

public class MaelstromGangerRenderer extends HumanoidMobRenderer<MaelstromGangerEntity, CyberMobRenderState, HumanoidModel<CyberMobRenderState>> {
   private static final ResourceLocation[] TEXTURES = new ResourceLocation[]{
      Sandevistan.id("textures/entity/maelstrom_ganger_0.png"),
      Sandevistan.id("textures/entity/maelstrom_ganger_1.png"),
      Sandevistan.id("textures/entity/maelstrom_ganger_2.png")
   };
   private static final ResourceLocation[] GLOW_TEXTURES = new ResourceLocation[]{
      Sandevistan.id("textures/entity/maelstrom_ganger_0_glow.png"),
      Sandevistan.id("textures/entity/maelstrom_ganger_1_glow.png"),
      Sandevistan.id("textures/entity/maelstrom_ganger_2_glow.png")
   };

   public MaelstromGangerRenderer(Context context) {
      super(context, new HumanoidModel(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
      this.addLayer(new CyberEmissiveLayer(this, s -> GLOW_TEXTURES[Math.floorMod(s.variant, GLOW_TEXTURES.length)]));
      this.addLayer(new MaelstromVisorLayer(this));
      this.addLayer(new MobPlsArmLayer(this));
   }

   public CyberMobRenderState createRenderState() {
      return new CyberMobRenderState();
   }

   protected ArmPose getArmPose(MaelstromGangerEntity entity, HumanoidArm arm) {
      return arm == HumanoidArm.RIGHT && entity.getArmImplant() == MobArmImplant.PLS && entity.isArmDeployed()
         ? ArmPose.BOW_AND_ARROW
         : super.getArmPose(entity, arm);
   }

   public void extractRenderState(MaelstromGangerEntity entity, CyberMobRenderState state, float partialTicks) {
      super.extractRenderState(entity, state, partialTicks);
      state.variant = entity.getVariant();
      state.dashing = entity.isDashing();
      MobPlsArmLayer.extractCyberwareState(entity, entity, state, partialTicks);
   }

   public ResourceLocation getTextureLocation(CyberMobRenderState state) {
      return TEXTURES[Math.floorMod(state.variant, TEXTURES.length)];
   }
}
