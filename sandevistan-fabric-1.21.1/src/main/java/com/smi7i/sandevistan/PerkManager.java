package com.smi7i.sandevistan;

import com.smi7i.sandevistan.mob.ArasakaOperativeEntity;
import com.smi7i.sandevistan.mob.CyberpsychoEntity;
import com.smi7i.sandevistan.mob.MaelstromGangerEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AfterDeath;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.After;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class PerkManager {
   public static final int XP_LEVELS_PER_POINT = 5;
   private static final int ACROBAT_DASH_COOLDOWN_TICKS = 80;
   private static final int OUT_OF_COMBAT_TICKS = 160;
   private static final int EDGERUNNER_FURY_DURATION = 120;
   private static final int DASH_SPEED_DURATION = 60;
   private static final int DASH_MITIGATION_DURATION = 30;
   private static final ResourceLocation BODY_MINING_SPEED_ID = Sandevistan.id("perk_body_mining_speed");
   private static final ResourceLocation BODY_MELEE_DMG_ID = Sandevistan.id("perk_body_melee_dmg");
   private static final ResourceLocation BODY_MAX_HP_ID = Sandevistan.id("perk_body_max_hp");
   private static final ResourceLocation BODY_POISE_ID = Sandevistan.id("perk_body_poise");
   private static final ResourceLocation REFLEX_MOVE_SPEED_ID = Sandevistan.id("perk_reflex_move_speed");
   private static final ResourceLocation REFLEX_STEP_HEIGHT_ID = Sandevistan.id("perk_reflex_step_height");
   private static final ResourceLocation REFLEX_SAFE_FALL_ID = Sandevistan.id("perk_reflex_safe_fall");
   private static final ResourceLocation REFLEX_DASH_SPEED_ID = Sandevistan.id("perk_reflex_dash_speed");
   private static final ResourceLocation COOL_SNEAK_SPEED_ID = Sandevistan.id("perk_cool_sneak_speed");
   private static final Map<UUID, PerkManager.RuntimeState> STATES = new HashMap<>();

   private PerkManager() {
   }

   public static void init() {
      ServerTickEvents.END_SERVER_TICK.register(PerkManager::tick);
      ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, server) -> sync(handler.player, 0));
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> STATES.remove(handler.player.getUUID()));
      ServerLivingEntityEvents.AFTER_DEATH.register((AfterDeath)(entity, source) -> {
         if (source.getEntity() instanceof ServerPlayer killer && entity != killer) {
            onEntityKilled(killer, entity);
         }
      });
      PlayerBlockBreakEvents.AFTER.register((After)(world, player, pos, state, blockEntity) -> {
         if (world instanceof ServerLevel level && player instanceof ServerPlayer sp) {
            if (has(sp, PerkNode.TECH_GEOLOGIST)) {
               if (isOreBlock(state.getBlock())) {
                  sp.giveExperiencePoints(2);
                  if (sp.getRandom().nextFloat() < 0.25F) {
                     for (ItemStack drop : Block.getDrops(state, level, pos, blockEntity, sp, sp.getMainHandItem())) {
                        if (!drop.isEmpty()) {
                           level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, drop.copyWithCount(1)));
                           break;
                        }
                     }

                     level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.25, 0.25, 0.25, 0.04);
                  }
               }
            }
         }
      });
   }

   private static boolean isOreBlock(Block block) {
      String path = BuiltInRegistries.BLOCK.getKey(block).getPath();
      return path.endsWith("_ore") || block == Blocks.ANCIENT_DEBRIS;
   }

   public static PerkData get(@Nullable Player player) {
      return player == null ? PerkData.EMPTY : (PerkData)player.getAttachedOrCreate(ModAttachments.PERKS);
   }

   public static int rank(@Nullable Player player, PerkNode node) {
      return get(player).rankOf(node);
   }

   public static boolean has(@Nullable Player player, PerkNode node) {
      return rank(player, node) > 0;
   }

   public static void sync(ServerPlayer player, int eventKind) {
      ServerPlayNetworking.send(player, new PerkSyncPayload(get(player), eventKind));
   }

   public static void onAction(ServerPlayer player, PerkActionPayload payload) {
      PerkData current = get(player);
      switch (payload.action()) {
         case 0:
            PerkNode node = PerkNode.byId(payload.nodeId());
            if (node == null || !current.canUpgrade(node)) {
               sync(player, 0);
               return;
            }

            PerkData next = current.withUpgrade(node);
            player.setAttached(ModAttachments.PERKS, next);
            player.level()
               .playSound(
                  null,
                  player.getX(),
                  player.getY(),
                  player.getZ(),
                  node.kind == PerkNode.Kind.ULTIMATE ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.EXPERIENCE_ORB_PICKUP,
                  SoundSource.PLAYERS,
                  0.65F,
                  node.kind == PerkNode.Kind.ULTIMATE ? 1.15F : 1.45F
               );
            sync(player, 0);
            break;
         case 1:
            if (!player.getAbilities().instabuild && player.experienceLevel < 5) {
               player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.QUICKHACK_FAIL, SoundSource.PLAYERS, 0.55F, 0.85F);
               sync(player, 0);
               return;
            }

            if (!player.getAbilities().instabuild) {
               player.giveExperienceLevels(-5);
            }

            PerkData nextPoints = current.withAddedPerkPoints(1);
            player.setAttached(ModAttachments.PERKS, nextPoints);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.45F);
            sync(player, 0);
            break;
         case 2:
            if (current.totalSpentPoints() <= 0) {
               sync(player, 0);
               return;
            }

            PerkData nextRespec = current.withRespec();
            player.setAttached(ModAttachments.PERKS, nextRespec);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.75F, 0.9F);
            sync(player, 0);
            break;
         default:
            sync(player, 0);
      }
   }

   public static void onAcrobatAirDash(ServerPlayer player) {
      if (has(player, PerkNode.REFLEX_ACROBAT)
         && !player.onGround()
         && !player.isPassenger()
         && !player.isSpectator()
         && !player.getAbilities().flying
         && !ModAttachments.hasMech(player)) {
         long now = player.level().getGameTime();
         PerkManager.RuntimeState st = STATES.computeIfAbsent(player.getUUID(), k -> new PerkManager.RuntimeState());
         if (now >= st.acrobatDashCooldownUntil) {
            st.acrobatDashCooldownUntil = now + 80L;
            onDashTriggered(player);
            Vec3 look = player.getLookAngle();
            Vec3 horiz = new Vec3(look.x, 0.0, look.z);
            if (horiz.lengthSqr() < 1.0E-4) {
               horiz = look;
            }

            horiz = horiz.normalize();
            player.setDeltaMovement(horiz.x * 0.92, 0.36, horiz.z * 0.92);
            player.hurtMarked = true;
            player.fallDistance = 0.0F;
            ServerLevel level = (ServerLevel)player.level();
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BREEZE_SLIDE, SoundSource.PLAYERS, 0.75F, 1.45F);
            level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.4, player.getZ(), 10, 0.25, 0.15, 0.25, 0.06);
         }
      }
   }

   public static int reputation(@Nullable Player player) {
      return get(player).reputation();
   }

   public static int requiredReputationForTier(CyberwareTier targetTier) {
      return switch (targetTier) {
         case TIER_1, TIER_2 -> 0;
         case TIER_3 -> 20;
         case TIER_4 -> 50;
         case TIER_5, TIER_5_PLUS, TIER_5_PLUS_PLUS -> 80;
      };
   }

   public static int reputationUpgradeDiscount(@Nullable Player player) {
      int rep = reputation(player);
      if (rep >= 80) {
         return 2;
      } else {
         return rep >= 50 ? 1 : 0;
      }
   }

   public static void addReputation(ServerPlayer player, int amount) {
      if (amount > 0) {
         PerkData before = get(player);
         PerkData after = before.withAddedReputation(amount);
         if (after.reputation() != before.reputation()) {
            player.setAttached(ModAttachments.PERKS, after);
            sync(player, 0);
         }
      }
   }

   public static void setReputation(ServerPlayer player, int value) {
      PerkData after = get(player).withReputation(value);
      player.setAttached(ModAttachments.PERKS, after);
      sync(player, 0);
   }

   public static void onStructureChestLooted(ServerPlayer player, ResourceKey<LootTable> tableKey) {
      String path = tableKey.location().getPath();
      int repGain;
      int credGain;
      if (path.contains("ancient_city") || path.contains("end_city") || path.contains("trial_chambers")) {
         repGain = 10;
         credGain = 25;
      } else if (!path.contains("bastion")
         && !path.contains("stronghold")
         && !path.contains("mansion")
         && !path.contains("outpost")
         && !path.contains("underwater_ruin")
         && !path.contains("buried_treasure")
         && !path.contains("nether_bridge")) {
         repGain = 4;
         credGain = 10;
      } else {
         repGain = 6;
         credGain = 15;
      }

      addReputation(player, repGain);
      addStreetCred(player, credGain);
   }

   public static void addStreetCred(ServerPlayer player, int amount) {
      if (amount > 0) {
         PerkData before = get(player);
         int oldLvl = before.streetCredLevel();
         PerkData after = before.withAddedCred(amount);
         player.setAttached(ModAttachments.PERKS, after);
         if (after.streetCredLevel() > oldLvl) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.75F, 1.35F);
            sync(player, 1);
         } else {
            sync(player, 0);
         }
      }
   }

   public static boolean hasAnyEquippedImplant(Player player) {
      for (ImplantSlot.Kind k : ImplantSlot.Kind.values()) {
         if (!CyberwareCapacity.getSlotItem(player, k).isEmpty()) {
            return true;
         }
      }

      return false;
   }

   public static void markCombat(ServerPlayer player) {
      STATES.computeIfAbsent(player.getUUID(), k -> new PerkManager.RuntimeState()).lastCombatTick = player.level().getGameTime();
   }

   public static boolean isOutOfCombat(ServerPlayer player) {
      PerkManager.RuntimeState st = STATES.get(player.getUUID());
      return st == null ? true : player.level().getGameTime() - st.lastCombatTick >= 160L;
   }

   public static void onDashTriggered(ServerPlayer player) {
      markCombat(player);
      long now = player.level().getGameTime();
      PerkManager.RuntimeState st = STATES.computeIfAbsent(player.getUUID(), k -> new PerkManager.RuntimeState());
      if (has(player, PerkNode.REFLEX_DASH_SPEED)) {
         st.dashSpeedUntil = Math.max(st.dashSpeedUntil, now + 60L);
      }

      if (has(player, PerkNode.REFLEX_DASH_MITIGATION)) {
         st.dashMitigationUntil = Math.max(st.dashMitigationUntil, now + 30L);
      }

      if (hasAnyEquippedImplant(player)) {
         addStreetCred(player, 2);
      }
   }

   private static void onEntityKilled(ServerPlayer killer, LivingEntity victim) {
      markCombat(killer);
      if (victim instanceof CyberpsychoEntity) {
         PerkData next = get(killer).withAddedPerkPoints(1).withAddedReputation(15);
         killer.setAttached(ModAttachments.PERKS, next);
         killer.level().playSound(null, killer.getX(), killer.getY(), killer.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.85F, 1.35F);
         sync(killer, 1);
         addStreetCred(killer, 45);
      } else if (victim instanceof ArasakaOperativeEntity) {
         addReputation(killer, 5);
         addStreetCred(killer, 25);
      } else if (victim instanceof MaelstromGangerEntity) {
         addReputation(killer, 2);
         addStreetCred(killer, 15);
      } else if (victim.getMaxHealth() >= 80.0F) {
         PerkData next = get(killer).withAddedPerkPoints(1).withAddedReputation(15);
         killer.setAttached(ModAttachments.PERKS, next);
         killer.level().playSound(null, killer.getX(), killer.getY(), killer.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.85F, 1.35F);
         sync(killer, 1);
      } else if (victim instanceof Enemy) {
         int repGain = computeMobReputation(victim);
         addReputation(killer, repGain);
         if (hasAnyEquippedImplant(killer) || victim instanceof Raider || victim.getMaxHealth() >= 30.0F) {
            addStreetCred(killer, !(victim instanceof Raider) && !(victim.getMaxHealth() >= 30.0F) ? 15 : 22);
         }
      } else if (hasAnyEquippedImplant(killer) && victim.getMaxHealth() >= 20.0F) {
         addStreetCred(killer, 8);
      }

      if (has(killer, PerkNode.REFLEX_ADRENALINE_RUSH)) {
         killer.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 1, false, true));
         killer.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 100, 0, false, true));
         SandevistanManager.reduceCooldownPct(killer, 0.15F);
      }

      if (has(killer, PerkNode.COOL_BOUNTY_HUNTER) && victim instanceof Enemy && killer.getRandom().nextFloat() < 0.08F) {
         ItemStack head = headDropFor(victim);
         if (!head.isEmpty()) {
            killer.level().addFreshEntity(new ItemEntity(killer.level(), victim.getX(), victim.getY() + 0.5, victim.getZ(), head));
         }
      }

      if (has(killer, PerkNode.INT_RAM_SIPHON) && CyberdeckServer.isEntityHacked(victim)) {
         CyberdeckServer.restoreRam(killer, 1.0F);
         ((ServerLevel)killer.level())
            .sendParticles(ParticleTypes.ELECTRIC_SPARK, victim.getX(), victim.getY() + victim.getBbHeight() * 0.6, victim.getZ(), 8, 0.25, 0.25, 0.25, 0.08);
      }

      if (has(killer, PerkNode.COOL_ASSASSIN_PROTOCOL)) {
         killer.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, 1, false, true));
         PlsServer.reduceCooldown(killer, 60);
      }

      if (has(killer, PerkNode.TECH_EDGERUNNER) && killer.getRandom().nextFloat() < 0.25F) {
         PerkManager.RuntimeState st = STATES.computeIfAbsent(killer.getUUID(), k -> new PerkManager.RuntimeState());
         st.furyTicks = 120;
         killer.setAttached(ModAttachments.EDGERUNNER_FURY_TICKS, st.furyTicks);
         killer.level().playSound(null, killer.getX(), killer.getY(), killer.getZ(), ModSounds.PSYCHOSIS_START, SoundSource.PLAYERS, 0.45F, 1.45F);
         sync(killer, 4);
      }
   }

   private static int computeMobReputation(LivingEntity victim) {
      String id = BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()).getPath();
      if (!id.equals("ravager") && !id.equals("evoker") && !id.equals("piglin_brute") && !id.equals("elder_guardian")) {
         return !(victim instanceof Raider)
               && !(victim.getMaxHealth() >= 30.0F)
               && !id.equals("enderman")
               && !id.equals("blaze")
               && !id.equals("wither_skeleton")
               && !id.equals("guardian")
               && !id.equals("breeze")
               && !id.equals("shulker")
            ? 1
            : 3;
      } else {
         return 5;
      }
   }

   private static ItemStack headDropFor(LivingEntity victim) {
      String type = victim.getType().toString();
      if (type.contains("creeper")) {
         return new ItemStack(Items.CREEPER_HEAD);
      } else if (type.contains("wither_skeleton")) {
         return new ItemStack(Items.WITHER_SKELETON_SKULL);
      } else if (type.contains("skeleton")) {
         return new ItemStack(Items.SKELETON_SKULL);
      } else if (type.contains("zombie")) {
         return new ItemStack(Items.ZOMBIE_HEAD);
      } else {
         return type.contains("piglin") ? new ItemStack(Items.PIGLIN_HEAD) : ItemStack.EMPTY;
      }
   }

   public static float hungerExhaustionMult(@Nullable Player player) {
      return has(player, PerkNode.BODY_IRON_GRIP) ? 0.75F : 1.0F;
   }

   public static boolean hasHeavyHand(@Nullable Player player) {
      return has(player, PerkNode.BODY_HEAVY_HAND);
   }

   public static boolean hasLeadStomach(@Nullable Player player) {
      return has(player, PerkNode.BODY_LEAD_STOMACH);
   }

   public static boolean hasHardenedFrame(@Nullable Player player) {
      return has(player, PerkNode.BODY_HARDENED_FRAME);
   }

   public static double skinArmorMultiplier(@Nullable Player player) {
      int r = rank(player, PerkNode.BODY_TITANIUM);
      return r >= 2 ? 1.25 : (r == 1 ? 1.15 : 1.0);
   }

   public static float gorillaChargeSpeedMult(@Nullable Player player) {
      float mult = 1.0F + 0.15F * rank(player, PerkNode.BODY_HYDRAULICS);
      if (has(player, PerkNode.TECH_FAST_CAPACITOR)) {
         mult += 0.35F;
      }

      return mult;
   }

   public static float gorillaKnockbackMult(@Nullable Player player) {
      float mult = 1.0F;
      if (has(player, PerkNode.BODY_KNOCKBACK)) {
         mult += 0.2F;
      }

      if (hasHeavyHand(player)) {
         mult += 0.15F;
      }

      return mult;
   }

   public static void triggerSeismicShockwave(ServerPlayer player, ServerLevel level, Vec3 center) {
      if (has(player, PerkNode.BODY_SEISMIC_SLAM)) {
         double radius = 5.0;
         AABB box = new AABB(center.x - radius, center.y - 2.0, center.z - radius, center.x + radius, center.y + 3.0, center.z + radius);

         for (LivingEntity e : level.getEntitiesOfClass(
            LivingEntity.class, box, ex -> ex != player && ex.isAlive() && !ex.isSpectator() && !player.isAlliedTo(ex)
         )) {
            if (!(e.distanceToSqr(center) > radius * radius)) {
               Vec3 away = e.position().subtract(center);
               Vec3 horiz = new Vec3(away.x, 0.0, away.z);
               if (horiz.lengthSqr() > 1.0E-4) {
                  horiz = horiz.normalize();
               }

               e.setDeltaMovement(e.getDeltaMovement().add(horiz.x * 0.55, 0.62, horiz.z * 0.55));
               e.hurtMarked = true;
               e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2, false, true));
               e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1, false, true));
            }
         }

         level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y + 0.2, center.z, 3, 0.8, 0.2, 0.8, 0.0);
         level.sendParticles(ParticleTypes.CLOUD, center.x, center.y + 0.2, center.z, 22, 1.8, 0.25, 1.8, 0.08);
         level.playSound(null, center.x, center.y, center.z, (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.85F, 0.72F);
      }
   }

   public static boolean hasHawkeye(@Nullable Player player) {
      return has(player, PerkNode.REFLEX_HAWKEYE);
   }

   public static boolean hasAcrobatFallNegate(@Nullable Player player) {
      return has(player, PerkNode.REFLEX_ACROBAT);
   }

   public static float catGraceFallDamageMult(@Nullable Player player) {
      int r = rank(player, PerkNode.REFLEX_CAT_GRACE);
      return r >= 2 ? 0.25F : (r == 1 ? 0.6F : 1.0F);
   }

   public static boolean hasCatGraceShiftNegate(@Nullable Player player) {
      return rank(player, PerkNode.REFLEX_CAT_GRACE) >= 2;
   }

   public static int fortifiedAnklesChargeTicks(@Nullable Player player) {
      int r = rank(player, PerkNode.REFLEX_CAT_GRACE);
      return r >= 2 ? 12 : (r == 1 ? 16 : 20);
   }

   public static float catGraceAnklesRiskMult(@Nullable Player player) {
      int r = rank(player, PerkNode.REFLEX_CAT_GRACE);
      return r >= 2 ? 0.5F : (r == 1 ? 0.75F : 1.0F);
   }

   public static float bladeCritChance(@Nullable Player player) {
      return 0.1F * rank(player, PerkNode.REFLEX_SAMURAI);
   }

   public static int extraSandevistanTicks(@Nullable Player player) {
      return 20 * rank(player, PerkNode.REFLEX_SAMURAI);
   }

   public static boolean isDashMitigationActive(ServerPlayer player) {
      PerkManager.RuntimeState st = STATES.get(player.getUUID());
      return st != null && player.level().getGameTime() < st.dashMitigationUntil;
   }

   public static float oreXpMultiplier(@Nullable Player player) {
      return has(player, PerkNode.TECH_GEOLOGIST) ? 1.3F : 1.0F;
   }

   public static float anvilCostMultiplier(@Nullable Player player) {
      return has(player, PerkNode.TECH_THRIFTY_ENGINEER) ? 0.65F : 1.0F;
   }

   public static boolean hasToolDurabilitySave(@Nullable Player player) {
      return has(player, PerkNode.TECH_THRIFTY_ENGINEER);
   }

   public static float explosionPowerMult(@Nullable Player player) {
      return has(player, PerkNode.TECH_PYROMANIA) ? 1.25F : 1.0F;
   }

   public static int plsMaxCharges(@Nullable Player player) {
      int charges = 1;
      if (has(player, PerkNode.TECH_PYROMANIA)) {
         charges++;
      }

      if (has(player, PerkNode.TECH_DOUBLE_CHARGE)) {
         charges++;
      }

      return charges;
   }

   public static int extraCapacityLimit(@Nullable Player player) {
      int extra = 10 * rank(player, PerkNode.TECH_NEURAL_ADAPT);
      if (has(player, PerkNode.TECH_EDGERUNNER)) {
         extra += 20;
      }

      return extra;
   }

   public static float implantCooldownMult(@Nullable Player player) {
      int r = rank(player, PerkNode.TECH_NEURAL_ADAPT);
      return r >= 2 ? 0.8F : (r == 1 ? 0.9F : 1.0F);
   }

   public static float plsCooldownMult(@Nullable Player player) {
      float mult = implantCooldownMult(player);
      if (has(player, PerkNode.TECH_PYROMANIA)) {
         mult *= 0.8F;
      }

      return mult;
   }

   public static float dashAndLungeCooldownMult(@Nullable Player player) {
      float mult = implantCooldownMult(player);
      int syn = rank(player, PerkNode.REFLEX_SYNAPTIC);
      if (syn > 0) {
         mult *= 1.0F - 0.1F * syn;
      }

      return mult;
   }

   public static float leeroyDashCooldownMult(@Nullable Player player) {
      float mult = dashAndLungeCooldownMult(player);
      int cat = rank(player, PerkNode.REFLEX_CAT_GRACE);
      if (cat >= 2) {
         mult *= 0.75F;
      } else if (cat == 1) {
         mult *= 0.88F;
      }

      return mult;
   }

   public static boolean hasFastCapacitor(@Nullable Player player) {
      return has(player, PerkNode.TECH_FAST_CAPACITOR);
   }

   public static float skinWeightMultiplier(@Nullable Player player) {
      return has(player, PerkNode.TECH_SKIN_WEIGHT) ? 0.8F : 1.0F;
   }

   public static float armsWeightMultiplier(@Nullable Player player) {
      return has(player, PerkNode.TECH_ARMS_WEIGHT) ? 0.85F : 1.0F;
   }

   public static float immunoblockerDurationMult(@Nullable Player player) {
      float mult = 1.0F + 0.25F * rank(player, PerkNode.TECH_MEDBLOCK);
      if (hasAlchemist(player)) {
         mult *= 1.4F;
      }

      return mult;
   }

   public static float immunoblockerHealAmount(@Nullable Player player) {
      return 2.0F * rank(player, PerkNode.TECH_MEDBLOCK);
   }

   public static boolean isEdgerunnerFuryActive(@Nullable Player player) {
      return player == null ? false : (Integer)player.getAttachedOrCreate(ModAttachments.EDGERUNNER_FURY_TICKS) > 0;
   }

   public static boolean hasAlchemist(@Nullable Player player) {
      return has(player, PerkNode.INT_ALCHEMIST);
   }

   public static float globalXpMultiplier(@Nullable Player player) {
      return has(player, PerkNode.INT_ERUDITE) ? 1.3F : 1.0F;
   }

   public static boolean hasErudite(@Nullable Player player) {
      return has(player, PerkNode.INT_ERUDITE);
   }

   public static boolean hasProtocolHacker(@Nullable Player player) {
      return has(player, PerkNode.INT_PROTOCOL_HACKER);
   }

   public static float kiroshiDurationMult(@Nullable Player player) {
      return hasProtocolHacker(player) ? 1.5F : 1.0F;
   }

   public static int extraMaxRam(@Nullable Player player) {
      int extra = rank(player, PerkNode.INT_BUFFER);
      if (has(player, PerkNode.INT_NEURAL_OVERCLOCK)) {
         extra += 6;
      }

      return extra;
   }

   public static float ramRegenMultiplier(@Nullable Player player) {
      float mult = 1.0F + 0.1F * rank(player, PerkNode.INT_BUFFER);
      if (has(player, PerkNode.INT_NEURAL_OVERCLOCK)) {
         mult += 0.35F;
      }

      return mult;
   }

   public static float quickhackDamageMult(@Nullable Player player) {
      return has(player, PerkNode.INT_NEURAL_OVERCLOCK) ? 1.25F : 1.0F;
   }

   public static float quickhackCooldownMult(@Nullable Player player) {
      float mult = implantCooldownMult(player);
      if (has(player, PerkNode.INT_FAST_UPLOAD)) {
         mult *= 0.6F;
      }

      return mult;
   }

   public static int extraContagionSpreads(@Nullable Player player) {
      int extra = 0;
      if (has(player, PerkNode.INT_VIRAL_CODE)) {
         extra++;
      }

      if (has(player, PerkNode.INT_NEURAL_OVERCLOCK)) {
         extra++;
      }

      return extra;
   }

   public static float shortCircuitDamageMult(@Nullable Player player) {
      int viral = rank(player, PerkNode.INT_VIRAL_CODE);
      float mult = viral >= 2 ? 1.25F : (viral == 1 ? 1.15F : 1.0F);
      return mult * quickhackDamageMult(player);
   }

   public static float mobDetectionMultiplier(@Nullable Player player) {
      return has(player, PerkNode.COOL_GHOST) ? 0.5F : 1.0F;
   }

   public static boolean hasBountyHunter(@Nullable Player player) {
      return has(player, PerkNode.COOL_BOUNTY_HUNTER);
   }

   public static float statusDurationMult(@Nullable Player player) {
      return has(player, PerkNode.COOL_COLD_CALCULATION) ? 1.5F : 1.0F;
   }

   public static float extraStatusChance(@Nullable Player player) {
      return has(player, PerkNode.COOL_COLD_CALCULATION) ? 0.2F : 0.0F;
   }

   public static float psychosisBuildupMult(@Nullable Player player) {
      return has(player, PerkNode.COOL_COLD_CALCULATION) ? 0.75F : 1.0F;
   }

   public static boolean hasBallisticSync(@Nullable Player player) {
      return has(player, PerkNode.COOL_BALLISTIC_SYNC);
   }

   public static float globalCritChance(@Nullable Player player) {
      float chance = 0.08F * rank(player, PerkNode.COOL_COLD_BLOOD);
      if (isEdgerunnerFuryActive(player)) {
         chance += 0.25F;
      }

      return chance;
   }

   public static float critDamageMultiplier(@Nullable Player player) {
      return 1.45F + 0.15F * rank(player, PerkNode.COOL_DEADEYE);
   }

   public static float modifyMeleeCritDamage(ServerPlayer attacker, LivingEntity victim, float amount) {
      if (!(amount <= 0.0F) && attacker != victim) {
         markCombat(attacker);
         if (hasHeavyHand(attacker)) {
            if (attacker.getMainHandItem().getItem() instanceof AxeItem) {
               amount *= 1.25F;
            }

            if (attacker.fallDistance > 0.0 && !attacker.onGround() && !attacker.isInWater()) {
               victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 3, false, true));
               ((ServerLevel)attacker.level())
                  .sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY() + victim.getBbHeight() * 0.6, victim.getZ(), 10, 0.25, 0.25, 0.25, 0.12);
            }
         }

         if (has(attacker, PerkNode.COOL_GHOST) && attacker.isCrouching()) {
            amount *= 2.0F;
            attacker.level().playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.7F, 1.45F);
         }

         float critChance = globalCritChance(attacker);
         if (critChance > 0.0F && attacker.getRandom().nextFloat() < critChance) {
            amount *= critDamageMultiplier(attacker);
            ((ServerLevel)attacker.level())
               .sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY() + victim.getBbHeight() * 0.65, victim.getZ(), 8, 0.25, 0.25, 0.25, 0.12);
         }

         return amount;
      } else {
         return amount;
      }
   }

   private static void tick(MinecraftServer server) {
      for (ServerPlayer player : server.getPlayerList().getPlayers()) {
         PerkData data = get(player);
         int curMilestone = player.experienceLevel / 5 * 5;
         if (curMilestone > data.xpMilestone()) {
            int gained = (curMilestone - data.xpMilestone()) / 5;
            if (gained > 0) {
               player.setAttached(ModAttachments.PERKS, data.withXpMilestone(curMilestone, gained));
               player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.35F);
               sync(player, 1);
            }
         }

         PerkManager.RuntimeState st = STATES.get(player.getUUID());
         if (st != null && st.furyTicks > 0) {
            st.furyTicks--;
            if (st.furyTicks == 0 || st.furyTicks % 5 == 0) {
               player.setAttached(ModAttachments.EDGERUNNER_FURY_TICKS, st.furyTicks);
            }
         }

         boolean inMech = ModAttachments.hasMech(player);
         long now = player.level().getGameTime();
         setAttr(
            player.getAttribute(Attributes.BLOCK_BREAK_SPEED),
            BODY_MINING_SPEED_ID,
            0.2,
            Operation.ADD_MULTIPLIED_BASE,
            !inMech && has(player, PerkNode.BODY_IRON_GRIP)
         );
         setAttr(player.getAttribute(Attributes.ATTACK_DAMAGE), BODY_MELEE_DMG_ID, 0.25, Operation.ADD_MULTIPLIED_BASE, !inMech && hasHeavyHand(player));
         double extraHp = 2.0 * rank(player, PerkNode.BODY_HYDRAULICS) + 2.0 * rank(player, PerkNode.BODY_TITANIUM) + (hasHardenedFrame(player) ? 8.0 : 0.0);
         setAttr(player.getAttribute(Attributes.MAX_HEALTH), BODY_MAX_HP_ID, extraHp, Operation.ADD_VALUE, !inMech && extraHp > 0.0);
         setAttr(player.getAttribute(Attributes.KNOCKBACK_RESISTANCE), BODY_POISE_ID, 0.2, Operation.ADD_VALUE, !inMech && has(player, PerkNode.BODY_POISE));
         boolean lightStep = !inMech && has(player, PerkNode.REFLEX_LIGHT_STEP);
         setAttr(player.getAttribute(Attributes.MOVEMENT_SPEED), REFLEX_MOVE_SPEED_ID, 0.15, Operation.ADD_MULTIPLIED_BASE, lightStep);
         setAttr(player.getAttribute(Attributes.STEP_HEIGHT), REFLEX_STEP_HEIGHT_ID, 0.5, Operation.ADD_VALUE, lightStep && player.isSprinting());
         int catGraceRank = rank(player, PerkNode.REFLEX_CAT_GRACE);
         setAttr(player.getAttribute(Attributes.SAFE_FALL_DISTANCE), REFLEX_SAFE_FALL_ID, 3.0 * catGraceRank, Operation.ADD_VALUE, !inMech && catGraceRank > 0);
         boolean dashSpeed = !inMech && st != null && now < st.dashSpeedUntil;
         setAttr(player.getAttribute(Attributes.MOVEMENT_SPEED), REFLEX_DASH_SPEED_ID, 0.15, Operation.ADD_MULTIPLIED_BASE, dashSpeed);
         boolean ghost = !inMech && has(player, PerkNode.COOL_GHOST);
         setAttr(player.getAttribute(Attributes.SNEAKING_SPEED), COOL_SNEAK_SPEED_ID, 0.7, Operation.ADD_VALUE, ghost);
      }
   }

   private static void setAttr(@Nullable AttributeInstance attr, ResourceLocation id, double amount, Operation op, boolean on) {
      if (attr != null) {
         AttributeModifier existing = attr.getModifier(id);
         if (on) {
            if (existing == null || Math.abs(existing.amount() - amount) > 1.0E-4 || existing.operation() != op) {
               if (existing != null) {
                  attr.removeModifier(id);
               }

               attr.addTransientModifier(new AttributeModifier(id, amount, op));
            }
         } else if (existing != null) {
            attr.removeModifier(id);
         }
      }
   }

   private static final class RuntimeState {
      long acrobatDashCooldownUntil = 0L;
      long lastCombatTick = -10000L;
      long dashSpeedUntil = 0L;
      long dashMitigationUntil = 0L;
      int furyTicks = 0;
   }
}
