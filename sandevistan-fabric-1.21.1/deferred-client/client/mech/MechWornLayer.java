package com.smi7i.sandevistan.client.mech;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.smi7i.sandevistan.client.AfterimageRenderState;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;

public class MechWornLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
   public static final RenderStateDataKey<Boolean> IN_MECH = RenderStateDataKey.create(() -> "sandevistan:in_mech");
   public static final RenderStateDataKey<Float> LIQUID = RenderStateDataKey.create(() -> "sandevistan:mech_liquid");
   public static final RenderStateDataKey<Float> WALK_TIME = RenderStateDataKey.create(() -> "sandevistan:mech_walk_time");
   public static final RenderStateDataKey<Float> WALK_WEIGHT = RenderStateDataKey.create(() -> "sandevistan:mech_walk_weight");
   public static final RenderStateDataKey<Float> BANK = RenderStateDataKey.create(() -> "sandevistan:mech_bank");
   public static final RenderStateDataKey<Float> HP = RenderStateDataKey.create(() -> "sandevistan:mech_hp");
   public static final RenderStateDataKey<Integer> LOST = RenderStateDataKey.create(() -> "sandevistan:mech_lost");
   public static final RenderStateDataKey<Integer> OWNER_ID = RenderStateDataKey.create(() -> "sandevistan:mech_owner_id");
   public static final RenderStateDataKey<Float> PUSH_TIME = RenderStateDataKey.create(() -> "sandevistan:mech_push_time");
   public static final RenderStateDataKey<Float> STRAFE_TIME = RenderStateDataKey.create(() -> "sandevistan:mech_strafe_time");
   public static final RenderStateDataKey<Float> STRAFE_WEIGHT = RenderStateDataKey.create(() -> "sandevistan:mech_strafe_weight");
   public static final RenderStateDataKey<Float> ATTACK_TIME = RenderStateDataKey.create(() -> "sandevistan:mech_attack_time");
   public static final float PILOT_LIFT = 13.0F;
   public static final RenderStateDataKey<Float> EQUIP_TIME = RenderStateDataKey.create(() -> "sandevistan:mech_equip_time");
   public static final RenderStateDataKey<Boolean> FIRST_PERSON = RenderStateDataKey.create(() -> "sandevistan:mech_first_person");
   public static final RenderStateDataKey<Boolean> STAGE = RenderStateDataKey.create(() -> "sandevistan:stage");
   public static final RenderStateDataKey<Boolean> GLIDE = RenderStateDataKey.create(() -> "sandevistan:mech_glide");
   public static final RenderStateDataKey<Boolean> STAGE_SIT = RenderStateDataKey.create(() -> "sandevistan:stage_sit");
   public static final RenderStateDataKey<Boolean> SHOWDOWN_GLITCH = RenderStateDataKey.create(() -> "sandevistan:mech_showdown_glitch");
   public static final RenderStateDataKey<Float> DEATH_TIME = RenderStateDataKey.create(() -> "sandevistan:mech_death_time");
   public static final RenderStateDataKey<Float> SKILL_TIME = RenderStateDataKey.create(() -> "sandevistan:mech_skill_time");
   public static final RenderStateDataKey<Float> BOARD_TIME = RenderStateDataKey.create(() -> "sandevistan:mech_board_time");
   private static final float TORSO_PIVOT = 24.0F;

   public MechWornLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
      super(parent);
   }

   public static float boardTime(AvatarRenderState state) {
      Float t = (Float)state.getData(BOARD_TIME);
      return t == null ? -1.0F : t;
   }

   public static boolean inMech(AvatarRenderState state) {
      return Boolean.TRUE.equals(state.getData(IN_MECH));
   }

   public static boolean firstPerson(AvatarRenderState state) {
      return Boolean.TRUE.equals(state.getData(FIRST_PERSON));
   }

   public static float climb(AvatarRenderState state) {
      Float t = (Float)state.getData(EQUIP_TIME);
      return t != null && !(t < 0.0F) ? MechPoses.climb(t) : 1.0F;
   }

   public static void register() {
      LivingEntityRenderLayerRegistrationCallback.EVENT.register((LivingEntityRenderLayerRegistrationCallback)(type, renderer, helper, context) -> {
         if (renderer instanceof AvatarRenderer<?> avatar) {
            RenderLayerParent<AvatarRenderState, PlayerModel> parent = (RenderLayerParent<AvatarRenderState, PlayerModel>)avatar;
            helper.register(new MechWornLayer(parent));
         }
      });
   }

   public static float deathGlow(float t) {
      if (t >= 3.2F) {
         return 0.0F;
      }

      long slot = (long)(t * 14.0F);
      float rnd = (float)(Math.sin(slot * 12.9898) * 43758.5453 % 1.0 + 1.0) % 1.0F;
      if (t < 1.3F) {
         return rnd < 0.35F ? 0.1F : 1.2F;
      }

      float fade = 1.0F - (t - 1.3F) / 1.9F;
      return rnd < 0.5F ? 0.0F : fade * fade;
   }

   public static void pilotTransform(PoseStack poseStack, AvatarRenderState state, boolean inverse) {
      MechModel.Pose pose = pose(state);
      float k = climb(state);
      float lift = k * (13.0F + pose.posY("torso")) + MechPoses.climbHop(k);
      float[] t = pose.rot("torso");
      if (k < 1.0F) {
         t = new float[]{t[0] * k, t[1] * k, t[2] * k};
      }

      boolean rotate = t[0] != 0.0F || t[1] != 0.0F || t[2] != 0.0F;
      float pivot = (lift - 24.0F - pose.posY("torso")) / 16.0F;
      float[] tp = pose.pos("torso");
      float sx = -tp[0] * k / 16.0F;
      float sz = tp[2] * k / 16.0F;
      if (!inverse) {
         poseStack.translate(sx, -lift / 16.0F, sz);
         if (rotate) {
            poseStack.translate(0.0F, pivot, 0.0F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(t[2]));
            poseStack.mulPose(Axis.YP.rotationDegrees(-t[1]));
            poseStack.mulPose(Axis.XP.rotationDegrees(-t[0]));
            poseStack.translate(0.0F, -pivot, 0.0F);
         }
      } else {
         if (rotate) {
            poseStack.translate(0.0F, pivot, 0.0F);
            poseStack.mulPose(Axis.XP.rotationDegrees(t[0]));
            poseStack.mulPose(Axis.YP.rotationDegrees(t[1]));
            poseStack.mulPose(Axis.ZP.rotationDegrees(-t[2]));
            poseStack.translate(0.0F, -pivot, 0.0F);
         }

         poseStack.translate(-sx, lift / 16.0F, -sz);
      }
   }

   public static float pilotLift(AvatarRenderState state) {
      float k = climb(state);
      return k * (13.0F + pose(state).posY("torso")) + MechPoses.climbHop(k);
   }

   public static MechModel.Pose pose(AvatarRenderState state) {
      Float equip = (Float)state.getData(EQUIP_TIME);
      if (equip != null && equip >= 0.0F && equip < 2.5F) {
         MechModel.Pose p = MechPoses.equip(equip, state.ageInTicks);
         Float liquid = (Float)state.getData(LIQUID);
         if (liquid != null) {
            p.liquid = liquid;
         }

         return p;
      } else {
         Float walkTime = (Float)state.getData(WALK_TIME);
         Float weight = (Float)state.getData(WALK_WEIGHT);
         Float attack = (Float)state.getData(ATTACK_TIME);
         Float strafeTime = (Float)state.getData(STRAFE_TIME);
         Float strafeWeight = (Float)state.getData(STRAFE_WEIGHT);
         MechModel.Pose pose = MechPoses.worn(
            walkTime != null ? walkTime : 0.0F,
            weight != null ? weight : 0.0F,
            strafeTime != null ? strafeTime : 0.0F,
            strafeWeight != null ? strafeWeight : 0.0F,
            state.ageInTicks,
            attack != null ? attack : -1.0F
         );
         if (Boolean.TRUE.equals(state.getData(GLIDE))) {
            MechModel.Anim glide = MechModel.get().anim("glide");
            if (glide != null) {
               pose.blend(glide, state.ageInTicks / 20.0F, 1.0F);
            }
         }

         Float skill = (Float)state.getData(SKILL_TIME);
         MechModel.Anim skillAnim = MechModel.get().anim("skill");
         if (skill != null && skill >= 0.0F && skillAnim != null && skill < skillAnim.length()) {
            float w = Math.max(0.0F, Math.min(1.0F, Math.min(skill / 0.15F, (skillAnim.length() - skill) / 0.2F)));
            pose.blend(skillAnim, skill, w);
         }

         Float hp = (Float)state.getData(HP);
         if (hp != null && hp < 0.4F) {
            long slot = (long)(state.ageInTicks * 0.7F);
            float rnd = (float)((Math.sin(slot * 12.9898 + 4.1) * 43758.5453 % 1.0 + 1.0) % 1.0);
            float off = hp < 0.15F ? 0.55F : (hp < 0.3F ? 0.35F : 0.15F);
            if (rnd < off) {
               pose.glow *= 0.1F;
            }
         }

         Float bank = (Float)state.getData(BANK);
         if (bank != null && Math.abs(bank) > 0.05F) {
            pose.rot("torso")[2] += bank;
            pose.rot("left_arm_carrier")[2] += bank * 0.9F;
            pose.rot("right_arm_carrier")[2] += bank * 0.9F;
         }

         Float pushT = (Float)state.getData(PUSH_TIME);
         MechModel.Anim pushAnim = MechModel.get().anim("push");
         if (pushT != null && pushT >= 0.0F && pushAnim != null && pushT < pushAnim.length()) {
            float w = Math.max(0.0F, Math.min(1.0F, Math.min(pushT / 0.12F, (pushAnim.length() - pushT) / 0.25F)));
            pose.blend(pushAnim, pushT, w);
         }

         Float death = (Float)state.getData(DEATH_TIME);
         MechModel.Anim deathAnim = MechModel.get().anim("death");
         if (death != null && death >= 0.0F && deathAnim != null) {
            float w = Math.max(0.0F, Math.min(1.0F, death / 0.15F));
            pose.blend(deathAnim, Math.min(death, deathAnim.length()), w);
            pose.glow = deathGlow(death);
         }

         Float liquid = (Float)state.getData(LIQUID);
         if (liquid != null) {
            pose.liquid = liquid;
         }

         Integer lost = (Integer)state.getData(LOST);
         if (lost != null) {
            pose.lost = lost;
         }

         return pose;
      }
   }

   public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
      if (inMech(state) && !state.isInvisible) {
         poseStack.pushPose();
         MechModel.Pose pose = pose(state);
         poseStack.translate(0.0F, 1.501F, 0.0F);
         pilotTransform(poseStack, state, true);
         poseStack.scale(-1.0F, -1.0F, 1.0F);
         poseStack.scale(0.0625F, 0.0625F, 0.0625F);
         if (state instanceof AfterimageRenderState afterimage) {
            MechModel.get().submit(pose, poseStack, collector, light, RenderTypes.entityTranslucentEmissive(MechModel.TEXTURE), afterimage.afterimageColor);
         } else {
            MechModel.get().submit(pose, poseStack, collector, light);
            Integer owner = (Integer)state.getData(OWNER_ID);
            if (owner != null) {
               MechWreck.remember(owner, pose);
            }
         }

         poseStack.popPose();
      }
   }
}
