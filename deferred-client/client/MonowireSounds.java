package com.smi7i.sandevistan.client;

import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.ModSounds;
import com.smi7i.sandevistan.MonowireServer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

public final class MonowireSounds {
   private static final float HUM_VOL = 0.16F;
   private static final int FADE_TICKS = 10;
   private static MonowireSounds.WireHumLoop humLoop;

   private MonowireSounds() {
   }

   public static void init() {
      ClientTickEvents.END_CLIENT_TICK.register(MonowireSounds::tick);
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> reset());
   }

   public static void reset() {
      humLoop = null;
   }

   private static void tick(Minecraft mc) {
      LocalPlayer player = mc.player;
      if (player != null && mc.level != null && player.isAlive()) {
         boolean deployed = MonowireServer.isDeployed(player);
         if (deployed && (humLoop == null || !mc.getSoundManager().isActive(humLoop) || humLoop.fadingOut)) {
            humLoop = new MonowireSounds.WireHumLoop(ModSounds.MONOWIRE_HUM, 0.16F);
            mc.getSoundManager().play(humLoop);
         }
      } else {
         humLoop = null;
      }
   }

   private static final class WireHumLoop extends AbstractTickableSoundInstance {
      private final float targetVol;
      boolean fadingOut = false;

      WireHumLoop(SoundEvent event, float targetVol) {
         super(event, SoundSource.PLAYERS, RandomSource.create());
         this.targetVol = targetVol;
         this.looping = true;
         this.delay = 0;
         this.relative = true;
         this.attenuation = Attenuation.NONE;
         this.volume = 0.01F;
         this.pitch = 1.0F;
      }

      public void tick() {
         Minecraft mc = Minecraft.getInstance();
         LocalPlayer p = mc.player;
         boolean keep = p != null && p.isAlive() && MonowireServer.isDeployed(p);
         float step = this.targetVol / 10.0F;
         if (!this.fadingOut && keep) {
            float charge = Mth.clamp(ModAttachments.monowireCharge(p) / 100.0F, 0.0F, 1.0F);
            this.pitch = 0.92F + 0.3F * charge + (MonowireClient.isHoldingHeavy() ? 0.18F : 0.0F);
            this.volume = Math.min(this.targetVol * (0.75F + 0.25F * charge), this.volume + step);
         } else {
            this.fadingOut = true;
            this.volume -= step;
            if (this.volume <= 0.01F) {
               this.stop();
            }
         }
      }
   }
}
