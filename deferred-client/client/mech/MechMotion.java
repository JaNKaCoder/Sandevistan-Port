package com.smi7i.sandevistan.client.mech;

import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.ModSounds;
import com.smi7i.sandevistan.mech.MechManager;
import com.smi7i.sandevistan.mech.MechMeteor;
import com.smi7i.sandevistan.mech.MechSingularity;
import com.smi7i.sandevistan.mech.MechVortex;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class MechMotion {
   public static final float TURN_SPEED = 160.0F;
   public static final float BACKWARD_ANGLE = 120.0F;
   public static final float HEAD_FREE_ANGLE = 45.0F;
   public static final float HEAD_LIMIT = 80.0F;
   public static final float TURN_DEGREES_PER_CYCLE = 100.0F;
   private static final float TICK = 0.05F;
   private static final Map<Integer, MechMotion.State> STATES = new HashMap<>();
   public static final float STRAFE_MIN = 20.0F;
   public static final float STRAFE_MAX = 75.0F;
   public static final float STRAFE_CYCLE = 1.3F;
   public static final float STRAFE_BLOCKS = 1.2890625F;

   private MechMotion() {
   }

   public static void init() {
      ClientTickEvents.END_CLIENT_TICK.register(MechMotion::tick);
   }

   private static void tick(Minecraft mc) {
      if (mc.level != null && !mc.isPaused()) {
         for (Player p : mc.level.players()) {
            if (!ModAttachments.hasMech(p)) {
               STATES.remove(p.getId());
            } else {
               tickPlayer(p, STATES.computeIfAbsent(p.getId(), id -> new MechMotion.State()));
            }
         }
      } else {
         if (mc.level == null) {
            STATES.clear();
         }
      }
   }

   private static void tickPlayer(Player p, MechMotion.State s) {
      float headYaw = p.getYHeadRot();
      if (!s.init) {
         s.bodyYaw = s.bodyYawO = headYaw;
         s.init = true;
      }

      s.bodyYawO = s.bodyYaw;
      s.walkTimeO = s.walkTime;
      s.weightO = s.weight;
      s.strafeTimeO = s.strafeTime;
      s.strafeWeightO = s.strafeWeight;
      s.bankO = s.bank;
      if (!MechMeteor.isActive(p) && !MechVortex.isActive(p) && !MechSingularity.isActive(p)) {
         double dx = p.getX() - p.xo;
         double dz = p.getZ() - p.zo;
         double dist = Math.sqrt(dx * dx + dz * dz);
         if (dist > 2.0) {
            dist = 0.0;
         }

         boolean moving = dist > 0.008;
         float target = s.bodyYaw;
         int dir = 1;
         boolean strafing = false;
         if (moving) {
            float moveYaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
            float off = Math.abs(Mth.wrapDegrees(moveYaw - headYaw));
            if (off > 20.0F && off < 75.0F) {
               target = headYaw;
               strafing = true;
            } else if (off > 120.0F) {
               target = moveYaw + 180.0F;
               dir = -1;
            } else {
               target = moveYaw;
            }
         } else if (Math.abs(Mth.wrapDegrees(headYaw - s.bodyYaw)) > 45.0F) {
            target = headYaw;
         }

         float step = 8.0F;
         float turned = Mth.clamp(Mth.wrapDegrees(target - s.bodyYaw), -step, step);
         s.bodyYaw += turned;
         boolean glide = MechShowdownClient.running(p);
         float bankTarget = Mth.clamp(-turned * (glide ? 2.6F : 0.6F), glide ? -22.0F : -5.0F, glide ? 22.0F : 5.0F);
         s.bank = s.bank + (bankTarget - s.bank) * 0.22F;
         float targetStrafe = 0.0F;
         float targetWeight;
         if (moving && strafing) {
            double yaw = Math.toRadians(s.bodyYaw);
            double lateral = dx * -Math.cos(yaw) + dz * -Math.sin(yaw);
            s.strafeTime += (float)(dist / 1.2890625 * 1.3F);
            targetStrafe = lateral >= 0.0 ? 1.0F : -1.0F;
            targetWeight = 0.0F;
         } else if (moving) {
            float stride = (float)(dist / MechManager.STRIDE_BLOCKS * 1.6F) * dir;
            if (p.getHealth() / Math.max(1.0F, p.getMaxHealth()) < 0.3F) {
               boolean firstHalf = Math.floorMod((int)Math.floor(s.walkTime / 0.8F), 2) == 0;
               stride *= firstHalf ? 1.4F : 0.72F;
            }

            s.walkTime += stride;
            targetWeight = 1.0F;
         } else if (Math.abs(turned) > 0.01F) {
            s.walkTime = s.walkTime + Math.abs(turned) / 100.0F * 1.6F;
            targetWeight = Mth.clamp(Math.abs(turned) / 0.05F / 60.0F, 0.0F, 0.85F);
         } else {
            targetWeight = 0.0F;
         }

         s.weight = s.weight + (targetWeight - s.weight) * 0.3F;
         s.strafeWeight = s.strafeWeight + (targetStrafe - s.strafeWeight) * 0.3F;
         float sh = 0.65F;
         if (Math.abs(s.strafeWeight) > 0.35F && Math.floor(s.strafeTime / sh) != Math.floor(s.strafeTimeO / sh)) {
            float w = s.weight;
            s.weight = Math.abs(s.strafeWeight);
            footstep(p, s);
            s.weight = w;
         }

         float half = 0.8F;
         if (s.weight > 0.35F && Math.floor(s.walkTime / half) != Math.floor(s.walkTimeO / half)) {
            footstep(p, s);
         }
      } else {
         float step = 8.0F;
         s.bodyYaw = s.bodyYaw + Mth.clamp(Mth.wrapDegrees(headYaw - s.bodyYaw), -step, step);
         s.weight *= 0.7F;
         s.strafeWeight *= 0.7F;
      }
   }

   private static void footstep(Player p, MechMotion.State s) {
      Level level = p.level();
      MechShake.onStep(p, s.weight);
      level.playLocalSound(
         p.getX(), p.getY(), p.getZ(), ModSounds.MECH_STEP, SoundSource.PLAYERS, 0.9F * s.weight, 0.95F + p.getRandom().nextFloat() * 0.1F, false
      );
      BlockState ground = level.getBlockState(p.blockPosition().below());
      if (!ground.isAir()) {
         BlockParticleOption particle = new BlockParticleOption(ParticleTypes.BLOCK, ground);
         boolean right = Math.floorMod((int)Math.floor(s.walkTime / 0.8F), 2) == 0;
         double yaw = Math.toRadians(s.bodyYaw);
         double side = right ? -0.37 : 0.37;
         double fx = p.getX() + Math.cos(yaw) * side;
         double fz = p.getZ() + Math.sin(yaw) * side;
         double fwd = s.walkTime >= s.walkTimeO ? 0.6 : -0.3;
         MechFx.footprint(new Vec3(fx - Math.sin(yaw) * fwd, p.getY(), fz + Math.cos(yaw) * fwd), yaw);

         for (int i = 0; i < 10; i++) {
            double a = p.getRandom().nextDouble() * Math.PI * 2.0;
            level.addParticle(particle, fx, p.getY() + 0.05, fz, Math.cos(a) * 0.15, 0.1, Math.sin(a) * 0.15);
         }

         for (int i = 0; i < 4; i++) {
            double a = p.getRandom().nextDouble() * Math.PI * 2.0;
            level.addParticle(ParticleTypes.POOF, fx, p.getY() + 0.1, fz, Math.cos(a) * 0.04, 0.01, Math.sin(a) * 0.04);
         }
      }
   }

   public static float bank(Entity e, float partial) {
      MechMotion.State s = STATES.get(e.getId());
      return s == null ? 0.0F : Mth.lerp(partial, s.bankO, s.bank);
   }

   public static float bodyYaw(Entity e, float partial) {
      MechMotion.State s = STATES.get(e.getId());
      if (s != null && s.init) {
         return Mth.rotLerp(partial, s.bodyYawO, s.bodyYaw);
      } else {
         return e instanceof LivingEntity le ? le.yBodyRot : e.getYRot();
      }
   }

   public static MechMotion.Gait apply(Avatar entity, AvatarRenderState state, float partialTicks) {
      MechMotion.State s = STATES.get(entity.getId());
      if (s != null && s.init) {
         float headYaw = Mth.rotLerp(partialTicks, entity.yHeadRotO, entity.getYHeadRot());
         float body = Mth.rotLerp(partialTicks, s.bodyYawO, s.bodyYaw);
         state.bodyRot = body;
         state.yRot = Mth.clamp(Mth.wrapDegrees(headYaw - body), -80.0F, 80.0F);
         return new MechMotion.Gait(
            Mth.lerp(partialTicks, s.walkTimeO, s.walkTime),
            Mth.lerp(partialTicks, s.weightO, s.weight),
            Mth.lerp(partialTicks, s.strafeTimeO, s.strafeTime),
            Mth.lerp(partialTicks, s.strafeWeightO, s.strafeWeight)
         );
      } else {
         return new MechMotion.Gait(0.0F, 0.0F, 0.0F, 0.0F);
      }
   }

   public record Gait(float walkTime, float weight, float strafeTime, float strafeWeight) {
   }

   private static final class State {
      float bodyYaw;
      float bodyYawO;
      float walkTime;
      float walkTimeO;
      float weight;
      float weightO;
      float strafeTime;
      float strafeTimeO;
      float strafeWeight;
      float strafeWeightO;
      float bank;
      float bankO;
      boolean init;
   }
}
