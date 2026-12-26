package com.smi7i.sandevistan.client;

import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.SandevistanManager;
import com.smi7i.sandevistan.client.mech.MechClient;
import com.smi7i.sandevistan.client.mech.MechShowdownClient;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class SandevistanAfterimages {
   public static final int INTERVAL_TICKS = 2;
   public static final float HOLD_PART = 0.6F;
   public static final double MIN_MOVE = 0.35;
   public static final float START_ALPHA = 0.8F;
   public static final float HUE_STEP = 0.03F;
   public static final float START_HUE = 0.333F;
   public static final double HIDE_NEAR = 1.0;
   public static final double SHOW_FAR = 2.5;
   public static final float PSYCHOSIS_HUE_SWING = 0.035F;
   public static final int HALLUCINATION_RGB = 14684192;
   public static final float SATURATION = 1.0F;
   public static final float BRIGHTNESS = 1.0F;
   private static final int FULL_BRIGHT = 15728880;
   private static final Deque<AfterimageRenderState> AFTERIMAGES = new ArrayDeque<>();
   private static long clientTicks;
   private static int nextIndex;
   private static final Map<Integer, Vec3> LAST_POS = new HashMap<>();

   public static int lifetimeTicks() {
      return Math.max(10, Math.round(SandevistanConfig.get().afterimageSeconds * 20.0F));
   }

   public static int maxAfterimages() {
      return Math.max(10, SandevistanConfig.get().afterimageCount);
   }

   public static void init() {
      ClientTickEvents.END_CLIENT_TICK.register(SandevistanAfterimages::tick);
      LevelExtractionEvents.END_EXTRACTION.register(SandevistanAfterimages::addToFrame);
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> clear());
   }

   private static void clear() {
      AFTERIMAGES.clear();
      LAST_POS.clear();
      nextIndex = 0;
   }

   public static boolean hasSandevistanOrShowdown(Player player) {
      return player == null ? false : SandevistanManager.hasAnySandevistan(player) || MechShowdownClient.running(player);
   }

   public static boolean canRenderAfterimage(AfterimageRenderState state) {
      if (state == null) {
         return false;
      } else if (state.allowWithoutSandevistan) {
         return true;
      } else {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) {
            return false;
         } else {
            return state.ownerEntityId < 0
               ? hasSandevistanOrShowdown(mc.player)
               : mc.level.getEntity(state.ownerEntityId) instanceof Player p && hasSandevistanOrShowdown(p);
         }
      }
   }

   private static void tick(Minecraft mc) {
      clientTicks++;
      LocalPlayer player = mc.player;
      if (player != null && mc.level != null) {
         while (!AFTERIMAGES.isEmpty() && clientTicks - AFTERIMAGES.peekFirst().bornTick >= lifetimeTicks()) {
            AFTERIMAGES.pollFirst();
         }

         AFTERIMAGES.removeIf(st -> !canRenderAfterimage(st));
         int interval = mc.player != null && ModAttachments.hasMech(mc.player) ? 4 : 2;
         if (clientTicks % interval == 0L) {
            for (AbstractClientPlayer p : mc.level.players()) {
               if (!hasSandevistanOrShowdown(p)) {
                  LAST_POS.remove(p.getId());
               } else {
                  boolean self = p == player;
                  boolean on = self ? ClientSandevistanState.active || ClientSandevistanState.psychosis() : ClientZones.isActive(p.getId());
                  boolean psychosis = self ? ClientSandevistanState.psychosis() : ClientZones.isPsychosis(p.getId());
                  trySnapshot(mc, p, on, psychosis);
               }
            }

            LAST_POS.keySet().removeIf(id -> mc.level.getEntity(id) == null);

            while (AFTERIMAGES.size() > maxAfterimages()) {
               AFTERIMAGES.pollFirst();
            }
         }
      } else {
         clear();
      }
   }

   private static void trySnapshot(Minecraft mc, AbstractClientPlayer p, boolean on, boolean psychosis) {
      if (!on) {
         LAST_POS.remove(p.getId());
      } else {
         Vec3 pos = p.position();
         Vec3 last = LAST_POS.get(p.getId());
         if (last == null) {
            LAST_POS.put(p.getId(), pos);
         } else if (!(pos.distanceTo(last) < 0.35)) {
            LAST_POS.put(p.getId(), pos);
            AFTERIMAGES.addLast(snapshot(mc, p, psychosis));
         }
      }
   }

   public static void addExternal(AfterimageRenderState state) {
      state.allowWithoutSandevistan = true;
      AFTERIMAGES.addLast(state);
   }

   public static AfterimageRenderState snapshot(Minecraft mc, AbstractClientPlayer player) {
      return snapshot(mc, player, ClientSandevistanState.psychosis());
   }

   public static AfterimageRenderState snapshot(Minecraft mc, AbstractClientPlayer player, boolean psychosis) {
      AvatarRenderer<AbstractClientPlayer> renderer = mc.getEntityRenderDispatcher().getPlayerRenderer(player);
      AfterimageRenderState state = new AfterimageRenderState();
      renderer.extractRenderState(player, state, 1.0F);
      state.nameTag = null;
      state.scoreText = null;
      state.leashStates = null;
      state.shadowPieces.clear();
      state.shadowRadius = 0.0F;
      state.displayFireAnimation = false;
      state.outlineColor = 0;
      state.hasRedOverlay = false;
      state.lightCoords = 15728880;
      state.bornTick = clientTicks;
      state.index = nextIndex++;
      state.psychosis = psychosis;
      state.david = SandevistanManager.hasDavidSandevistan(player);
      state.ownerEntityId = player.getId();
      return state;
   }

   private static float nearCameraFade(AfterimageRenderState state, Vec3 cam) {
      double top = state.y + state.boundingBoxHeight;
      double nearestY = Mth.clamp(cam.y, state.y, top);
      double dx = cam.x - state.x;
      double dy = cam.y - nearestY;
      double dz = cam.z - state.z;
      double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
      float k = (float)Mth.clamp((dist - 1.0) / 1.5, 0.0, 1.0);
      return k * k * (3.0F - 2.0F * k);
   }

   private static void addToFrame(LevelExtractionContext context) {
      SandevistanWorldPass.PENDING.clear();
      boolean ownPass = !IrisCompat.shadersActive();
      List<EntityRenderState> worldList = context.levelState().entityRenderStates;
      float partial = context.deltaTracker().getGameTimeDeltaPartialTick(true);
      Minecraft mc = Minecraft.getInstance();
      if (ownPass && mc.player != null && ClientSandevistanState.anyFilter(partial)) {
         int playerId = mc.player.getId();
         Iterator<EntityRenderState> it = worldList.iterator();

         while (it.hasNext()) {
            EntityRenderState state = it.next();
            if (state instanceof AvatarRenderState avatar && !(state instanceof AfterimageRenderState) && avatar.id == playerId) {
               it.remove();
               SandevistanWorldPass.PENDING.add(state);
               break;
            }
         }
      }

      if (PsychosisSoul.active() && mc.player != null) {
         EntityRenderState body = mc.getEntityRenderDispatcher().extractEntity(mc.player, partial);
         if (ownPass && ClientSandevistanState.anyFilter(partial)) {
            SandevistanWorldPass.PENDING.add(body);
         } else {
            worldList.add(body);
         }
      }

      MechShowdownClient.addToFrame(mc, partial, ownPass && ClientSandevistanState.anyFilter(partial) ? SandevistanWorldPass.PENDING : worldList, worldList);
      EntityRenderState fpBody = MechClient.firstPersonBody(mc, partial);
      if (fpBody != null) {
         if (ownPass && ClientSandevistanState.anyFilter(partial)) {
            SandevistanWorldPass.PENDING.add(fpBody);
         } else {
            worldList.add(fpBody);
         }
      }

      Vec3 camPos = context.camera().position();
      List<AfterimageRenderState> sorted = new ArrayList<>(AFTERIMAGES);
      sorted.sort(
         Comparator.<AfterimageRenderState>comparingDouble(
               s -> (s.x - camPos.x) * (s.x - camPos.x) + (s.y - camPos.y) * (s.y - camPos.y) + (s.z - camPos.z) * (s.z - camPos.z)
            )
            .reversed()
      );

      for (AfterimageRenderState state : sorted) {
         if (canRenderAfterimage(state)) {
            float age = (float)(clientTicks - state.bornTick) + partial;
            float progress = Mth.clamp(age / lifetimeTicks(), 0.0F, 1.0F);
            float fade = progress <= 0.6F ? 1.0F : 1.0F - (progress - 0.6F) / 0.39999998F;
            float alpha = 0.8F * fade * fade * (3.0F - 2.0F * fade) * nearCameraFade(state, camPos);
            if (!(alpha <= 0.01F)) {
               int rgb;
               if (state.psychosis) {
                  float hue = (1.0F + Mth.sin(state.index * 0.5F) * 0.035F) % 1.0F;
                  rgb = Mth.hsvToRgb(hue, 1.0F, 1.0F);
               } else if (state.david) {
                  float hue = (0.37F + state.index * 0.055F) % 1.0F;
                  rgb = Mth.hsvToRgb(hue, 0.96F, 1.0F);
               } else {
                  float hue = (0.333F + state.index * 0.03F) % 1.0F;
                  rgb = Mth.hsvToRgb(hue, 1.0F, 1.0F);
               }

               state.afterimageColor = ARGB.color(alpha, rgb);
               if (ownPass) {
                  SandevistanWorldPass.PENDING.add(state);
               } else {
                  worldList.add(state);
               }
            }
         }
      }

      AfterimageRenderState ghost = PsychosisController.hallucination;
      if (ghost != null && mc.player != null && hasSandevistanOrShowdown(mc.player)) {
         long slice = System.currentTimeMillis() / 90L;
         float flicker = (float)(slice * 2654435761L >>> 16 & 255L) / 255.0F;
         if (flicker > 0.12F) {
            float alpha = (0.45F + 0.45F * flicker) * nearCameraFade(ghost, camPos);
            ghost.afterimageColor = ARGB.color(alpha, 14684192);
            if (alpha > 0.01F) {
               if (ownPass) {
                  SandevistanWorldPass.PENDING.add(ghost);
               } else {
                  worldList.add(ghost);
               }
            }
         }
      }
   }
}
