package com.smi7i.sandevistan;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class CyberdeckServer {
   public static final double QUICKHACK_RANGE = 18.5;
   private static final int UPLOAD_COOLDOWN_TICKS = 10;
   private static final Map<UUID, CyberdeckServer.DeckState> PLAYERS = new HashMap<>();
   private static final Map<UUID, CyberdeckServer.HackMark> TARGET_MARKS = new HashMap<>();
   private static final Map<UUID, Long> HACKED_UNTIL = new HashMap<>();
   private static final Set<UUID> CAPRI_EQUIPPED = new HashSet<>();
   private static final Set<UUID> CAPRI_PEAK_OVERLOAD = new HashSet<>();
   private static final Map<UUID, Long> CAPRI_INTERCEPT_CD = new HashMap<>();
   private static final Map<UUID, Long> CAPRI_BUFF_CD = new HashMap<>();
   private static final Map<UUID, Long> CAPRI_LAUGH_CD = new HashMap<>();
   private static final List<CyberdeckServer.OverheatDot> OVERHEAT_DOTS = new ArrayList<>();
   private static final List<CyberdeckServer.ContagionNode> CONTAGIONS = new ArrayList<>();
   private static final List<CyberdeckServer.CyberpsychoMob> PSYCHO_MOBS = new ArrayList<>();

   private CyberdeckServer() {
   }

   public static void init() {
      ServerTickEvents.END_SERVER_TICK.register(CyberdeckServer::tick);
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> {
         UUID id = handler.player.getUUID();
         PLAYERS.remove(id);
         CAPRI_EQUIPPED.remove(id);
         CAPRI_PEAK_OVERLOAD.remove(id);
         CAPRI_INTERCEPT_CD.remove(id);
         CAPRI_BUFF_CD.remove(id);
         CAPRI_LAUGH_CD.remove(id);
      });
   }

   public static boolean hasCapri(@Nullable Player player) {
      return getTier(player) == CyberdeckTier.CAPRI;
   }

   public static void sendCapriVoice(ServerPlayer player, CapriCue cue, boolean spawnHolo) {
      if (player != null && hasCapri(player)) {
         ServerPlayNetworking.send(player, CapriVoicePayload.peripheral(cue, spawnHolo));
      }
   }

   public static void sendCapriVoiceAt(ServerPlayer player, CapriCue cue, double wx, double wy, double wz) {
      if (player != null && hasCapri(player)) {
         ServerPlayNetworking.send(player, CapriVoicePayload.atWorldPos(cue, wx, wy, wz));
      }
   }

   public static boolean tryCapriIntercept(ServerPlayer player, float incomingDamage) {
      if (player != null
         && hasCapri(player)
         && player.isAlive()
         && !player.isSpectator()
         && !player.getAbilities().instabuild
         && !ModAttachments.hasMech(player)) {
         float projectedHp = player.getHealth() - incomingDamage;
         if (projectedHp >= player.getMaxHealth() * 0.2F) {
            return false;
         }

         ServerLevel level = (ServerLevel)player.level();
         long now = level.getGameTime();
         Long cdUntil = CAPRI_INTERCEPT_CD.get(player.getUUID());
         if (cdUntil != null && now < cdUntil) {
            return false;
         }

         CAPRI_INTERCEPT_CD.put(player.getUUID(), now + 1800L);
         float targetHp = Math.min(player.getMaxHealth(), Math.max(player.getHealth() + 8.0F, player.getMaxHealth() * 0.55F));
         player.setHealth(targetHp);
         player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 120, 1, false, true));
         player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 1, false, true));
         double px = player.getX();
         double py = player.getY() + 1.0;
         double pz = player.getZ();
         AABB box = player.getBoundingBox().inflate(6.0);

         for (LivingEntity e : level.getEntitiesOfClass(
            LivingEntity.class, box, ex -> ex != player && ex.isAlive() && !ex.isSpectator() && !player.isAlliedTo(ex)
         )) {
            if (!(e.distanceToSqr(player) > 36.0)) {
               e.hurt(player.damageSources().magic(), 6.0F);
               Vec3 push = e.position().subtract(player.position());
               if (push.lengthSqr() > 1.0E-4) {
                  push = push.normalize();
                  e.setDeltaMovement(e.getDeltaMovement().add(push.x * 0.95, 0.38, push.z * 0.95));
                  e.hurtMarked = true;
               }

               broadcastFx(level, new QuickhackFxPayload(4, 16718908, px, py, pz, e.getX(), e.getY() + e.getBbHeight() * 0.55, e.getZ(), 1.2F));
            }
         }

         level.sendParticles(ParticleTypes.SMOKE, px, py, pz, 26, 0.7, 0.6, 0.7, 0.08);
         level.sendParticles(ParticleTypes.ELECTRIC_SPARK, px, py, pz, 24, 0.7, 0.6, 0.7, 0.16);
         level.playSound(null, px, py, pz, ModSounds.BOOM_ZAP, SoundSource.PLAYERS, 0.95F, 1.3F);
         sendCapriVoice(player, CapriCue.INTERCEPT, true);
         return true;
      } else {
         return false;
      }
   }

   @Nullable
   public static CyberdeckTier getTier(@Nullable Player player) {
      return player == null ? null : CyberdeckTier.fromStack((ItemStack)player.getAttachedOrCreate(ModAttachments.IMPLANT));
   }

   public static boolean hasCyberdeck(@Nullable Player player) {
      return getTier(player) != null;
   }

   public static int maxRam(@Nullable Player player, @Nullable CyberdeckTier tier) {
      return tier == null ? 0 : tier.maxRam + PerkManager.extraMaxRam(player);
   }

   public static boolean isEntityHacked(@Nullable LivingEntity entity) {
      if (entity == null) {
         return false;
      }

      Long until = HACKED_UNTIL.get(entity.getUUID());
      return until != null && entity.level().getGameTime() <= until;
   }

   public static void onSelectQuickhack(ServerPlayer player, int ordinal) {
      QuickhackType q = QuickhackType.byOrdinal(ordinal);
      if (!q.isAvailableFor(getTier(player))) {
         q = QuickhackType.SHORT_CIRCUIT;
      }

      player.setAttached(ModAttachments.SELECTED_QUICKHACK, q.ordinal());
   }

   public static void onUploadRequest(ServerPlayer player, int targetEntityId, int quickhackOrdinal) {
      CyberdeckTier tier = getTier(player);
      if (tier != null && !ModAttachments.hasMech(player) && !player.isSpectator() && player.isAlive()) {
         ServerLevel level = (ServerLevel)player.level();
         if (level.getEntity(targetEntityId) instanceof LivingEntity target && target != player && target.isAlive() && !target.isSpectator()) {
            double maxRange = KiroshiServer.getQuickhackRange(player);
            if (!(player.distanceTo(target) > maxRange + 1.5)) {
               long now = level.getGameTime();
               CyberdeckServer.DeckState st = getOrInitState(player, tier);
               if (now >= st.nextUploadTick) {
                  QuickhackType hack = QuickhackType.byOrdinal(quickhackOrdinal);
                  player.setAttached(ModAttachments.SELECTED_QUICKHACK, hack.ordinal());
                  if (executeQuickhack(player, tier, target, hack, 1.0F)) {
                     int cd = Math.max(4, Math.round(10.0F * PerkManager.quickhackCooldownMult(player)));
                     st.nextUploadTick = now + cd;
                  }
               }
            }
         }
      }
   }

   public static boolean executeQuickhack(ServerPlayer player, CyberdeckTier tier, LivingEntity target, QuickhackType hack, float costMultiplier) {
      if (!hack.isAvailableFor(tier)) {
         return false;
      }

      ServerLevel level = (ServerLevel)player.level();
      CyberdeckServer.DeckState st = getOrInitState(player, tier);
      float cost = hack.ramCost * costMultiplier;
      if (st.ram + 0.001F < cost) {
         if (!PerkManager.has(player, PerkNode.INT_NEURAL_OVERCLOCK)) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.QUICKHACK_FAIL, SoundSource.PLAYERS, 0.65F, 0.85F);
            return false;
         }

         float missing = Math.max(0.1F, cost - st.ram);
         float hpCost = missing * 3.0F;
         if (!(player.getHealth() > hpCost + 0.5F) && !player.getAbilities().instabuild) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.QUICKHACK_FAIL, SoundSource.PLAYERS, 0.65F, 0.85F);
            return false;
         }

         st.ram = 0.0F;
         syncRam(player, st);
         if (!player.getAbilities().instabuild) {
            player.hurt(player.damageSources().magic(), hpCost);
         }

         level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.15, player.getZ(), 16, 0.35, 0.4, 0.35, 0.14);
         PerkManager.sync(player, 3);
         if (tier == CyberdeckTier.CAPRI) {
            long nowTick = level.getGameTime();
            Long buffCd = CAPRI_BUFF_CD.get(player.getUUID());
            if (buffCd == null || nowTick >= buffCd) {
               CAPRI_BUFF_CD.put(player.getUUID(), nowTick + 500L);
               sendCapriVoice(player, CapriCue.BUFF, true);
            }
         }
      } else {
         st.ram = Math.max(0.0F, st.ram - cost);
         syncRam(player, st);
      }

      long markTime = level.getGameTime();
      HACKED_UNTIL.put(target.getUUID(), markTime + 240L);
      PerkManager.addStreetCred(player, 4);
      PerkManager.markCombat(player);
      SandevistanManager.addNeuralLoad(player, hack.neuralLoad * (costMultiplier < 0.9F ? 0.65F : 1.0F));
      CyberwareCapacity.onActiveAbilityUse(player, 0.18F);
      long now = level.getGameTime();
      float dmgMult = tier.combatDamageMult;
      double cx = target.getX();
      double cy = target.getY() + target.getBbHeight() * 0.55;
      double cz = target.getZ();
      switch (hack) {
         case SHORT_CIRCUIT: {
            float scMult = dmgMult * PerkManager.shortCircuitDamageMult(player);
            float dmg = 9.0F * scMult;
            int armor = target.getArmorValue();
            if (armor > 0) {
               dmg += Math.min(9.0F, armor * 0.45F) * scMult;
            }

            String typePath = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).getPath();
            if (typePath.equals("iron_golem") || typePath.equals("copper_golem")) {
               dmg += 12.0F * scMult;
            }

            if (ModAttachments.hasMech(target)) {
               dmg += 14.0F * scMult;
            }

            target.hurt(player.damageSources().magic(), dmg);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, true));
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, cx, cy, cz, 24, 0.4, 0.5, 0.4, 0.18);
            level.playSound(null, cx, cy, cz, ModSounds.BOOM_ZAP, SoundSource.PLAYERS, 0.85F, 1.35F);
            CyberdeckServer.HackMark mark = TARGET_MARKS.computeIfAbsent(target.getUUID(), k -> new CyberdeckServer.HackMark());
            mark.shortCircuitedUntil = now + 130L;
            break;
         }
         case OVERHEAT: {
            float initDmg = 3.5F * dmgMult;
            target.hurt(player.damageSources().inFire(), initDmg);
            target.igniteForSeconds(6.0F);
            level.sendParticles(ParticleTypes.FLAME, cx, cy, cz, 20, 0.35, 0.45, 0.35, 0.08);
            level.sendParticles(ParticleTypes.LAVA, cx, cy, cz, 5, 0.25, 0.25, 0.25, 0.05);
            level.playSound(null, cx, cy, cz, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.75F, 1.25F);
            OVERHEAT_DOTS.add(new CyberdeckServer.OverheatDot(level, target.getUUID(), player.getUUID(), 2.2F * dmgMult, 90));
            CyberdeckServer.HackMark mark = TARGET_MARKS.computeIfAbsent(target.getUUID(), k -> new CyberdeckServer.HackMark());
            mark.overheatedUntil = now + 130L;
            break;
         }
         case CONTAGION:
            target.hurt(player.damageSources().magic(), 3.0F * dmgMult);
            target.addEffect(new MobEffectInstance(MobEffects.POISON, 140, 1, false, true));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 1, false, true));
            level.sendParticles(ParticleTypes.WITCH, cx, cy, cz, 18, 0.4, 0.45, 0.4, 0.08);
            level.playSound(null, cx, cy, cz, SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 0.75F, 1.45F);
            CONTAGIONS.add(new CyberdeckServer.ContagionNode(level, target.getUUID(), player.getUUID(), dmgMult, 2 + PerkManager.extraContagionSpreads(player)));
            break;
         case CYBERPSYCHOSIS:
            level.sendParticles(ParticleTypes.SMOKE, cx, cy, cz, 22, 0.45, 0.5, 0.45, 0.06);
            level.sendParticles(ParticleTypes.CRIT, cx, cy, cz, 14, 0.4, 0.45, 0.4, 0.12);
            level.playSound(null, cx, cy, cz, SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.PLAYERS, 0.65F, 1.55F);
            if (target instanceof Mob mob) {
               mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 240, 0, false, true));
               mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 240, 0, false, true));
               redirectMobAggro(level, mob, player.getUUID());
               PSYCHO_MOBS.removeIf(p -> p.mobId.equals(mob.getUUID()));
               PSYCHO_MOBS.add(new CyberdeckServer.CyberpsychoMob(level, mob.getUUID(), player.getUUID(), 240));
            } else if (target instanceof ServerPlayer victim) {
               SandevistanManager.inflictCyberpsychosis(victim, 240);
               victim.hurt(player.damageSources().magic(), 4.0F * dmgMult);
               level.playSound(null, cx, cy, cz, ModSounds.PSYCHOSIS_START, SoundSource.PLAYERS, 0.85F, 1.05F);
            } else {
               target.hurt(player.damageSources().magic(), 10.0F * dmgMult);
               target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1, false, true));
               target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 1, false, true));
            }
            break;
         case BLACKWALL_GATEWAY:
            boolean wounded = target.getHealth() <= target.getMaxHealth() * 0.5F;
            float bwDmg = (wounded ? 21.0F : 14.0F) * dmgMult;
            target.hurt(player.damageSources().magic(), bwDmg);
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 1, false, true));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2, false, true));
            level.sendParticles(ParticleTypes.SMOKE, cx, cy, cz, 26, 0.45, 0.55, 0.45, 0.08);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, cx, cy, cz, 22, 0.4, 0.5, 0.4, 0.18);
            level.playSound(null, cx, cy, cz, ModSounds.BOOM_ZAP, SoundSource.PLAYERS, 0.95F, 0.78F);
            Vec3 eyePos = player.getEyePosition().add(0.0, -0.15, 0.0);
            broadcastFx(level, new QuickhackFxPayload(4, 16718908, eyePos.x, eyePos.y, eyePos.z, cx, cy, cz, Math.max(0.95F, target.getBbWidth() * 1.15F)));
            CapriRedstoneServer.triggerBlackwallOverload(player, level, new Vec3(cx, cy, cz));
            if (!target.isAlive() || target.getHealth() <= 0.0F) {
               int chained = triggerBlackwallChain(player, level, target, dmgMult);
               if (chained > 0 || wounded) {
                  Long laughCd = CAPRI_LAUGH_CD.get(player.getUUID());
                  if (laughCd == null || now >= laughCd) {
                     CAPRI_LAUGH_CD.put(player.getUUID(), now + 240L);
                     sendCapriVoiceAt(player, CapriCue.LAUGH, cx, target.getY() + target.getBbHeight() + 0.45, cz);
                  }
               }
            }
      }

      level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.QUICKHACK_UPLOAD, SoundSource.PLAYERS, 0.75F, 1.15F);
      level.playSound(null, cx, cy, cz, ModSounds.QUICKHACK_COMPLETE, SoundSource.PLAYERS, 0.7F, 1.25F);
      Vec3 eye = player.getEyePosition().add(0.0, -0.15, 0.0);
      broadcastFx(level, new QuickhackFxPayload(0, hack.color, eye.x, eye.y, eye.z, cx, cy, cz, Math.max(0.75F, target.getBbWidth() * 0.9F)));
      return true;
   }

   public static void drainAllRam(ServerPlayer player) {
      CyberdeckTier tier = getTier(player);
      if (tier != null) {
         CyberdeckServer.DeckState st = getOrInitState(player, tier);
         st.ram = Math.max(Math.min(tier.maxRam, 4.0F), st.ram * 0.55F);
         syncRam(player, st);
         ServerLevel level = (ServerLevel)player.level();
         level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.15, player.getZ(), 26, 0.45, 0.55, 0.45, 0.16);
         level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.QUICKHACK_FAIL, SoundSource.PLAYERS, 0.9F, 0.65F);
         level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.BOOM_ZAP, SoundSource.PLAYERS, 0.7F, 1.45F);
      }
   }

   public static void tickPsychosisGlitch(ServerPlayer player, int ticksLeft) {
      CyberdeckTier tier = getTier(player);
      if (tier != null) {
         CyberdeckServer.DeckState st = getOrInitState(player, tier);
         if (ticksLeft % 20 == 0 && st.ram < tier.maxRam * 0.75F) {
            st.ram = Math.min(tier.maxRam, st.ram + 1.25F);
            syncRam(player, st);
         }

         ServerLevel level = (ServerLevel)player.level();
         if (ticksLeft % 6 == 0) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.05, player.getZ(), 5, 0.38, 0.5, 0.38, 0.12);
         }

         if (ticksLeft % 28 == 0) {
            level.playSound(
               null,
               player.getX(),
               player.getY(),
               player.getZ(),
               ModSounds.BOOM_ZAP,
               SoundSource.PLAYERS,
               0.45F,
               1.35F + player.getRandom().nextFloat() * 0.35F
            );
            level.sendParticles(ParticleTypes.SMOKE, player.getX(), player.getY() + 1.35, player.getZ(), 4, 0.25, 0.25, 0.25, 0.02);
         }
      }
   }

   public static void restoreRam(ServerPlayer player, float amount) {
      CyberdeckTier tier = getTier(player);
      if (tier != null && !(amount <= 0.0F)) {
         CyberdeckServer.DeckState st = getOrInitState(player, tier);
         int cap = maxRam(player, tier);
         float next = Math.min(cap, st.ram + amount);
         if (next > st.ram + 0.001F) {
            st.ram = next;
            syncRam(player, st);
         }
      }
   }

   public static boolean tryConsumeRam(ServerPlayer player, float cost) {
      CyberdeckTier tier = getTier(player);
      if (tier == null) {
         return false;
      }

      if (player.getAbilities().instabuild) {
         return true;
      }

      CyberdeckServer.DeckState st = getOrInitState(player, tier);
      if (st.ram + 0.001F < cost) {
         return false;
      }

      st.ram = Math.max(0.0F, st.ram - cost);
      syncRam(player, st);
      return true;
   }

   public static boolean onMonowireHit(ServerPlayer player, LivingEntity target, MonowireVariant wireVariant, boolean heavy, boolean allowAutoUpload) {
      CyberdeckTier tier = getTier(player);
      if (tier != null && target.isAlive()) {
         ServerLevel level = (ServerLevel)player.level();
         long now = level.getGameTime();
         boolean uploadedAuto = false;
         if (!heavy) {
            restoreRam(player, 1.5F);
         }

         CyberdeckServer.HackMark mark = TARGET_MARKS.get(target.getUUID());
         if (mark != null) {
            if (wireVariant == MonowireVariant.THERMAL && now <= mark.overheatedUntil) {
               mark.overheatedUntil = 0L;
               triggerThermalDetonation(player, tier, target);
            }

            if (wireVariant == MonowireVariant.ELECTRIC && now <= mark.shortCircuitedUntil) {
               mark.shortCircuitedUntil = 0L;
               triggerChainShock(player, tier, target);
            }
         }

         if (heavy && allowAutoUpload && target.isAlive()) {
            QuickhackType selected = QuickhackType.byOrdinal(ModAttachments.selectedQuickhack(player));
            uploadedAuto = executeQuickhack(player, tier, target, selected, 0.5F);
         }

         return uploadedAuto;
      } else {
         return false;
      }
   }

   private static void triggerThermalDetonation(ServerPlayer player, CyberdeckTier tier, LivingEntity primary) {
      ServerLevel level = (ServerLevel)player.level();
      double cx = primary.getX();
      double cy = primary.getY() + primary.getBbHeight() * 0.5;
      double cz = primary.getZ();
      double radius = 4.2;
      float dmg = 11.0F * tier.combatDamageMult;
      AABB box = new AABB(cx - radius, cy - 2.0, cz - radius, cx + radius, cy + 2.5, cz + radius);

      for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != player && e.isAlive() && !e.isSpectator() && !player.isAlliedTo(e))) {
         if (!(v.distanceToSqr(cx, cy, cz) > radius * radius)) {
            v.hurt(player.damageSources().onFire(), v == primary ? dmg : dmg * 0.72F);
            v.igniteForSeconds(5.0F);
            Vec3 push = v.position().subtract(cx, v.getY(), cz);
            if (push.lengthSqr() > 1.0E-4) {
               push = push.normalize();
               v.setDeltaMovement(v.getDeltaMovement().add(push.x * 0.65, 0.3, push.z * 0.65));
               v.hurtMarked = true;
            }
         }
      }

      level.sendParticles(ParticleTypes.EXPLOSION, cx, cy, cz, 2, 0.3, 0.3, 0.3, 0.0);
      level.sendParticles(ParticleTypes.FLAME, cx, cy, cz, 34, 0.85, 0.6, 0.85, 0.16);
      level.sendParticles(ParticleTypes.LAVA, cx, cy, cz, 12, 0.6, 0.4, 0.6, 0.08);
      level.playSound(null, cx, cy, cz, (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.9F, 1.3F);
      broadcastFx(level, new QuickhackFxPayload(2, 16738832, cx, cy, cz, cx, cy, cz, (float)radius));
   }

   private static void triggerChainShock(ServerPlayer player, CyberdeckTier tier, LivingEntity primary) {
      ServerLevel level = (ServerLevel)player.level();
      double cx = primary.getX();
      double cy = primary.getY() + primary.getBbHeight() * 0.55;
      double cz = primary.getZ();
      double radius = 6.0;
      float dmg = 7.5F * tier.combatDamageMult;
      AABB box = new AABB(cx - radius, cy - 3.0, cz - radius, cx + radius, cy + 3.0, cz + radius);
      List<LivingEntity> nearby = level.getEntitiesOfClass(
         LivingEntity.class, box, e -> e != player && e != primary && e.isAlive() && !e.isSpectator() && !player.isAlliedTo(e)
      );
      nearby.sort(Comparator.comparingDouble(e -> e.distanceToSqr(primary)));
      primary.hurt(player.damageSources().magic(), dmg * 0.6F);
      int jumped = 0;

      for (LivingEntity other : nearby) {
         if (jumped >= 3) {
            break;
         }

         if (!(other.distanceToSqr(primary) > radius * radius)) {
            jumped++;
            other.hurt(player.damageSources().magic(), dmg);
            other.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 55, 2, false, true));
            other.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 55, 2, false, true));
            double ox = other.getX();
            double oy = other.getY() + other.getBbHeight() * 0.55;
            double oz = other.getZ();
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, ox, oy, oz, 18, 0.35, 0.4, 0.35, 0.16);
            broadcastFx(level, new QuickhackFxPayload(3, 2943231, cx, cy, cz, ox, oy, oz, 1.0F));
         }
      }

      level.sendParticles(ParticleTypes.ELECTRIC_SPARK, cx, cy, cz, 26, 0.5, 0.5, 0.5, 0.18);
      level.playSound(null, cx, cy, cz, ModSounds.BOOM_ZAP, SoundSource.PLAYERS, 0.95F, 1.5F);
   }

   private static int triggerBlackwallChain(ServerPlayer player, ServerLevel level, LivingEntity origin, float dmgMult) {
      double cx = origin.getX();
      double cy = origin.getY() + origin.getBbHeight() * 0.55;
      double cz = origin.getZ();
      double radius = 8.5;
      AABB box = new AABB(cx - radius, cy - 3.5, cz - radius, cx + radius, cy + 3.5, cz + radius);
      List<LivingEntity> victims = level.getEntitiesOfClass(
         LivingEntity.class, box, e -> e != player && e != origin && e.isAlive() && !e.isSpectator() && !player.isAlliedTo(e)
      );
      victims.sort(Comparator.comparingDouble(e -> e.distanceToSqr(origin)));
      int jumped = 0;

      for (LivingEntity next : victims) {
         if (jumped >= 2) {
            break;
         }

         if (!(next.distanceToSqr(origin) > radius * radius)) {
            jumped++;
            HACKED_UNTIL.put(next.getUUID(), level.getGameTime() + 240L);
            float chainDmg = 13.0F * dmgMult;
            next.hurt(player.damageSources().magic(), chainDmg);
            next.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 1, false, true));
            next.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2, false, true));
            double nx = next.getX();
            double ny = next.getY() + next.getBbHeight() * 0.55;
            double nz = next.getZ();
            level.sendParticles(ParticleTypes.SMOKE, nx, ny, nz, 18, 0.4, 0.45, 0.4, 0.06);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, nx, ny, nz, 18, 0.35, 0.4, 0.35, 0.16);
            broadcastFx(level, new QuickhackFxPayload(4, 16718908, cx, cy, cz, nx, ny, nz, 1.05F));
         }
      }

      return jumped;
   }

   private static void tick(MinecraftServer server) {
      for (ServerPlayer player : server.getPlayerList().getPlayers()) {
         CyberdeckTier tier = getTier(player);
         UUID pid = player.getUUID();
         boolean isCapri = tier == CyberdeckTier.CAPRI;
         if (isCapri) {
            boolean justEquipped = CAPRI_EQUIPPED.add(pid);
            long nowTick = player.level().getGameTime();
            boolean peakOverload = CyberwareCapacity.totalLoad(player) >= 90;
            if (justEquipped) {
               if (peakOverload) {
                  CAPRI_PEAK_OVERLOAD.add(pid);
               }

               CAPRI_BUFF_CD.put(pid, nowTick + 200L);
               CapriCue intro = player.getRandom().nextBoolean() ? CapriCue.INTRO : CapriCue.INTRO_ALT;
               sendCapriVoice(player, intro, true);
            } else if (peakOverload) {
               if (CAPRI_PEAK_OVERLOAD.add(pid)) {
                  Long buffCd = CAPRI_BUFF_CD.get(pid);
                  if (buffCd == null || nowTick >= buffCd) {
                     CAPRI_BUFF_CD.put(pid, nowTick + 1200L);
                     sendCapriVoice(player, CapriCue.BUFF, true);
                  }
               }
            } else {
               CAPRI_PEAK_OVERLOAD.remove(pid);
            }

            if (player.isAlive() && player.getHealth() < player.getMaxHealth() * 0.2F) {
               tryCapriIntercept(player, 0.0F);
            }
         } else {
            CAPRI_EQUIPPED.remove(pid);
            CAPRI_PEAK_OVERLOAD.remove(pid);
         }

         if (tier == null) {
            PLAYERS.remove(pid);
         } else {
            CyberdeckServer.DeckState st = getOrInitState(player, tier);
            if (!SandevistanManager.isInPsychosis(player)) {
               int cap = maxRam(player, tier);
               if (st.ram > cap) {
                  st.ram = cap;
                  syncRam(player, st);
               } else if (st.ram < cap) {
                  float attuneRamMult = 1.0F;

                  for (ImplantSlot.Kind k : ImplantSlot.Kind.values()) {
                     ItemStack eq = CyberwareCapacity.getSlotItem(player, k);
                     if (CyberwareAttunement.of(eq) == CyberwareAttunement.INTELLIGENCE) {
                        attuneRamMult += CyberwareAttunement.INTELLIGENCE.currentBonus(player) / 100.0F;
                     }
                  }

                  float step = tier.ramRegenPerSec
                     * KiroshiServer.getRamRegenMultiplier(player)
                     * PerkManager.ramRegenMultiplier(player)
                     * attuneRamMult
                     / 20.0F;
                  st.ram = Math.min(cap, st.ram + step);
                  if (st.ram >= cap || Math.abs(st.ram - st.lastSyncedRam) >= 0.08F) {
                     syncRam(player, st);
                  }
               }
            }
         }
      }

      Iterator<CyberdeckServer.OverheatDot> it = OVERHEAT_DOTS.iterator();

      while (it.hasNext()) {
         CyberdeckServer.OverheatDot dot = it.next();
         dot.ticksLeft--;
         if (dot.ticksLeft <= 0) {
            it.remove();
         } else if (--dot.interval <= 0) {
            dot.interval = 15;
            if (dot.level.getEntity(dot.targetId) instanceof LivingEntity target && target.isAlive()) {
               ServerPlayer caster = server.getPlayerList().getPlayer(dot.casterId);
               DamageSource src = caster != null ? dot.level.damageSources().onFire() : dot.level.damageSources().inFire();
               target.hurt(src, dot.tickDamage);
               target.igniteForSeconds(2.0F);
               dot.level.sendParticles(ParticleTypes.FLAME, target.getX(), target.getY() + target.getBbHeight() * 0.55, target.getZ(), 8, 0.3, 0.35, 0.3, 0.05);
            } else {
               it.remove();
            }
         }
      }

      Iterator<CyberdeckServer.ContagionNode> contagionIt = CONTAGIONS.iterator();

      while (contagionIt.hasNext()) {
         CyberdeckServer.ContagionNode node = contagionIt.next();
         if (--node.spreadCooldown <= 0) {
            if (node.level.getEntity(node.targetId) instanceof LivingEntity source && source.isAlive()) {
               ServerPlayer caster = server.getPlayerList().getPlayer(node.casterId);
               AABB box = source.getBoundingBox().inflate(5.0);
               List<LivingEntity> neighbors = node.level
                  .getEntitiesOfClass(
                     LivingEntity.class,
                     box,
                     e -> e != source
                        && e != caster
                        && e.isAlive()
                        && !e.isSpectator()
                        && (caster == null || !caster.isAlliedTo(e))
                        && !e.hasEffect(MobEffects.POISON)
                  );
               int spreadCount = 0;

               for (LivingEntity other : neighbors) {
                  if (spreadCount >= 3) {
                     break;
                  }

                  if (!(other.distanceToSqr(source) > 25.0)) {
                     spreadCount++;
                     other.hurt(node.level.damageSources().magic(), 2.0F * node.damageMult);
                     other.addEffect(new MobEffectInstance(MobEffects.POISON, 110, 0, false, true));
                     other.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 0, false, true));
                     node.level
                        .sendParticles(ParticleTypes.WITCH, other.getX(), other.getY() + other.getBbHeight() * 0.55, other.getZ(), 12, 0.35, 0.4, 0.35, 0.06);
                     broadcastFx(
                        node.level,
                        new QuickhackFxPayload(
                           1,
                           QuickhackType.CONTAGION.color,
                           source.getX(),
                           source.getY() + source.getBbHeight() * 0.55,
                           source.getZ(),
                           other.getX(),
                           other.getY() + other.getBbHeight() * 0.55,
                           other.getZ(),
                           0.7F
                        )
                     );
                  }
               }

               node.spreadsLeft--;
               if (node.spreadsLeft <= 0) {
                  contagionIt.remove();
               } else {
                  node.spreadCooldown = 24;
               }
            } else {
               contagionIt.remove();
            }
         }
      }

      Iterator<CyberdeckServer.CyberpsychoMob> psychoIt = PSYCHO_MOBS.iterator();

      while (psychoIt.hasNext()) {
         CyberdeckServer.CyberpsychoMob pm = psychoIt.next();
         pm.ticksLeft--;
         if (!(pm.level.getEntity(pm.mobId) instanceof Mob mob && mob.isAlive() && pm.ticksLeft > 0)) {
            psychoIt.remove();
         } else if (pm.ticksLeft % 10 == 0) {
            LivingEntity cur = mob.getTarget();
            if (cur == null || !cur.isAlive() || cur.getUUID().equals(pm.casterId)) {
               redirectMobAggro(pm.level, mob, pm.casterId);
            }

            pm.level.sendParticles(ParticleTypes.SMOKE, mob.getX(), mob.getY() + mob.getBbHeight() + 0.15, mob.getZ(), 2, 0.2, 0.1, 0.2, 0.01);
         }
      }

      if (server.getTickCount() % 100 == 0 && !TARGET_MARKS.isEmpty()) {
         long gameTime = server.overworld().getGameTime();
         TARGET_MARKS.values().removeIf(m -> m.overheatedUntil < gameTime && m.shortCircuitedUntil < gameTime);
      }
   }

   private static void redirectMobAggro(ServerLevel level, Mob mob, UUID casterId) {
      AABB area = mob.getBoundingBox().inflate(16.0);
      List<Mob> others = level.getEntitiesOfClass(
         Mob.class, area, other -> other != mob && other.isAlive() && !other.isSpectator() && (other instanceof Enemy || other.getTarget() != null)
      );
      if (others.isEmpty()) {
         others = level.getEntitiesOfClass(Mob.class, area, other -> other != mob && other.isAlive() && !other.isSpectator());
      }

      if (!others.isEmpty()) {
         others.sort(Comparator.comparingDouble(other -> other.distanceToSqr(mob)));
         Mob victim = others.get(0);
         mob.setTarget(victim);
         mob.setLastHurtByMob(victim);
         if (victim.getTarget() == null || victim.getTarget().getUUID().equals(casterId)) {
            victim.setTarget(mob);
         }
      }
   }

   private static CyberdeckServer.DeckState getOrInitState(ServerPlayer player, CyberdeckTier tier) {
      CyberdeckServer.DeckState st = PLAYERS.computeIfAbsent(player.getUUID(), k -> new CyberdeckServer.DeckState());
      if (st.ram < 0.0F) {
         float existing = ModAttachments.cyberdeckRam(player);
         st.ram = existing < 0.0F ? tier.maxRam : Mth.clamp(existing, 0.0F, tier.maxRam);
         syncRam(player, st);
      }

      return st;
   }

   private static void syncRam(ServerPlayer player, CyberdeckServer.DeckState st) {
      st.lastSyncedRam = st.ram;
      player.setAttached(ModAttachments.CYBERDECK_RAM, st.ram);
   }

   public static void broadcastFx(ServerLevel level, QuickhackFxPayload fx) {
      for (ServerPlayer viewer : level.players()) {
         if (viewer.distanceToSqr(fx.x1(), fx.y1(), fx.z1()) <= 4096.0) {
            ServerPlayNetworking.send(viewer, fx);
         }
      }
   }

   private static final class ContagionNode {
      final ServerLevel level;
      final UUID targetId;
      final UUID casterId;
      final float damageMult;
      int spreadCooldown;
      int spreadsLeft;

      ContagionNode(ServerLevel level, UUID targetId, UUID casterId, float damageMult, int spreadsLeft) {
         this.level = level;
         this.targetId = targetId;
         this.casterId = casterId;
         this.damageMult = damageMult;
         this.spreadCooldown = 12;
         this.spreadsLeft = spreadsLeft;
      }
   }

   private static final class CyberpsychoMob {
      final ServerLevel level;
      final UUID mobId;
      final UUID casterId;
      int ticksLeft;

      CyberpsychoMob(ServerLevel level, UUID mobId, UUID casterId, int ticksLeft) {
         this.level = level;
         this.mobId = mobId;
         this.casterId = casterId;
         this.ticksLeft = ticksLeft;
      }
   }

   private static final class DeckState {
      float ram = -1.0F;
      float lastSyncedRam = -1.0F;
      long nextUploadTick = 0L;
   }

   private static final class HackMark {
      long overheatedUntil;
      long shortCircuitedUntil;
   }

   private static final class OverheatDot {
      final ServerLevel level;
      final UUID targetId;
      final UUID casterId;
      final float tickDamage;
      int ticksLeft;
      int interval;

      OverheatDot(ServerLevel level, UUID targetId, UUID casterId, float tickDamage, int ticksLeft) {
         this.level = level;
         this.targetId = targetId;
         this.casterId = casterId;
         this.tickDamage = tickDamage;
         this.ticksLeft = ticksLeft;
         this.interval = 15;
      }
   }
}
