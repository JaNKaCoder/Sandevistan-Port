package com.smi7i.sandevistan.client;

import com.smi7i.sandevistan.CapriEmotion;
import com.smi7i.sandevistan.CapriLocateRequestPayload;
import com.smi7i.sandevistan.CapriWaypointPayload;
import com.smi7i.sandevistan.CyberdeckServer;
import com.smi7i.sandevistan.client.mech.MechShowdownClient;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3fc;

public final class CapriWaypointClient {
   private static final int CYAN = 2943221;
   private static final int MAGENTA = 16059976;
   private static final int NEON_GREEN = 1634912;
   private static final int AMBER = 15775784;
   private static final double ARRIVAL_RADIUS = 16.0;
   @Nullable
   private static CapriWaypointClient.ActiveWaypoint active = null;

   private CapriWaypointClient() {
   }

   public static void init() {
      ClientPlayNetworking.registerGlobalReceiver(CapriWaypointPayload.TYPE, (payload, context) -> handleWaypoint(payload));
      HudElementRegistry.attachElementBefore(
         VanillaHudElements.CROSSHAIR, ResourceLocation.fromNamespaceAndPath("sandevistan", "capri_ar_waypoint"), CapriWaypointClient::renderArMarker
      );
   }

   public static void clear() {
      active = null;
   }

   public static void executeLocateCommand(CapriAiBrain.LocateCommand cmd) {
      if (cmd != null) {
         if ("clear".equalsIgnoreCase(cmd.category())) {
            active = null;
            CapriRadarClient.clear();
         } else if ("scan".equalsIgnoreCase(cmd.category())) {
            CapriRadarClient.requestScan(cmd.target(), 32);
         } else {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && CyberdeckServer.hasCapri(mc.player)) {
               ClientPlayNetworking.send(new CapriLocateRequestPayload(cmd.category(), cmd.target()));
            }
         }
      }
   }

   public static void tick(Minecraft mc) {
      if (active != null) {
         LocalPlayer player = mc.player;
         if (player != null && mc.level != null && CyberdeckServer.hasCapri(player)) {
            if (!player.level().dimension().equals(active.dimension)) {
               active = null;
            } else {
               double dx = active.x + 0.5 - player.getX();
               double dz = active.z + 0.5 - player.getZ();
               if (dx * dx + dz * dz < 256.0) {
                  String reached = active.displayName;
                  active = null;
                  boolean ru = CapriAiBrain.isRussianLocale(mc);
                  String msg = ru
                     ? "Мы на месте, партнёр — " + reached + " прямо перед тобой! AR-метку снимаю."
                     : "Target reached, partner — " + reached + " is right here! Clearing AR pin.";
                  CapriDialogueManager.showWaypointResult(msg, CapriEmotion.WINK);
               }
            }
         } else {
            active = null;
         }
      }
   }

   private static void handleWaypoint(CapriWaypointPayload payload) {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      if (player != null && mc.level != null) {
         boolean ru = CapriAiBrain.isRussianLocale(mc);
         String name = resolveDisplayName(payload.displayName());
         if (!payload.found()) {
            String msg = ru
               ? "Глухо, чумба... Просканировала сектор в радиусе 1600 блоков — «" + name + "» тут не найдено."
               : "Dead signal, choom... Scanned 1600 blocks out — no \"" + name + "\" found in this sector.";
            CapriDialogueManager.showWaypointResult(msg, CapriEmotion.SKEPTICAL);
         } else {
            active = new CapriWaypointClient.ActiveWaypoint(name, payload.x(), payload.y(), payload.z(), player.level().dimension());
            double dx = payload.x() + 0.5 - player.getX();
            double dz = payload.z() + 0.5 - player.getZ();
            int dist = Math.max(1, (int)Math.round(Math.hypot(dx, dz)));
            String relDir = computeRelativeDirection(player.getYRot(), dx, dz, ru);
            String compass = computeCompass(dx, dz, ru);
            String resultLine = ru
               ? String.format(Locale.ROOT, "Цель: %s — %d м (%s, %s) [X: %d, Z: %d]", name, dist, relDir, compass, payload.x(), payload.z())
               : String.format(Locale.ROOT, "Target: %s — %dm (%s, %s) [X: %d, Z: %d]", name, dist, relDir, compass, payload.x(), payload.z());
            CapriDialogueManager.showWaypointResult(resultLine, CapriEmotion.EXCITED);
         }
      }
   }

   private static String resolveDisplayName(String raw) {
      if (raw == null || raw.isBlank()) {
         return "Цель";
      }

      if (raw.startsWith("biome.")) {
         String translated = Component.translatable(raw).getString();
         if (!translated.equals(raw)) {
            return translated;
         }

         int lastDot = raw.lastIndexOf(46);
         String tail = lastDot >= 0 ? raw.substring(lastDot + 1) : raw;
         String clean = tail.replace('_', ' ');
         return clean.isEmpty() ? raw : Character.toUpperCase(clean.charAt(0)) + clean.substring(1);
      } else {
         return raw;
      }
   }

   private static String computeCompass(double dx, double dz, boolean ru) {
      double deg = Math.toDegrees(Math.atan2(dx, -dz));
      double norm = (deg % 360.0 + 360.0) % 360.0;
      int idx = (int)Math.round(norm / 45.0) % 8;
      if (ru) {
         return switch (idx) {
            case 0 -> "С";
            case 1 -> "СВ";
            case 2 -> "В";
            case 3 -> "ЮВ";
            case 4 -> "Ю";
            case 5 -> "ЮЗ";
            case 6 -> "З";
            default -> "СЗ";
         };
      } else {
         return switch (idx) {
            case 0 -> "N";
            case 1 -> "NE";
            case 2 -> "E";
            case 3 -> "SE";
            case 4 -> "S";
            case 5 -> "SW";
            case 6 -> "W";
            default -> "NW";
         };
      }
   }

   private static String computeRelativeDirection(float yawDeg, double dx, double dz, boolean ru) {
      double yawRad = Math.toRadians(yawDeg);
      double fx = -Math.sin(yawRad);
      double fz = Math.cos(yawRad);
      double rx = -Math.cos(yawRad);
      double rz = -Math.sin(yawRad);
      double forwardDot = dx * fx + dz * fz;
      double rightDot = dx * rx + dz * rz;
      double relDeg = Math.toDegrees(Math.atan2(rightDot, forwardDot));
      double abs = Math.abs(relDeg);
      if (abs <= 22.5) {
         return ru ? "прямо по курсу" : "straight ahead";
      }

      if (abs >= 157.5) {
         return ru ? "за спиной" : "behind you";
      }

      if (relDeg > 0.0) {
         if (relDeg <= 67.5) {
            return ru ? "справа-спереди" : "front-right";
         } else if (relDeg <= 112.5) {
            return ru ? "правее" : "to the right";
         } else {
            return ru ? "справа-сзади" : "back-right";
         }
      } else if (relDeg >= -67.5) {
         return ru ? "слева-спереди" : "front-left";
      } else if (relDeg >= -112.5) {
         return ru ? "левее" : "to the left";
      } else {
         return ru ? "слева-сзади" : "back-left";
      }
   }

   private static void renderArMarker(GuiGraphicsExtractor g, DeltaTracker deltaTracker) {
      CapriWaypointClient.ActiveWaypoint wp = active;
      if (wp != null) {
         if (!MechShowdownClient.hideHud()) {
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            if (player != null && mc.level != null && CyberdeckServer.hasCapri(player)) {
               if (player.level().dimension().equals(wp.dimension)) {
                  Camera cam = mc.gameRenderer.getMainCamera();
                  Vec3 camPos = cam.getPosition();
                  double targetX = wp.x + 0.5;
                  double targetY = player.getY() + 1.5;
                  double targetZ = wp.z + 0.5;
                  double relX = targetX - camPos.x;
                  double relY = targetY - camPos.y;
                  double relZ = targetZ - camPos.z;
                  Vector3fc fwd = cam.getLookVector();
                  Vector3fc up = cam.getUpVector();
                  Vector3fc left = cam.getLeftVector();
                  double camZ = relX * fwd.x() + relY * fwd.y() + relZ * fwd.z();
                  double camX = -(relX * left.x() + relY * left.y() + relZ * left.z());
                  double camY = relX * up.x() + relY * up.y() + relZ * up.z();
                  int sw = mc.getWindow().getGuiScaledWidth();
                  int sh = mc.getWindow().getGuiScaledHeight();
                  double cx = sw * 0.5;
                  double cy = sh * 0.5;
                  float fovDeg = Mth.clamp(mc.options.fov().get().floatValue(), 25.0F, 140.0F);
                  double tanHalfY = Math.tan(Math.toRadians(fovDeg * 0.5));
                  double aspect = (double)Math.max(1, sw) / Math.max(1, sh);
                  double tanHalfX = tanHalfY * aspect;
                  int padX = 34;
                  int padY = 26;
                  double halfBoundX = Math.max(12.0, cx - padX);
                  double halfBoundY = Math.max(12.0, cy - padY);
                  double edgeDirX = 0.0;
                  double edgeDirY = 0.0;
                  boolean offScreen;
                  double sx;
                  double sy;
                  if (camZ > 0.05) {
                     double ndcX = camX / (camZ * tanHalfX);
                     double ndcY = camY / (camZ * tanHalfY);
                     sx = cx + ndcX * cx;
                     sy = cy - ndcY * cy;
                     offScreen = sx < padX || sx > sw - padX || sy < padY || sy > sh - padY;
                     if (offScreen) {
                        edgeDirX = sx - cx;
                        edgeDirY = sy - cy;
                     }
                  } else {
                     offScreen = true;
                     edgeDirX = camX;
                     edgeDirY = -camY;
                     if (Math.abs(edgeDirX) < 1.0E-4 && Math.abs(edgeDirY) < 1.0E-4) {
                        edgeDirY = 1.0;
                     }

                     sx = cx;
                     sy = cy;
                  }

                  if (offScreen) {
                     double scaleX = Math.abs(edgeDirX) > 1.0E-5 ? halfBoundX / Math.abs(edgeDirX) : Double.MAX_VALUE;
                     double scaleY = Math.abs(edgeDirY) > 1.0E-5 ? halfBoundY / Math.abs(edgeDirY) : Double.MAX_VALUE;
                     double t = Math.min(scaleX, scaleY);
                     sx = cx + edgeDirX * t;
                     sy = cy + edgeDirY * t;
                  }

                  int mx = Mth.clamp((int)Math.round(sx), padX, sw - padX);
                  int my = Mth.clamp((int)Math.round(sy), padY, sh - padY);
                  int dist = Math.max(1, (int)Math.round(Math.hypot(targetX - player.getX(), targetZ - player.getZ())));
                  long now = System.currentTimeMillis();
                  float flick = HoloUi.flicker(now, 47);
                  float pulse = 0.78F + 0.22F * Mth.sin((float)now * 0.006F);
                  int primaryCol = offScreen ? 15775784 : 2943221;
                  int accentCol = offScreen ? 16059976 : 1634912;
                  drawDiamond(g, mx, my, 6, primaryCol, accentCol, flick * pulse);
                  if (offScreen) {
                     drawEdgeArrow(g, mc.font, mx, my, edgeDirX, edgeDirY, 16059976, flick);
                  }

                  boolean ru = CapriAiBrain.isRussianLocale(mc);
                  String title = wp.displayName.toUpperCase(Locale.ROOT);
                  if (title.length() > 22) {
                     title = title.substring(0, 21) + "…";
                  }

                  String distStr = dist + (ru ? " м" : "m");
                  Font font = mc.font;
                  float titleScale = 0.58F;
                  float distScale = 0.64F;
                  int titleW = Math.round(font.width(title) * titleScale);
                  int distW = Math.round(font.width(distStr) * distScale);
                  int boxW = Math.max(titleW, distW) + 8;
                  int boxH = 14;
                  int lx = Mth.clamp(mx - boxW / 2, 4, sw - boxW - 4);
                  int ly = my + 10 + boxH <= sh - 4 ? my + 10 : my - 10 - boxH;
                  g.fill(lx, ly, lx + boxW, ly + boxH, HoloUi.argb(0.72F * flick, 722191));
                  g.fill(lx, ly, lx + boxW, ly + 1, HoloUi.argb(0.85F * flick, primaryCol));
                  g.fill(lx, ly + boxH - 1, lx + boxW, ly + boxH, HoloUi.argb(0.45F * flick, 16059976));
                  drawScaledText(g, font, title, lx + (boxW - titleW) / 2, ly + 2, primaryCol, 0.96F * flick, titleScale);
                  drawScaledText(g, font, distStr, lx + (boxW - distW) / 2, ly + 8, accentCol, 0.98F * flick, distScale);
               }
            }
         }
      }
   }

   private static void drawDiamond(GuiGraphicsExtractor g, int cx, int cy, int r, int outerRgb, int coreRgb, float alpha) {
      int glowCol = HoloUi.argb(0.24F * alpha, outerRgb);
      g.fill(cx - r - 1, cy - 1, cx + r + 2, cy + 2, glowCol);
      g.fill(cx - 1, cy - r - 1, cx + 2, cy + r + 2, glowCol);
      int darkCol = HoloUi.argb(0.62F * alpha, 656654);
      int edgeCol = HoloUi.argb(0.96F * alpha, outerRgb);

      for (int dy = -r; dy <= r; dy++) {
         int span = r - Math.abs(dy);
         if (span > 1) {
            g.fill(cx - span + 1, cy + dy, cx + span, cy + dy + 1, darkCol);
         }

         g.fill(cx - span, cy + dy, cx - span + 1, cy + dy + 1, edgeCol);
         g.fill(cx + span, cy + dy, cx + span + 1, cy + dy + 1, edgeCol);
      }

      g.fill(cx - 1, cy - 1, cx + 2, cy + 2, HoloUi.argb(0.98F * alpha, coreRgb));
   }

   private static void drawEdgeArrow(GuiGraphicsExtractor g, Font font, int mx, int my, double dirX, double dirY, int rgb, float alpha) {
      double len = Math.hypot(dirX, dirY);
      if (!(len < 1.0E-4)) {
         double nx = dirX / len;
         double ny = dirY / len;
         int ax = mx + (int)Math.round(nx * 12.0);
         int ay = my + (int)Math.round(ny * 12.0);
         String arrow;
         if (Math.abs(nx) > Math.abs(ny)) {
            arrow = nx > 0.0 ? "►" : "◄";
         } else {
            arrow = ny > 0.0 ? "▼" : "▲";
         }

         int aw = Math.round(font.width(arrow) * 0.72F);
         drawScaledText(g, font, arrow, ax - aw / 2, ay - 3, rgb, 0.98F * alpha, 0.72F);
      }
   }

   private static void drawScaledText(GuiGraphicsExtractor g, Font font, String text, int x, int y, int rgb, float alpha, float scale) {
      g.pose().pushMatrix();
      g.pose().translate(x, y);
      g.pose().scale(scale, scale);
      HoloUi.text(g, font, text, 0, 0, rgb, alpha);
      g.pose().popMatrix();
   }

   private record ActiveWaypoint(String displayName, int x, int y, int z, ResourceKey<Level> dimension) {
   }
}
