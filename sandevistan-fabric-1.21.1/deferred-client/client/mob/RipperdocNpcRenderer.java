package com.smi7i.sandevistan.client.mob;

import com.smi7i.sandevistan.Sandevistan;
import com.smi7i.sandevistan.mob.RipperdocNpcEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;

public class RipperdocNpcRenderer extends HumanoidMobRenderer<RipperdocNpcEntity, CyberMobRenderState, HumanoidModel<CyberMobRenderState>> {
   private static final ResourceLocation TEXTURE = Sandevistan.id("textures/entity/ripperdoc_npc.png");
   private static final ResourceLocation GLOW_TEXTURE = Sandevistan.id("textures/entity/ripperdoc_npc_glow.png");

   public RipperdocNpcRenderer(Context context) {
      super(context, new HumanoidModel(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
      this.addLayer(new CyberEmissiveLayer(this, s -> GLOW_TEXTURE));
   }

   public CyberMobRenderState createRenderState() {
      return new CyberMobRenderState();
   }

   public ResourceLocation getTextureLocation(CyberMobRenderState state) {
      return TEXTURE;
   }
}
