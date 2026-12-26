package com.smi7i.sandevistan.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import com.smi7i.sandevistan.LeeroyLigamentServer;
import com.smi7i.sandevistan.LegDashPayload;
import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.PerkManager;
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
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class LeeroyLigamentClient {
   public static KeyMapping DASH_KEY;
   private static final int MAX_CHARGES = 2;
   private static final int RECHARGE_TICKS = 50;
   private static final double GROUND_DASH_SPEED = 1.28;
   private static final double AIR_DASH_SPEED = 1.08;
   private static final double SANDEVISTAN_MULT = 1.22;
   private static int charges = 2;
   private static int rechargeProgress = 0;
   private static int hudFadeTicks = 0;
   private static boolean prevDashDown = false;

   private LeeroyLigamentClient() {
   }

   public static void init(Category category) {
      DASH_KEY = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.sandevistan.leeroy_dash", Type.KEYSYM, 71, category));
      LeeroyDashRenderer.init();
      ClientTickEvents.END_CLIENT_TICK.register(LeeroyLigamentClient::tick);
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> reset());
   }

   public static void reset() {
      charges = 2;
      rechargeProgress = 0;
      hudFadeTicks = 0;
      prevDashDown = false;
      LeeroyDashRenderer.clear();
   }

   public static int getCharges() {
      return charges;
   }

   public static int getMaxCharges() {
      return 2;
   }

   public static float getRechargeRatio() {
      if (charges >= 2) {
         return 1.0F;
      }

      Minecraft mc = Minecraft.getInstance();
      int maxTicks = Math.max(15, Math.round(50.0F * PerkManager.leeroyDashCooldownMult(mc.player)));
      return Mth.clamp((float)rechargeProgress / maxTicks, 0.0F, 1.0F);
   }

   private static void tick(Minecraft mc) {
      LeeroyDashRenderer.tick();
      LocalPlayer player = mc.player;
      if (player != null && mc.level != null) {
         boolean equipped = LeeroyLigamentServer.hasLeeroyLigament(player);
         if (!equipped) {
            charges = 2;
            rechargeProgress = 0;
            hudFadeTicks = 0;
            prevDashDown = false;
         } else {
            int effRecharge = Math.max(15, Math.round(50.0F * PerkManager.leeroyDashCooldownMult(player)));
            if (charges < 2) {
               int step = ClientSandevistanState.active ? 2 : 1;
               rechargeProgress += step;
               hudFadeTicks = 30;
               if (rechargeProgress >= effRecharge) {
                  rechargeProgress -= effRecharge;
                  charges++;
                  player.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 0.32F, 1.55F + 0.15F * charges);
                  if (charges == 2) {
                     rechargeProgress = 0;
                  }
               }
            } else if (hudFadeTicks > 0) {
               hudFadeTicks--;
            }

            boolean dashDown = DASH_KEY != null && DASH_KEY.isDown() && mc.gui.screen() == null;
            boolean justPressed = dashDown && !prevDashDown;
            prevDashDown = dashDown;
            if (justPressed && charges > 0) {
               if (!canSkipDash(player)) {
                  performDash(mc, player);
               }
            }
         }
      } else {
         reset();
      }
   }

   private static boolean canSkipDash(LocalPlayer player) {
      if (player.isSpectator() || player.getAbilities().flying || player.isFallFlying()) {
         return true;
      } else if (player.isInWater() || player.isInLava() || player.isPassenger()) {
         return true;
      } else {
         return ModAttachments.hasMech(player) ? true : ClientSandevistanState.psychosis() || PlayerFreeze.frozen();
      }
   }

   private static void performDash(Minecraft mc, LocalPlayer player) {
      charges--;
      hudFadeTicks = 35;
      boolean sandy = ClientSandevistanState.active;
      double speed = (player.onGround() ? 1.28 : 1.08) * (sandy ? 1.22 : 1.0);
      Vec3 dir = resolveDashDirection(mc, player);
      Vec3 currentVel = player.getDeltaMovement();
      double vy = player.onGround() ? Math.max(currentVel.y, 0.16) : Math.max(currentVel.y * 0.45, 0.12);
      player.setDeltaMovement(dir.x * speed, vy, dir.z * speed);
      player.fallDistance = 0.0;
      player.playSound(SoundEvents.BREEZE_SLIDE, 0.75F, sandy ? 1.45F : 1.25F);

      for (int i = 0; i < 12; i++) {
         double ox = (player.getRandom().nextDouble() - 0.5) * 0.6;
         double oy = player.getRandom().nextDouble() * 1.2;
         double oz = (player.getRandom().nextDouble() - 0.5) * 0.6;
         mc.level.addParticle(ParticleTypes.CLOUD, player.getX() + ox, player.getY() + oy, player.getZ() + oz, -dir.x * 0.25, 0.02, -dir.z * 0.25);
      }

      int color = sandy ? 3800938 : 2810048;
      LeeroyDashRenderer.spawnTrail(player.position(), dir, color);
      ClientPlayNetworking.send(new LegDashPayload(sandy));
   }

   private static Vec3 resolveDashDirection(Minecraft mc, LocalPlayer player) {
      float forward = 0.0F;
      float strafe = 0.0F;
      if (mc.options.keyUp.isDown()) {
         forward++;
      }

      if (mc.options.keyDown.isDown()) {
         forward--;
      }

      if (mc.options.keyLeft.isDown()) {
         strafe++;
      }

      if (mc.options.keyRight.isDown()) {
         strafe--;
      }

      float yawRad = player.getYRot() * (float) (Math.PI / 180.0);
      double lookX = -Math.sin(yawRad);
      double lookZ = Math.cos(yawRad);
      if (forward == 0.0F && strafe == 0.0F) {
         return new Vec3(lookX, 0.0, lookZ).normalize();
      }

      double rightX = Math.cos(yawRad);
      double rightZ = Math.sin(yawRad);
      double dx = lookX * forward + rightX * strafe;
      double dz = lookZ * forward + rightZ * strafe;
      Vec3 vec = new Vec3(dx, 0.0, dz);
      return vec.lengthSqr() > 1.0E-4 ? vec.normalize() : new Vec3(lookX, 0.0, lookZ);
   }
}
