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

public final class FortifiedAnklesRenderer {
   private static final int SEGMENTS = 48;
   private static final List<FortifiedAnklesRenderer.Ring> RINGS = new ArrayList<>();

   private FortifiedAnklesRenderer() {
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

   public static void spawnRing(Vec3 pos, int color) {
      if (RINGS.size() <= 24) {
         FortifiedAnklesRenderer.Ring r = new FortifiedAnklesRenderer.Ring();
         r.x = pos.x;
         r.y = pos.y + 0.04;
         r.z = pos.z;
         r.color = color;
         r.age = 0;
         r.maxAge = 12;
         RINGS.add(r);
      }
   }

   public static void tick() {
      Iterator<FortifiedAnklesRenderer.Ring> it = RINGS.iterator();

      while (it.hasNext()) {
         FortifiedAnklesRenderer.Ring r = it.next();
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
         for (FortifiedAnklesRenderer.Ring r : RINGS) {
            drawRing(pp, buffer, r, partial);
         }
      });
   }

   private static void drawRing(Pose pose, VertexConsumer buffer, FortifiedAnklesRenderer.Ring r, float partial) {
      float t = Mth.clamp((r.age + partial) / r.maxAge, 0.0F, 1.0F);
      float eased = 1.0F - (1.0F - t) * (1.0F - t);
      float outerR = 0.25F + 1.35F * eased;
      float innerR = Math.max(0.05F, outerR - 0.22F * (1.0F - t * 0.5F));
      float alpha = (1.0F - t) * 0.85F;
      int outerCol = HoloUi.argb(alpha, r.color);
      int innerCol = HoloUi.argb(0.0F, r.color);
      float y = (float)(r.y - 0.12 * eased);

      for (int i = 0; i < 48; i++) {
         double a0 = (Math.PI * 2) * i / 48.0;
         double a1 = (Math.PI * 2) * (i + 1) / 48.0;
         float c0 = (float)Math.cos(a0);
         float s0 = (float)Math.sin(a0);
         float c1 = (float)Math.cos(a1);
         float s1 = (float)Math.sin(a1);
         float ox0 = (float)r.x + c0 * outerR;
         float oz0 = (float)r.z + s0 * outerR;
         float ox1 = (float)r.x + c1 * outerR;
         float oz1 = (float)r.z + s1 * outerR;
         float ix0 = (float)r.x + c0 * innerR;
         float iz0 = (float)r.z + s0 * innerR;
         float ix1 = (float)r.x + c1 * innerR;
         float iz1 = (float)r.z + s1 * innerR;
         GlowRender.vertex(buffer, pose, ix0, y, iz0, innerCol);
         GlowRender.vertex(buffer, pose, ox0, y, oz0, outerCol);
         GlowRender.vertex(buffer, pose, ox1, y, oz1, outerCol);
         GlowRender.vertex(buffer, pose, ix1, y, iz1, innerCol);
      }
   }

   private static final class Ring {
      double x;
      double y;
      double z;
      int color;
      int age;
      int maxAge;
   }
}
