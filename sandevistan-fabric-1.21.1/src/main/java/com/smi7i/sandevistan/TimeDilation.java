package com.smi7i.sandevistan;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AllowDamage;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class TimeDilation {
   public static final int SLOWDOWN = 20;
   public static final double ZONE_RADIUS = 30.0;
   private static final ResourceLocation SLOW_MOVE_ID = Sandevistan.id("sandevistan_victim_move");
   private static final ResourceLocation SLOW_ATK_ID = Sandevistan.id("sandevistan_victim_attack_speed");
   private static final ResourceLocation SLOW_MINE_ID = Sandevistan.id("sandevistan_victim_mine");
   private static final ResourceLocation SLOW_GRAVITY_ID = Sandevistan.id("sandevistan_victim_gravity");
   private static final ResourceLocation SLOW_JUMP_ID = Sandevistan.id("sandevistan_victim_jump");
   public static Predicate<Entity> clientFrozen = e -> false;
   public static Predicate<Entity> clientInZone = e -> false;
   private static final List<ServerPlayer> USERS = new ArrayList<>();
   private static final Map<UUID, Float> PLAYER_TIME_SCALES = new HashMap<>();
   private static List<Integer> lastActive = List.of();
   private static List<Integer> lastPsychosis = List.of();
   private static long counter;
   private static boolean stepTick = true;

   private TimeDilation() {
   }

   public static void init() {
      ServerLivingEntityEvents.ALLOW_DAMAGE.register((AllowDamage)(entity, source, amount) -> {
         if (!(entity instanceof Player) && source.getEntity() instanceof Player && inServerZone(entity)) {
            entity.invulnerableTime = 0;
         }

         return true;
      });
      ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, server) -> {
         sender.sendPacket(new ActiveUsersPayload(lastActive, lastPsychosis));
         sender.sendPacket(new FreezePayload(1.0F));
      });
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> {
         PLAYER_TIME_SCALES.remove(handler.player.getUUID());
         applyPlayerTimeScaleAttributes(handler.player, 1.0F);
      });
   }

   public static void tick(MinecraftServer server, List<ServerPlayer> active, List<ServerPlayer> psychosis) {
      USERS.clear();

      // `active` already contains only players whose Sandevistan is genuinely running (plus real
      // cyberpsychosis, which now runs the Sandevistan overclocked). Do not strip psychosis users
      // here, otherwise the world never slows during a cyberpsychosis episode. The separate
      // `psychosis` list is still broadcast for afterimage/HUD styling only.
      USERS.addAll(active);

      counter++;
      stepTick = USERS.isEmpty() || counter % 20L == 0L;
      updateSlowedPlayers(server);
      List<Integer> activeIds = active.stream().<Integer>map(Entity::getId).toList();
      List<Integer> psychosisIds = psychosis.stream().<Integer>map(Entity::getId).toList();
      if (!activeIds.equals(lastActive) || !psychosisIds.equals(lastPsychosis)) {
         lastActive = activeIds;
         lastPsychosis = psychosisIds;
         ActiveUsersPayload payload = new ActiveUsersPayload(activeIds, psychosisIds);

         for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            ServerPlayNetworking.send(p, payload);
         }
      }
   }

   private static float timeScaleForUser(ServerPlayer user) {
      ItemStack implant = (ItemStack)user.getAttachedOrCreate(ModAttachments.IMPLANT);
      if (implant.is(ModItems.SANDEVISTAN_DAVID)) {
         return 0.15F;
      }

      CyberwareTier tier = CyberwareUpgradeHelper.getTier(implant);

      return switch (tier) {
         case TIER_1, TIER_2 -> 0.25F;
         case TIER_3, TIER_4 -> 0.2F;
         case TIER_5, TIER_5_PLUS, TIER_5_PLUS_PLUS -> 0.15F;
      };
   }

   private static void updateSlowedPlayers(MinecraftServer server) {
      double r2 = 900.0;

      for (ServerPlayer p : server.getPlayerList().getPlayers()) {
         float targetScale = 1.0F;
         if (!USERS.contains(p) && !p.isSpectator()) {
            for (ServerPlayer user : USERS) {
               if (user != p && user.level() == p.level() && user.distanceToSqr(p) <= r2) {
                  targetScale = Math.min(targetScale, timeScaleForUser(user));
               }
            }
         }

         applyPlayerTimeScaleAttributes(p, targetScale);
         float prev = PLAYER_TIME_SCALES.getOrDefault(p.getUUID(), 1.0F);
         if (Math.abs(prev - targetScale) > 0.005F) {
            if (targetScale >= 0.995F) {
               PLAYER_TIME_SCALES.remove(p.getUUID());
            } else {
               PLAYER_TIME_SCALES.put(p.getUUID(), targetScale);
            }

            ServerPlayNetworking.send(p, new FreezePayload(targetScale));
         }
      }

      PLAYER_TIME_SCALES.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
   }

   private static void applyPlayerTimeScaleAttributes(ServerPlayer player, float scale) {
      boolean slowed = scale < 0.99F;
      double delta = scale - 1.0;
      double jumpDelta = Math.sqrt(Math.max(0.05, scale)) - 1.0;
      setTotalMult(player.getAttribute(Attributes.MOVEMENT_SPEED), SLOW_MOVE_ID, delta, slowed);
      setTotalMult(player.getAttribute(Attributes.ATTACK_SPEED), SLOW_ATK_ID, delta, slowed);
      setTotalMult(player.getAttribute(Attributes.BLOCK_BREAK_SPEED), SLOW_MINE_ID, delta, slowed);
      setTotalMult(player.getAttribute(Attributes.GRAVITY), SLOW_GRAVITY_ID, delta, slowed);
      setTotalMult(player.getAttribute(Attributes.JUMP_STRENGTH), SLOW_JUMP_ID, jumpDelta, slowed);
   }

   private static void setTotalMult(@Nullable AttributeInstance attr, ResourceLocation id, double amount, boolean on) {
      if (attr != null) {
         AttributeModifier existing = attr.getModifier(id);
         if (on) {
            if (existing == null || Math.abs(existing.amount() - amount) > 1.0E-4) {
               if (existing != null) {
                  attr.removeModifier(id);
               }

               attr.addTransientModifier(new AttributeModifier(id, amount, Operation.ADD_MULTIPLIED_TOTAL));
            }
         } else if (existing != null) {
            attr.removeModifier(id);
         }
      }
   }

   public static float getPlayerTimeScale(@Nullable Player player) {
      return player == null ? 1.0F : PLAYER_TIME_SCALES.getOrDefault(player.getUUID(), 1.0F);
   }

   public static boolean isZoneFrozen(Entity entity) {
      if (!(entity instanceof Player) && entity.countPlayerPassengers() <= 0) {
         if (entity instanceof PlsProjectileEntity pls && pls.bypassesTimeDilation()) {
            return false;
         } else {
            return entity.level().isClientSide() ? clientFrozen.test(entity) : !stepTick && inServerZone(entity);
         }
      } else {
         return false;
      }
   }

   public static boolean inServerZone(Entity entity) {
      if (!USERS.isEmpty() && !entity.level().isClientSide()) {
         double r2 = 900.0;

         for (ServerPlayer user : USERS) {
            if (user.level() == entity.level() && user.distanceToSqr(entity) <= r2) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static List<ServerPlayer> users() {
      return USERS;
   }
}
