package com.smi7i.sandevistan.client;

import com.smi7i.sandevistan.ModSounds;
import com.smi7i.sandevistan.SandevistanManager;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import javax.sound.sampled.AudioFormat;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.sound.v1.FabricSoundInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public final class SandevistanSounds {
   private static final float START_VOLUME = 1.0F;
   private static final float EXIT_VOLUME = 1.0F;
   private static final float HUM_VOLUME = 0.7F;
   private static final float PSYCHOSIS_START_VOLUME = 1.0F;
   private static final float DISTORTION_VOLUME = 0.8F;
   private static final int HUM_FADE_TICKS = 15;
   private static final int DISTORTION_MIN_GAP = 130;
   private static final int DISTORTION_MAX_GAP = 220;
   private static final Random R = new Random();
   private static boolean prevActive;
   private static boolean prevPsychosis;
   private static SandevistanSounds.ImplantSound hum;
   private static SandevistanSounds.ChargeSound charge;
   private static int distortionTimer;
   private static boolean prevOverheating;
   private static int glitchDelay;
   private static final int OVERHEAT_GLITCH_DELAY = 4;
   private static final float WIND_DOWN_PITCH_STEP = 0.05F;
   private static final int WIND_DOWN_TICKS = 14;
   private static final float MIN_PITCH = 0.5F;
   private static final Set<Integer> REMOTE_ON = new HashSet<>();

   private SandevistanSounds() {
   }

   public static void init() {
      ClientTickEvents.END_CLIENT_TICK.register(SandevistanSounds::tick);
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> {
         prevPsychosis = false;
         prevActive = false;
         hum = null;
         charge = null;
      });
   }

   private static void tick(Minecraft mc) {
      if (mc.player != null) {
         boolean active = ClientSandevistanState.active;
         boolean psychosis = ClientSandevistanState.psychosis();
         boolean charging = ClientSandevistanState.holdTicks > 0 && !ClientSandevistanState.recharging();
         boolean chargePlaying = charge != null && mc.getSoundManager().isActive(charge) && !charge.windingDown();
         if (charging && !active && !chargePlaying) {
            charge = new SandevistanSounds.ChargeSound();
            mc.getSoundManager().play(charge);
         }

         if (active && !prevActive && !chargePlaying) {
            play(mc, ModSounds.START, 1.0F);
         }

         if (!active && prevActive && !psychosis) {
            play(mc, ModSounds.EXIT, 1.0F);
         }

         if (psychosis && !prevPsychosis) {
            play(mc, ModSounds.PSYCHOSIS_START, 1.0F);
            distortionTimer = 60 + R.nextInt(60);
         }

         boolean hasSandy = SandevistanManager.hasAnySandevistan(mc.player);
         if (!psychosis && prevPsychosis && hasSandy) {
            play(mc, ModSounds.EXIT, 1.0F);
         }

         boolean overheating = ClientSandevistanState.overheatTicks > 0;
         if (overheating && !prevOverheating && !psychosis) {
            glitchDelay = 4;
            distortionTimer = 50 + R.nextInt(50);
         }

         if (glitchDelay > 0 && --glitchDelay == 0) {
            play(mc, ModSounds.PSYCHOSIS_START, 1.0F);
         }

         if ((psychosis || overheating) && --distortionTimer <= 0) {
            play(mc, ModSounds.PSYCHOSIS_DISTORTION, 0.8F);
            distortionTimer = 130 + R.nextInt(91);
         }

         prevOverheating = overheating;
         boolean wantHum = active || psychosis && hasSandy;
         if (wantHum && (hum == null || !mc.getSoundManager().isActive(hum) || hum.fadingOut())) {
            hum = new SandevistanSounds.ImplantSound(
               ModSounds.HUM,
               0.7F,
               true,
               () -> ClientSandevistanState.active || ClientSandevistanState.psychosis() && SandevistanManager.hasAnySandevistan(mc.player)
            );
            mc.getSoundManager().play(hum);
         }

         prevActive = active;
         prevPsychosis = psychosis;
         tickOtherPlayers(mc);
      }
   }

   private static void tickOtherPlayers(Minecraft mc) {
      Set<Integer> now = new HashSet<>();

      for (Player p : mc.level.players()) {
         if (p != mc.player && ClientZones.isActive(p.getId())) {
            now.add(p.getId());
            if (!REMOTE_ON.contains(p.getId())) {
               mc.getSoundManager().play(new SandevistanSounds.RemoteSound(ModSounds.START, p, 1.0F, false));
               mc.getSoundManager().play(new SandevistanSounds.RemoteSound(ModSounds.HUM, p, 0.7F, true));
            }
         }
      }

      for (int id : REMOTE_ON) {
         if (!now.contains(id) && mc.level.getEntity(id) instanceof Player p) {
            mc.getSoundManager().play(new SandevistanSounds.RemoteSound(ModSounds.EXIT, p, 1.0F, false));
         }
      }

      REMOTE_ON.clear();
      REMOTE_ON.addAll(now);
   }

   public static void play(Minecraft mc, SoundEvent event, float volume) {
      play(mc, event, volume, 0.0);
   }

   /** Plays a sound starting at {@code offsetSeconds} (used to resume cutscene audio after rejoining). */
   public static void play(Minecraft mc, SoundEvent event, float volume, double offsetSeconds) {
      mc.getSoundManager().play(new SandevistanSounds.ImplantSound(event, volume, false, null, offsetSeconds));
   }

   private static final class ChargeSound extends AbstractTickableSoundInstance {
      private boolean committed;
      private boolean windingDown;

      ChargeSound() {
         super(ModSounds.START, SoundSource.PLAYERS, RandomSource.create());
         this.looping = false;
         this.delay = 0;
         this.relative = true;
         this.attenuation = Attenuation.NONE;
         this.x = 0.0;
         this.y = 0.0;
         this.z = 0.0;
         this.volume = 1.0F;
         this.pitch = 1.0F;
      }

      boolean windingDown() {
         return this.windingDown;
      }

      public void tick() {
         if (!this.committed) {
            if (ClientSandevistanState.active) {
               this.committed = true;
            } else if (this.windingDown || ClientSandevistanState.holdTicks <= 0) {
               this.windingDown = true;
               this.pitch = Math.max(0.5F, this.pitch - 0.05F);
               this.volume -= 0.071428575F;
               if (this.volume <= 0.01F) {
                  this.stop();
               }
            }
         }
      }
   }

   private static final class ImplantSound extends AbstractTickableSoundInstance implements FabricSoundInstance {
      private final float targetVolume;
      private final BooleanSupplier keepPlaying;
      private final double startOffsetSeconds;
      private boolean fadingOut;

      ImplantSound(SoundEvent event, float volume, boolean loop, BooleanSupplier keepPlaying) {
         this(event, volume, loop, keepPlaying, 0.0);
      }

      ImplantSound(SoundEvent event, float volume, boolean loop, BooleanSupplier keepPlaying, double startOffsetSeconds) {
         super(event, SoundSource.PLAYERS, RandomSource.create());
         this.targetVolume = volume;
         this.keepPlaying = keepPlaying;
         this.startOffsetSeconds = startOffsetSeconds;
         this.looping = loop;
         this.delay = 0;
         this.relative = true;
         this.attenuation = Attenuation.NONE;
         this.x = 0.0;
         this.y = 0.0;
         this.z = 0.0;
         this.volume = keepPlaying != null ? 0.01F : volume;
      }

      boolean fadingOut() {
         return this.fadingOut;
      }

      @Override
      public CompletableFuture<AudioStream> getAudioStream(SoundBufferLibrary loader, ResourceLocation id, boolean repeatInstantly) {
         CompletableFuture<AudioStream> stream = loader.getStream(id, repeatInstantly);
         if (this.startOffsetSeconds <= 0.01) {
            return stream;
         }
         return stream.thenApply(s -> new OffsetAudioStream(s, this.startOffsetSeconds));
      }

      public void tick() {
         if (this.keepPlaying != null) {
            float step = this.targetVolume / 15.0F;
            if (this.keepPlaying.getAsBoolean() && !this.fadingOut) {
               this.volume = Math.min(this.targetVolume, this.volume + step);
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

   /**
    * Wraps a decoded stream and drops the first N PCM bytes so a streamed sound can resume at the
    * current cutscene position instead of restarting from the beginning.
    */
   private static final class OffsetAudioStream implements AudioStream {
      private final AudioStream delegate;
      private final AudioFormat format;
      private long skipBytes;
      private ByteBuffer pending;
      private boolean ended;

      OffsetAudioStream(AudioStream delegate, double offsetSeconds) {
         this.delegate = delegate;
         this.format = delegate.getFormat();
         AudioFormat f = this.format;
         long frames = Math.round(Math.max(0.0, offsetSeconds) * f.getFrameRate());
         this.skipBytes = frames * Math.max(1, f.getFrameSize());
      }

      @Override
      public AudioFormat getFormat() {
         return this.format;
      }

      @Override
      public ByteBuffer read(int size) throws IOException {
         ByteBuffer out = ByteBuffer.allocateDirect(size).order(ByteOrder.LITTLE_ENDIAN);
         while (out.position() < size) {
            if (this.pending != null && this.pending.hasRemaining()) {
               int n = Math.min(this.pending.remaining(), size - out.position());
               byte[] tmp = new byte[n];
               this.pending.get(tmp);
               out.put(tmp);
               if (!this.pending.hasRemaining()) {
                  this.pending = null;
               }
               continue;
            }
            if (this.ended) {
               break;
            }
            int request = this.skipBytes > 0 ? (int)Math.min(this.skipBytes, 16384L) : Math.min(size, 16384);
            ByteBuffer chunk = this.delegate.read(Math.max(2, request));
            if (chunk == null || !chunk.hasRemaining()) {
               this.ended = true;
               break;
            }
            if (this.skipBytes > 0) {
               int toSkip = (int)Math.min(this.skipBytes, chunk.remaining());
               chunk.position(chunk.position() + toSkip);
               this.skipBytes -= toSkip;
            }
            if (chunk.hasRemaining()) {
               this.pending = chunk.slice();
            }
         }
         out.flip();
         return out;
      }

      @Override
      public void close() throws IOException {
         this.delegate.close();
      }
   }

   private static final class RemoteSound extends AbstractTickableSoundInstance {
      private final Entity target;
      private final float targetVolume;
      private boolean fading;

      RemoteSound(SoundEvent event, Entity target, float volume, boolean loop) {
         super(event, SoundSource.PLAYERS, RandomSource.create());
         this.target = target;
         this.targetVolume = volume;
         this.looping = loop;
         this.delay = 0;
         this.attenuation = Attenuation.LINEAR;
         this.volume = loop ? 0.01F : volume;
         this.x = target.getX();
         this.y = target.getY();
         this.z = target.getZ();
      }

      public void tick() {
         if (this.target.isRemoved()) {
            this.stop();
         } else {
            this.x = this.target.getX();
            this.y = this.target.getY();
            this.z = this.target.getZ();
            if (this.looping) {
               float step = this.targetVolume / 15.0F;
               if (!this.fading && ClientZones.isActive(this.target.getId())) {
                  this.volume = Math.min(this.targetVolume, this.volume + step);
               } else {
                  this.fading = true;
                  this.volume -= step;
                  if (this.volume <= 0.01F) {
                     this.stop();
                  }
               }
            }
         }
      }
   }
}
