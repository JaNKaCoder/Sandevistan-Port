package com.smi7i.sandevistan.client.compat;

import com.smi7i.sandevistan.client.AfterimageRenderState;
import com.smi7i.sandevistan.client.mech.MechCutscene;
import com.smi7i.sandevistan.client.mech.MechWornLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import traben.entity_model_features.EMFAnimationApi;
import traben.entity_model_features.EMFAnimationApi.EMFAnimationHook;
import traben.entity_model_features.EMFAnimationApi.EMFAnimationHook.AnimationContext;
import traben.entity_model_features.models.animation.state.EMFEntityRenderState;

final class EmfCompatImpl {
   private EmfCompatImpl() {
   }

   static void register() throws Exception {
      EMFAnimationApi.registerAnimationHook(new EMFAnimationHook() {
         public boolean onAnimationStart(AnimationContext context, boolean alreadyCancelled) {
            EMFEntityRenderState state = context.activeState();
            if (state == null) {
               return true;
            } else if (state.vanillaState() instanceof AfterimageRenderState) {
               return false;
            } else if (state.vanillaState() instanceof AvatarRenderState stage && Boolean.TRUE.equals(stage.getData(MechWornLayer.STAGE))) {
               return false;
            } else {
               if (state.vanillaState() instanceof AvatarRenderState dying) {
                  Float dt = (Float)dying.getData(MechWornLayer.DEATH_TIME);
                  if (dt != null && dt >= 0.0F) {
                     return false;
                  }
               }

               return !(state.vanillaState() instanceof AvatarRenderState avatar && MechCutscene.knockPhase(MechWornLayer.boardTime(avatar)));
            }
         }
      });
   }
}
