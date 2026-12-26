package com.smi7i.sandevistan.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.CollectSubmits;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class Holo3D {
   public static final float PIXEL = 0.0055F;
   public static final float FOLLOW = 0.35F;
   public static final float APPEAR_TICKS = 3.0F;
   private static final int FULL_BRIGHT = 15728880;
   private static final int ORDER_PANEL = 50;
   private static final int ORDER_TEXT = 51;
   private static final List<Holo3D.Panel> PANELS = new ArrayList<>();
   private static long ticks;

   private Holo3D() {
   }

   public static void init() {
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)mc -> tick());
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> PANELS.clear());
      LevelRenderEvents.COLLECT_SUBMITS.register((CollectSubmits)context -> {
         if (hasAny()) {
            float partial = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
            submit(context.poseStack(), context.submitNodeCollector(), context.levelState().cameraRenderState, partial);
         }
      });
   }

   public static Holo3D.Panel add(
      float right, float up, float forward, float yaw, float pitch, float roll, int width, int height, int life, Holo3D.Content content
   ) {
      Holo3D.Panel p = new Holo3D.Panel();
      p.right = right;
      p.up = up;
      p.forward = forward;
      p.yaw = yaw;
      p.pitch = pitch;
      p.roll = roll;
      p.width = width;
      p.height = height;
      p.life = life;
      p.content = content;
      p.salt = (int)(System.nanoTime() & 65535L);
      p.born = ticks;
      PANELS.add(p);
      return p;
   }

   public static boolean hasAny() {
      return !PANELS.isEmpty();
   }

   public static int count() {
      return PANELS.size();
   }

   private static void tick() {
      ticks++;
      Minecraft mc = Minecraft.getInstance();
      Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
      Quaternionf rot = mc.gameRenderer.getMainCamera().rotation();
      Iterator<Holo3D.Panel> it = PANELS.iterator();

      while (it.hasNext()) {
         Holo3D.Panel p = it.next();
         if (!p.removed && ticks - p.born <= p.life) {
            Vec3 desired = cam.add(toWorld(rot, p.right, p.up, -p.forward));
            if (p.pos == null) {
               p.pos = p.prevPos = desired;
            } else {
               p.prevPos = p.pos;
               p.pos = p.pos.lerp(desired, 0.35F);
            }
         } else {
            it.remove();
         }
      }
   }

   private static Vec3 toWorld(Quaternionf rotation, float x, float y, float z) {
      Vector3f v = new Vector3f(x, y, z).rotate(rotation);
      return new Vec3(v.x, v.y, v.z);
   }

   public static void submit(PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera, float partial) {
      if (!PANELS.isEmpty()) {
         long now = System.currentTimeMillis();
         Vec3 cam = camera.pos;

         for (Holo3D.Panel p : PANELS) {
            if (p.pos != null || p.hud) {
               float age = p.ageTicks(partial);
               float progress = Mth.clamp(age / p.life, 0.0F, 1.0F);
               float appear = Mth.clamp(age / 3.0F, 0.0F, 1.0F);
               float fade = progress < 0.75F ? 1.0F : 1.0F - (progress - 0.75F) / 0.25F;
               float alpha = fade * HoloUi.flicker(now, p.salt);
               if (!(alpha <= 0.02F)) {
                  poseStack.pushPose();
                  if (p.hud) {
                     poseStack.mulPose(camera.orientation);
                     float d = p.forward;
                     float halfW = d / camera.projectionMatrix.m00();
                     float halfH = d / camera.projectionMatrix.m11();
                     float w2 = p.width * 0.0055F / 2.0F;
                     float h2 = p.height * 0.0055F / 2.0F;
                     float yawK = (float)Math.cos(Math.toRadians(p.yaw)) * (1.0F + (float)Math.abs(Math.sin(Math.toRadians(p.yaw))) * w2 / d);
                     float cx = p.hudX * Math.max(0.0F, halfW * (1.0F - p.hudMargin) - w2 * yawK * 1.05F);
                     float cy = p.hudY * Math.max(0.0F, halfH * (1.0F - p.hudMargin) - h2 * 1.1F);
                     poseStack.translate(cx, cy, -d);
                  } else {
                     Vec3 pos = p.prevPos.lerp(p.pos, partial).subtract(cam);
                     poseStack.translate(pos.x, pos.y, pos.z);
                     poseStack.mulPose(camera.orientation);
                  }

                  poseStack.mulPose(Axis.YP.rotationDegrees(p.yaw));
                  poseStack.mulPose(Axis.XP.rotationDegrees(p.pitch));
                  poseStack.mulPose(Axis.ZP.rotationDegrees(p.roll));
                  poseStack.scale(0.0055F, -0.0055F * (0.15F + 0.85F * appear), 0.0055F);
                  poseStack.translate(-p.width / 2.0F, -p.height / 2.0F, 0.0F);
                  Holo3D.Canvas canvas = new Holo3D.Canvas(poseStack, collector);
                  p.content.draw(canvas, alpha, now);
                  canvas.flush();
                  poseStack.popPose();
               }
            }
         }
      }
   }

   public static final class Canvas {
      private final PoseStack poseStack;
      private final SubmitNodeCollector collector;
      private final List<float[]> quads = new ArrayList<>();
      private final List<Object[]> texts = new ArrayList<>();
      private float layer;
      public final Font font;
      public boolean brightText;

      Canvas(PoseStack poseStack, SubmitNodeCollector collector) {
         this.font = Minecraft.getInstance().font;
         this.poseStack = poseStack;
         this.collector = collector;
      }

      public void fill(float x0, float y0, float x1, float y1, int argb) {
         if ((argb >>> 24 & 0xFF) >= 2) {
            this.layer += 0.02F;
            this.quads.add(new float[]{x0, y0, x1, y1, Float.intBitsToFloat(argb), this.layer});
         }
      }

      public void glow(float x0, float y0, float x1, float y1, int rgb, float strength, int radius) {
         for (int i = radius; i >= 1; i--) {
            float a = strength * (1.0F - (float)(i - 1) / radius) / radius;
            this.fill(x0 - i, y0 - i, x1 + i, y1 + i, HoloUi.argb(a, rgb));
         }
      }

      public void frame(float x0, float y0, float x1, float y1, int rgb, float alpha) {
         int border = HoloUi.argb(0.6F * alpha, rgb);
         this.fill(x0, y0, x1, y0 + 1.0F, border);
         this.fill(x0, y1 - 1.0F, x1, y1, border);
         this.fill(x0, y0, x0 + 1.0F, y1, border);
         this.fill(x1 - 1.0F, y0, x1, y1, border);
         int corner = HoloUi.argb(alpha, rgb);
         float c = 7.0F;
         this.fill(x0 - 1.0F, y0 - 1.0F, x0 + c, y0 + 1.0F, corner);
         this.fill(x0 - 1.0F, y0 - 1.0F, x0 + 1.0F, y0 + c, corner);
         this.fill(x1 - c, y1 - 1.0F, x1 + 1.0F, y1 + 1.0F, corner);
         this.fill(x1 - 1.0F, y1 - c, x1 + 1.0F, y1 + 1.0F, corner);
      }

      public void panel(float w, float h, int rgb, float alpha) {
         this.glow(0.0F, 0.0F, w, h, rgb, 0.25F * alpha, 5);
         this.fill(0.0F, 0.0F, w, h, HoloUi.argb(0.42F * alpha, rgb >> 3 & 2039583));

         for (float y = 1.0F; y < h - 1.0F; y += 2.0F) {
            this.fill(1.0F, y, w - 1.0F, y + 1.0F, HoloUi.argb(0.07F * alpha, rgb));
         }

         this.frame(0.0F, 0.0F, w, h, rgb, alpha);
      }

      public void text(String text, float x, float y, int rgb, float alpha, float scale) {
         this.layer += 0.05F;
         // Defer text until after the panel quads. The 26.2 ordered submit collector put bright
         // text after the panel background (order 50 vs 51); 1.21.1 buffers flush in insertion
         // order, so submitting text immediately made the dark panel fill cover the message.
         this.texts.add(new Object[]{text, x, y, rgb, alpha, scale, this.layer, this.brightText});
      }

      public void centeredText(String text, float cx, float y, int rgb, float alpha, float scale) {
         this.text(text, cx - this.font.width(text) * scale / 2.0F, y, rgb, alpha, scale);
      }

      void flush() {
         if (!this.quads.isEmpty()) {
            List<float[]> list = new ArrayList<>(this.quads);
            boolean depth = false;
            SubmitNodeCollector target = this.collector;
            target.submitCustomGeometry(this.poseStack, RenderTypes.textBackgroundSeeThrough(), (pose, buffer) -> {
               for (float[] q : list) {
                  int argb = Float.floatToRawIntBits(q[4]);
                  float z = q[5];
                  float[][] v = new float[][]{{q[0], q[1]}, {q[0], q[3]}, {q[2], q[3]}, {q[2], q[1]}};
                  int[] order = new int[]{0, 1, 2, 3, 3, 2, 1, 0};

                  for (int k : order) {
                     // 1.21.1's textBackgroundSeeThrough vertex format always carries UV2, even for
                     // the unlit HUD layer. 26.2 tolerated omitting it; native builders do not.
                     VertexConsumer c = buffer.addVertex(pose, v[k][0], v[k][1], z).setColor(argb).setLight(15728880);
                  }
               }
            });
         }
         for (Object[] t : this.texts) {
            String text = (String)t[0];
            float x = (Float)t[1];
            float y = (Float)t[2];
            int rgb = (Integer)t[3];
            float alpha = (Float)t[4];
            float scale = (Float)t[5];
            float z = (Float)t[6];
            boolean bright = (Boolean)t[7];
            this.poseStack.pushPose();
            this.poseStack.translate(x, y, z);
            this.poseStack.scale(scale, scale, 1.0F);
            int color = HoloUi.argb(Math.min(1.0F, bright ? alpha * 1.2F : alpha), rgb);
            this.collector.drawText(this.poseStack, this.font, Component.literal(text).getVisualOrderText(),
                  0.0F, 0.0F, color, bright);
            this.poseStack.popPose();
         }
         this.texts.clear();
      }
   }

   public interface Content {
      void draw(Holo3D.Canvas var1, float var2, long var3);
   }

   public static final class Panel {
      public float right;
      public float up;
      public float forward;
      public float yaw;
      public float pitch;
      public float roll;
      public int width;
      public int height;
      public int life;
      public Holo3D.Content content;
      public int salt;
      public boolean hud;
      public float hudX = -1.0F;
      public float hudY = 1.0F;
      public float hudMargin = 0.06F;
      long born;
      Vec3 pos;
      Vec3 prevPos;
      boolean removed;

      public void remove() {
         this.removed = true;
      }

      public float ageTicks(float partial) {
         return (float)(Holo3D.ticks - this.born) + partial;
      }
   }
}
