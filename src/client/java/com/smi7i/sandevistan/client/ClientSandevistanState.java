package com.smi7i.sandevistan.client;

import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.SandevistanManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public class ClientSandevistanState {
   public static final int HOLD_TICKS = 40;
   public static final float FOV_BOOST = 5.0F;
   public static boolean active;
   public static int ticksLeft;
   public static int streak;
   public static int overheatTicks;
   public static int psychosisTicks;
   public static int holdTicks;
   public static float tint;
   private static float prevTint;
   public static float overheat;
   private static float prevOverheat;
   public static float fovFade;
   public static float energy = 1.0F;
   private static float prevEnergy = 1.0F;
   private static float refillStart;
   private static int refillLeft;
   private static int refillTotal;
   private static boolean prevActive;
   private static boolean prevPsychosis;
   public static final float IDLE_GLOW = 0.18F;
   public static float glow = 0.18F;
   private static float prevGlow = 0.18F;
   public static final float TINT_OUT_SPEED = 0.06F;
   public static final float OVERHEAT_IN_SPEED = 0.25F;
   public static final int OVERHEAT_FADE_TICKS = 60;
   public static int defragTicks;

   public static void update(boolean active, int ticksLeft, int streak, int overheatTicks, int psychosisTicks, int defragTicks) {
      ClientSandevistanState.active = active;
      ClientSandevistanState.ticksLeft = ticksLeft;
      ClientSandevistanState.streak = streak;
      ClientSandevistanState.overheatTicks = overheatTicks;
      ClientSandevistanState.psychosisTicks = psychosisTicks;
      ClientSandevistanState.defragTicks = defragTicks;
   }

   public static boolean defragReady() {
      return streak > 0 && defragTicks <= 0 && !active && !psychosis();
   }

   public static boolean psychosis() {
      return psychosisTicks > 0;
   }

   public static void reset() {
      update(false, 0, 0, 0, 0, 0);
      holdTicks = 0;
      tint = 0.0F;
      prevTint = 0.0F;
      overheat = 0.0F;
      prevOverheat = 0.0F;
      fovFade = 0.0F;
      prevEnergy = 1.0F;
      energy = 1.0F;
      refillTotal = 0;
      refillLeft = 0;
      prevPsychosis = false;
      prevActive = false;
      prevGlow = 0.18F;
      glow = 0.18F;
   }

   public static float chargeProgress() {
      return Math.min(1.0F, holdTicks / 40.0F);
   }

   public static void tickVisuals() {
      prevTint = tint;
      if (active) {
         tint = 1.0F;
      } else if (holdTicks > 0) {
         tint = Math.max(tint, chargeProgress());
      } else {
         tint = tint - tint * 0.06F;
         if (tint < 0.002F) {
            tint = 0.0F;
         }
      }

      prevOverheat = overheat;
      if (overheatTicks > 0) {
         overheatTicks--;
      }

      if (psychosisTicks > 0) {
         psychosisTicks--;
      }

      if (!active && streak > 0 && defragTicks > 0 && !Minecraft.getInstance().isPaused()) {
         defragTicks--;
      }

      LocalPlayer mcPlayer = Minecraft.getInstance().player;
      boolean davidOverload = mcPlayer != null && ModAttachments.isDavidOverload(mcPlayer);
      float overheatTarget = psychosis() ? 1.0F : (davidOverload ? 0.58F : Math.min(1.0F, overheatTicks / 60.0F));
      overheat = overheat + (overheatTarget - overheat) * (overheatTarget > overheat ? 0.25F : 0.1F);
      if (overheat < 0.002F) {
         overheat = 0.0F;
      }

      float fovTarget = active ? 1.0F : 0.0F;
      fovFade = fovFade + (fovTarget - fovFade) * 0.2F;
      if (fovFade < 0.001F) {
         fovFade = 0.0F;
      }

      tickEnergy();
      prevGlow = glow;
      float glowTarget = !active && !psychosis() ? (holdTicks > 0 ? 0.18F + 0.82F * chargeProgress() : 0.18F) : 1.0F;
      glow = glow + (glowTarget - glow) * (glowTarget > glow ? 0.3F : 0.08F);
   }

   private static void tickEnergy() {
      prevEnergy = energy;
      if (active && ticksLeft > 0) {
         ticksLeft--;
      }

      boolean isDavid = Minecraft.getInstance().player != null && SandevistanManager.hasDavidSandevistan(Minecraft.getInstance().player);
      boolean psy = psychosis();
      if (psy && !prevPsychosis) {
         refillStart = 0.0F;
         refillTotal = refillLeft = psychosisTicks + 200;
      } else if (prevActive && !active && !psy) {
         refillStart = isDavid ? 0.0F : energy;
         refillTotal = refillLeft = overheatTicks > 0 ? overheatTicks : (isDavid ? 10 : 100);
      }

      prevActive = active;
      prevPsychosis = psy;
      if (active) {
         energy = isDavid ? 1.0F : Math.max(0.0F, ticksLeft / 200.0F);
      } else if (psy) {
         energy = 0.0F;
         if (refillLeft > 0) {
            refillLeft--;
         }
      } else if (refillLeft > 0) {
         refillLeft--;
         energy = refillStart + (1.0F - refillStart) * (1.0F - (float)refillLeft / Math.max(1, refillTotal));
      } else {
         energy = 1.0F;
      }
   }

   public static float energyForFrame(float partialTick) {
      return prevEnergy + (energy - prevEnergy) * partialTick;
   }

   public static float cooldownSecondsLeft() {
      return refillLeft / 20.0F;
   }

   public static float cooldownProgress() {
      return refillTotal <= 0 ? 1.0F : 1.0F - (float)refillLeft / refillTotal;
   }

   public static boolean recharging() {
      return !active && (refillLeft > 0 || psychosis());
   }

   public static float glowForFrame(float partialTick) {
      return prevGlow + (glow - prevGlow) * partialTick;
   }

   public static float tintForFrame(float partialTick) {
      return smooth(prevTint + (tint - prevTint) * partialTick) * SandevistanConfig.get().filterStrength;
   }

   public static float overheatForFrame(float partialTick) {
      return smooth(prevOverheat + (overheat - prevOverheat) * partialTick);
   }

   public static float overheatFreshness() {
      return Math.min(1.0F, overheatTicks / 200.0F);
   }

   public static boolean anyFilter(float partialTick) {
      return tintForFrame(partialTick) > 0.002F || overheatForFrame(partialTick) > 0.002F;
   }

   private static float smooth(float t) {
      return t * t * (3.0F - 2.0F * t);
   }

   public static float fovBoost() {
      return 5.0F * fovFade;
   }
}
