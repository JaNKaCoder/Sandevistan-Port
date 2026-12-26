package com.smi7i.sandevistan.client;

import com.smi7i.sandevistan.CapriEmotion;
import com.smi7i.sandevistan.CapriRadarRequestPayload;
import com.smi7i.sandevistan.CapriRadarResultPayload;
import com.smi7i.sandevistan.CyberdeckServer;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class CapriRadarClient {
   private static final int HIGHLIGHT_DURATION_TICKS = 280;
   private static final Map<BlockPos, Integer> RADAR_BLOCKS = new HashMap<>();
   private static final Set<Integer> RADAR_ENTITY_IDS = new HashSet<>();
   private static int radarColor = 2943221;
   private static int ticksLeft = 0;

   private CapriRadarClient() {
   }

   public static void init() {
      ClientPlayNetworking.registerGlobalReceiver(CapriRadarResultPayload.TYPE, (payload, context) -> handleResult(payload));
      ClientTickEvents.END_CLIENT_TICK.register(CapriRadarClient::tick);
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> clear());
   }

   public static void clear() {
      RADAR_BLOCKS.clear();
      RADAR_ENTITY_IDS.clear();
      ticksLeft = 0;
   }

   public static void requestScan(String query, int radius) {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      if (player != null && CyberdeckServer.hasCapri(player)) {
         CapriDesktopPet.triggerScanOrHack(55, 2943221, "SCANNING");
         player.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 0.45F, 1.55F);
         ClientPlayNetworking.send(new CapriRadarRequestPayload(query, radius));
      } else {
         CapriDialogueManager.showConfigNotice(Component.translatable("capri.sandevistan.need_chip").getString(), CapriEmotion.SHOCK);
      }
   }

   public static boolean hasActiveBlocks() {
      return ticksLeft > 0 && !RADAR_BLOCKS.isEmpty();
   }

   public static Map<BlockPos, Integer> getRadarBlocks() {
      return ticksLeft > 0 ? Collections.unmodifiableMap(RADAR_BLOCKS) : Collections.emptyMap();
   }

   public static float getRadarAlpha(float partial) {
      if (ticksLeft <= 0) {
         return 0.0F;
      }

      float remain = Mth.clamp((ticksLeft - partial) / 280.0F, 0.0F, 1.0F);
      return remain > 0.25F ? 0.92F : remain / 0.25F * 0.92F;
   }

   public static boolean isEntityHighlighted(Entity entity) {
      return ticksLeft > 0 && entity != null && RADAR_ENTITY_IDS.contains(entity.getId());
   }

   public static int getEntityColor() {
      return radarColor;
   }

   private static void tick(Minecraft mc) {
      if (ticksLeft > 0) {
         if (mc.player != null && mc.level != null && CyberdeckServer.hasCapri(mc.player)) {
            if (!mc.isPaused()) {
               ticksLeft--;
               if (ticksLeft <= 0) {
                  clear();
               }
            }
         } else {
            clear();
         }
      }
   }

   private static void handleResult(CapriRadarResultPayload payload) {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      if (player != null && mc.level != null) {
         RADAR_BLOCKS.clear();
         RADAR_ENTITY_IDS.clear();
         radarColor = payload.colorRgb();

         for (BlockPos pos : payload.blocks()) {
            RADAR_BLOCKS.put(pos, payload.colorRgb());
         }

         RADAR_ENTITY_IDS.addAll(payload.entityIds());
         int total = RADAR_BLOCKS.size() + RADAR_ENTITY_IDS.size();
         boolean ru = CapriAiBrain.isRussianLocale(mc);
         if (total == 0) {
            ticksLeft = 0;
            String msg = ru
               ? "Пусто, чумба... В радиусе " + payload.radius() + " м цель «" + payload.label() + "» не светится."
               : "Nothing on radar, choom... No \"" + payload.label() + "\" within " + payload.radius() + "m.";
            CapriDialogueManager.showWaypointResult(msg, CapriEmotion.SKEPTICAL);
            player.sendSystemMessage(Component.literal("§d[CAPRI RADAR]§r " + msg));
         } else {
            ticksLeft = 280;
            CapriDesktopPet.triggerScanOrHack(90, payload.colorRgb(), "RADAR LOCK");
            CapriDesktopPet.triggerNotificationHop();
            int rings = 0;
            double nearestDist = Double.MAX_VALUE;
            BlockPos nearestPos = null;

            for (BlockPos pos : payload.blocks()) {
               double d = Math.sqrt(player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5));
               if (d < nearestDist) {
                  nearestDist = d;
                  nearestPos = pos;
               }

               if (rings < 8) {
                  KiroshiScanRenderer.spawnTargetPing(new Vec3(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5), 1.0F, payload.colorRgb());
                  rings++;
               }
            }

            for (int id : payload.entityIds()) {
               Entity e = mc.level.getEntity(id);
               if (e != null) {
                  double d = player.distanceTo(e);
                  if (d < nearestDist) {
                     nearestDist = d;
                     nearestPos = e.blockPosition();
                  }

                  if (rings < 10) {
                     KiroshiScanRenderer.spawnTargetPing(e.position(), e.getBbHeight(), payload.colorRgb());
                     rings++;
                  }
               }
            }

            int nearM = nearestDist < 10000.0 ? Math.max(1, (int)Math.round(nearestDist)) : payload.radius();
            String coords = nearestPos != null ? String.format(Locale.ROOT, " [X:%d Y:%d Z:%d]", nearestPos.getX(), nearestPos.getY(), nearestPos.getZ()) : "";
            String comment = ru
               ? String.format(
                  Locale.ROOT, "Скан готов! %s: найдено %d (ближайшая %d м)%s. Подсветила сквозь стены, партнёр~", payload.label(), total, nearM, coords
               )
               : String.format(
                  Locale.ROOT, "Scan locked! %s: %d found (nearest %dm)%s. Highlighted through walls, partner~", payload.label(), total, nearM, coords
               );
            CapriDialogueManager.showWaypointResult(comment, CapriEmotion.EXCITED);
            player.sendSystemMessage(Component.literal("§b[CAPRI RADAR]§r " + comment));
         }
      }
   }
}
