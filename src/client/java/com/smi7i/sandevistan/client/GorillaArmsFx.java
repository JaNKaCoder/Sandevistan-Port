package com.smi7i.sandevistan.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.smi7i.sandevistan.GorillaArmsServer;
import com.smi7i.sandevistan.GorillaVariant;
import com.smi7i.sandevistan.ModAttachments;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.CollectSubmits;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class GorillaArmsFx {
   private static final float SLOW_AGE = 0.35F;
   private static final int RING_SEGMENTS = 36;
   private static final List<GorillaArmsFx.Shockwave> WAVES = new ArrayList<>();
   private static final List<GorillaArmsFx.ChainBolt> BOLTS = new ArrayList<>();
   private static final List<GorillaArmsFx.ImpactSpark> SPARKS = new ArrayList<>();
   private static final Random R = new Random();

   private GorillaArmsFx() {
   }

   public static void init() {
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(h, c) -> clear());
      LevelRenderEvents.COLLECT_SUBMITS.register((CollectSubmits)context -> {
         if (hasAny()) {
            float partial = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
            submit(context.submitNodeCollector(), context.levelState().cameraRenderState, partial);
         }
      });
   }

   public static void clear() {
      WAVES.clear();
      BOLTS.clear();
      SPARKS.clear();
   }

   public static boolean hasAny() {
      return !WAVES.isEmpty() || !BOLTS.isEmpty() || !SPARKS.isEmpty();
   }

   public static void spawnPowerSlam(Vec3 center, GorillaVariant variant, List<Integer> chainEntityIds) {
      int outer = switch (variant) {
         case PHYSICAL -> 14477558;
         case THERMAL -> 16732682;
         case ELECTRIC -> 2279679;
      };

      int inner = switch (variant) {
         case PHYSICAL -> 16777215;
         case THERMAL -> 16773782;
         case ELECTRIC -> 14483455;
      };

      for (int i = 0; i < 2; i++) {
         GorillaArmsFx.Shockwave w = new GorillaArmsFx.Shockwave();
         w.pos = center.add(0.0, 0.12 + i * 0.18, 0.0);
         w.maxRadius = 4.6F - i * 1.1F;
         w.life = 13.0F + i * 4.0F;
         w.age = w.prevAge = -i * 1.5F;
         w.outerColor = outer;
         w.innerColor = inner;
         WAVES.add(w);
      }

      for (int i = 0; i < 22; i++) {
         double ang = R.nextDouble() * Math.PI * 2.0;
         double spd = 0.2 + R.nextDouble() * 0.34;
         GorillaArmsFx.ImpactSpark sp = new GorillaArmsFx.ImpactSpark();
         sp.pos = sp.prevPos = center.add(0.0, 0.25, 0.0);
         sp.vel = new Vec3(Math.cos(ang) * spd, 0.14 + R.nextDouble() * 0.22, Math.sin(ang) * spd);
         sp.size = 0.055F + R.nextFloat() * 0.035F;
         sp.life = 11.0F + R.nextFloat() * 7.0F;
         sp.color = R.nextBoolean() ? outer : inner;
         SPARKS.add(sp);
      }

      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && !chainEntityIds.isEmpty()) {
         Vec3 prevPt = center.add(0.0, 0.7, 0.0);

         for (int id : chainEntityIds) {
            Entity target = mc.level.getEntity(id);
            if (target != null) {
               Vec3 nextPt = target.position().add(0.0, target.getBbHeight() * 0.55, 0.0);
               addChainBolt(prevPt, nextPt, 5040383, 0.055F, 10.0F);
               addChainBolt(prevPt, nextPt, 15269887, 0.024F, 8.0F);
               prevPt = nextPt;
            }
         }
      }
   }

   public static void tick(Minecraft mc) {
      if (!mc.isPaused() && mc.level != null) {
         float speed = SlowMotionClient.isSlowMotion() ? 0.35F : 1.0F;
         Iterator<GorillaArmsFx.Shockwave> it = WAVES.iterator();

         while (it.hasNext()) {
            GorillaArmsFx.Shockwave w = it.next();
            w.prevAge = w.age;
            w.age += speed;
            if (w.age >= w.life) {
               it.remove();
            }
         }

         Iterator<GorillaArmsFx.ChainBolt> boltIt = BOLTS.iterator();

         while (boltIt.hasNext()) {
            GorillaArmsFx.ChainBolt b = boltIt.next();
            b.prevAge = b.age;
            b.age += speed;
            if (b.age >= b.life) {
               boltIt.remove();
            }
         }

         Iterator<GorillaArmsFx.ImpactSpark> sparkIt = SPARKS.iterator();

         while (sparkIt.hasNext()) {
            GorillaArmsFx.ImpactSpark s = sparkIt.next();
            s.prevAge = s.age;
            s.age += speed;
            s.prevPos = s.pos;
            s.pos = s.pos.add(s.vel.scale(speed));
            s.vel = s.vel.scale(Math.pow(0.88, speed)).add(0.0, -0.022 * speed, 0.0);
            if (s.age >= s.life) {
               sparkIt.remove();
            }
         }

         for (Player p : mc.level.players()) {
            if (GorillaArmsServer.isCombatReady(p) && !p.isInvisible()) {
               int charge = ModAttachments.gorillaCharge(p);
               if (charge >= 50) {
                  GorillaVariant v = GorillaArmsServer.getVariant(p);
                  if (v != null && v != GorillaVariant.PHYSICAL && R.nextFloat() < (charge >= 100 ? 0.45F : 0.22F)) {
                     Vec3 pt = p.position().add((R.nextDouble() - 0.5) * 0.7, 0.85 + R.nextDouble() * 0.45, (R.nextDouble() - 0.5) * 0.7);
                     GorillaArmsFx.ImpactSpark sp = new GorillaArmsFx.ImpactSpark();
                     sp.pos = sp.prevPos = pt;
                     sp.vel = new Vec3((R.nextDouble() - 0.5) * 0.03, 0.03 + R.nextDouble() * 0.03, (R.nextDouble() - 0.5) * 0.03);
                     sp.size = 0.03F;
                     sp.life = 7.0F + R.nextFloat() * 4.0F;
                     sp.color = v == GorillaVariant.THERMAL ? 16740372 : 4779263;
                     if (SPARKS.size() < 160) {
                        SPARKS.add(sp);
                     }
                  }
               }
            }
         }
      }
   }

   private static void addChainBolt(Vec3 a, Vec3 b, int color, float width, float life) {
      if (BOLTS.size() >= 48) {
         BOLTS.remove(0);
      }

      GorillaArmsFx.ChainBolt bolt = new GorillaArmsFx.ChainBolt();
      int segs = 7;
      bolt.pts = new Vec3[segs + 1];
      bolt.pts[0] = a;
      bolt.pts[segs] = b;
      double jitter = Math.min(0.45, a.distanceTo(b) * 0.12);

      for (int i = 1; i < segs; i++) {
         Vec3 mid = a.lerp(b, (double)i / segs);
         bolt.pts[i] = mid.add((R.nextDouble() - 0.5) * jitter, (R.nextDouble() - 0.5) * jitter, (R.nextDouble() - 0.5) * jitter);
      }

      bolt.color = color;
      bolt.width = width;
      bolt.life = life;
      BOLTS.add(bolt);
   }

   public static void submit(SubmitNodeCollector collector, CameraRenderState camera, float partial) {
      if (hasAny()) {
         Vec3 cam = camera.pos;
         PoseStack pose = new PoseStack();
         pose.translate(-cam.x, -cam.y, -cam.z);
         collector.submitCustomGeometry(pose, GlowRender.type(), (pp, buffer) -> {
            for (GorillaArmsFx.Shockwave w : WAVES) {
               float age = Mth.lerp(partial, w.prevAge, w.age);
               if (!(age < 0.0F)) {
                  drawShockwaveRing(pp, buffer, w, age);
               }
            }

            for (GorillaArmsFx.ChainBolt b : BOLTS) {
               float age = Mth.lerp(partial, b.prevAge, b.age);
               float t = Mth.clamp(age / b.life, 0.0F, 1.0F);
               float alpha = (1.0F - t) * 0.95F;
               if (!(alpha <= 0.02F)) {
                  int col = HoloUi.argb(alpha, b.color);

                  for (int i = 0; i < b.pts.length - 1; i++) {
                     drawBeam(pp, buffer, b.pts[i], b.pts[i + 1], cam, b.width * (1.0F - 0.35F * t), col);
                  }
               }
            }

            for (GorillaArmsFx.ImpactSpark s : SPARKS) {
               float age = Mth.lerp(partial, s.prevAge, s.age);
               float t = Mth.clamp(age / s.life, 0.0F, 1.0F);
               float alpha = (1.0F - t) * (1.0F - t) * 0.92F;
               if (!(alpha <= 0.02F)) {
                  Vec3 p = s.prevPos.lerp(s.pos, partial);
                  drawQuad(pp, buffer, p, cam, s.size * (1.0F - 0.4F * t), HoloUi.argb(alpha, s.color));
               }
            }
         });
      }
   }

   private static void drawShockwaveRing(Pose pose, VertexConsumer buf, GorillaArmsFx.Shockwave w, float age) {
      float t = Mth.clamp(age / w.life, 0.0F, 1.0F);
      float ease = 1.0F - (1.0F - t) * (1.0F - t);
      float outerR = 0.45F + (w.maxRadius - 0.45F) * ease;
      float band = 0.55F * (1.0F - 0.45F * t);
      float innerR = Math.max(0.08F, outerR - band);
      float alpha = (1.0F - t) * (1.0F - t) * 0.88F;
      int outerCol = HoloUi.argb(alpha, w.innerColor);
      int innerCol = HoloUi.argb(0.06F * alpha, w.outerColor);
      float y = (float)w.pos.y;

      for (int i = 0; i < 36; i++) {
         double a0 = (Math.PI * 2) * i / 36.0;
         double a1 = (Math.PI * 2) * (i + 1) / 36.0;
         float c0 = (float)Math.cos(a0);
         float s0 = (float)Math.sin(a0);
         float c1 = (float)Math.cos(a1);
         float s1 = (float)Math.sin(a1);
         float ix0 = (float)w.pos.x + c0 * innerR;
         float iz0 = (float)w.pos.z + s0 * innerR;
         float ox0 = (float)w.pos.x + c0 * outerR;
         float oz0 = (float)w.pos.z + s0 * outerR;
         float ox1 = (float)w.pos.x + c1 * outerR;
         float oz1 = (float)w.pos.z + s1 * outerR;
         float ix1 = (float)w.pos.x + c1 * innerR;
         float iz1 = (float)w.pos.z + s1 * innerR;
         GlowRender.vertex(buf, pose, ix0, y, iz0, innerCol);
         GlowRender.vertex(buf, pose, ox0, y, oz0, outerCol);
         GlowRender.vertex(buf, pose, ox1, y, oz1, outerCol);
         GlowRender.vertex(buf, pose, ix1, y, iz1, innerCol);
         GlowRender.vertex(buf, pose, ix1, y, iz1, innerCol);
         GlowRender.vertex(buf, pose, ox1, y, oz1, outerCol);
         GlowRender.vertex(buf, pose, ox0, y, oz0, outerCol);
         GlowRender.vertex(buf, pose, ix0, y, iz0, innerCol);
      }
   }

   private static void drawBeam(Pose pose, VertexConsumer buf, Vec3 a, Vec3 b, Vec3 cam, float halfW, int argb) {
      Vec3 dir = b.subtract(a);
      if (!(dir.lengthSqr() < 1.0E-6)) {
         Vec3 side = dir.cross(cam.subtract(a.add(b).scale(0.5)));
         if (side.lengthSqr() < 1.0E-6) {
            side = new Vec3(0.0, 1.0, 0.0);
         } else {
            side = side.normalize().scale(halfW);
         }

         Vec3 a0 = a.subtract(side);
         Vec3 a1 = a.add(side);
         Vec3 b1 = b.add(side);
         Vec3 b0 = b.subtract(side);
         GlowRender.vertex(buf, pose, (float)a0.x, (float)a0.y, (float)a0.z, argb);
         GlowRender.vertex(buf, pose, (float)a1.x, (float)a1.y, (float)a1.z, argb);
         GlowRender.vertex(buf, pose, (float)b1.x, (float)b1.y, (float)b1.z, argb);
         GlowRender.vertex(buf, pose, (float)b0.x, (float)b0.y, (float)b0.z, argb);
      }
   }

   private static void drawQuad(Pose pose, VertexConsumer buf, Vec3 pos, Vec3 cam, float r, int argb) {
      Vec3 toCam = cam.subtract(pos);
      if (!(toCam.lengthSqr() < 1.0E-5)) {
         toCam = toCam.normalize();
         Vec3 right = toCam.cross(new Vec3(0.0, 1.0, 0.0));
         if (right.lengthSqr() < 1.0E-4) {
            right = new Vec3(1.0, 0.0, 0.0);
         } else {
            right = right.normalize();
         }

         Vec3 up = right.cross(toCam).normalize();
         Vec3 rx = right.scale(r);
         Vec3 uy = up.scale(r);
         Vec3 p0 = pos.subtract(rx).subtract(uy);
         Vec3 p1 = pos.add(rx).subtract(uy);
         Vec3 p2 = pos.add(rx).add(uy);
         Vec3 p3 = pos.subtract(rx).add(uy);
         GlowRender.vertex(buf, pose, (float)p0.x, (float)p0.y, (float)p0.z, argb);
         GlowRender.vertex(buf, pose, (float)p1.x, (float)p1.y, (float)p1.z, argb);
         GlowRender.vertex(buf, pose, (float)p2.x, (float)p2.y, (float)p2.z, argb);
         GlowRender.vertex(buf, pose, (float)p3.x, (float)p3.y, (float)p3.z, argb);
      }
   }

   private static final class ChainBolt {
      Vec3[] pts;
      float age;
      float prevAge;
      float life;
      float width;
      int color;
   }

   private static final class ImpactSpark {
      Vec3 pos;
      Vec3 prevPos;
      Vec3 vel;
      float age;
      float prevAge;
      float life;
      float size;
      int color;
   }

   private static final class Shockwave {
      Vec3 pos;
      float age;
      float prevAge;
      float life;
      float maxRadius;
      int outerColor;
      int innerColor;
   }
}
