package com.smi7i.sandevistan.mech;

import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.ModSounds;
import com.smi7i.sandevistan.SandevistanManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AfterDeath;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.Before;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class MechManager {
   public static final double SUMMON_RANGE = 5.0;
   public static final ResourceKey<EntityType<?>> MECH_SUIT_KEY = ResourceKey.create(
      Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_suit")
   );
   public static final EntityType<MechSuitEntity> MECH_SUIT = (EntityType<MechSuitEntity>)Registry.register(
      BuiltInRegistries.ENTITY_TYPE,
      MECH_SUIT_KEY,
      Builder.of(MechSuitEntity::new, MobCategory.MISC).sized(2.0F, 2.7F).clientTrackingRange(10).build(null)
   );
   private static final Map<UUID, UUID> SUMMONED = new HashMap<>();
   public static final float STRIDE_BLOCKS = (float)(1.8110795454545454 * Math.cos(Math.toRadians(10.0)));
   public static final float WALK_CYCLE = 1.6F;
   private static final double PLAYER_WALK_SPEED = 4.317;
   public static final double SPEED_MODIFIER = STRIDE_BLOCKS / 1.6F / 4.317 - 1.0;
   public static final ResourceLocation SPEED_ID = ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_walk_speed");
   public static final float LIMP_HP = 0.3F;
   public static final float MECH_DAMAGE_TAKEN = 0.22F;
   private static final double PLAYER_SPRINT_SPEED = 5.612;
   public static final double SANDEVISTAN_MODIFIER = -0.13334877615628138;
   public static final int LIFE_TICKS = 1200;
   public static final int DOSE_TICKS = 600;
   public static final int DOSES = 5;
   public static final float DYING_DAMAGE = 1.0F;
   public static final int DYING_INTERVAL = 20;
   public static final int ATTACK_TICKS = 140;
   public static final int ATTACK_COOLDOWN = 240;
   public static final int HIT_RIGHT = 32;
   public static final int HIT_LEFT = 63;
   public static final int HIT_SLAM = 103;
   public static final float HOOK_DAMAGE = 10.0F;
   public static final float HOOK_RANGE = 5.5F;
   public static final float HOOK_KNOCKBACK = 1.2F;
   public static final float SLAM_DAMAGE = 16.0F;
   public static final float SLAM_RADIUS = 7.5F;
   public static final float SLAM_LAUNCH = 0.7F;
   public static final int SUMMON_COOLDOWN = 600;
   private static final Map<UUID, Integer> ATTACK_CD = new HashMap<>();
   private static final Map<UUID, Integer> SUMMON_CD = new HashMap<>();
   public static final int EQUIP_TICKS = 50;
   public static final int LEVITATE_COUNT = 14;
   private static final Random RNG = new Random();
   public static final ResourceLocation KNOCKBACK_ID = ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_knockback");
   public static final double MECH_MAX_HEALTH = 200.0;
   public static final ResourceLocation HEALTH_ID = ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_health");
   public static final float[] LOST_THRESHOLDS = new float[]{0.85F, 0.7F, 0.55F, 0.4F, 0.25F, 0.12F};
   public static final ResourceLocation STEP_ID = ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_step_height");
   public static final double STEP_BONUS = 0.45;
   public static final int DASH_CHARGES = 3;
   public static final int DASH_COOLDOWN = 60;
   public static final float DASH_DAMAGE = 4.0F;
   public static final double DASH_KNOCKBACK = 1.1;
   private static final Map<UUID, List<Integer>> DASH_RECHARGE = new HashMap<>();
   public static final double DASH_DISTANCE = 5.0;
   public static final int DASH_TICKS = 5;
   public static final int DOSE_ADD = 900;
   private static final int HIT1_SOUND_LEAD = 23;
   private static final int HIT2_SOUND_LEAD = 9;
   private static final int SLAM_SOUND_LEAD = 12;
   public static final int WAVE_TICKS = 28;
   private static final Map<UUID, Set<Integer>> WAVE_HIT = new HashMap<>();
   public static final double WAVE_LENGTH = 22.0;
   public static final double WAVE_WIDTH = 4.5;
   public static final double HOOK_LENGTH = 9.0;
   public static final double HOOK_HALF_WIDTH = 1.8;
   public static final double HOOK_SPREAD = 0.3;
   public static final double SLAM_LENGTH = 14.0;
   public static final double SLAM_HALF_WIDTH = 3.0;
   public static final double SLAM_SPREAD = 0.32;
   public static final int BOARD_WALK = 40;
   public static final int BOARD_KNOCK1 = 46;
   public static final int BOARD_KNOCK2 = 55;
   public static final int BOARD_PULL = 68;
   public static final int BOARD_REVEAL = 96;
   public static final int BOARD_END = 110;
   public static final int BOARD_STRIKE = 11;
   private static final Map<UUID, MechManager.Board> BOARDING = new HashMap<>();

   private MechManager() {
   }

   private static void keepSpeed(ServerPlayer player) {
      AttributeInstance attr = player.getAttribute(Attributes.MOVEMENT_SPEED);
      if (attr != null) {
         boolean want = ModAttachments.hasMech(player);
         AttributeModifier current = attr.getModifier(SPEED_ID);
         if (!want) {
            if (current != null) {
               attr.removeModifier(SPEED_ID);
            }
         } else {
            double amount = !isAttacking(player)
                  && !isEquipping(player)
                  && !MechVortex.isActive(player)
                  && !MechMeteor.isActive(player)
                  && !MechSingularity.isActive(player)
                  && !MechPush.isActive(player)
                  && !MechDeath.isDying(player)
                  && !MechShowdown.inCutscene(player)
                  && !MechShowdown.inDeath(player)
               ? (SandevistanManager.isDamageReduced(player) ? -0.13334877615628138 : SPEED_MODIFIER)
               : -0.99;
            if (amount > -0.99 && player.getHealth() / player.getMaxHealth() < 0.3F) {
               amount = (1.0 + amount) * 0.82 - 1.0;
            }

            if (current == null || !(Math.abs(current.amount() - amount) < 1.0E-6)) {
               if (current != null) {
                  attr.removeModifier(SPEED_ID);
               }

               attr.addTransientModifier(new AttributeModifier(SPEED_ID, amount, Operation.ADD_MULTIPLIED_TOTAL));
            }
         }
      }
   }

   public static boolean isEquipping(Player player) {
      long start = (Long)player.getAttachedOrElse(ModAttachments.MECH_EQUIP_START, 0L);
      return start > 0L && player.level().getGameTime() - start < 50L;
   }

   public static boolean isAttacking(Player player) {
      long start = (Long)player.getAttachedOrElse(ModAttachments.MECH_ATTACK_START, 0L);
      return start > 0L && attackAge(player, 0.0F) < 140.0F;
   }

   public static int attackSpeed(Player player) {
      return Math.max(1, (Integer)player.getAttachedOrElse(ModAttachments.MECH_ATTACK_SPEED, 1));
   }

   public static float attackAge(Player player, float partial) {
      long start = (Long)player.getAttachedOrElse(ModAttachments.MECH_ATTACK_START, 0L);
      return start <= 0L ? -1.0F : ((float)(player.level().getGameTime() - start) + partial) * attackSpeed(player);
   }

   public static float quarter(LivingEntity e) {
      return e.getMaxHealth() * 0.25F;
   }

   private static void keepHealth(ServerPlayer player) {
      AttributeInstance attr = player.getAttribute(Attributes.MAX_HEALTH);
      if (attr != null) {
         boolean want = ModAttachments.hasMech(player) && player.isAlive();
         AttributeInstance kb = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
         if (kb != null) {
            boolean hasKb = kb.getModifier(KNOCKBACK_ID) != null;
            if (want && !hasKb) {
               kb.addTransientModifier(new AttributeModifier(KNOCKBACK_ID, 1.0, Operation.ADD_VALUE));
            } else if (!want && hasKb) {
               kb.removeModifier(KNOCKBACK_ID);
            }
         }

         boolean has = attr.getModifier(HEALTH_ID) != null;
         if (want && !has) {
            attr.addTransientModifier(new AttributeModifier(HEALTH_ID, 180.0, Operation.ADD_VALUE));
            player.setHealth(player.getMaxHealth());
         } else if (!want && has) {
            attr.removeModifier(HEALTH_ID);
            if (player.getHealth() > player.getMaxHealth()) {
               player.setHealth(player.getMaxHealth());
            }
         }

         if (want) {
            int lost = (Integer)player.getAttachedOrElse(ModAttachments.MECH_LOST, 0);
            int need = lostStageFor(player.getHealth() / Math.max(1.0F, player.getMaxHealth()));
            if (need > lost) {
               player.setAttached(ModAttachments.MECH_LOST, need);
               ServerLevel level = (ServerLevel)player.level();
               Vec3 at = player.position().add(0.0, 1.8, 0.0);
               sound(level, at, ModSounds.BOOM_COLLISION, 1.6F, 0.75F + 0.1F * need);
               sound(level, at, SoundEvents.ANVIL_LAND, 0.7F, 0.6F);
               sound(level, at, SoundEvents.CHAIN_BREAK, 1.2F, 0.7F);
            }
         }
      }
   }

   public static int lostStageFor(float hp) {
      int s = 0;

      for (float t : LOST_THRESHOLDS) {
         if (hp < t) {
            s++;
         }
      }

      return s;
   }

   private static void trample(ServerPlayer player) {
      if (ModAttachments.hasMech(player) && player.onGround() && !player.isSpectator()) {
         double dx = player.getX() - player.xo;
         double dz = player.getZ() - player.zo;
         if (!(dx * dx + dz * dz < 1.0E-4) || player.tickCount % 10 == 0) {
            ServerLevel level = (ServerLevel)player.level();
            AABB box = player.getBoundingBox();
            int y = (int)Math.floor(box.minY + 0.01);
            int broken = 0;

            for (int x = (int)Math.floor(box.minX); x <= (int)Math.floor(box.maxX) && broken < 6; x++) {
               for (int z = (int)Math.floor(box.minZ); z <= (int)Math.floor(box.maxZ) && broken < 6; z++) {
                  for (int dy = 0; dy <= 1; dy++) {
                     BlockPos pos = new BlockPos(x, y + dy, z);
                     BlockState st = level.getBlockState(pos);
                     if (!st.isAir() && st.canBeReplaced() && st.getFluidState().isEmpty()) {
                        level.destroyBlock(pos, false);
                        broken++;
                     }
                  }
               }
            }
         }
      }
   }

   private static void keepStep(ServerPlayer player) {
      AttributeInstance attr = player.getAttribute(Attributes.STEP_HEIGHT);
      if (attr != null) {
         boolean want = ModAttachments.hasMech(player);
         boolean has = attr.getModifier(STEP_ID) != null;
         if (want && !has) {
            attr.addTransientModifier(new AttributeModifier(STEP_ID, 0.45, Operation.ADD_VALUE));
         } else if (!want && has) {
            attr.removeModifier(STEP_ID);
         }
      }
   }

   static void sound(ServerLevel level, Vec3 at, SoundEvent event, float volume, float pitch) {
      level.playSound(null, at.x, at.y, at.z, event, SoundSource.PLAYERS, volume, pitch);
   }

   static void land(ServerLevel level, Vec3 at) {
      fx(level, 0, at, 0.0F, 3, List.of());
      GroundScar.circle(level, at, 3.6, 1.1);

      for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(4.0))) {
         Vec3 d = e.position().subtract(at);
         double len = Math.max(0.5, Math.sqrt(d.x * d.x + d.z * d.z));
         e.push(d.x / len * 0.9, 0.5, d.z / len * 0.9);
         e.hurtMarked = true;
      }
   }

   static void fx(ServerLevel level, int type, Vec3 at, float yaw, int power, List<MechManager.Broken> broken) {
      long[] pos = new long[broken.size()];
      int[] states = new int[broken.size()];

      for (int i = 0; i < pos.length; i++) {
         pos[i] = broken.get(i).pos().asLong();
         states[i] = Block.getId(broken.get(i).state());
      }

      MechFxPayload payload = new MechFxPayload(type, at.x, at.y, at.z, yaw, power, Block.getId(groundAt(level, at)), pos, states);

      for (ServerPlayer p : PlayerLookup.around(level, at, 128.0)) {
         ServerPlayNetworking.send(p, payload);
      }
   }

   private static List<MechManager.Broken> crater(ServerLevel level, Vec3 at, double r) {
      List<MechManager.Broken> out = new ArrayList<>();
      Set<BlockPos> done = new HashSet<>();
      int baseY = BlockPos.containing(at).getY();

      for (double x = -r; x <= r; x += 0.5) {
         for (double z = -r; z <= r; z += 0.5) {
            if (!(x * x + z * z > r * r)) {
               breakColumn(level, at.x + x, at.z + z, baseY, done, out);
            }
         }
      }

      return out;
   }

   private static List<MechManager.Broken> trench(ServerLevel level, Vec3 origin, Vec3 dir, double from, double to, double width) {
      List<MechManager.Broken> out = new ArrayList<>();
      Set<BlockPos> done = new HashSet<>();
      Vec3 side = new Vec3(-dir.z, 0.0, dir.x);
      int baseY = BlockPos.containing(origin).getY();

      for (double d = from; d <= to; d += 0.5) {
         double w = width * (0.6 + 0.4 * (d - from) / Math.max(0.1, to - from));

         for (double s = -w / 2.0; s <= w / 2.0; s += 0.5) {
            Vec3 p = origin.add(dir.scale(d)).add(side.scale(s));
            breakColumn(level, p.x, p.z, baseY, done, out);
         }
      }

      return out;
   }

   private static void breakColumn(ServerLevel level, double x, double z, int baseY, Set<BlockPos> done, List<MechManager.Broken> out) {
      for (int dy = 0; dy >= -1; dy--) {
         BlockPos pos = BlockPos.containing(x, baseY + dy, z);
         if (done.add(pos)) {
            BlockState st = level.getBlockState(pos);
            if (!st.isAir()) {
               MechManager.Broken b = breakBlock(level, pos);
               if (b != null) {
                  out.add(b);
               }
            }
         }
      }
   }

   public static int dashCharges(ServerPlayer player) {
      return 3 - DASH_RECHARGE.getOrDefault(player.getUUID(), List.of()).size();
   }

   private static int dashState(ServerPlayer player) {
      List<Integer> list = DASH_RECHARGE.getOrDefault(player.getUUID(), List.of());
      int next = 0;

      for (int v : list) {
         next = next == 0 ? v : Math.min(next, v);
      }

      return (3 - list.size()) * 10000 + next;
   }

   private static void tickDashCharges(ServerPlayer player) {
      List<Integer> list = DASH_RECHARGE.get(player.getUUID());
      if (list != null && !list.isEmpty()) {
         boolean changed = false;

         for (int i = list.size() - 1; i >= 0; i--) {
            int v = list.get(i) - 1;
            if (v <= 0) {
               list.remove(i);
               changed = true;
            } else {
               list.set(i, v);
            }
         }

         if (changed || player.tickCount % 20 == 0) {
            sync(player);
         }
      }
   }

   private static void dash(ServerPlayer player, float yaw) {
      if (ModAttachments.hasMech(player)
         && player.isAlive()
         && !isAttacking(player)
         && !isEquipping(player)
         && !MechVortex.isActive(player)
         && !MechMeteor.isActive(player)
         && !MechSingularity.isActive(player)
         && !MechPush.isActive(player)
         && dashCharges(player) > 0) {
         ServerLevel level = (ServerLevel)player.level();
         Vec3 from = player.position();
         Vec3 to = dashTarget(player, Vec3.directionFromRotation(0.0F, yaw));
         if (to.distanceToSqr(from) < 0.25) {
            sync(player);
         } else {
            DASH_RECHARGE.computeIfAbsent(player.getUUID(), k -> new ArrayList<>()).add(60);
            sync(player);
            dashHit(player, from, to);
            sound(level, from, ModSounds.MECH_DASH, 1.6F, 1.0F);
            sound(level, from, ModSounds.BOOM_WHOOSH, 1.5F, 1.15F);
            sound(level, from, ModSounds.BOOM_SONIC, 1.6F, 1.1F);
            fx(level, 5, from, yaw, 1, List.of());
            player.connection.teleport(to.x, to.y, to.z, player.getYRot(), player.getXRot());
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance = 0.0F;
            fx(level, 6, to, yaw, 1, List.of());
            Vec3 dashDir = to.subtract(from);
            double dashLen = Math.sqrt(dashDir.x * dashDir.x + dashDir.z * dashDir.z);
            if (dashLen > 0.5) {
               GroundScar.strip(level, from, new Vec3(dashDir.x / dashLen, 0.0, dashDir.z / dashLen), 0.0, dashLen, 1.0, 1.6, 0.55);
            }

            GroundScar.circle(level, from, 1.6, 0.7);
            GroundScar.circle(level, to, 2.0, 0.8);
         }
      } else {
         sync(player);
      }
   }

   private static void dashHit(ServerPlayer player, Vec3 from, Vec3 to) {
      ServerLevel level = (ServerLevel)player.level();
      Vec3 path = to.subtract(from);
      double len = path.length();
      if (!(len < 0.1)) {
         Vec3 dir = path.scale(1.0 / len);
         boolean hit = false;
         AABB box = new AABB(from, to).inflate(1.4, 2.0, 1.4);

         for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, ex -> ex != player && ex.isAlive())) {
            Vec3 rel = e.position().subtract(from);
            double along = rel.dot(dir);
            if (!(along < -0.5) && !(along > len + 0.8)) {
               Vec3 side = rel.subtract(dir.scale(along));
               double dist = Math.sqrt(side.x * side.x + side.z * side.z);
               if (!(dist > 1.2 + e.getBbWidth() / 2.0F)) {
                  Vec3 away = dist > 0.05 ? new Vec3(side.x / dist, 0.0, side.z / dist) : new Vec3(-dir.z, 0.0, dir.x);
                  Vec3 push = away.scale(1.1).add(dir.scale(0.5));
                  e.hurt(player.damageSources().playerAttack(player), quarter(e));
                  e.push(push.x, 0.35, push.z);
                  e.hurtMarked = true;
                  hit = true;
               }
            }
         }

         if (hit) {
            sound(level, to, ModSounds.MECH_HIT1, 1.3F, 1.35F);
            sound(level, to, ModSounds.BOOM_COLLISION, 1.3F, 1.1F);
         }
      }
   }

   private static Vec3 dashTarget(ServerPlayer player, Vec3 dir) {
      ServerLevel level = (ServerLevel)player.level();
      AABB box = player.getBoundingBox();
      Vec3 start = player.position();
      Vec3 last = start;
      double y = start.y;

      for (double d = 0.25; d <= 5.000001; d += 0.25) {
         double x = start.x + dir.x * d;
         double z = start.z + dir.z * d;
         Double found = null;

         for (double up : new double[]{0.0, 0.5, 1.0}) {
            if (fits(level, player, box, start, x, y + up, z)) {
               found = y + up;
               break;
            }
         }

         if (found == null) {
            break;
         }

         double ny = found;

         for (int i = 0; i < 12 && fits(level, player, box, start, x, ny - 0.25, z); i++) {
            ny -= 0.25;
         }

         y = ny;
         last = new Vec3(x, y, z);
      }

      double settle = last.y;

      for (int i = 0; i < 8 && fits(level, player, box, start, last.x, settle - 0.03125, last.z); i++) {
         settle -= 0.03125;
      }

      return new Vec3(last.x, settle, last.z);
   }

   private static boolean fits(ServerLevel level, ServerPlayer player, AABB box, Vec3 start, double x, double y, double z) {
      return level.noCollision(player, box.move(x - start.x, y - start.y, z - start.z));
   }

   private static void eject(ServerPlayer player) {
      if (ModAttachments.hasMech(player) && player.isAlive()) {
         ServerLevel level = (ServerLevel)player.level();
         fx(level, 4, player.position(), player.getYRot(), 2, List.of());
         sound(level, player.position(), ModSounds.MECH_LAND, 2.0F, 0.7F);
         sound(level, player.position(), ModSounds.MECH_HIT2, 1.5F, 0.6F);
         sound(level, player.position(), ModSounds.BOOM_PUNCH, 1.8F, 0.8F);
         player.kill();
         if (ModAttachments.hasMech(player)) {
            player.removeAttached(ModAttachments.MECH);
            player.refreshDimensions();
         }
      }
   }

   public static void init() {
      PayloadTypeRegistry.playC2S().register(SummonMechPayload.TYPE, SummonMechPayload.CODEC);
      PayloadTypeRegistry.playC2S().register(MechAttackPayload.TYPE, MechAttackPayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(MechAttackPayload.TYPE, (payload, context) -> startAttack(context.player()));
      PayloadTypeRegistry.playC2S().register(EjectMechPayload.TYPE, EjectMechPayload.CODEC);
      PayloadTypeRegistry.playS2C().register(MechFxPayload.TYPE, MechFxPayload.CODEC);
      PayloadTypeRegistry.playS2C().register(BoardPayload.TYPE, BoardPayload.CODEC);
      MechVortex.init();
      MechMeteor.init();
      MechSingularity.init();
      MechPush.init();
      MechDeath.init();
      MechShowdown.init();
      ProjectileParry.init();
      PayloadTypeRegistry.playC2S().register(DashPayload.TYPE, DashPayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(DashPayload.TYPE, (payload, context) -> dash(context.player(), payload.yaw()));
      AttackBlockCallback.EVENT
         .register(
            (AttackBlockCallback)(player, level, hand, pos, direction) -> (InteractionResult)(ModAttachments.hasMech(player)
               ? InteractionResult.FAIL
               : InteractionResult.PASS)
         );
      PlayerBlockBreakEvents.BEFORE.register((Before)(level, player, pos, state, blockEntity) -> !ModAttachments.hasMech(player));
      ServerPlayNetworking.registerGlobalReceiver(EjectMechPayload.TYPE, (payload, context) -> eject(context.player()));
      ServerLivingEntityEvents.AFTER_DEATH.register((AfterDeath)(entity, source) -> {
         if (entity instanceof ServerPlayer p && ModAttachments.hasMech(p)) {
            SUMMON_CD.put(p.getUUID(), 600);
         }
      });
      PayloadTypeRegistry.playC2S().register(InjectPayload.TYPE, InjectPayload.CODEC);
      PayloadTypeRegistry.playS2C().register(MechStatePayload.TYPE, MechStatePayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(SummonMechPayload.TYPE, (payload, context) -> summon(context.player()));
      ServerPlayNetworking.registerGlobalReceiver(InjectPayload.TYPE, (payload, context) -> inject(context.player()));
      ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, server) -> {
         handler.player.refreshDimensions();
         sync(handler.player);
      });
      ServerTickEvents.END_SERVER_TICK.register((EndTick)server -> {
         for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            keepGrounded(p);
            keepSpeed(p);
            keepStep(p);
            trample(p);
            keepHealth(p);
            tickBoarding(p);
            MechVortex.tick(p);
            MechMeteor.tick(p);
            MechSingularity.tick(p);
            MechPush.tick(p);
            MechDeath.tick(p);
            MechShowdown.tick(p);
            tickDashCharges(p);
            tickLife(p);
            tickAttack(p);
            tickCooldowns(p);
         }
      });
   }

   private static void keepGrounded(ServerPlayer player) {
      if (ModAttachments.hasMech(player) && player.getAbilities().flying) {
         player.getAbilities().flying = false;
         player.onUpdateAbilities();
      }
   }

   private static void tickLife(ServerPlayer player) {
      if (ModAttachments.hasMech(player) && player.isAlive() && !player.isSpectator()) {
         int ticks = (Integer)player.getAttachedOrElse(ModAttachments.MECH_TICKS, 0);
         if (ticks > 0) {
            player.setAttached(ModAttachments.MECH_TICKS, --ticks);
            if (ticks % 20 == 0) {
               sync(player);
            }
         } else if (player.tickCount % 20 == 0) {
            player.hurt(player.damageSources().wither(), 1.0F);
         }
      }
   }

   public static void inject(ServerPlayer player) {
      if (ModAttachments.hasMech(player)) {
         int doses = (Integer)player.getAttachedOrElse(ModAttachments.MECH_DOSES, 0);
         if (doses <= 0) {
            sync(player);
         } else {
            player.setAttached(ModAttachments.MECH_DOSES, doses - 1);
            player.setAttached(ModAttachments.MECH_TICKS, Math.min(1200, (Integer)player.getAttachedOrElse(ModAttachments.MECH_TICKS, 0) + 900));
            player.level().playSound(null, player.getX(), player.getY() + 2.2, player.getZ(), ModSounds.MECH_INJECT, SoundSource.PLAYERS, 1.2F, 1.0F);
            sync(player);
         }
      }
   }

   public static void sync(ServerPlayer player) {
      ServerPlayNetworking.send(
         player,
         new MechStatePayload(
            (Integer)player.getAttachedOrElse(ModAttachments.MECH_TICKS, 0),
            (Integer)player.getAttachedOrElse(ModAttachments.MECH_DOSES, 0),
            ATTACK_CD.getOrDefault(player.getUUID(), 0),
            SUMMON_CD.getOrDefault(player.getUUID(), 0),
            dashState(player),
            MechVortex.cooldown(player),
            MechMeteor.cooldown(player),
            MechSingularity.cooldown(player),
            MechPush.cooldown(player)
         )
      );
   }

   private static void tickCooldowns(ServerPlayer player) {
      boolean changed = false;

      for (Map<UUID, Integer> map : List.of(ATTACK_CD, SUMMON_CD)) {
         Integer cd = map.get(player.getUUID());
         if (cd != null) {
            cd = cd - 1;
            if (cd <= 0) {
               map.remove(player.getUUID());
            } else {
               map.put(player.getUUID(), cd);
            }

            if (cd <= 0 || cd % 20 == 0) {
               changed = true;
            }
         }
      }

      if (changed) {
         sync(player);
      }
   }

   public static void startAttack(ServerPlayer player) {
      if (ModAttachments.hasMech(player)
         && player.isAlive()
         && !isAttacking(player)
         && !isEquipping(player)
         && !MechVortex.isActive(player)
         && !MechMeteor.isActive(player)
         && !MechSingularity.isActive(player)
         && !MechPush.isActive(player)
         && !ATTACK_CD.containsKey(player.getUUID())) {
         player.setAttached(ModAttachments.MECH_ATTACK_SPEED, SandevistanManager.isDamageReduced(player) ? 2 : 1);
         player.setAttached(ModAttachments.MECH_ATTACK_START, player.level().getGameTime());
      } else {
         sync(player);
      }
   }

   private static void tickAttack(ServerPlayer player) {
      long start = (Long)player.getAttachedOrElse(ModAttachments.MECH_ATTACK_START, 0L);
      if (start > 0L) {
         int speed = attackSpeed(player);
         long age = (player.level().getGameTime() - start) * speed;
         long prev = age - speed;
         if (ModAttachments.hasMech(player) && player.isAlive() && age < 140L) {
            ServerLevel level = (ServerLevel)player.level();
            float pitch = speed > 1 ? 1.25F : 1.0F;
            if (crossed(prev, age, 32 - 23 * speed)) {
               sound(level, player.position(), ModSounds.MECH_HIT1, 2.0F, pitch);
            }

            if (crossed(prev, age, 63 - 12 * speed)) {
               sound(level, player.position(), ModSounds.MECH_SLAM, 3.0F, pitch);
            }

            if (crossed(prev, age, 103 - 9 * speed)) {
               sound(level, player.position(), ModSounds.MECH_HIT2, 2.6F, pitch);
            }

            if (crossed(prev, age, 32 - 14 * speed)) {
               sound(level, player.position(), ModSounds.BOOM_WHOOSH, 1.4F, pitch);
            }

            if (crossed(prev, age, 63 - 12 * speed)) {
               sound(level, player.position(), ModSounds.BOOM_WHOOSH, 1.4F, 0.9F * pitch);
            }

            if (crossed(prev, age, 103 - 16 * speed)) {
               sound(level, player.position(), ModSounds.BOOM_MOTION, 1.6F, 0.85F * pitch);
            }

            if (crossed(prev, age, 32L)) {
               sound(level, player.position(), ModSounds.BOOM_PUNCH, 1.8F, pitch);
            }

            if (crossed(prev, age, 63L)) {
               sound(level, player.position(), ModSounds.BOOM_COLLISION, 2.0F, 0.9F * pitch);
               sound(level, player.position(), ModSounds.BOOM_PUNCH, 1.6F, 0.85F * pitch);
            }

            if (crossed(prev, age, 103L)) {
               sound(level, player.position(), ModSounds.BOOM_PUNCH, 2.6F, 0.72F * pitch);
               sound(level, player.position(), ModSounds.BOOM_LAND, 2.2F, 0.9F * pitch);
               sound(level, player.position(), ModSounds.BOOM_COLLISION, 2.2F, 0.8F * pitch);
            }

            if (crossed(prev, age, 32L)) {
               hook(player, 1);
            }

            if (crossed(prev, age, 63L)) {
               hook(player, 2);
            }

            if (crossed(prev, age, 103L)) {
               slam(player);
            }

            long realSince = player.level().getGameTime() - start - (103 + speed - 1) / speed;
            if (realSince >= 1L && realSince <= 28L) {
               shockwave(player, (int)realSince);
            }
         } else {
            player.setAttached(ModAttachments.MECH_ATTACK_START, 0L);
            if (ModAttachments.hasMech(player)) {
               ATTACK_CD.put(player.getUUID(), 240);
            }

            sync(player);
         }
      }
   }

   private static boolean crossed(long prev, long now, long mark) {
      return prev < mark && mark <= now;
   }

   private static BlockState groundAt(ServerLevel level, Vec3 p) {
      BlockPos pos = BlockPos.containing(p.x, p.y - 0.2, p.z);

      for (int i = 0; i < 3; pos = pos.below()) {
         BlockState st = level.getBlockState(pos);
         if (!st.isAir()) {
            return st;
         }

         i++;
      }

      return Blocks.DIRT.defaultBlockState();
   }

   private static void hook(ServerPlayer player, int index) {
      Vec3 look = Vec3.directionFromRotation(0.0F, player.getYRot());
      Vec3 p = player.position().add(look.scale(2.2));
      ServerLevel level = (ServerLevel)player.level();
      fx(level, 1, p, player.getYRot(), index, trench(level, player.position(), look, 1.5, 4.0 + 2.0 * index, 1.2 + 0.6 * index));
      GroundScar.strip(level, player.position(), look, 1.2, 5.0 + 2.5 * index, 1.4 + 0.6 * index, 2.6 + 1.0 * index, 0.9 + 0.2 * index);
      hookHit(player);
   }

   static boolean inStrip(Vec3 rel, Vec3 look, double len, double half, double spread, double pad) {
      double along = rel.x * look.x + rel.z * look.z;
      double across = Math.abs(rel.x * -look.z + rel.z * look.x);
      return along >= -1.0 - pad && along <= len + pad && across <= half + spread * Math.max(0.0, along) + pad && Math.abs(rel.y) < 4.0;
   }

   private static void hookHit(ServerPlayer player) {
      ServerLevel level = (ServerLevel)player.level();
      Vec3 look = Vec3.directionFromRotation(0.0F, player.getYRot());
      Vec3 c = player.position();

      for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(10.0, 3.0, 10.0), ex -> ex != player && ex.isAlive())) {
         Vec3 to = e.position().subtract(c);
         Vec3 flat = new Vec3(to.x, 0.0, to.z);
         if (inStrip(to, look, 9.0, 1.8, 0.3, e.getBbWidth() / 2.0F)) {
            e.hurt(player.damageSources().playerAttack(player), quarter(e));
            Vec3 dir = flat.normalize().scale(1.2F);
            e.push(dir.x, 0.25, dir.z);
            e.hurtMarked = true;
         }
      }
   }

   private static void slam(ServerPlayer player) {
      ServerLevel level = (ServerLevel)player.level();
      Vec3 look = Vec3.directionFromRotation(0.0F, player.getYRot());
      Vec3 point = player.position().add(look.scale(2.0));

      for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(15.0, 3.0, 15.0), ex -> ex != player && ex.isAlive())) {
         Vec3 to = e.position().subtract(point);
         double dist = Math.sqrt(to.x * to.x + to.z * to.z);
         if (inStrip(e.position().subtract(player.position()), look, 14.0, 3.0, 0.32, e.getBbWidth() / 2.0F)) {
            float k = (float)Math.max(0.5, 1.0 - dist / 14.0 * 0.5);
            e.hurt(player.damageSources().playerAttack(player), quarter(e));
            Vec3 push = dist > 0.01 ? new Vec3(to.x / dist, 0.0, to.z / dist).scale(0.8 * k) : Vec3.ZERO;
            e.push(push.x, 0.7F * k, push.z);
            e.hurtMarked = true;
         }
      }

      WAVE_HIT.put(player.getUUID(), new HashSet<>());
      fx(level, 2, point, player.getYRot(), 3, crater(level, point, 1.7));
      GroundScar.circle(level, point, 3.4, 1.3);
      GroundScar.strip(level, player.position(), look, 2.0, 9.799999999999999, 3.0, 5.5, 0.8);
      List<MechManager.Broken> lifted = new ArrayList<>();

      for (int i = 0; i < 40 && lifted.size() < 14; i++) {
         double along = 1.0 + RNG.nextDouble() * 9.0;
         double across = (RNG.nextDouble() * 2.0 - 1.0) * (3.0 + 0.32 * along);
         Vec3 at = point.add(look.scale(along)).add(-look.z * across, 0.0, look.x * across);
         BlockPos top = surface(level, BlockPos.containing(at.x, point.y + 1.5, at.z), 3);
         if (top != null) {
            MechManager.Broken b = breakBlock(level, top);
            if (b != null) {
               lifted.add(b);
            }
         }
      }

      if (!lifted.isEmpty()) {
         fx(level, 8, point, player.getYRot(), 3, lifted);
      }
   }

   private static void shockwave(ServerPlayer player, int tick) {
      ServerLevel level = (ServerLevel)player.level();
      Vec3 look = Vec3.directionFromRotation(0.0F, player.getYRot());
      Vec3 side = new Vec3(-look.z, 0.0, look.x);
      double t0 = (tick - 1) / 28.0;
      double t1 = tick / 28.0;
      double d0 = 2.0 + 22.0 * t0;
      double d1 = 2.0 + 22.0 * t1;
      double width = 1.0 + 3.5 * t1;
      Vec3 origin = player.position();
      Set<BlockPos> done = new HashSet<>();
      List<MechManager.Broken> broken = new ArrayList<>();
      int baseY = BlockPos.containing(origin).getY();

      for (double d = d0; d < d1; d += 0.5) {
         for (double w = -width / 2.0; w <= width / 2.0; w += 0.5) {
            Vec3 p = origin.add(look.scale(d)).add(side.scale(w));
            breakColumn(level, p.x, p.z, baseY, done, broken);
         }
      }

      GroundScar.strip(level, origin, look, d0, d1, width, width, 0.6);
      Set<Integer> hitSet = WAVE_HIT.computeIfAbsent(player.getUUID(), k -> new HashSet<>());
      Vec3 mid = origin.add(look.scale((d0 + d1) / 2.0));

      for (LivingEntity e : level.getEntitiesOfClass(
         LivingEntity.class, new AABB(mid, mid).inflate(width / 2.0 + 1.5, 2.0, width / 2.0 + 1.5), ex -> ex != player && ex.isAlive()
      )) {
         Vec3 rel = e.position().subtract(origin);
         double along = rel.x * look.x + rel.z * look.z;
         double across = Math.abs(rel.x * side.x + rel.z * side.z);
         if (!(along < d0 - 1.0) && !(along > d1 + 1.0) && !(across > width / 2.0 + 1.0) && hitSet.add(e.getId())) {
            e.hurt(player.damageSources().playerAttack(player), quarter(e) * 0.5F);
            e.push(look.x * 0.6, 0.55, look.z * 0.6);
            e.hurtMarked = true;
         }
      }

      Vec3 front = origin.add(look.scale(d1));
      fx(level, 3, front, player.getYRot(), Math.max(1, (int)Math.round(width)), broken);
      if (tick % 5 == 0) {
         sound(level, front, ModSounds.MECH_LAND, 1.2F, 0.7F + 0.3F * (float)t1);
      }
   }

   private static BlockPos surface(ServerLevel level, BlockPos start, int depth) {
      BlockPos pos = start;

      for (int i = 0; i < depth + 4; pos = pos.below()) {
         BlockState st = level.getBlockState(pos);
         if (!st.isAir() && !st.getCollisionShape(level, pos).isEmpty()) {
            return pos;
         }

         i++;
      }

      return null;
   }

   private static MechManager.Broken breakBlock(ServerLevel level, BlockPos pos) {
      BlockState st = level.getBlockState(pos);
      float hardness = st.getDestroySpeed(level, pos);
      return !(hardness < 0.0F) && !(hardness > 30.0F) && !st.hasBlockEntity() && st.getFluidState().isEmpty()
         ? new MechManager.Broken(pos.immutable(), st)
         : null;
   }

   public static void summon(ServerPlayer player) {
      if (!ModAttachments.hasMech(player)) {
         if (!SandevistanManager.hasAnySandevistan(player)) {
            sync(player);
         } else if (SUMMON_CD.containsKey(player.getUUID())) {
            sync(player);
         } else {
            ServerLevel level = (ServerLevel)player.level();
            HitResult hit = player.pick(5.0, 1.0F, false);
            Vec3 target = hit.getType() == Type.MISS ? player.getEyePosition().add(player.getLookAngle().scale(5.0)) : hit.getLocation();
            double groundY = findGround(level, target);
            UUID old = SUMMONED.remove(player.getUUID());

            for (ServerLevel l : player.level().getServer().getAllLevels()) {
               for (MechSuitEntity s : l.getEntities(MECH_SUIT, e -> player.getUUID().equals(e.getOwner()) || e.getUUID().equals(old))) {
                  explodeSuit(l, s);
               }
            }

            MechSuitEntity suit = new MechSuitEntity(MECH_SUIT, level);
            suit.setPos(target.x, groundY, target.z);
            suit.setYRot(player.getYRot() + 180.0F);
            suit.setSpawnTime(level.getGameTime());
            suit.setOwner(player.getUUID());
            level.addFreshEntity(suit);
            SUMMONED.put(player.getUUID(), suit.getUUID());
            SUMMON_CD.put(player.getUUID(), 600);
            sync(player);
         }
      }
   }

   private static double findGround(ServerLevel level, Vec3 at) {
      BlockPos start = BlockPos.containing(at.x, at.y + 0.5, at.z);

      for (int i = 0; i < 16; i++) {
         BlockPos pos = start.below(i);
         BlockState state = level.getBlockState(pos);
         VoxelShape shape = state.getCollisionShape(level, pos);
         if (!shape.isEmpty()) {
            return pos.getY() + shape.max(Axis.Y);
         }
      }

      return at.y;
   }

   private static void explodeSuit(ServerLevel level, MechSuitEntity suit) {
      Vec3 at = suit.position();
      fx(level, 7, at, suit.getYRot(), 3, List.of());
      GroundScar.circle(level, at, 3.0, 1.2);
      level.playSound(null, at.x, at.y + 1.0, at.z, (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 3.0F, 0.75F);
      sound(level, at, ModSounds.MECH_LAND, 3.0F, 0.8F);
      sound(level, at, ModSounds.BOOM_COLLISION, 3.0F, 0.7F);
      sound(level, at, ModSounds.BOOM_PUNCH, 3.0F, 0.6F);

      for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(5.0))) {
         Vec3 d = e.position().subtract(at);
         double len = Math.max(0.5, d.length());
         double k = Math.max(0.0, 1.0 - len / 5.0);
         e.push(d.x / len * 1.2 * k, 0.5 * k, d.z / len * 1.2 * k);
         e.hurtMarked = true;
      }

      suit.discard();
   }

   public static boolean isBoarding(Player player) {
      return BOARDING.containsKey(player.getUUID());
   }

   public static void startBoarding(ServerPlayer player, MechSuitEntity suit) {
      if (!ModAttachments.hasMech(player) && !BOARDING.containsKey(player.getUUID()) && player.isAlive()) {
         if (player.level().getGameTime() - suit.getSpawnTime() >= 60L) {
            for (MechManager.Board b : BOARDING.values()) {
               if (b.suit().equals(suit.getUUID())) {
                  return;
               }
            }

            long now = player.level().getGameTime();
            BOARDING.put(player.getUUID(), new MechManager.Board(suit.getUUID(), now));
            player.setAttached(ModAttachments.MECH_BOARD_START, now);
            suit.setBoardTime(now);
            ServerPlayNetworking.send(player, new BoardPayload(suit.getId(), now));
         }
      }
   }

   private static void tickBoarding(ServerPlayer player) {
      MechManager.Board b = BOARDING.get(player.getUUID());
      if (b != null) {
         ServerLevel level = (ServerLevel)player.level();
         long age = level.getGameTime() - b.start();
         Entity e = level.getEntity(b.suit());
         if (e instanceof MechSuitEntity suit && player.isAlive() && !ModAttachments.hasMech(player)) {
            if (age == 46L || age == 55L) {
               sound(level, suit.position().add(0.0, 1.3, 0.0), age == 46L ? ModSounds.MECH_KNOCK : ModSounds.MECH_KNOCK2, 1.2F, 1.0F);
            }

            if (age == 57L) {
               sound(level, suit.position(), ModSounds.MECH_GRAB_WINDUP, 1.6F, 1.0F);
            }

            if (age == 67L) {
               sound(level, suit.position(), ModSounds.MECH_GRAB, 2.2F, 1.0F);
            }

            if (age >= 68L) {
               BOARDING.remove(player.getUUID());
               player.setAttached(ModAttachments.MECH_BOARD_START, 0L);
               if (player.distanceTo(suit) < 8.0F) {
                  equip(player, suit);
               }
            }
         } else {
            BOARDING.remove(player.getUUID());
            player.setAttached(ModAttachments.MECH_BOARD_START, 0L);
            if (e instanceof MechSuitEntity s) {
               s.setBoardTime(0L);
            }
         }
      }
   }

   public static void equip(ServerPlayer player, MechSuitEntity suit) {
      if (!ModAttachments.hasMech(player)) {
         if (player.level().getGameTime() - suit.getSpawnTime() >= 60L) {
            player.connection.teleport(suit.getX(), suit.getY(), suit.getZ(), suit.getYRot() + 180.0F, player.getXRot());
            player.setAttached(ModAttachments.MECH_EQUIP_START, player.level().getGameTime());

            for (ServerPlayer p : PlayerLookup.around(player.serverLevel(), suit.position(), 48.0)) {
               if (p != player) {
                  p.connection
                     .send(
                        new ClientboundSoundPacket(
                           BuiltInRegistries.SOUND_EVENT.wrapAsHolder(ModSounds.MECH_EQUIP),
                           SoundSource.PLAYERS,
                           suit.getX(),
                           suit.getY(),
                           suit.getZ(),
                           1.6F,
                           1.0F,
                           p.getRandom().nextLong()
                        )
                     );
               }
            }

            player.setAttached(ModAttachments.MECH, true);
            player.setAttached(ModAttachments.MECH_TICKS, 1200);
            player.setAttached(ModAttachments.MECH_DOSES, 5);
            player.setAttached(ModAttachments.MECH_SHOWDOWN_DONE, false);
            player.setAttached(ModAttachments.MECH_LOST, 0);
            player.refreshDimensions();
            sync(player);
            SUMMONED.values().remove(suit.getUUID());
            suit.discard();
         }
      }
   }

   private record Board(UUID suit, long start) {
   }

   record Broken(BlockPos pos, BlockState state) {
   }
}
