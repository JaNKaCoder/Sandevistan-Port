package com.smi7i.sandevistan;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class MonowireServer {
   public static final int MAX_CHARGE = 100;
   public static final double NORMAL_RANGE = 5.0;
   public static final double HEAVY_RANGE = 6.2;
   private static final int NORMAL_COST = 22;
   private static final int HEAVY_COST = 45;
   private static final int RECHARGE_DELAY_TICKS = 14;
   private static final int RECHARGE_PER_TICK = 3;
   private static final int NORMAL_COOLDOWN_TICKS = 7;
   private static final int HEAVY_COOLDOWN_TICKS = 18;
   private static final Map<UUID, MonowireServer.State> STATES = new HashMap<>();

   private MonowireServer() {
   }

   public static void init() {
      ServerTickEvents.END_SERVER_TICK.register(MonowireServer::tick);
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> STATES.remove(handler.player.getUUID()));
      UseItemCallback.EVENT
         .register((UseItemCallback)(player, world, hand) -> isDeployed(player) ? InteractionResultHolder.fail(player.getItemInHand(hand)) : InteractionResultHolder.pass(player.getItemInHand(hand)));
      UseBlockCallback.EVENT
         .register(
            (UseBlockCallback)(player, world, hand, hitResult) -> (InteractionResult)(isDeployed(player) ? InteractionResult.FAIL : InteractionResult.PASS)
         );
   }

   @Nullable
   public static MonowireVariant getVariant(@Nullable Player player) {
      return player == null ? null : MonowireVariant.fromStack((ItemStack)player.getAttachedOrCreate(ModAttachments.ARMS_IMPLANT));
   }

   public static boolean hasMonowire(@Nullable Player player) {
      return getVariant(player) != null;
   }

   public static boolean isDeployed(@Nullable Player player) {
      return hasMonowire(player) && ModAttachments.isMonowireActive(player) && !ModAttachments.hasMech(player);
   }

   public static void onToggle(ServerPlayer player) {
      MonowireVariant variant = getVariant(player);
      if (variant != null && !ModAttachments.hasMech(player) && !player.isSpectator() && player.isAlive()) {
         boolean next = !ModAttachments.isMonowireActive(player);
         player.setAttached(ModAttachments.MONOWIRE_ACTIVE, next);
         if (next && !player.getMainHandItem().isEmpty()) {
            for (int i = 0; i < 9; i++) {
               if (player.getInventory().getItem(i).isEmpty()) {
                  player.getInventory().selected = i;
                  player.connection.send(new ClientboundSetCarriedItemPacket(i));
                  break;
               }
            }
         }

         ServerLevel level = (ServerLevel)player.level();
         if (next) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.MONOWIRE_DEPLOY, SoundSource.PLAYERS, 0.78F, 1.15F);
            SimpleParticleType pType = variant == MonowireVariant.ELECTRIC ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.FLAME;
            level.sendParticles(pType, player.getX(), player.getY() + 1.15, player.getZ(), 10, 0.35, 0.2, 0.35, 0.08);
         } else {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.MONOWIRE_RETRACT, SoundSource.PLAYERS, 0.7F, 1.25F);
         }
      } else {
         if (ModAttachments.isMonowireActive(player)) {
            player.setAttached(ModAttachments.MONOWIRE_ACTIVE, false);
         }
      }
   }

   public static void onWhipAttack(ServerPlayer player, boolean heavy, boolean swingRight) {
      MonowireVariant variant = getVariant(player);
      if (variant != null && isDeployed(player) && !player.isSpectator() && player.isAlive()) {
         ServerLevel level = (ServerLevel)player.level();
         long now = level.getGameTime();
         MonowireServer.State s = STATES.computeIfAbsent(player.getUUID(), k -> new MonowireServer.State());
         if (now >= s.nextAttackTick) {
            boolean sandy = SandevistanManager.isActive(player);
            int cd = heavy ? 18 : 7;
            if (sandy) {
               cd = Math.max(4, cd / 2);
            }

            s.nextAttackTick = now + cd;
            s.lastSwingTick = now;
            int chargeBefore = ModAttachments.monowireCharge(player);
            float chargeRatio = Mth.clamp(chargeBefore / 100.0F, 0.0F, 1.0F);
            int cost = heavy ? 45 : 22;
            player.setAttached(ModAttachments.MONOWIRE_CHARGE, Math.max(0, chargeBefore - cost));
            if (heavy) {
               CyberwareCapacity.onActiveAbilityUse(player, 0.16F);
            }

            float chargeScale = 0.55F + 0.45F * chargeRatio;
            boolean highChargeCrit = chargeBefore >= 70;
            float tierMult = CyberwareUpgradeHelper.statMultiplier((ItemStack)player.getAttachedOrCreate(ModAttachments.ARMS_IMPLANT));
            float dmg = variant.baseDamage * tierMult * chargeScale * (heavy ? 1.35F : 1.0F);
            if (highChargeCrit) {
               dmg *= variant.highChargeCritMult;
            }

            double range = heavy ? 6.2 : 5.0;
            double minDot = heavy ? -0.75 : 0.42;
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle().normalize();
            Vec3 flatLook = new Vec3(look.x, 0.0, look.z);
            if (flatLook.lengthSqr() > 1.0E-4) {
               flatLook = flatLook.normalize();
            } else {
               flatLook = look;
            }

            AABB box = new AABB(eye, eye).inflate(range, 2.2, range);
            List<LivingEntity> candidates = level.getEntitiesOfClass(
               LivingEntity.class, box, e -> e != player && e.isAlive() && !e.isSpectator() && !player.isAlliedTo(e)
            );
            int hitCount = 0;
            boolean allowAutoUpload = heavy;

            for (LivingEntity target : candidates) {
               Vec3 center = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0);
               Vec3 to = center.subtract(eye);
               double dist = to.length();
               if (!(dist > range + target.getBbWidth() * 0.5)) {
                  Vec3 flatTo = new Vec3(to.x, 0.0, to.z);
                  double dot = flatTo.lengthSqr() > 1.0E-4 ? flatTo.normalize().dot(flatLook) : 1.0;
                  if ((!(dot < minDot) || !(dist > 1.5)) && player.hasLineOfSight(target)) {
                     hitCount++;
                     target.hurt(player.damageSources().playerAttack(player), dmg);
                     double kb = heavy ? 1.25 : 0.42;
                     Vec3 pushDir = flatTo.lengthSqr() > 1.0E-4 ? flatTo.normalize() : flatLook;
                     target.setDeltaMovement(
                        target.getDeltaMovement().x * 0.35 + pushDir.x * kb,
                        Math.max(target.getDeltaMovement().y, heavy ? 0.36 : 0.14),
                        target.getDeltaMovement().z * 0.35 + pushDir.z * kb
                     );
                     target.hurtMarked = true;
                     double cx = target.getX();
                     double cy = target.getY() + target.getBbHeight() * 0.55;
                     double cz = target.getZ();
                     switch (variant) {
                        case PHYSICAL:
                           level.sendParticles(ParticleTypes.CRIT, cx, cy, cz, highChargeCrit ? 14 : 7, 0.3, 0.3, 0.3, 0.12);
                           if (highChargeCrit) {
                              level.sendParticles(ParticleTypes.SWEEP_ATTACK, cx, cy, cz, 1, 0.2, 0.2, 0.2, 0.0);
                           }
                           break;
                        case THERMAL:
                           target.igniteForSeconds(heavy ? 6.0F : 4.0F);
                           level.sendParticles(ParticleTypes.FLAME, cx, cy, cz, heavy ? 16 : 9, 0.35, 0.3, 0.35, 0.08);
                           level.sendParticles(ParticleTypes.LAVA, cx, cy, cz, 4, 0.2, 0.2, 0.2, 0.05);
                           break;
                        case ELECTRIC:
                           target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, heavy ? 75 : 50, heavy ? 2 : 1, false, true));
                           target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, heavy ? 75 : 50, 2, false, true));
                           level.sendParticles(ParticleTypes.ELECTRIC_SPARK, cx, cy, cz, heavy ? 20 : 12, 0.35, 0.35, 0.35, 0.16);
                     }

                     if (CyberdeckServer.onMonowireHit(player, target, variant, heavy, allowAutoUpload)) {
                        allowAutoUpload = false;
                     }
                  }
               }
            }

            level.playSound(
               null,
               player.getX(),
               player.getY(),
               player.getZ(),
               heavy ? ModSounds.MONOWIRE_HEAVY : ModSounds.MONOWIRE_WHIP,
               SoundSource.PLAYERS,
               heavy ? 0.95F : 0.78F,
               (heavy ? 0.92F : 1.05F) + chargeRatio * 0.22F
            );
            if (hitCount > 0) {
               if (highChargeCrit && variant == MonowireVariant.PHYSICAL) {
                  level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.85F, 1.35F);
               } else if (variant == MonowireVariant.THERMAL) {
                  level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.45F, 1.55F);
               } else if (variant == MonowireVariant.ELECTRIC) {
                  level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.BOOM_ZAP, SoundSource.PLAYERS, 0.65F, 1.4F);
               }
            }

            Vec3 fxOrigin = player.getEyePosition().add(0.0, -0.22, 0.0);
            MonowireFxPayload fx = new MonowireFxPayload(
               variant.ordinal(), heavy, swingRight, chargeRatio, fxOrigin.x, fxOrigin.y, fxOrigin.z, player.getYRot(), player.getXRot()
            );

            for (ServerPlayer viewer : level.players()) {
               if (viewer.distanceToSqr(player) <= 4096.0) {
                  ServerPlayNetworking.send(viewer, fx);
               }
            }
         }
      }
   }

   private static void tick(MinecraftServer server) {
      for (ServerPlayer player : server.getPlayerList().getPlayers()) {
         MonowireVariant variant = getVariant(player);
         boolean equipped = variant != null;
         boolean inMech = ModAttachments.hasMech(player);
         if ((!equipped || inMech || !player.isAlive()) && ModAttachments.isMonowireActive(player)) {
            player.setAttached(ModAttachments.MONOWIRE_ACTIVE, false);
         }

         if (equipped) {
            int charge = ModAttachments.monowireCharge(player);
            if (charge < 100) {
               MonowireServer.State s = STATES.computeIfAbsent(player.getUUID(), k -> new MonowireServer.State());
               long now = player.level().getGameTime();
               int delay = SandevistanManager.isActive(player) ? 7 : 14;
               if (now - s.lastSwingTick >= delay) {
                  int step = SandevistanManager.isActive(player) ? 6 : 3;
                  player.setAttached(ModAttachments.MONOWIRE_CHARGE, Math.min(100, charge + step));
               }
            }
         }
      }
   }

   private static final class State {
      long nextAttackTick;
      long lastSwingTick;
   }
}
