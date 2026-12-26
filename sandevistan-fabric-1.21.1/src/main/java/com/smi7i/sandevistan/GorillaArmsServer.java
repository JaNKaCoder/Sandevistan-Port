package com.smi7i.sandevistan;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class GorillaArmsServer {
   public static final ResourceLocation DAMAGE_ID = ResourceLocation.fromNamespaceAndPath("sandevistan", "gorilla_arms_damage");
   public static final ResourceLocation KNOCKBACK_ID = ResourceLocation.fromNamespaceAndPath("sandevistan", "gorilla_arms_knockback");
   public static final int MAX_CHARGE = 100;
   private static final int CHARGE_PER_HIT = 25;
   private static final int CHARGE_PER_HOLD_TICK = 5;
   private static final int DECAY_DELAY_TICKS = 100;
   private static final int SLAM_VENT_COOLDOWN = 30;
   private static final double SLAM_RADIUS = 4.6;
   private static final double CHAIN_RADIUS = 7.0;
   private static final int CHAIN_MAX_TARGETS = 4;
   private static final Map<UUID, GorillaArmsServer.State> STATES = new HashMap<>();

   private GorillaArmsServer() {
   }

   public static void init() {
      ServerTickEvents.END_SERVER_TICK.register(GorillaArmsServer::tick);
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> STATES.remove(handler.player.getUUID()));
   }

   @Nullable
   public static GorillaVariant getVariant(@Nullable Player player) {
      return player == null ? null : GorillaVariant.fromStack((ItemStack)player.getAttachedOrCreate(ModAttachments.ARMS_IMPLANT));
   }

   public static boolean hasGorillaArms(@Nullable Player player) {
      return getVariant(player) != null;
   }

   public static boolean isCombatReady(@Nullable Player player) {
      return hasGorillaArms(player) && !ModAttachments.hasMech(player) && player.getMainHandItem().isEmpty();
   }

   public static boolean isArmorPiercing(@Nullable Player player) {
      return isCombatReady(player) && getVariant(player) == GorillaVariant.PHYSICAL;
   }

   public static void onChargeState(ServerPlayer player, boolean charging) {
      GorillaArmsServer.State s = STATES.computeIfAbsent(player.getUUID(), k -> new GorillaArmsServer.State());
      if (isCombatReady(player) && !player.isSpectator() && player.isAlive()) {
         s.holdingCharge = charging;
         if (charging) {
            s.lastActivityTick = player.level().getGameTime();
         }
      } else {
         s.holdingCharge = false;
      }
   }

   public static void onSlamRequest(ServerPlayer player, boolean airborne) {
      GorillaVariant variant = getVariant(player);
      if (variant != null && isCombatReady(player) && !player.isSpectator() && player.isAlive()) {
         int charge = ModAttachments.gorillaCharge(player);
         if (charge >= 100) {
            Vec3 look = player.getLookAngle();
            Vec3 impactCenter = airborne ? player.position().add(look.x * 1.4, 0.15, look.z * 1.4) : player.position().add(look.x * 2.0, 0.55, look.z * 2.0);
            if (airborne) {
               player.setDeltaMovement(look.x * 0.65, -0.75, look.z * 0.65);
               player.hurtMarked = true;
               player.fallDistance = 0.0F;
            }

            executePowerSlam(player, variant, impactCenter, null);
            if (airborne) {
               PerkManager.triggerSeismicShockwave(player, (ServerLevel)player.level(), impactCenter);
            }

            PerkManager.addStreetCred(player, 5);
            CyberwareCapacity.onActiveAbilityUse(player, 0.2F);
         }
      }
   }

   public static void onMeleeAttack(ServerPlayer player, Entity target) {
      GorillaVariant variant = getVariant(player);
      if (variant != null && isCombatReady(player)) {
         if (target instanceof LivingEntity living && living.isAlive()) {
            ServerLevel level = (ServerLevel)player.level();
            GorillaArmsServer.State s = STATES.computeIfAbsent(player.getUUID(), k -> new GorillaArmsServer.State());
            long now = level.getGameTime();
            s.lastActivityTick = now;
            int currentCharge = ModAttachments.gorillaCharge(player);
            if (currentCharge >= 100) {
               executePowerSlam(player, variant, living.position().add(0.0, living.getBbHeight() * 0.45, 0.0), living);
            } else {
               if (now >= s.cooldownUntilTick) {
                  int gain = Math.max(1, Math.round(25.0F * PerkManager.gorillaChargeSpeedMult(player)));
                  int next = Math.min(100, currentCharge + gain);
                  player.setAttached(ModAttachments.GORILLA_CHARGE, next);
               }

               double cx = living.getX();
               double cy = living.getY() + living.getBbHeight() * 0.55;
               double cz = living.getZ();
               level.playSound(null, cx, cy, cz, ModSounds.GORILLA_PUNCH, SoundSource.PLAYERS, 0.85F, 0.92F + player.getRandom().nextFloat() * 0.14F);
               switch (variant) {
                  case PHYSICAL:
                     level.sendParticles(ParticleTypes.CRIT, cx, cy, cz, 10, 0.3, 0.3, 0.3, 0.12);
                     level.sendParticles(ParticleTypes.POOF, cx, cy, cz, 4, 0.25, 0.2, 0.25, 0.06);
                     break;
                  case THERMAL:
                     living.igniteForSeconds(4.0F);
                     level.sendParticles(ParticleTypes.FLAME, cx, cy, cz, 10, 0.3, 0.3, 0.3, 0.08);
                     level.sendParticles(ParticleTypes.LAVA, cx, cy, cz, 4, 0.2, 0.2, 0.2, 0.05);
                     level.playSound(null, cx, cy, cz, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.25F, 1.65F);
                     break;
                  case ELECTRIC:
                     living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1, false, true));
                     living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0, false, true));
                     level.sendParticles(ParticleTypes.ELECTRIC_SPARK, cx, cy, cz, 14, 0.35, 0.35, 0.35, 0.16);
                     level.playSound(null, cx, cy, cz, ModSounds.BOOM_ZAP, SoundSource.PLAYERS, 0.5F, 1.35F);
               }
            }
         }
      }
   }

   private static void executePowerSlam(ServerPlayer player, GorillaVariant variant, Vec3 center, @Nullable LivingEntity primaryTarget) {
      ServerLevel level = (ServerLevel)player.level();
      GorillaArmsServer.State s = STATES.computeIfAbsent(player.getUUID(), k -> new GorillaArmsServer.State());
      long now = level.getGameTime();
      s.holdingCharge = false;
      s.lastActivityTick = now;
      s.cooldownUntilTick = now + (SandevistanManager.isActive(player) ? 15 : 30);
      player.setAttached(ModAttachments.GORILLA_CHARGE, 0);
      player.fallDistance = 0.0F;
      level.playSound(null, center.x, center.y, center.z, ModSounds.GORILLA_SLAM, SoundSource.PLAYERS, 1.0F, 0.95F);
      level.playSound(null, center.x, center.y, center.z, (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.45F, 1.35F);
      AABB aoe = new AABB(center, center).inflate(4.6, 2.4, 4.6);
      List<LivingEntity> victims = level.getEntitiesOfClass(
         LivingEntity.class, aoe, e -> e != player && e.isAlive() && !e.isSpectator() && !player.isAlliedTo(e)
      );
      double kbStrength = (variant == GorillaVariant.PHYSICAL ? 1.85 : 1.35) * PerkManager.gorillaKnockbackMult(player);

      for (LivingEntity victim : victims) {
         double dist = victim.position().distanceTo(center);
         if (!(dist > 5.199999999999999)) {
            float falloff = victim == primaryTarget ? 1.0F : (float)Math.max(0.55, 1.0 - dist / 5.6 * 0.45);
            float dmg = variant.slamDamage * falloff;
            if (variant == GorillaVariant.PHYSICAL && victim.getArmorValue() > 0) {
               dmg += victim.getArmorValue() * 0.3F;
            }

            victim.hurt(player.damageSources().playerAttack(player), dmg);
            Vec3 push = victim.position().subtract(player.position());
            double hLen = Math.hypot(push.x, push.z);
            double px = hLen > 1.0E-4 ? push.x / hLen : player.getLookAngle().x;
            double pz = hLen > 1.0E-4 ? push.z / hLen : player.getLookAngle().z;
            victim.setDeltaMovement(
               victim.getDeltaMovement().x * 0.25 + px * kbStrength * falloff,
               Math.max(victim.getDeltaMovement().y, 0.52 * falloff),
               victim.getDeltaMovement().z * 0.25 + pz * kbStrength * falloff
            );
            victim.hurtMarked = true;
            switch (variant) {
               case PHYSICAL:
                  victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1, false, true));
                  break;
               case THERMAL:
                  victim.igniteForSeconds(5.0F);
                  break;
               case ELECTRIC:
                  victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 2, false, true));
                  victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1, false, true));
            }
         }
      }

      List<Integer> chainIds = new ArrayList<>();
      if (variant == GorillaVariant.ELECTRIC) {
         Vec3 chainOrigin = primaryTarget != null ? primaryTarget.position() : center;
         AABB chainBox = new AABB(chainOrigin, chainOrigin).inflate(7.0, 3.5, 7.0);
         List<LivingEntity> candidates = level.getEntitiesOfClass(
            LivingEntity.class, chainBox, e -> e != player && e != primaryTarget && e.isAlive() && !e.isSpectator() && !player.isAlliedTo(e)
         );
         candidates.sort(Comparator.comparingDouble(e -> e.distanceToSqr(chainOrigin)));
         int chained = 0;

         for (LivingEntity target : candidates) {
            if (chained >= 4) {
               break;
            }

            chained++;
            chainIds.add(target.getId());
            target.hurt(player.damageSources().playerAttack(player), 6.5F);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2, false, true));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 1, false, true));
            level.sendParticles(
               ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + target.getBbHeight() * 0.55, target.getZ(), 16, 0.35, 0.4, 0.35, 0.18
            );
         }

         level.playSound(null, center.x, center.y, center.z, ModSounds.BOOM_ZAP, SoundSource.PLAYERS, 0.95F, 1.1F);
      } else if (variant == GorillaVariant.THERMAL) {
         level.sendParticles(ParticleTypes.FLAME, center.x, center.y + 0.3, center.z, 32, 1.2, 0.4, 1.2, 0.14);
         level.sendParticles(ParticleTypes.LAVA, center.x, center.y + 0.3, center.z, 14, 0.9, 0.3, 0.9, 0.1);
         level.playSound(null, center.x, center.y, center.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.9F, 1.15F);
      } else {
         level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y + 0.25, center.z, 3, 0.6, 0.2, 0.6, 0.0);
         level.sendParticles(ParticleTypes.CRIT, center.x, center.y + 0.4, center.z, 24, 1.1, 0.4, 1.1, 0.18);
      }

      GorillaFxPayload fx = new GorillaFxPayload(variant.ordinal(), center.x, center.y, center.z, chainIds);

      for (ServerPlayer viewer : level.players()) {
         if (viewer.distanceToSqr(center) <= 4096.0) {
            ServerPlayNetworking.send(viewer, fx);
         }
      }
   }

   private static void tick(MinecraftServer server) {
      for (ServerPlayer player : server.getPlayerList().getPlayers()) {
         GorillaVariant variant = getVariant(player);
         boolean combat = variant != null && isCombatReady(player);
         double tierMult = combat ? CyberwareUpgradeHelper.statMultiplier((ItemStack)player.getAttachedOrCreate(ModAttachments.ARMS_IMPLANT)) : 1.0;
         setModifier(player.getAttribute(Attributes.ATTACK_DAMAGE), DAMAGE_ID, combat ? variant.damageBonus * tierMult : 0.0, Operation.ADD_VALUE, combat);
         setModifier(
            player.getAttribute(Attributes.ATTACK_KNOCKBACK),
            KNOCKBACK_ID,
            combat ? variant.knockbackBonus * PerkManager.gorillaKnockbackMult(player) : 0.0,
            Operation.ADD_VALUE,
            combat
         );
         int charge = ModAttachments.gorillaCharge(player);
         if (combat && player.isAlive()) {
            GorillaArmsServer.State s = STATES.computeIfAbsent(player.getUUID(), k -> new GorillaArmsServer.State());
            long now = player.level().getGameTime();
            if (s.holdingCharge && now >= s.cooldownUntilTick) {
               s.lastActivityTick = now;
               if (charge < 100) {
                  int baseStep = SandevistanManager.isActive(player) ? 10 : 5;
                  int step = Math.max(1, Math.round(baseStep * PerkManager.gorillaChargeSpeedMult(player)));
                  player.setAttached(ModAttachments.GORILLA_CHARGE, Math.min(100, charge + step));
               }
            } else if (charge > 0 && now - s.lastActivityTick > 100L && now % 4L == 0L) {
               player.setAttached(ModAttachments.GORILLA_CHARGE, Math.max(0, charge - 4));
            }
         } else {
            GorillaArmsServer.State s = STATES.get(player.getUUID());
            if (s != null) {
               s.holdingCharge = false;
            }

            if (charge != 0) {
               player.setAttached(ModAttachments.GORILLA_CHARGE, 0);
            }
         }
      }
   }

   private static void setModifier(AttributeInstance attr, ResourceLocation id, double amount, Operation op, boolean on) {
      if (attr != null) {
         AttributeModifier existing = attr.getModifier(id);
         if (on) {
            if (existing != null && Math.abs(existing.amount() - amount) < 1.0E-5 && existing.operation() == op) {
               return;
            }

            if (existing != null) {
               attr.removeModifier(id);
            }

            attr.addTransientModifier(new AttributeModifier(id, amount, op));
         } else if (existing != null) {
            attr.removeModifier(id);
         }
      }
   }

   private static final class State {
      boolean holdingCharge;
      long lastActivityTick;
      long cooldownUntilTick;
   }
}
