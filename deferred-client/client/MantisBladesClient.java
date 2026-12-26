package com.smi7i.sandevistan.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import com.smi7i.sandevistan.KiroshiServer;
import com.smi7i.sandevistan.MantisBladesServer;
import com.smi7i.sandevistan.MantisLungePayload;
import com.smi7i.sandevistan.MantisTogglePayload;
import com.smi7i.sandevistan.MantisVariant;
import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.ModSounds;
import com.smi7i.sandevistan.PerkManager;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class MantisBladesClient {
   public static KeyMapping TOGGLE_KEY;
   private static final float DEPLOY_STEP = 0.14F;
   private static final float STOW_STEP = 0.15F;
   private static final int DEPLOY_CINEMATIC_TICKS = 18;
   private static final int CHARGE_TICKS = 7;
   private static final int MIN_CHARGE_TICKS = 4;
   private static final Map<Integer, MantisBladesClient.AnimState> ENTITY_ANIMS = new HashMap<>();
   private static boolean prevToggleDown = false;
   private static boolean prevUseDown = false;
   private static boolean prevLocalDeployed = false;
   private static boolean prevPlayerSwinging = false;
   private static int deployCinematicTick = 0;
   private static int prevDeployCinematicTick = 0;
   private static boolean deployCinematicActive = false;
   private static int chargeTicks = 0;
   private static int prevChargeTicks = 0;
   private static int lungeCooldownTicks = 0;
   private static int lungeCooldownMax = 60;
   private static int lockedTargetId = -1;
   private static float heatBoost = 0.0F;
   private static float prevHeatBoost = 0.0F;
   private static float rightSlash = 0.0F;
   private static float prevRightSlash = 0.0F;
   private static float leftSlash = 0.0F;
   private static float prevLeftSlash = 0.0F;
   private static boolean nextSlashLeft = false;

   private MantisBladesClient() {
   }

   public static void init(Category category) {
      TOGGLE_KEY = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.sandevistan.mantis_toggle", Type.KEYSYM, 67, category));
      MantisSounds.init();
      MantisBladesFx.init();
      ClientTickEvents.END_CLIENT_TICK.register(MantisBladesClient::tick);
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> reset());
   }

   public static void reset() {
      ENTITY_ANIMS.clear();
      prevToggleDown = false;
      prevUseDown = false;
      prevLocalDeployed = false;
      prevPlayerSwinging = false;
      deployCinematicTick = 0;
      prevDeployCinematicTick = 0;
      deployCinematicActive = false;
      chargeTicks = 0;
      prevChargeTicks = 0;
      lungeCooldownTicks = 0;
      lockedTargetId = -1;
      heatBoost = 0.0F;
      prevHeatBoost = 0.0F;
      rightSlash = 0.0F;
      prevRightSlash = 0.0F;
      leftSlash = 0.0F;
      prevLeftSlash = 0.0F;
      nextSlashLeft = false;
      MantisSounds.reset();
      MantisBladesFx.clear();
   }

   public static void onLocalAttack() {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      if (player != null && MantisBladesServer.isCombatReady(player)) {
         triggerDiagonalSlash(mc, player);
      }
   }

   private static void triggerDiagonalSlash(Minecraft mc, LocalPlayer player) {
      MantisVariant variant = MantisBladesServer.getVariant(player);
      if (variant != null) {
         heatBoost = Math.min(1.6F, heatBoost + 0.9F);
         boolean useLeft = nextSlashLeft;
         nextSlashLeft = !nextSlashLeft;
         if (useLeft) {
            leftSlash = 0.01F;
            prevLeftSlash = 0.0F;
         } else {
            rightSlash = 0.01F;
            prevRightSlash = 0.0F;
         }

         MantisSounds.playLocalSwing(mc, useLeft ? 1.12F : 0.96F);
         MantisBladesFx.spawnSlashTrail(player, variant, !useLeft, false);
      }
   }

   private static void tick(Minecraft mc) {
      LocalPlayer player = mc.player;
      if (player != null && mc.level != null) {
         for (Player p : mc.level.players()) {
            MantisBladesClient.AnimState st = ENTITY_ANIMS.computeIfAbsent(p.getId(), k -> new MantisBladesClient.AnimState());
            st.staleTicks = 0;
            st.prevDeploy = st.deploy;
            boolean wantDeployed = MantisBladesServer.isDeployed(p);
            if (wantDeployed) {
               st.deploy = Math.min(1.0F, st.deploy + 0.14F);
            } else {
               st.deploy = Math.max(0.0F, st.deploy - 0.15F);
            }
         }

         Iterator<Entry<Integer, MantisBladesClient.AnimState>> it = ENTITY_ANIMS.entrySet().iterator();

         while (it.hasNext()) {
            MantisBladesClient.AnimState st = it.next().getValue();
            if (++st.staleTicks > 40) {
               it.remove();
            }
         }

         boolean nowDeployed = MantisBladesServer.isDeployed(player);
         if (nowDeployed && !prevLocalDeployed) {
            deployCinematicActive = true;
            deployCinematicTick = 0;
            prevDeployCinematicTick = 0;
            heatBoost = 1.35F;
         } else if (!nowDeployed) {
            deployCinematicActive = false;
            deployCinematicTick = 0;
            prevDeployCinematicTick = 0;
         }

         prevLocalDeployed = nowDeployed;
         prevDeployCinematicTick = deployCinematicTick;
         if (deployCinematicActive) {
            deployCinematicTick++;
            if (deployCinematicTick == 10) {
               MantisSounds.playCrossClang(mc);
               MantisVariant v = MantisBladesServer.getVariant(player);
               if (v != null) {
                  MantisBladesFx.spawnCrossSparks(player, v);
               }
            }

            if (deployCinematicTick >= 18) {
               deployCinematicActive = false;
            }
         }

         prevHeatBoost = heatBoost;
         heatBoost = Math.max(0.0F, heatBoost - 0.075F);
         prevRightSlash = rightSlash;
         if (rightSlash > 0.0F) {
            rightSlash += 0.21F;
            if (rightSlash >= 1.0F) {
               rightSlash = 0.0F;
               prevRightSlash = 0.0F;
            }
         }

         prevLeftSlash = leftSlash;
         if (leftSlash > 0.0F) {
            leftSlash += 0.21F;
            if (leftSlash >= 1.0F) {
               leftSlash = 0.0F;
               prevLeftSlash = 0.0F;
            }
         }

         boolean combatReady = MantisBladesServer.isCombatReady(player);
         boolean swinging = player.swinging;
         if (combatReady && swinging && !prevPlayerSwinging && rightSlash <= 0.0F && leftSlash <= 0.0F) {
            triggerDiagonalSlash(mc, player);
         }

         prevPlayerSwinging = swinging;
         if (lungeCooldownTicks > 0) {
            int step = ClientSandevistanState.active ? 2 : 1;
            lungeCooldownTicks = Math.max(0, lungeCooldownTicks - step);
         }

         boolean hasImplant = MantisBladesServer.hasMantisBlades(player);
         boolean lockedInput = mc.gui.screen() != null || ModAttachments.hasMech(player) || ClientSandevistanState.psychosis() || PlayerFreeze.frozen();
         boolean toggleDown = TOGGLE_KEY != null && TOGGLE_KEY.isDown() && !lockedInput;
         if (toggleDown && !prevToggleDown && hasImplant && !player.isSpectator()) {
            ClientPlayNetworking.send(new MantisTogglePayload());
         }

         prevToggleDown = toggleDown;
         prevChargeTicks = chargeTicks;
         boolean canCharge = combatReady && !lockedInput && !player.isSpectator();
         boolean useDown = canCharge && mc.options.keyUse.isDown();
         if (useDown && lungeCooldownTicks <= 0) {
            if (chargeTicks == 0) {
               MantisVariant v = MantisBladesServer.getVariant(player);
               if (v == MantisVariant.ELECTRIC) {
                  player.playSound(ModSounds.BOOM_ZAP, 0.25F, 1.85F);
               } else if (v == MantisVariant.THERMAL) {
                  player.playSound(SoundEvents.BLAZE_SHOOT, 0.22F, 1.9F);
               } else {
                  MantisSounds.playCrossClang(mc);
               }
            }

            if (chargeTicks < 7) {
               chargeTicks++;
               if (chargeTicks == 7) {
                  player.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 0.35F, 1.85F);
               }
            }

            updateLockedTarget(mc, player);
         } else {
            if (prevUseDown && canCharge && lungeCooldownTicks <= 0 && chargeTicks >= 4) {
               triggerLunge(mc, player);
            }

            chargeTicks = 0;
            lockedTargetId = -1;
         }

         prevUseDown = useDown;
         MantisBladesFx.tick(mc);
      } else {
         reset();
      }
   }

   public static void resetLungeCooldown() {
      lungeCooldownTicks = 0;
   }

   private static void triggerLunge(Minecraft mc, LocalPlayer player) {
      updateLockedTarget(mc, player);
      boolean sandy = ClientSandevistanState.active;
      int baseCd = sandy ? 30 : 60;
      lungeCooldownMax = Math.max(8, Math.round(KiroshiServer.getLungeCooldownTicks(player, baseCd) * PerkManager.dashAndLungeCooldownMult(player)));
      lungeCooldownTicks = lungeCooldownMax;
      heatBoost = 1.65F;
      rightSlash = 0.01F;
      leftSlash = 0.01F;
      prevRightSlash = 0.0F;
      prevLeftSlash = 0.0F;
      player.swing(InteractionHand.MAIN_HAND);
      MantisVariant variant = MantisBladesServer.getVariant(player);
      if (variant != null) {
         MantisBladesFx.spawnSlashTrail(player, variant, true, true);
         MantisBladesFx.spawnSlashTrail(player, variant, false, true);
      }

      SimpleParticleType particle = variant == MantisVariant.ELECTRIC
         ? ParticleTypes.ELECTRIC_SPARK
         : (variant == MantisVariant.PHYSICAL ? ParticleTypes.CRIT : ParticleTypes.FLAME);
      Vec3 look = player.getLookAngle();

      for (int i = 0; i < 12; i++) {
         double ox = (player.getRandom().nextDouble() - 0.5) * 0.55;
         double oy = 0.7 + player.getRandom().nextDouble() * 0.65;
         double oz = (player.getRandom().nextDouble() - 0.5) * 0.55;
         mc.level.addParticle(particle, player.getX() + ox, player.getY() + oy, player.getZ() + oz, -look.x * 0.18, 0.04, -look.z * 0.18);
      }

      ClientPlayNetworking.send(new MantisLungePayload(lockedTargetId));
   }

   private static void updateLockedTarget(Minecraft mc, LocalPlayer player) {
      Vec3 eye = player.getEyePosition();
      Vec3 look = player.getLookAngle().normalize();
      double range = 11.0;
      LivingEntity best = null;
      double bestScore = Double.MAX_VALUE;
      AABB area = new AABB(eye, eye).inflate(range);

      for (LivingEntity e : mc.level
         .getEntitiesOfClass(LivingEntity.class, area, ent -> ent != player && ent.isAlive() && !ent.isSpectator() && !player.isAlliedTo(ent))) {
         Vec3 center = e.position().add(0.0, e.getBbHeight() * 0.55, 0.0);
         Vec3 to = center.subtract(eye);
         double dist = to.length();
         if (!(dist < 1.2) && !(dist > range)) {
            double dot = to.scale(1.0 / dist).dot(look);
            if (!(dot < 0.78) && player.hasLineOfSight(e)) {
               double score = dist * (1.25 - dot);
               if (score < bestScore) {
                  bestScore = score;
                  best = e;
               }
            }
         }
      }

      lockedTargetId = best != null ? best.getId() : -1;
   }

   public static float getDeployProgress(Avatar entity, float partialTick) {
      if (entity == null) {
         return 0.0F;
      } else {
         MantisBladesClient.AnimState st = ENTITY_ANIMS.get(entity.getId());
         if (st != null) {
            return Mth.lerp(partialTick, st.prevDeploy, st.deploy);
         } else {
            return entity instanceof Player p && MantisBladesServer.isDeployed(p) ? 1.0F : 0.0F;
         }
      }
   }

   public static float getDeployCinematicProgress(float partialTick) {
      if (!deployCinematicActive) {
         return -1.0F;
      }

      float t = Mth.lerp(partialTick, prevDeployCinematicTick, deployCinematicTick);
      return Mth.clamp(t / 18.0F, 0.0F, 1.0F);
   }

   public static float getPresentWeight(float partialTick) {
      float t = getDeployCinematicProgress(partialTick);
      return !(t < 0.0F) && !(t > 0.55F) ? Mth.sin(t / 0.55F * (float) Math.PI) : 0.0F;
   }

   public static float getCrossWeight(float partialTick) {
      float t = getDeployCinematicProgress(partialTick);
      if (t >= 0.36F && t <= 0.88F) {
         float local = (t - 0.36F) / 0.52F;
         return Mth.sin(local * (float) Math.PI);
      } else {
         return 0.0F;
      }
   }

   public static boolean shouldRenderFirstPerson(LocalPlayer player, float partialTick) {
      if (player == null || player.isInvisible() || ModAttachments.hasMech(player)) {
         return false;
      } else {
         return !MantisBladesServer.hasMantisBlades(player) ? false : getDeployProgress(player, partialTick) > 0.01F;
      }
   }

   public static float getLungeCharge(float partialTick) {
      return Mth.clamp(Mth.lerp(partialTick, prevChargeTicks, chargeTicks) / 7.0F, 0.0F, 1.0F);
   }

   public static float getHeatBoost(float partialTick) {
      return Mth.lerp(partialTick, prevHeatBoost, heatBoost);
   }

   public static float getRightSlash(float partialTick) {
      return rightSlash <= 0.0F ? 0.0F : Mth.clamp(Mth.lerp(partialTick, prevRightSlash, rightSlash), 0.0F, 1.0F);
   }

   public static float getLeftSlash(float partialTick) {
      return leftSlash <= 0.0F ? 0.0F : Mth.clamp(Mth.lerp(partialTick, prevLeftSlash, leftSlash), 0.0F, 1.0F);
   }

   public static boolean isLungeOnCooldown() {
      return lungeCooldownTicks > 0;
   }

   public static float getLungeCooldownProgress() {
      return lungeCooldownTicks <= 0 ? 1.0F : 1.0F - Mth.clamp((float)lungeCooldownTicks / Math.max(1, lungeCooldownMax), 0.0F, 1.0F);
   }

   public static int getLungeCooldownTicks() {
      return lungeCooldownTicks;
   }

   public static boolean hasLockedTarget() {
      return lockedTargetId >= 0;
   }

   private static final class AnimState {
      float prevDeploy;
      float deploy;
      int staleTicks;
   }
}
