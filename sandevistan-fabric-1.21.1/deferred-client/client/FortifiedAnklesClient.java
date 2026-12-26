package com.smi7i.sandevistan.client;

import com.smi7i.sandevistan.FortifiedAnklesServer;
import com.smi7i.sandevistan.LegJumpPayload;
import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.PerkManager;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class FortifiedAnklesClient {
   public static final int MAX_CHARGE_TICKS = 20;
   private static final int MIN_CHARGE_TICKS = 4;
   private static final double VANILLA_JUMP_VY = 0.42;
   private static final double MIN_CHARGED_VY = 0.5;
   private static final double MAX_CHARGED_VY = 0.88;
   private static int chargeTicks = 0;
   private static boolean charging = false;

   private FortifiedAnklesClient() {
   }

   public static void init() {
      FortifiedAnklesRenderer.init();
      ClientTickEvents.END_CLIENT_TICK.register(FortifiedAnklesClient::tick);
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> reset());
   }

   public static void reset() {
      chargeTicks = 0;
      charging = false;
      FortifiedAnklesRenderer.clear();
   }

   public static boolean isCharging() {
      return charging && chargeTicks > 0;
   }

   public static float getChargeProgress(float partial) {
      if (charging && chargeTicks > 0) {
         int maxTicks = PerkManager.fortifiedAnklesChargeTicks(Minecraft.getInstance().player);
         return Mth.clamp((chargeTicks + partial) / maxTicks, 0.0F, 1.0F);
      } else {
         return 0.0F;
      }
   }

   public static boolean shouldSuppressVanillaJump() {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      return !canUseChargeJump(mc, player) ? false : charging || player.onGround() && mc.options.keyJump.isDown();
   }

   private static boolean canUseChargeJump(Minecraft mc, LocalPlayer player) {
      if (player == null || mc.level == null) {
         return false;
      } else if (mc.gui.screen() != null) {
         return false;
      } else if (!FortifiedAnklesServer.hasFortifiedAnkles(player)) {
         return false;
      } else if (player.isSpectator() || player.getAbilities().flying || player.isFallFlying()) {
         return false;
      } else if (player.isInWater() || player.isInLava() || player.isPassenger()) {
         return false;
      } else {
         return ModAttachments.hasMech(player) ? false : !ClientSandevistanState.psychosis() && !PlayerFreeze.frozen();
      }
   }

   private static void tick(Minecraft mc) {
      FortifiedAnklesRenderer.tick();
      LocalPlayer player = mc.player;
      if (!canUseChargeJump(mc, player)) {
         chargeTicks = 0;
         charging = false;
      } else {
         int maxTicks = PerkManager.fortifiedAnklesChargeTicks(player);
         boolean jumpDown = mc.options.keyJump.isDown();
         if (jumpDown && player.onGround()) {
            charging = true;
            if (chargeTicks < maxTicks) {
               chargeTicks++;
               if (chargeTicks % 3 == 1 || chargeTicks == maxTicks) {
                  float ratio = (float)chargeTicks / maxTicks;
                  float pitch = chargeTicks == maxTicks ? 1.55F : 0.65F + 0.7F * ratio;
                  player.playSound((SoundEvent)SoundEvents.NOTE_BLOCK_HAT.value(), 0.16F, pitch);
               }
            }
         } else {
            if (charging) {
               int held = chargeTicks;
               chargeTicks = 0;
               charging = false;
               if (player.onGround() && held > 0) {
                  releaseJump(mc, player, held, maxTicks);
               }
            }
         }
      }
   }

   private static void releaseJump(Minecraft mc, LocalPlayer player, int heldTicks, int maxTicks) {
      Vec3 vel = player.getDeltaMovement();
      if (heldTicks < 4) {
         player.setDeltaMovement(vel.x, 0.42, vel.z);
      } else {
         float ratio = Mth.clamp((float)(heldTicks - 4) / Math.max(1, maxTicks - 4), 0.0F, 1.0F);
         double vy = Mth.lerp(ratio, 0.5, 0.88);
         player.setDeltaMovement(vel.x, vy, vel.z);
         player.fallDistance = 0.0;
         float pitch = 1.05F + 0.45F * ratio;
         player.playSound(SoundEvents.BREEZE_JUMP, 0.55F + 0.3F * ratio, pitch);
         int count = 6 + Math.round(10.0F * ratio);

         for (int i = 0; i < count; i++) {
            double ox = (player.getRandom().nextDouble() - 0.5) * 0.5;
            double oz = (player.getRandom().nextDouble() - 0.5) * 0.5;
            mc.level.addParticle(ParticleTypes.CLOUD, player.getX() + ox, player.getY() + 0.05, player.getZ() + oz, ox * 0.25, -0.06, oz * 0.25);
         }

         int ringColor = !(ratio >= 0.99F) && !ClientSandevistanState.active ? 2810048 : 3800938;
         FortifiedAnklesRenderer.spawnRing(player.position(), ringColor);
         ClientPlayNetworking.send(new LegJumpPayload(ratio));
      }
   }
}
