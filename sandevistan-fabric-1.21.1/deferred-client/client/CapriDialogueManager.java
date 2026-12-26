package com.smi7i.sandevistan.client;

import com.smi7i.sandevistan.CapriCue;
import com.smi7i.sandevistan.CapriEmotion;
import com.smi7i.sandevistan.CapriVoicePayload;
import com.smi7i.sandevistan.CyberdeckServer;
import com.smi7i.sandevistan.ModSounds;
import com.smi7i.sandevistan.client.mech.MechShowdownClient;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

public final class CapriDialogueManager {
   public static final int MAGENTA = 16059976;
   public static final int NEON_GREEN = 1634912;
   public static final int VIOLET = 9576703;
   public static final int BG_DARK = 656654;
   public static final int SPRITE_SIZE = 104;
   public static final int HUD_MARGIN = 6;
   private static final long VOICE_MIN_INTERVAL_MS = 2500L;
   private static final long SAME_EVENT_DEDUP_MS = 1000L;
   private static final long INTRO_FRAME_MS = 74L;
   private static final long INTRO_HOLD_LAST_MS = 240L;
   private static final long INTRO_TOTAL_MS = (CapriSprites.INTRO_FRAMES.length - 1) * 74L + 240L;
   private static CapriDialogueManager.CapriVoiceSound activeVoice = null;
   private static long lastVoiceStartMs = 0L;
   private static String lastEventKey = "";
   private static long lastEventMs = 0L;
   private static boolean wasEquipped = false;
   private static long introStartedMs = 0L;
   private static boolean panelActive = false;
   private static boolean thinking = false;
   private static boolean currentIsVoiced = false;
   private static CapriEmotion speechEmotion = CapriEmotion.SMIRK;
   private static String speechText = "";
   private static long speechStartedMs = 0L;
   private static int speechAudioMs = 3500;
   private static int speechDisplayMs = 4600;
   private static float panelSlide = 0.0F;
   private static long lastRenderMs = 0L;
   private static long lastCombatMs = 0L;
   private static long lastHurtMs = 0L;
   private static boolean nearbyHostile = false;
   private static double lastPlayerX = Double.NaN;
   private static double lastPlayerY = Double.NaN;
   private static double lastPlayerZ = Double.NaN;
   private static float lastPlayerYaw = Float.NaN;
   private static long lastActivityMs = 0L;
   private static long nextScanCueMs = 0L;
   private static long nextTargetCueMs = 0L;
   private static int lastMarkedTargetId = -1;

   private CapriDialogueManager() {
   }

   public static void init() {
      ClientPlayNetworking.registerGlobalReceiver(CapriVoicePayload.TYPE, (payload, context) -> handlePayload(payload));
      HudElementRegistry.addLast(ResourceLocation.fromNamespaceAndPath("sandevistan", "capri_call_hud"), CapriDialogueManager::renderHud);
      ClientTickEvents.END_CLIENT_TICK.register(CapriDialogueManager::tick);
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> reset());
      CapriWaypointClient.init();
      CapriDesktopPet.init();
      CapriRadarClient.init();
   }

   public static void reset() {
      stopCurrentVoice();
      wasEquipped = false;
      introStartedMs = 0L;
      panelActive = false;
      thinking = false;
      currentIsVoiced = false;
      speechText = "";
      panelSlide = 0.0F;
      lastVoiceStartMs = 0L;
      lastEventKey = "";
      lastEventMs = 0L;
      lastCombatMs = 0L;
      lastHurtMs = 0L;
      nearbyHostile = false;
      lastPlayerX = Double.NaN;
      lastActivityMs = 0L;
      nextScanCueMs = 0L;
      nextTargetCueMs = 0L;
      lastMarkedTargetId = -1;
      CapriHoloRenderer.clear();
      CapriWaypointClient.clear();
      CapriAiBrain.clearHistory();
      CapriDesktopPet.reset();
      CapriRadarClient.clear();
   }

   public static boolean isEquipped() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null && CyberdeckServer.hasCapri(mc.player);
   }

   public static void askCapri(String question) {
      askCapri(question, null);
   }

   public static void askCapri(String question, @Nullable CompletableFuture<String> screenshotFuture) {
      CapriAiBrain.ask(question, screenshotFuture);
   }

   public static int getPromptAnchorY() {
      return 118;
   }

   private static void startIntroAnimation(long now) {
      if (introStartedMs <= 0L || now - introStartedMs >= 1500L) {
         introStartedMs = now;
      }
   }

   private static void handlePayload(CapriVoicePayload payload) {
      if (isEquipped()) {
         if (payload.isVoiced()) {
            CapriCue cue = CapriCue.byOrdinal(payload.cueOrdinal());
            if (cue == CapriCue.INTRO || cue == CapriCue.INTRO_ALT) {
               startIntroAnimation(System.currentTimeMillis());
            }

            playVoicedCue(cue, payload.spawnHolo(), payload.hasWorldPos(), payload.wx(), payload.wy(), payload.wz());
         } else {
            CapriEmotion emo = CapriEmotion.byOrdinal(payload.emotionOrdinal());
            String text = Component.translatable(payload.textKey()).getString();
            showAmbientReaction(payload.textKey(), text, emo, payload.spawnHolo());
         }
      }
   }

   public static void onScannerOpened() {
      if (isEquipped()) {
         long now = System.currentTimeMillis();
         if (now >= nextScanCueMs) {
            nextScanCueMs = now + 18000L;
            nextTargetCueMs = Math.max(nextTargetCueMs, now + 3200L);
            playVoicedCue(CapriCue.SCAN, false, false, 0.0, 0.0, 0.0);
         }
      }
   }

   public static void onWoundedTargetMarked(LivingEntity target) {
      if (isEquipped() && target != null) {
         long now = System.currentTimeMillis();
         if (now >= nextTargetCueMs) {
            if (target.getId() != lastMarkedTargetId || now >= nextTargetCueMs + 10000L) {
               lastMarkedTargetId = target.getId();
               nextTargetCueMs = now + 15000L;
               playVoicedCue(CapriCue.TARGET, false, false, 0.0, 0.0, 0.0);
            }
         }
      }
   }

   public static void playVoicedCue(CapriCue cue, boolean spawnHolo, boolean hasWorldPos, double wx, double wy, double wz) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && CyberdeckServer.hasCapri(mc.player)) {
         long now = System.currentTimeMillis();
         String eventId = "voice:" + cue.id;
         if (!eventId.equals(lastEventKey) || now - lastEventMs >= 1000L) {
            if (cue.highPriority || now - lastVoiceStartMs >= 2500L) {
               if (!thinking && (!panelActive || currentIsVoiced) || cue.highPriority) {
                  lastEventKey = eventId;
                  lastEventMs = now;
                  lastVoiceStartMs = now;
                  lastActivityMs = now;
                  stopCurrentVoice();
                  activeVoice = new CapriDialogueManager.CapriVoiceSound(cue.soundEvent());
                  mc.getSoundManager().play(activeVoice);
                  thinking = false;
                  panelActive = true;
                  currentIsVoiced = true;
                  speechEmotion = cue.emotion;
                  speechText = Component.translatable(cue.textKey()).getString();
                  speechStartedMs = now;
                  speechAudioMs = Math.max(1800, cue.durationMs);
                  speechDisplayMs = Math.max(speechAudioMs + 1000, computeDisplayDuration(speechText));
                  if (spawnHolo) {
                     boolean combatPose = cue == CapriCue.LAUGH || cue == CapriCue.BUFF || cue == CapriCue.GLITCH;
                     if (hasWorldPos) {
                        CapriHoloRenderer.spawnAtWorldPos(combatPose, cue.emotion == CapriEmotion.GLITCH, wx, wy, wz);
                     } else {
                        CapriHoloRenderer.spawnPeripheral(combatPose, cue.emotion == CapriEmotion.GLITCH);
                     }
                  }
               }
            }
         }
      }
   }

   public static void showAmbientReaction(String eventKey, String text, CapriEmotion emotion, boolean spawnHolo) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && CyberdeckServer.hasCapri(mc.player)) {
         long now = System.currentTimeMillis();
         if (!eventKey.equals(lastEventKey) || now - lastEventMs >= 1000L) {
            if (!thinking && !isVoiceCurrentlyPlaying(mc)) {
               lastEventKey = eventKey;
               lastEventMs = now;
               lastActivityMs = now;
               playDigitalPing(mc, 1.55F);
               thinking = false;
               panelActive = true;
               currentIsVoiced = false;
               speechEmotion = emotion;
               speechText = text;
               speechStartedMs = now;
               speechDisplayMs = computeDisplayDuration(text);
               speechAudioMs = Math.max(1400, Math.min(2800, text.length() * 34));
               CapriDesktopPet.triggerNotificationHop();
               if (spawnHolo) {
                  CapriHoloRenderer.spawnPeripheral(emotion == CapriEmotion.EXCITED, emotion == CapriEmotion.GLITCH);
               }
            }
         }
      }
   }

   public static void beginThinking() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && CyberdeckServer.hasCapri(mc.player)) {
         stopCurrentVoice();
         playDigitalPing(mc, 1.8F);
         long now = System.currentTimeMillis();
         lastActivityMs = now;
         thinking = true;
         panelActive = true;
         currentIsVoiced = false;
         speechEmotion = CapriEmotion.STEALTH;
         speechText = "";
         speechStartedMs = now;
         speechAudioMs = 15000;
         speechDisplayMs = 20000;
      }
   }

   public static void showDialogReply(String text, CapriEmotion emotion) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         stopCurrentVoice();
         playDigitalPing(mc, 1.45F);
         long now = System.currentTimeMillis();
         lastActivityMs = now;
         thinking = false;
         panelActive = true;
         currentIsVoiced = false;
         speechEmotion = emotion != null ? emotion : CapriEmotion.SMIRK;
         speechText = text != null ? text.trim() : "";
         speechStartedMs = now;
         speechDisplayMs = computeDialogDisplayDuration(speechText);
         speechAudioMs = Mth.clamp(1600 + speechText.length() * 14, 1800, 4200);
         CapriDesktopPet.triggerNotificationHop();
      }
   }

   public static void showConfigNotice(String text, CapriEmotion emotion) {
      Minecraft mc = Minecraft.getInstance();
      playDigitalPing(mc, 1.7F);
      long now = System.currentTimeMillis();
      lastActivityMs = now;
      thinking = false;
      panelActive = true;
      currentIsVoiced = false;
      speechEmotion = emotion;
      speechText = text;
      speechStartedMs = now;
      speechDisplayMs = 6000;
      speechAudioMs = 1600;
   }

   public static void showWaypointResult(String text, CapriEmotion emotion) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         stopCurrentVoice();
         playDigitalPing(mc, 1.65F);
         long now = System.currentTimeMillis();
         lastActivityMs = now;
         thinking = false;
         panelActive = true;
         currentIsVoiced = false;
         speechEmotion = emotion != null ? emotion : CapriEmotion.EXCITED;
         speechText = text != null ? text.trim() : "";
         speechStartedMs = now;
         speechDisplayMs = computeDialogDisplayDuration(speechText);
         speechAudioMs = Mth.clamp(1600 + speechText.length() * 14, 1800, 3800);
         CapriAiBrain.recordAssistantMessage(speechText, speechEmotion);
      }
   }

   private static int computeDialogDisplayDuration(String text) {
      int len = text == null ? 0 : text.length();
      return Mth.clamp(6000 + Math.round(len * 28.571428F), 6000, 18000);
   }

   private static int computeDisplayDuration(String text) {
      return computeDialogDisplayDuration(text);
   }

   public static boolean isThinking() {
      return thinking;
   }

   public static boolean isIntroPlaying() {
      return introStartedMs > 0L && System.currentTimeMillis() - introStartedMs < INTRO_TOTAL_MS;
   }

   public static boolean isSpeakingNow() {
      if (panelActive && !thinking) {
         long elapsed = Math.max(0L, System.currentTimeMillis() - speechStartedMs);
         float typeDur = Math.max(700.0F, speechAudioMs * 0.82F);
         return (float)elapsed < typeDur || isVoiceCurrentlyPlaying(Minecraft.getInstance());
      } else {
         return false;
      }
   }

   public static CapriEmotion getCurrentEmotion() {
      return speechEmotion != null ? speechEmotion : CapriEmotion.SMIRK;
   }

   public static ResourceLocation selectTerminalSprite(long now) {
      if (thinking) {
         return CapriSprites.THINKING;
      }

      long elapsed = Math.max(0L, now - speechStartedMs);
      float typeDur = Math.max(700.0F, speechAudioMs * 0.82F);
      boolean speaking = panelActive && ((float)elapsed < typeDur || isVoiceCurrentlyPlaying(Minecraft.getInstance()));
      if (!speaking) {
         if (panelActive) {
            return switch (speechEmotion) {
               case EXCITED -> now / 950L % 2L == 0L ? CapriSprites.SURPRISED : CapriSprites.IDLE_SMIRK;
               case SKEPTICAL -> now / 1150L % 2L == 0L ? CapriSprites.SKEPTICAL : CapriSprites.LOOK_RIGHT;
               case SAD -> CapriSprites.SAD;
               case SHOCK -> now / 600L % 2L == 0L ? CapriSprites.SURPRISED_CLOSED : CapriSprites.SAD;
               case STEALTH -> CapriSprites.LOOK_UP;
               case WINK -> CapriSprites.WINK_CLOSED;
               case GLITCH -> CapriSprites.CEILING_UPSIDE;
               case SMIRK -> CapriSprites.IDLE_SMIRK;
            };
         } else {
            long blinkCycle = now % 3600L;
            if (blinkCycle >= 3380L && blinkCycle < 3440L) {
               return CapriSprites.WINK_HALF;
            } else if (blinkCycle >= 3440L && blinkCycle < 3530L) {
               return CapriSprites.WINK_CLOSED;
            } else if (blinkCycle >= 3530L) {
               return CapriSprites.WINK_HALF;
            } else {
               return now / 7000L % 2L == 0L ? CapriSprites.IDLE_SMIRK : CapriSprites.NEUTRAL;
            }
         }
      } else {
         int mouthIdx = (int)(now / 95L % CapriSprites.LIPSYNC_FRAMES.length);
         if (speechEmotion == CapriEmotion.EXCITED && mouthIdx == 0) {
            return CapriSprites.SURPRISED;
         } else if (speechEmotion == CapriEmotion.SKEPTICAL && mouthIdx == 0) {
            return CapriSprites.SKEPTICAL;
         } else {
            return (speechEmotion == CapriEmotion.SAD || speechEmotion == CapriEmotion.SHOCK) && mouthIdx == 0
               ? CapriSprites.SAD
               : CapriSprites.LIPSYNC_FRAMES[mouthIdx];
         }
      }
   }

   private static boolean isVoiceCurrentlyPlaying(Minecraft mc) {
      return activeVoice != null && mc.getSoundManager().isActive(activeVoice);
   }

   private static void playDigitalPing(Minecraft mc, float pitch) {
      if (mc != null && mc.player != null) {
         mc.getSoundManager().play(new CapriDialogueManager.CapriPingSound(ModSounds.QUICKHACK_SELECT, 0.42F, pitch));
      }
   }

   public static void stopCurrentVoice() {
      Minecraft mc = Minecraft.getInstance();
      SoundManager sm = mc.getSoundManager();
      if (activeVoice != null) {
         sm.stop(activeVoice);
         activeVoice = null;
      }

      for (CapriCue c : CapriCue.values()) {
         sm.stop(c.soundEvent().location(), SoundSource.PLAYERS);
      }
   }

   private static void tick(Minecraft mc) {
      CapriHoloRenderer.tick(mc);
      CapriWaypointClient.tick(mc);
      LocalPlayer player = mc.player;
      if (player != null && mc.level != null) {
         long now = System.currentTimeMillis();
         boolean equipped = CyberdeckServer.hasCapri(player);
         if (equipped && !wasEquipped) {
            startIntroAnimation(now);
            lastActivityMs = now;
         } else if (!equipped && wasEquipped) {
            stopCurrentVoice();
            introStartedMs = 0L;
            if (panelActive && (currentIsVoiced || thinking)) {
               panelActive = false;
               thinking = false;
            }
         }

         wasEquipped = equipped;
         if (equipped) {
            if (Double.isNaN(lastPlayerX)
               || Math.abs(player.getX() - lastPlayerX) > 0.015
               || Math.abs(player.getY() - lastPlayerY) > 0.015
               || Math.abs(player.getZ() - lastPlayerZ) > 0.015
               || Math.abs(player.getYRot() - lastPlayerYaw) > 0.4F
               || player.swinging
               || player.hurtTime > 0
               || player.isCrouching()) {
               lastPlayerX = player.getX();
               lastPlayerY = player.getY();
               lastPlayerZ = player.getZ();
               lastPlayerYaw = player.getYRot();
               lastActivityMs = now;
            }

            if (player.hurtTime > 0) {
               lastHurtMs = now;
               lastCombatMs = now;
            } else if (player.swinging) {
               lastCombatMs = now;
            }

            if (player.tickCount % 10 == 0) {
               AABB near = player.getBoundingBox().inflate(8.0);
               nearbyHostile = !mc.level.getEntitiesOfClass(LivingEntity.class, near, e -> e != player && e.isAlive() && e instanceof Enemy).isEmpty();
            }

            if (panelActive && !thinking && now - speechStartedMs > speechDisplayMs) {
               panelActive = false;
               currentIsVoiced = false;
            }
         }
      } else {
         if (panelActive || wasEquipped) {
            reset();
         }
      }
   }

   private static CapriDialogueManager.SpriteChoice selectSprite(LocalPlayer player, Minecraft mc, long now, boolean isTyping) {
      if (introStartedMs > 0L) {
         long introAge = now - introStartedMs;
         if (introAge >= 0L && introAge < INTRO_TOTAL_MS) {
            int idx = Math.min(CapriSprites.INTRO_FRAMES.length - 1, (int)(introAge / 74L));
            return new CapriDialogueManager.SpriteChoice(CapriSprites.INTRO_FRAMES[idx], CapriDialogueManager.PoseAnchor.NORMAL, idx == 0);
         }

         introStartedMs = 0L;
      }

      boolean highPsychosis = ClientSandevistanState.psychosis() || ClientSandevistanState.streak >= 2;
      if (thinking) {
         ResourceLocation tex = now / 1150L % 2L == 0L ? CapriSprites.THINKING : CapriSprites.LOOK_UP;
         return new CapriDialogueManager.SpriteChoice(tex, CapriDialogueManager.PoseAnchor.NORMAL, false);
      }

      if (!highPsychosis && (!panelActive || speechEmotion != CapriEmotion.GLITCH)) {
         if (player.isCrouching() && !panelActive) {
            return new CapriDialogueManager.SpriteChoice(CapriSprites.CEILING, CapriDialogueManager.PoseAnchor.CEILING, false);
         }

         if (panelActive) {
            boolean speaking = isTyping || isVoiceCurrentlyPlaying(mc);
            if (!speaking) {
               return switch (speechEmotion) {
                  case EXCITED -> new CapriDialogueManager.SpriteChoice(
                     now / 900L % 2L == 0L ? CapriSprites.SURPRISED : CapriSprites.CROUCH, CapriDialogueManager.PoseAnchor.NORMAL, false
                  );
                  case SKEPTICAL -> new CapriDialogueManager.SpriteChoice(
                     now / 1100L % 2L == 0L ? CapriSprites.SKEPTICAL : CapriSprites.LOOK_RIGHT, CapriDialogueManager.PoseAnchor.NORMAL, false
                  );
                  case SAD -> new CapriDialogueManager.SpriteChoice(CapriSprites.SAD, CapriDialogueManager.PoseAnchor.NORMAL, false);
                  case SHOCK -> new CapriDialogueManager.SpriteChoice(
                     now / 550L % 2L == 0L ? CapriSprites.SURPRISED_CLOSED : CapriSprites.SAD, CapriDialogueManager.PoseAnchor.NORMAL, false
                  );
                  case STEALTH -> new CapriDialogueManager.SpriteChoice(CapriSprites.CEILING, CapriDialogueManager.PoseAnchor.CEILING, false);
                  case WINK -> new CapriDialogueManager.SpriteChoice(CapriSprites.WINK_CLOSED, CapriDialogueManager.PoseAnchor.NORMAL, false);
                  case GLITCH -> new CapriDialogueManager.SpriteChoice(CapriSprites.CEILING_UPSIDE, CapriDialogueManager.PoseAnchor.CEILING, true);
                  case SMIRK -> new CapriDialogueManager.SpriteChoice(CapriSprites.SIT_EDGE, CapriDialogueManager.PoseAnchor.SIT_PANEL, false);
               };
            } else {
               int mouthIdx = (int)(now / 95L % CapriSprites.LIPSYNC_FRAMES.length);
               if (speechEmotion == CapriEmotion.EXCITED && mouthIdx == 0) {
                  return new CapriDialogueManager.SpriteChoice(CapriSprites.SURPRISED, CapriDialogueManager.PoseAnchor.NORMAL, false);
               } else if (speechEmotion == CapriEmotion.SKEPTICAL && mouthIdx == 0) {
                  return new CapriDialogueManager.SpriteChoice(CapriSprites.SKEPTICAL, CapriDialogueManager.PoseAnchor.NORMAL, false);
               } else {
                  return (speechEmotion == CapriEmotion.SAD || speechEmotion == CapriEmotion.SHOCK) && mouthIdx == 0
                     ? new CapriDialogueManager.SpriteChoice(CapriSprites.SAD, CapriDialogueManager.PoseAnchor.NORMAL, false)
                     : new CapriDialogueManager.SpriteChoice(CapriSprites.LIPSYNC_FRAMES[mouthIdx], CapriDialogueManager.PoseAnchor.NORMAL, false);
               }
            }
         } else {
            if (player.getHealth() < player.getMaxHealth() * 0.3F || now - lastHurtMs < 2200L) {
               ResourceLocation tex = now - lastHurtMs < 750L ? CapriSprites.SURPRISED_CLOSED : CapriSprites.SAD;
               return new CapriDialogueManager.SpriteChoice(tex, CapriDialogueManager.PoseAnchor.NORMAL, false);
            }

            if (!nearbyHostile && now - lastCombatMs >= 4500L) {
               long idleMs = lastActivityMs == 0L ? 0L : now - lastActivityMs;
               boolean isOverworldNight = player.level().dimension().equals(Level.OVERWORLD) && player.level().getOverworldClockTime() % 24000L >= 13500L;
               if (idleMs <= 32000L && (!isOverworldNight || idleMs <= 14000L)) {
                  if (idleMs <= 20000L && (!isOverworldNight || idleMs <= 5000L)) {
                     long blinkCycle = now % 3600L;
                     if (blinkCycle >= 3380L && blinkCycle < 3440L) {
                        return new CapriDialogueManager.SpriteChoice(CapriSprites.WINK_HALF, CapriDialogueManager.PoseAnchor.NORMAL, false);
                     } else if (blinkCycle >= 3440L && blinkCycle < 3530L) {
                        return new CapriDialogueManager.SpriteChoice(CapriSprites.WINK_CLOSED, CapriDialogueManager.PoseAnchor.NORMAL, false);
                     } else if (blinkCycle >= 3530L) {
                        return new CapriDialogueManager.SpriteChoice(CapriSprites.WINK_HALF, CapriDialogueManager.PoseAnchor.NORMAL, false);
                     } else {
                        long posePhase = now / 9000L % 4L;
                        if (posePhase == 3L) {
                           return new CapriDialogueManager.SpriteChoice(CapriSprites.DOCK_RIGHT, CapriDialogueManager.PoseAnchor.DOCK_RIGHT, false);
                        } else {
                           return posePhase == 1L
                              ? new CapriDialogueManager.SpriteChoice(CapriSprites.NEUTRAL, CapriDialogueManager.PoseAnchor.NORMAL, false)
                              : new CapriDialogueManager.SpriteChoice(CapriSprites.IDLE_SMIRK, CapriDialogueManager.PoseAnchor.NORMAL, false);
                        }
                     }
                  } else {
                     return new CapriDialogueManager.SpriteChoice(CapriSprites.SLEEPY, CapriDialogueManager.PoseAnchor.NORMAL, false);
                  }
               } else {
                  return new CapriDialogueManager.SpriteChoice(CapriSprites.SLEEP, CapriDialogueManager.PoseAnchor.NORMAL, false);
               }
            } else {
               ResourceLocation tex = now - lastCombatMs < 900L ? CapriSprites.SURPRISED : CapriSprites.CROUCH;
               return new CapriDialogueManager.SpriteChoice(tex, CapriDialogueManager.PoseAnchor.NORMAL, false);
            }
         }
      } else {
         ResourceLocation tex = now / 1400L % 3L == 0L ? CapriSprites.CEILING : CapriSprites.CEILING_UPSIDE;
         return new CapriDialogueManager.SpriteChoice(tex, CapriDialogueManager.PoseAnchor.CEILING, true);
      }
   }

   private static void renderHud(GuiGraphicsExtractor g, DeltaTracker deltaTracker) {
      if (!MechShowdownClient.hideHud()) {
         Minecraft mc = Minecraft.getInstance();
         LocalPlayer player = mc.player;
         if (player != null) {
            boolean hasCapri = CyberdeckServer.hasCapri(player);
            if (hasCapri || panelActive) {
               if (!(mc.gui.screen() instanceof CapriPromptScreen)) {
                  long now = System.currentTimeMillis();
                  float dt = lastRenderMs == 0L ? 0.016F : Math.min(0.1F, (float)(now - lastRenderMs) / 1000.0F);
                  lastRenderMs = now;
                  float slideGoal = panelActive ? 1.0F : 0.0F;
                  panelSlide = panelSlide + (slideGoal - panelSlide) * Math.min(1.0F, dt * 11.5F);
                  if (!panelActive && panelSlide < 0.015F) {
                     panelSlide = 0.0F;
                  }

                  long elapsed = Math.max(0L, now - speechStartedMs);
                  float typeDur = Math.max(700.0F, speechAudioMs * 0.82F);
                  boolean isTyping = panelActive && !thinking && (float)elapsed < typeDur;
                  CapriDialogueManager.SpriteChoice choice = selectSprite(player, mc, now, isTyping);
                  int sw = mc.getWindow().getGuiScaledWidth();
                  float flick = HoloUi.flicker(now, 71);
                  int size = 104;
                  boolean showTopRightSprite = isIntroPlaying();
                  int panelFullW = speechText.length() > 160 ? 228 : 196;
                  int panelRightX = showTopRightSprite ? sw - size + 6 : sw - 6;
                  int panelTopY = showTopRightSprite && choice.anchor == CapriDialogueManager.PoseAnchor.SIT_PANEL ? 58 : 10;
                  if (panelSlide > 0.02F) {
                     drawSpeechPanel(g, mc, panelRightX, panelTopY, panelFullW, panelSlide, choice.rgbGlitch, flick, now);
                  }

                  if (showTopRightSprite) {
                     int bob = Math.round(Mth.sin((float)now * 0.0028F) * 2.5F);
                     int drawX = sw - size - 6;
                     int drawY = 6 + bob;
                     if (choice.rgbGlitch) {
                        int shift = now / 55L % 2L == 0L ? 3 : -3;
                        blitSprite(g, choice.texture, drawX + shift, drawY, size, HoloUi.argb(0.42F * flick, 16059976));
                        blitSprite(g, choice.texture, drawX - shift, drawY, size, HoloUi.argb(0.36F * flick, 1634912));
                     }

                     blitSprite(g, choice.texture, drawX, drawY, size, HoloUi.argb(0.96F * flick, 16777215));
                  }

                  if (hasCapri && !(mc.gui.screen() instanceof CapriPromptScreen) && !panelActive && !showTopRightSprite) {
                     String keyTag = "[" + HoloUi.key(CapriCommandsClient.CHAT_KEY) + "] CAPRI  [" + HoloUi.key(CapriCommandsClient.RADIAL_KEY) + "] RADAR";
                     float kScale = 0.52F;
                     int kw = Math.round(mc.font.width(keyTag) * kScale) + 6;
                     int kx = sw - kw - 6;
                     int ky = 6;
                     g.fill(kx, ky, kx + kw, ky + 9, -1207302898);
                     g.fill(kx, ky, kx + kw, ky + 1, HoloUi.argb(0.8F * flick, 16059976));
                     drawScaledText(g, mc.font, keyTag, kx + 3, ky + 2, 1634912, 0.92F * flick, kScale);
                  }
               }
            }
         }
      }
   }

   private static void blitSprite(GuiGraphicsExtractor g, ResourceLocation tex, int x, int y, int size, int argb) {
      g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, 0.0F, 0.0F, size, size, 1254, 1254, 1254, 1254, argb);
   }

   private static void drawSpeechPanel(
      GuiGraphicsExtractor g, Minecraft mc, int rightX, int topY, int fullW, float slide, boolean rgbGlitch, float flick, long now
   ) {
      Font font = mc.font;
      long elapsed = Math.max(0L, now - speechStartedMs);
      String displayStr;
      if (thinking) {
         int dots = (int)(now / 280L % 4L);
         displayStr = Component.translatable("capri.sandevistan.syncing").getString() + ".".repeat(dots);
      } else {
         float typeDur = Math.max(700.0F, speechAudioMs * 0.82F);
         float typeProgress = Mth.clamp((float)elapsed / typeDur, 0.0F, 1.0F);
         int chars = speechText.isEmpty() ? 0 : Mth.clamp(Math.round(speechText.length() * typeProgress), 1, speechText.length());
         displayStr = speechText.substring(0, chars);
         if (typeProgress < 0.99F && now / 160L % 2L == 0L) {
            displayStr = displayStr + "▌";
         }
      }

      int curW = Math.max(18, Math.round(fullW * slide));
      int textAreaW = fullW - 14;
      float textScale = 0.66F;
      List<FormattedCharSequence> wrapped = font.split(Component.literal(displayStr), Math.round(textAreaW / textScale));
      int lines = Math.max(2, Math.min(12, wrapped.size()));
      int panelH = Math.max(40, 22 + lines * 8);
      int x1 = rightX;
      int x0 = x1 - curW;
      int y0 = topY;
      int y1 = y0 + panelH;
      float alpha = Mth.clamp(slide * 1.15F, 0.0F, 1.0F) * flick;
      HoloUi.glow(g, x0, y0, x1, y1, 16059976, 0.2F * alpha, 3);
      g.fillGradient(x0, y0, x1, y1, HoloUi.argb(0.88F * alpha, 1705492), HoloUi.argb(0.92F * alpha, 656654));
      int scanCol = HoloUi.argb(0.08F * alpha, 16059976);

      for (int sy = y0 + 2; sy < y1 - 2; sy += 2) {
         g.fill(x0 + 1, sy, x1 - 1, sy + 1, scanCol);
      }

      int sweepY = y0 + 2 + (int)(now / 40L % Math.max(1, panelH - 4));
      g.fill(x0 + 1, sweepY, x1 - 1, sweepY + 1, HoloUi.argb(0.2F * alpha, 1634912));
      int border = HoloUi.argb(0.85F * alpha, 16059976);
      g.fill(x0, y0, x1, y0 + 1, border);
      g.fill(x0, y1 - 1, x1, y1, border);
      g.fill(x0, y0, x0 + 1, y1, border);
      g.fill(x1 - 1, y0, x1, y1, border);
      g.fill(x0, y0, x0 + 3, y1, HoloUi.argb(0.95F * alpha, 16059976));
      g.fill(x0, y0, x0 + 3, y0 + 11, HoloUi.argb(0.98F * alpha, 1634912));
      if (!(slide < 0.55F)) {
         float textAlpha = Mth.clamp((slide - 0.55F) / 0.45F, 0.0F, 1.0F) * alpha;
         int tx = x0 + 7;
         int ty = y0 + 4;
         drawScaledText(g, font, "CAPRI", tx, ty, 1634912, textAlpha, 0.72F);
         drawScaledText(g, font, "// BLACKWALL", tx + 22, ty + 1, 16059976, 0.94F * textAlpha, 0.58F);
         boolean eqActive = thinking || elapsed < speechAudioMs || isVoiceCurrentlyPlaying(mc);
         drawEqualizer(g, x1 - 36, ty + 1, 10, 7, eqActive, textAlpha, now);
         g.fill(tx, ty + 9, x1 - 5, ty + 10, HoloUi.argb(0.45F * textAlpha, 16059976));
         g.fill(tx, ty + 9, tx + 24, ty + 10, HoloUi.argb(0.9F * textAlpha, 1634912));
         int lineY = ty + 13;
         int colorRgb = thinking ? (now / 260L % 2L == 0L ? 1634912 : 16059976) : (rgbGlitch ? 16770798 : 16773880);
         int textArgb = HoloUi.argb(0.98F * textAlpha, colorRgb);
         int limit = Math.min(12, wrapped.size());

         for (int i = 0; i < limit; i++) {
            g.pose().pushMatrix();
            g.pose().translate(tx, lineY + i * 8);
            g.pose().scale(textScale, textScale);
            g.text(font, wrapped.get(i), 0, 0, textArgb, false);
            g.pose().popMatrix();
         }
      }
   }

   private static void drawEqualizer(GuiGraphicsExtractor g, int x, int y, int bars, int maxH, boolean active, float alpha, long now) {
      for (int i = 0; i < bars; i++) {
         float wave = active ? 0.28F + 0.72F * Math.abs(Mth.sin((float)now * 0.016F + i * 0.92F) * Mth.cos((float)now * 0.01F - i * 0.45F)) : 0.16F;
         int bh = Math.max(1, Math.round(maxH * wave));
         int bx = x + i * 3;
         int col = i % 3 == 0 ? 1634912 : 16059976;
         g.fill(bx, y + maxH - bh, bx + 2, y + maxH, HoloUi.argb((active ? 0.95F : 0.38F) * alpha, col));
      }
   }

   private static void drawScaledText(GuiGraphicsExtractor g, Font font, String text, int x, int y, int rgb, float alpha, float scale) {
      g.pose().pushMatrix();
      g.pose().translate(x, y);
      g.pose().scale(scale, scale);
      HoloUi.text(g, font, text, 0, 0, rgb, alpha);
      g.pose().popMatrix();
   }

   private static final class CapriPingSound extends AbstractTickableSoundInstance {
      CapriPingSound(SoundEvent event, float vol, float pitch) {
         super(event, SoundSource.PLAYERS, RandomSource.create());
         this.looping = false;
         this.delay = 0;
         this.relative = true;
         this.attenuation = Attenuation.NONE;
         this.volume = vol;
         this.pitch = pitch;
      }

      public void tick() {
      }
   }

   private static final class CapriVoiceSound extends AbstractTickableSoundInstance {
      CapriVoiceSound(SoundEvent event) {
         super(event, SoundSource.PLAYERS, RandomSource.create());
         this.looping = false;
         this.delay = 0;
         this.relative = true;
         this.attenuation = Attenuation.NONE;
         this.x = 0.0;
         this.y = 0.0;
         this.z = 0.0;
         this.volume = 0.95F;
         this.pitch = 1.0F;
      }

      public void tick() {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player == null || !CyberdeckServer.hasCapri(mc.player)) {
            this.stop();
         }
      }
   }

   private enum PoseAnchor {
      NORMAL,
      CEILING,
      DOCK_RIGHT,
      SIT_PANEL;
   }

   private record SpriteChoice(ResourceLocation texture, CapriDialogueManager.PoseAnchor anchor, boolean rgbGlitch) {
   }
}
