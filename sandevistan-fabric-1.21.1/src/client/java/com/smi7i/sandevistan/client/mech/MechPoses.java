package com.smi7i.sandevistan.client.mech;

import com.smi7i.sandevistan.mech.MechManager;
import net.minecraft.util.Mth;

public final class MechPoses {
   public static final float SCALE = 0.05859375F;
   public static final float STRIDE_BLOCKS = MechManager.STRIDE_BLOCKS;
   public static final float EQUIP_SECONDS = 2.5F;
   private static final float SPAWN_CROUCH = 1.6F;
   private static final float SPAWN_RISE_END = 3.7F;
   private static final float CLIMB_START = 0.25F;
   private static final float CLIMB_END = 1.25F;
   private static final float RISE_START = 1.1F;
   public static final float SPAWN_TOUCH = 1.0F;
   public static final float FALL_SECONDS = 2.5F;

   private MechPoses() {
   }

   public static MechModel.Pose standing(float age) {
      MechModel m = MechModel.get();
      MechModel.Anim spawn = m.anim("spawn");
      float animT = age < 2.5F ? age / 2.5F * 1.0F : age - 2.5F + 1.0F;
      if (spawn != null && animT < spawn.length()) {
         return m.newPose().blend(spawn, animT, 1.0F);
      }

      float idleT = animT - (spawn != null ? spawn.length() : 0.0F);
      return m.newPose().blend(m.anim("idle"), idleT, 1.0F);
   }

   public static MechModel.Pose equip(float t, float ageTicks) {
      MechModel m = MechModel.get();
      MechModel.Anim spawn = m.anim("spawn");
      MechModel.Pose p = m.newPose().blend(m.anim("idle"), ageTicks / 20.0F, 1.0F);
      if (spawn == null) {
         return p;
      }

      float spawnT;
      float w;
      if (t < 1.1F) {
         spawnT = 1.6F;
         w = smooth(t / 0.45F);
      } else {
         float k = (t - 1.1F) / 1.4F;
         spawnT = 1.6F + 2.1F * k;
         w = 1.0F;
      }

      return p.blend(spawn, spawnT, w);
   }

   public static float climb(float t) {
      return smooth((t - 0.25F) / 1.0F);
   }

   public static float climbHop(float k) {
      return !(k <= 0.0F) && !(k >= 1.0F) ? 5.0F * Mth.sin((float) Math.PI * k) : 0.0F;
   }

   private static float smooth(float x) {
      x = Mth.clamp(x, 0.0F, 1.0F);
      return x * x * (3.0F - 2.0F * x);
   }

   public static MechModel.Pose worn(float walkTime, float weight, float ageTicks, float attackTime) {
      return worn(walkTime, weight, 0.0F, 0.0F, ageTicks, attackTime);
   }

   public static MechModel.Pose worn(float walkTime, float weight, float strafeTime, float strafeWeight, float ageTicks, float attackTime) {
      MechModel m = MechModel.get();
      MechModel.Pose p = m.newPose().blend(m.anim("idle"), ageTicks / 20.0F, 1.0F);
      MechModel.Anim walk = m.anim("walk");
      float w = Mth.clamp(weight, 0.0F, 1.0F);
      if (walk != null && w > 0.001F) {
         p.blend(walk, walkTime, w);
      }

      MechModel.Anim strafe = m.anim(strafeWeight >= 0.0F ? "strafe_r" : "strafe_l");
      float sw = Mth.clamp(Math.abs(strafeWeight), 0.0F, 1.0F);
      if (strafe != null && sw > 0.001F) {
         p.blend(strafe, strafeTime, sw);
      }

      MechModel.Anim attack = m.anim("attack");
      if (attack != null && attackTime >= 0.0F && attackTime < attack.length()) {
         float aw = Mth.clamp(Math.min(attackTime / 0.2F, (attack.length() - attackTime) / 0.3F), 0.0F, 1.0F);
         p.blend(attack, attackTime, aw);
      }

      return p;
   }
}
