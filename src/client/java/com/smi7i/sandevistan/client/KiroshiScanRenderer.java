package com.smi7i.sandevistan.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.CollectSubmits;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class KiroshiScanRenderer {
   private static final int SEGMENTS = 72;
   private static final int WAVE_CYAN = 2683135;
   private static final int WAVE_TRAIL = 1087688;
   private static final List<KiroshiScanRenderer.TargetPing> PINGS = new ArrayList<>();
   private static final Map<BlockPos, KiroshiClient.BlockCategory> HIGHLIGHTED_BLOCKS = new HashMap<>();

   private KiroshiScanRenderer() {
   }

   public static void init() {
      LevelRenderEvents.COLLECT_SUBMITS.register((CollectSubmits)context -> {
         if (hasAny()) {
            float partial = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
            submit(context.submitNodeCollector(), context.levelState().cameraRenderState, partial);
         }
      });
   }

   public static void clear() {
      PINGS.clear();
      HIGHLIGHTED_BLOCKS.clear();
   }

   public static void clearBlocks() {
      HIGHLIGHTED_BLOCKS.clear();
   }

   public static void setHighlightedBlocks(Map<BlockPos, KiroshiClient.BlockCategory> blocks) {
      HIGHLIGHTED_BLOCKS.clear();
      HIGHLIGHTED_BLOCKS.putAll(blocks);
   }

   public static void spawnTargetPing(Vec3 pos, float height, int color) {
      if (PINGS.size() <= 80) {
         KiroshiScanRenderer.TargetPing ping = new KiroshiScanRenderer.TargetPing();
         ping.x = pos.x;
         ping.y = pos.y;
         ping.z = pos.z;
         ping.height = Math.max(0.8F, height);
         ping.color = color;
         ping.age = 0;
         ping.maxAge = 16;
         PINGS.add(ping);
      }
   }

   public static void tick() {
      Iterator<KiroshiScanRenderer.TargetPing> it = PINGS.iterator();

      while (it.hasNext()) {
         KiroshiScanRenderer.TargetPing p = it.next();
         p.age++;
         if (p.age >= p.maxAge) {
            it.remove();
         }
      }
   }

   public static boolean hasAny() {
      return KiroshiClient.isScanning() || !PINGS.isEmpty() || !HIGHLIGHTED_BLOCKS.isEmpty() || CapriRadarClient.hasActiveBlocks();
   }

   private static void submit(SubmitNodeCollector collector, CameraRenderState camera, float partial) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && mc.player != null) {
         Vec3 cam = camera.pos;
         Vec3 origin = KiroshiClient.getScanOrigin();
         float scanAge = KiroshiClient.getScanAgeTicks(partial);
         if (KiroshiClient.isScanning() && origin != null) {
            PoseStack pose = new PoseStack();
            pose.translate(-cam.x, -cam.y, -cam.z);
            Level level = mc.level;
            Vec3 center = origin;
            float age = scanAge;
            collector.submitCustomGeometry(pose, GlowRender.type(), (pp, buffer) -> {
               drawGroundWave(pp, buffer, level, center, age, 0.0F, 1.0F, 1.15F);
               drawGroundWave(pp, buffer, level, center, age, 4.0F, 0.55F, 0.75F);
               drawGroundWave(pp, buffer, level, center, age, 8.0F, 0.3F, 0.5F);
            });
         }

         if (!PINGS.isEmpty()) {
            PoseStack pose = new PoseStack();
            pose.translate(-cam.x, -cam.y, -cam.z);
            collector.submitCustomGeometry(pose, GlowRender.type(), (pp, buffer) -> {
               for (KiroshiScanRenderer.TargetPing p : PINGS) {
                  drawTargetLockRing(pp, buffer, p, partial);
               }
            });
         }

         if (!HIGHLIGHTED_BLOCKS.isEmpty()) {
            float alpha = KiroshiClient.getHighlightAlpha(partial);
            if (alpha > 0.02F) {
               float pulse = 0.82F + 0.18F * Mth.sin((float)System.currentTimeMillis() / 220.0F);
               PoseStack pose = new PoseStack();
               pose.translate(-cam.x, -cam.y, -cam.z);
               collector.submitCustomGeometry(pose, RenderTypes.textBackgroundSeeThrough(), (pp, buffer) -> {
                  for (Entry<BlockPos, KiroshiClient.BlockCategory> entry : HIGHLIGHTED_BLOCKS.entrySet()) {
                     drawSeeThroughBlockBox(pp, buffer, entry.getKey(), entry.getValue().color, alpha * pulse);
                  }
               });
            }
         }

         if (CapriRadarClient.hasActiveBlocks()) {
            float rAlpha = CapriRadarClient.getRadarAlpha(partial);
            if (rAlpha > 0.02F) {
               float pulse = 0.8F + 0.2F * Mth.sin((float)System.currentTimeMillis() / 180.0F);
               PoseStack pose = new PoseStack();
               pose.translate(-cam.x, -cam.y, -cam.z);
               Map<BlockPos, Integer> radarBlocks = CapriRadarClient.getRadarBlocks();
               collector.submitCustomGeometry(pose, RenderTypes.textBackgroundSeeThrough(), (pp, buffer) -> {
                  for (Entry<BlockPos, Integer> entry : radarBlocks.entrySet()) {
                     drawSeeThroughBlockBox(pp, buffer, entry.getKey(), entry.getValue(), rAlpha * pulse);
                  }
               });
            }
         }
      }
   }

   private static void drawSeeThroughBlockBox(Pose pose, VertexConsumer buffer, BlockPos pos, int rgb, float alpha) {
      float x0 = pos.getX() + 0.03F;
      float y0 = pos.getY() + 0.03F;
      float z0 = pos.getZ() + 0.03F;
      float x1 = pos.getX() + 0.97F;
      float y1 = pos.getY() + 0.97F;
      float z1 = pos.getZ() + 0.97F;
      int edgeCol = HoloUi.argb(Mth.clamp(alpha * 0.85F, 0.0F, 1.0F), rgb);
      int fillCol = HoloUi.argb(Mth.clamp(alpha * 0.14F, 0.0F, 1.0F), rgb);
      float t = 0.022F;
      drawEdgeX(buffer, pose, x0, x1, y0, z0, t, edgeCol);
      drawEdgeX(buffer, pose, x0, x1, y0, z1, t, edgeCol);
      drawEdgeZ(buffer, pose, z0, z1, y0, x0, t, edgeCol);
      drawEdgeZ(buffer, pose, z0, z1, y0, x1, t, edgeCol);
      drawEdgeX(buffer, pose, x0, x1, y1, z0, t, edgeCol);
      drawEdgeX(buffer, pose, x0, x1, y1, z1, t, edgeCol);
      drawEdgeZ(buffer, pose, z0, z1, y1, x0, t, edgeCol);
      drawEdgeZ(buffer, pose, z0, z1, y1, x1, t, edgeCol);
      drawEdgeY(buffer, pose, y0, y1, x0, z0, t, edgeCol);
      drawEdgeY(buffer, pose, y0, y1, x1, z0, t, edgeCol);
      drawEdgeY(buffer, pose, y0, y1, x0, z1, t, edgeCol);
      drawEdgeY(buffer, pose, y0, y1, x1, z1, t, edgeCol);
      quad2Sided(buffer, pose, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, fillCol);
      quad2Sided(buffer, pose, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, fillCol);
   }

   private static void drawEdgeX(VertexConsumer b, Pose p, float x0, float x1, float y, float z, float t, int col) {
      quad2Sided(b, p, x0, y - t, z, x1, y - t, z, x1, y + t, z, x0, y + t, z, col);
      quad2Sided(b, p, x0, y, z - t, x1, y, z - t, x1, y, z + t, x0, y, z + t, col);
   }

   private static void drawEdgeZ(VertexConsumer b, Pose p, float z0, float z1, float y, float x, float t, int col) {
      quad2Sided(b, p, x, y - t, z0, x, y - t, z1, x, y + t, z1, x, y + t, z0, col);
      quad2Sided(b, p, x - t, y, z0, x + t, y, z0, x + t, y, z1, x - t, y, z1, col);
   }

   private static void drawEdgeY(VertexConsumer b, Pose p, float y0, float y1, float x, float z, float t, int col) {
      quad2Sided(b, p, x - t, y0, z, x + t, y0, z, x + t, y1, z, x - t, y1, z, col);
      quad2Sided(b, p, x, y0, z - t, x, y0, z + t, x, y1, z + t, x, y1, z - t, col);
   }

   private static void quad2Sided(
      VertexConsumer b,
      Pose p,
      float x0,
      float y0,
      float z0,
      float x1,
      float y1,
      float z1,
      float x2,
      float y2,
      float z2,
      float x3,
      float y3,
      float z3,
      int argb
   ) {
      // textBackgroundSeeThrough uses POSITION_COLOR_LIGHTMAP; without the lightmap UV the
      // shader multiplies the colour by zero and the scan boxes are invisible.
      int fullBright = 15728880;
      b.addVertex(p, x0, y0, z0).setColor(argb).setLight(fullBright);
      b.addVertex(p, x1, y1, z1).setColor(argb).setLight(fullBright);
      b.addVertex(p, x2, y2, z2).setColor(argb).setLight(fullBright);
      b.addVertex(p, x3, y3, z3).setColor(argb).setLight(fullBright);
      b.addVertex(p, x3, y3, z3).setColor(argb).setLight(fullBright);
      b.addVertex(p, x2, y2, z2).setColor(argb).setLight(fullBright);
      b.addVertex(p, x1, y1, z1).setColor(argb).setLight(fullBright);
      b.addVertex(p, x0, y0, z0).setColor(argb).setLight(fullBright);
   }

   private static void drawGroundWave(
      Pose pose, VertexConsumer buffer, Level level, Vec3 center, float scanAge, float delayTicks, float intensity, float bandWidth
   ) {
      float effectiveAge = scanAge - delayTicks;
      float activeDuration = 30.0F - delayTicks;
      if (!(effectiveAge <= 0.0F) && !(activeDuration <= 1.0F)) {
         float t = Mth.clamp(effectiveAge / activeDuration, 0.0F, 1.0F);
         float eased = 1.0F - (1.0F - t) * (1.0F - t);
         float outerR = (float)(48.0 * eased);
         if (!(outerR < 0.6F)) {
            float innerR = Math.max(0.2F, outerR - bandWidth);
            float fade = (t < 0.75F ? 1.0F : 1.0F - (t - 0.75F) / 0.25F) * intensity;
            if (!(fade <= 0.02F)) {
               int waveAccent = KiroshiClient.getVisorAccentColor();
               int frontColor = HoloUi.argb(Mth.clamp(0.9F * fade, 0.0F, 1.0F), waveAccent);
               int backColor = HoloUi.argb(0.0F, HoloUi.scale(waveAccent, 0.45F));
               int tickColor = HoloUi.argb(Mth.clamp(0.75F * fade, 0.0F, 1.0F), 15269887);
               float[] cos = new float[73];
               float[] sin = new float[73];
               float[] yOuter = new float[73];
               float[] yInner = new float[73];

               for (int i = 0; i <= 72; i++) {
                  double angle = (Math.PI * 2) * i / 72.0;
                  cos[i] = (float)Math.cos(angle);
                  sin[i] = (float)Math.sin(angle);
                  double ox = center.x + cos[i] * outerR;
                  double oz = center.z + sin[i] * outerR;
                  double ix = center.x + cos[i] * innerR;
                  double iz = center.z + sin[i] * innerR;
                  yOuter[i] = findFloorY(level, ox, oz, center.y);
                  yInner[i] = findFloorY(level, ix, iz, center.y);
               }

               for (int i = 0; i < 72; i++) {
                  float x0Out = (float)center.x + cos[i] * outerR;
                  float z0Out = (float)center.z + sin[i] * outerR;
                  float x1Out = (float)center.x + cos[i + 1] * outerR;
                  float z1Out = (float)center.z + sin[i + 1] * outerR;
                  float x0In = (float)center.x + cos[i] * innerR;
                  float z0In = (float)center.z + sin[i] * innerR;
                  float x1In = (float)center.x + cos[i + 1] * innerR;
                  float z1In = (float)center.z + sin[i + 1] * innerR;
                  GlowRender.vertex(buffer, pose, x0In, yInner[i], z0In, backColor);
                  GlowRender.vertex(buffer, pose, x0Out, yOuter[i], z0Out, frontColor);
                  GlowRender.vertex(buffer, pose, x1Out, yOuter[i + 1], z1Out, frontColor);
                  GlowRender.vertex(buffer, pose, x1In, yInner[i + 1], z1In, backColor);
                  if (delayTicks == 0.0F) {
                     float crestH = 0.24F * fade;
                     int crestTop = HoloUi.argb(0.0F, 2683135);
                     GlowRender.vertex(buffer, pose, x0Out, yOuter[i], z0Out, frontColor);
                     GlowRender.vertex(buffer, pose, x0Out, yOuter[i] + crestH, z0Out, crestTop);
                     GlowRender.vertex(buffer, pose, x1Out, yOuter[i + 1] + crestH, z1Out, crestTop);
                     GlowRender.vertex(buffer, pose, x1Out, yOuter[i + 1], z1Out, frontColor);
                     if (i % 3 == 0) {
                        float tickLen = 1.6F;
                        float txIn = (float)center.x + cos[i] * Math.max(0.2F, outerR - tickLen);
                        float tzIn = (float)center.z + sin[i] * Math.max(0.2F, outerR - tickLen);
                        float tyIn = findFloorY(level, txIn, tzIn, center.y) + 0.02F;
                        float w = 0.045F;
                        float nx = -sin[i] * w;
                        float nz = cos[i] * w;
                        GlowRender.vertex(buffer, pose, txIn - nx, tyIn, tzIn - nz, backColor);
                        GlowRender.vertex(buffer, pose, x0Out - nx, yOuter[i] + 0.02F, z0Out - nz, tickColor);
                        GlowRender.vertex(buffer, pose, x0Out + nx, yOuter[i] + 0.02F, z0Out + nz, tickColor);
                        GlowRender.vertex(buffer, pose, txIn + nx, tyIn, tzIn + nz, backColor);
                     }
                  }
               }
            }
         }
      }
   }

   private static void drawTargetLockRing(Pose pose, VertexConsumer buffer, KiroshiScanRenderer.TargetPing ping, float partial) {
      float t = Mth.clamp((ping.age + partial) / ping.maxAge, 0.0F, 1.0F);
      float alpha = (1.0F - t) * 0.9F;
      if (!(alpha <= 0.02F)) {
         float r = 0.45F + t * 0.55F;
         float ringY = (float)ping.y + ping.height * (0.15F + 0.75F * t);
         float bandH = 0.16F;
         int cTop = HoloUi.argb(0.0F, ping.color);
         int cMid = HoloUi.argb(alpha, ping.color);
         int steps = 24;

         for (int i = 0; i < steps; i++) {
            double a0 = (Math.PI * 2) * i / steps;
            double a1 = (Math.PI * 2) * (i + 1) / steps;
            float x0 = (float)(ping.x + Math.cos(a0) * r);
            float z0 = (float)(ping.z + Math.sin(a0) * r);
            float x1 = (float)(ping.x + Math.cos(a1) * r);
            float z1 = (float)(ping.z + Math.sin(a1) * r);
            GlowRender.vertex(buffer, pose, x0, ringY, z0, cMid);
            GlowRender.vertex(buffer, pose, x0, ringY + bandH, z0, cTop);
            GlowRender.vertex(buffer, pose, x1, ringY + bandH, z1, cTop);
            GlowRender.vertex(buffer, pose, x1, ringY, z1, cMid);
         }
      }
   }

   private static float findFloorY(Level level, double x, double z, double refY) {
      int bx = Mth.floor(x);
      int bz = Mth.floor(z);
      int startY = Mth.floor(refY + 2.5);
      int minY = Math.max(level.getMinBuildHeight(), Mth.floor(refY - 12.0));
      MutableBlockPos pos = new MutableBlockPos();

      for (int y = startY; y >= minY; y--) {
         pos.set(bx, y, bz);
         BlockState state = level.getBlockState(pos);
         if (!state.isAir()) {
            VoxelShape shape = state.getCollisionShape(level, pos);
            if (!shape.isEmpty()) {
               return (float)(y + shape.max(Axis.Y)) + 0.05F;
            }
         }
      }

      return (float)refY + 0.05F;
   }

   private static final class TargetPing {
      double x;
      double y;
      double z;
      float height;
      int color;
      int age;
      int maxAge;
   }
}
