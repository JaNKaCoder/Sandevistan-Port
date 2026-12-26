package com.smi7i.sandevistan.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.CollectSubmits;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class LeeroyDashRenderer {
   private static final int SEGMENTS = 36;
   private static final List<LeeroyDashRenderer.DashRing> RINGS = new ArrayList<>();

   private LeeroyDashRenderer() {
   }

   public static void init() {
      LevelRenderEvents.COLLECT_SUBMITS.register((CollectSubmits)context -> {
         if (!RINGS.isEmpty()) {
            float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
            submit(context.submitNodeCollector(), context.levelState().cameraRenderState, partial);
         }
      });
   }

   public static void clear() {
      RINGS.clear();
   }

   public static void spawnTrail(Vec3 startPos, Vec3 dir, int color) {
      if (RINGS.size() <= 36) {
         for (int i = 0; i < 3; i++) {
            LeeroyDashRenderer.DashRing r = new LeeroyDashRenderer.DashRing();
            r.x = startPos.x + dir.x * (i * 0.75);
            r.y = startPos.y + 0.15 + i * 0.12;
            r.z = startPos.z + dir.z * (i * 0.75);
            r.color = color;
            r.age = -i;
            r.maxAge = 10;
            RINGS.add(r);
         }
      }
   }

   public static void tick() {
      Iterator<LeeroyDashRenderer.DashRing> it = RINGS.iterator();

      while (it.hasNext()) {
         LeeroyDashRenderer.DashRing r = it.next();
         r.age++;
         if (r.age >= r.maxAge) {
            it.remove();
         }
      }
   }

   private static void submit(SubmitNodeCollector collector, CameraRenderState camera, float partial) {
      Vec3 cam = camera.pos;
      PoseStack pose = new PoseStack();
      pose.translate(-cam.x, -cam.y, -cam.z);
      collector.submitCustomGeometry(pose, GlowRender.type(), (pp, buffer) -> {
         for (LeeroyDashRenderer.DashRing r : RINGS) {
            if (r.age >= 0) {
               drawRing(pp, buffer, r, partial);
            }
         }
      });
   }

   private static void drawRing(Pose pose, VertexConsumer buffer, LeeroyDashRenderer.DashRing r, float partial) {
      float t = Mth.clamp((r.age + partial) / r.maxAge, 0.0F, 1.0F);
      float outerR = 0.35F + 0.85F * t;
      float innerR = Math.max(0.05F, outerR - 0.18F);
      float alpha = (1.0F - t) * 0.8F;
      int outerCol = HoloUi.argb(alpha, r.color);
      int innerCol = HoloUi.argb(0.0F, r.color);
      float y = (float)r.y;

      for (int i = 0; i < 36; i++) {
         double a0 = (Math.PI * 2) * i / 36.0;
         double a1 = (Math.PI * 2) * (i + 1) / 36.0;
         float c0 = (float)Math.cos(a0);
         float s0 = (float)Math.sin(a0);
         float c1 = (float)Math.cos(a1);
         float s1 = (float)Math.sin(a1);
         GlowRender.vertex(buffer, pose, (float)r.x + c0 * innerR, y, (float)r.z + s0 * innerR, innerCol);
         GlowRender.vertex(buffer, pose, (float)r.x + c0 * outerR, y, (float)r.z + s0 * outerR, outerCol);
         GlowRender.vertex(buffer, pose, (float)r.x + c1 * outerR, y, (float)r.z + s1 * outerR, outerCol);
         GlowRender.vertex(buffer, pose, (float)r.x + c1 * innerR, y, (float)r.z + s1 * innerR, innerCol);
      }
   }

   private static final class DashRing {
      double x;
      double y;
      double z;
      int color;
      int age;
      int maxAge;
   }
}
