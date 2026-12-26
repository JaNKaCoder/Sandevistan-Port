package com.smi7i.sandevistan.client.mech;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.Util;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class MechModel {
   public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("sandevistan", "textures/entity/mech_suit.png");
   private static final float UV_SIZE = 128.0F;
   private static MechModel instance;
   final List<MechModel.Bone> bones = new ArrayList<>();
   final List<MechModel.Face> faces = new ArrayList<>();
   final Map<String, MechModel.Anim> anims = new HashMap<>();
   final Map<String, Integer> boneIndex = new HashMap<>();
   final List<Integer> cubeBone = new ArrayList<>();
   final List<String> cubeName = new ArrayList<>();
   final List<Float> cubeVolume = new ArrayList<>();
   int[] faceStage = new int[0];
   public final List<List<int[]>> lostParts = new ArrayList<>();
   int[] order;
   public static final ResourceLocation GLOW_TEXTURE = ResourceLocation.fromNamespaceAndPath("sandevistan", "textures/entity/mech_suit_glow.png");
   public static final int GLOW_LAYERS = 2;
   public static final float GLOW_PULSE = 0.15F;

   public float[] randomFaceUv(Random r) {
      if (this.faces.isEmpty()) {
         return new float[]{0.0F, 0.0F, 1.0F, 1.0F};
      }

      MechModel.Face best = null;

      for (int i = 0; i < 4; i++) {
         MechModel.Face f = this.faces.get(r.nextInt(this.faces.size()));
         if (best == null || Math.abs((f.u2() - f.u1()) * (f.v2() - f.v1())) > Math.abs((best.u2() - best.u1()) * (best.v2() - best.v1()))) {
            best = f;
         }
      }

      return new float[]{best.u1(), best.v1(), best.u2(), best.v2()};
   }

   private void buildLostParts() {
      this.faceStage = new int[this.faces.size()];
      Set<Integer> usedCubes = new HashSet<>();
      this.lostParts.add(List.of());
      String[][] spec = new String[][]{
         {"cube:torso:0.62", "cube:left_arm:0.6"},
         {"bones:finger4,finger5,finger6"},
         {"cube:right_arm:0.6", "cube:left_leg2:0.55", "cube:torso:0.42"},
         {"bones:left_arm2"},
         {"bones:finger,finger2,finger3"},
         {"cube:right_leg2:0.55", "cube:left_arm:0.42", "cube:right_arm:0.42", "cube:left_leg:0.5"}
      };

      for (int s = 0; s < spec.length; s++) {
         List<int[]> parts = new ArrayList<>();

         for (String item : spec[s]) {
            Set<Integer> cubes = new HashSet<>();
            if (item.startsWith("cube:")) {
               String[] a = item.split(":");
               int c = this.pickCube(a[1], Float.parseFloat(a[2]), usedCubes);
               if (c >= 0) {
                  cubes.add(c);
               }
            } else {
               Set<Integer> roots = new HashSet<>();

               for (String bn : item.substring(6).split(",")) {
                  int b = this.bone(bn);
                  if (b >= 0) {
                     roots.add(b);
                  }
               }

               for (int c = 0; c < this.cubeBone.size(); c++) {
                  if (!usedCubes.contains(c) && this.underAny(this.cubeBone.get(c), roots) && !this.cubeName.get(c).startsWith("cable")) {
                     cubes.add(c);
                  }
               }
            }

            usedCubes.addAll(cubes);
            List<Integer> fs = new ArrayList<>();

            for (int fi = 0; fi < this.faces.size(); fi++) {
               if (this.faceStage[fi] == 0 && cubes.contains(this.faces.get(fi).cube())) {
                  this.faceStage[fi] = s + 1;
                  fs.add(fi);
               }
            }

            if (!fs.isEmpty()) {
               parts.add(fs.stream().mapToInt(Integer::intValue).toArray());
            }
         }

         this.lostParts.add(parts);
      }
   }

   private boolean underAny(int b, Set<Integer> roots) {
      int x = b;

      while (x >= 0) {
         if (roots.contains(x)) {
            return true;
         }

         x = this.bones.get(x).parent();
      }

      return false;
   }

   private int pickCube(String boneName, float pct, Set<Integer> used) {
      int b = this.bone(boneName);
      if (b < 0) {
         return -1;
      }

      List<Integer> list = new ArrayList<>();

      for (int c = 0; c < this.cubeBone.size(); c++) {
         if (this.cubeBone.get(c) == b && !used.contains(c) && this.cubeName.get(c).startsWith("armor") && this.cubeVolume.get(c) > 1.5F) {
            list.add(c);
         }
      }

      if (list.isEmpty()) {
         for (int c = 0; c < this.cubeBone.size(); c++) {
            if (this.cubeBone.get(c) == b && !used.contains(c) && !this.cubeName.get(c).startsWith("glow_cyan") && !this.cubeName.get(c).startsWith("cable")) {
               list.add(c);
            }
         }
      }

      if (list.isEmpty()) {
         return -1;
      }

      list.sort((x, y) -> Float.compare(this.cubeVolume.get(x), this.cubeVolume.get(y)));
      return list.get(Math.min(list.size() - 1, (int)(pct * list.size())));
   }

   public float[][] faceCorners(int fi) {
      return this.faces.get(fi).corners();
   }

   public float[] faceUv(int fi) {
      MechModel.Face f = this.faces.get(fi);
      return new float[]{f.u1(), f.v1(), f.u2(), f.v2()};
   }

   public int faceBone(int fi) {
      return this.faces.get(fi).bone();
   }

   public static MechModel get() {
      if (instance == null) {
         instance = load();
      }

      return instance;
   }

   public MechModel.Anim anim(String name) {
      return this.anims.get(name);
   }

   public int bone(String name) {
      Integer i = this.boneIndex.get(name);
      return i == null ? -1 : i;
   }

   private static JsonObject read(String path) {
      try (InputStream in = MechModel.class.getResourceAsStream(path)) {
         if (in == null) {
            throw new IllegalStateException("нет файла " + path);
         } else {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
         }
      } catch (Exception e) {
         throw new IllegalStateException("Sandevistan: не удалось прочитать " + path, e);
      }
   }

   private static float[] vec(JsonElement e) {
      JsonArray a = e.getAsJsonArray();
      float[] r = new float[a.size()];

      for (int i = 0; i < r.length; i++) {
         r[i] = a.get(i).getAsFloat();
      }

      return r;
   }

   private static MechModel load() {
      MechModel m = new MechModel();
      JsonObject model = read("/assets/sandevistan/mech/mech_model.json");
      JsonArray bones = model.getAsJsonArray("bones");
      List<String> parents = new ArrayList<>();

      for (JsonElement be : bones) {
         JsonObject b = be.getAsJsonObject();
         m.boneIndex.put(b.get("name").getAsString(), m.bones.size());
         parents.add(b.get("parent").isJsonNull() ? null : b.get("parent").getAsString());
         m.bones.add(new MechModel.Bone(b.get("name").getAsString(), -1, vec(b.get("pivot")), vec(b.get("rot"))));
      }

      for (int i = 0; i < m.bones.size(); i++) {
         MechModel.Bone b = m.bones.get(i);
         String p = parents.get(i);
         m.bones.set(i, new MechModel.Bone(b.name(), p == null ? -1 : m.boneIndex.get(p), b.pivot(), b.rest()));
      }

      List<Integer> ord = new ArrayList<>();
      boolean[] done = new boolean[m.bones.size()];

      for (int i = 0; i < m.bones.size(); i++) {
         addInOrder(m, i, done, ord);
      }

      m.order = ord.stream().mapToInt(Integer::intValue).toArray();

      for (JsonElement ce : model.getAsJsonArray("cubes")) {
         JsonObject c = ce.getAsJsonObject();
         int bone = m.boneIndex.get(c.get("bone").getAsString());
         boolean liquid = c.has("name") && c.get("name").getAsString().startsWith("glow_cyan");
         float[] f = vec(c.get("from"));
         float[] t = vec(c.get("to"));
         float[] rot = vec(c.get("rot"));
         float[] org = vec(c.get("origin"));
         Matrix4f er = new Matrix4f()
            .translate(org[0], org[1], org[2])
            .rotateZ((float)Math.toRadians(rot[2]))
            .rotateY((float)Math.toRadians(rot[1]))
            .rotateX((float)Math.toRadians(rot[0]))
            .translate(-org[0], -org[1], -org[2]);

         for (JsonElement fe : c.getAsJsonArray("faces")) {
            float[] fa = vec(fe);
            float[][] corners = corners((int)fa[0], f, t);

            for (float[] p : corners) {
               Vector3f v = er.transformPosition(new Vector3f(p[0], p[1], p[2]));
               p[0] = v.x;
               p[1] = v.y;
               p[2] = v.z;
            }

            m.faces
               .add(
                  new MechModel.Face(
                     bone,
                     corners,
                     fa[1] / 128.0F,
                     fa[2] / 128.0F,
                     fa[3] / 128.0F,
                     fa[4] / 128.0F,
                     liquid ? new MechModel.Liquid((int)fa[0], f, t, er) : null,
                     m.cubeBone.size()
                  )
               );
         }

         m.cubeBone.add(bone);
         m.cubeName.add(c.has("name") ? c.get("name").getAsString() : "");
         m.cubeVolume.add(Math.abs((t[0] - f[0]) * (t[1] - f[1]) * (t[2] - f[2])));
      }

      JsonObject anims = read("/assets/sandevistan/mech/mech_anims.json");

      for (Entry<String, JsonElement> ae : anims.entrySet()) {
         JsonObject a = ae.getValue().getAsJsonObject();
         Map<Integer, float[][]> ch = new HashMap<>();

         for (Entry<String, JsonElement> be : a.getAsJsonObject("bones").entrySet()) {
            Integer bi = m.boneIndex.get(be.getKey());
            if (bi != null) {
               float[][] tracks = new float[3][];
               JsonObject bo = be.getValue().getAsJsonObject();
               if (bo.has("rotation")) {
                  tracks[0] = vec(bo.get("rotation"));
               }

               if (bo.has("position")) {
                  tracks[1] = vec(bo.get("position"));
               }

               if (bo.has("scale")) {
                  tracks[2] = vec(bo.get("scale"));
               }

               ch.put(bi, tracks);
            }
         }

         m.anims
            .put(
               ae.getKey(),
               new MechModel.Anim(a.get("length").getAsFloat(), a.get("loop").getAsBoolean(), a.get("linear").getAsBoolean(), vec(a.get("times")), ch)
            );
      }

      m.buildLostParts();
      return m;
   }

   private static void addInOrder(MechModel m, int i, boolean[] done, List<Integer> ord) {
      if (!done[i]) {
         int p = m.bones.get(i).parent();
         if (p >= 0) {
            addInOrder(m, p, done, ord);
         }

         done[i] = true;
         ord.add(i);
      }
   }

   private static float[][] corners(int dir, float[] f, float[] t) {
      float x1 = f[0];
      float y1 = f[1];
      float z1 = f[2];
      float x2 = t[0];
      float y2 = t[1];
      float z2 = t[2];

      return switch (dir) {
         case 0 -> new float[][]{{x2, y2, z1}, {x1, y2, z1}, {x1, y1, z1}, {x2, y1, z1}};
         case 1 -> new float[][]{{x1, y2, z2}, {x2, y2, z2}, {x2, y1, z2}, {x1, y1, z2}};
         case 2 -> new float[][]{{x2, y2, z2}, {x2, y2, z1}, {x2, y1, z1}, {x2, y1, z2}};
         case 3 -> new float[][]{{x1, y2, z1}, {x1, y2, z2}, {x1, y1, z2}, {x1, y1, z1}};
         case 4 -> new float[][]{{x1, y2, z1}, {x2, y2, z1}, {x2, y2, z2}, {x1, y2, z2}};
         default -> new float[][]{{x1, y1, z2}, {x2, y1, z2}, {x2, y1, z1}, {x1, y1, z1}};
      };
   }

   public MechModel.Pose newPose() {
      return new MechModel.Pose();
   }

   static float[] sample(MechModel.Anim a, float[] v, float t) {
      float[] times = a.times();
      int n = times.length;
      float len = a.length();
      if (a.loop()) {
         t = (t % len + len) % len;
      } else {
         t = Math.max(0.0F, Math.min(len, t));
      }

      int lo = 0;
      int hi = n - 1;

      while (hi - lo > 1) {
         int mid = lo + hi >>> 1;
         if (times[mid] <= t) {
            lo = mid;
         } else {
            hi = mid;
         }
      }

      float f = times[hi] > times[lo] ? (t - times[lo]) / (times[hi] - times[lo]) : 0.0F;
      float[] r = new float[3];
      if (!a.linear() && a.loop()) {
         int nk = n - 1;

         for (int k = 0; k < 3; k++) {
            float p0 = v[(lo - 1 + nk) % nk * 3 + k];
            float p1 = v[lo % nk * 3 + k];
            float p2 = v[(lo + 1) % nk * 3 + k];
            float p3 = v[(lo + 2) % nk * 3 + k];
            r[k] = 0.5F * (2.0F * p1 + (-p0 + p2) * f + (2.0F * p0 - 5.0F * p1 + 4.0F * p2 - p3) * f * f + (-p0 + 3.0F * p1 - 3.0F * p2 + p3) * f * f * f);
         }

         return r;
      } else {
         for (int k = 0; k < 3; k++) {
            r[k] = v[lo * 3 + k] + (v[hi * 3 + k] - v[lo * 3 + k]) * f;
         }

         return r;
      }
   }

   public void submit(MechModel.Pose pose, PoseStack poseStack, SubmitNodeCollector collector, int light) {
      // Cull enabled + clockwise->counter-clockwise winding fix: outward faces stay visible from
      // outside while the inner side of the front wall is culled in first person.
      this.submit(pose, poseStack, collector, light, RenderTypes.entityCutoutCulled(TEXTURE), -1);
      if (pose.glow > 0.01F) {
         this.submitGlow(pose, poseStack, collector, pose.glow);
      }
   }

   public void submitGlow(MechModel.Pose pose, PoseStack poseStack, SubmitNodeCollector collector, float strength) {
      float pulse = 0.85F + 0.15F * (float)Math.sin(Util.getMillis() / 420.0);
      int v = Math.round(255.0F * Math.max(0.0F, Math.min(1.0F, strength * pulse)));
      int color = 0xFF000000 | v << 16 | v << 8 | v;

      for (int i = 0; i < 2; i++) {
         this.submit(pose, poseStack, collector, 15728880, RenderTypes.eyes(GLOW_TEXTURE), color);
      }
   }

   public void submit(MechModel.Pose pose, PoseStack poseStack, SubmitNodeCollector collector, int light, RenderType renderType, int color) {
      Matrix4f[] mats = this.boneMatrices(pose);
      int[] lostAt = this.faceStage;
      int lost = pose.lost;
      collector.submitCustomGeometry(poseStack, renderType, (pp, buffer) -> {
         Vector3f[] w = new Vector3f[]{new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
         Vector3f e1 = new Vector3f();
         Vector3f e2 = new Vector3f();
         Vector3f n = new Vector3f();

         for (int fi = 0; fi < this.faces.size(); fi++) {
            if (lost <= 0 || lostAt[fi] <= 0 || lostAt[fi] > lost) {
               MechModel.Face face = this.faces.get(fi);
               Matrix4f m = mats[face.bone()];
               float[][] cs = face.corners();
               if (face.liquid() != null && pose.liquid < 0.999F) {
                  if (pose.liquid <= 0.001F) {
                     continue;
                  }

                  MechModel.Liquid lq = face.liquid();
                  float[] top = (float[])lq.to().clone();
                  top[1] = lq.from()[1] + (lq.to()[1] - lq.from()[1]) * pose.liquid;
                  cs = corners(lq.dir(), lq.from(), top);

                  for (float[] p : cs) {
                     Vector3f v = lq.rotation().transformPosition(new Vector3f(p[0], p[1], p[2]));
                     p[0] = v.x;
                     p[1] = v.y;
                     p[2] = v.z;
                  }
               }

               for (int k = 0; k < 4; k++) {
                  m.transformPosition(cs[k][0], cs[k][1], cs[k][2], w[k]);
               }

               w[1].sub(w[0], e1);
               w[3].sub(w[0], e2);
               e2.cross(e1, n);
               if (!(n.lengthSquared() < 1.0E-12F)) {
                  n.normalize();
                  float[][] uv = new float[][]{{face.u1(), face.v1()}, {face.u2(), face.v1()}, {face.u2(), face.v2()}, {face.u1(), face.v2()}};
                  int[] order = new int[]{0, 3, 2, 1};

                  for (int k : order) {
                     vertex(buffer, pp, w[k], uv[k], n, light, color);
                  }
               }
            }
         }
      });
   }

   public Matrix4f[] boneMatrices(MechModel.Pose pose) {
      Matrix4f[] mats = new Matrix4f[this.bones.size()];

      for (int b : this.order) {
         MechModel.Bone bone = this.bones.get(b);
         float[] pv = bone.pivot();
         float[] r = pose.rot[b];
         float[] p = pose.pos[b];
         float[] s = pose.scl[b];
         Matrix4f m = bone.parent() >= 0 ? new Matrix4f(mats[bone.parent()]) : new Matrix4f();
         m.translate(p[0], p[1], p[2])
            .translate(pv[0], pv[1], pv[2])
            .rotateZ((float)Math.toRadians(bone.rest()[2] + r[2]))
            .rotateY((float)Math.toRadians(bone.rest()[1] + r[1]))
            .rotateX((float)Math.toRadians(bone.rest()[0] + r[0]))
            .scale(s[0], s[1], s[2])
            .translate(-pv[0], -pv[1], -pv[2]);
         mats[b] = m;
      }

      return mats;
   }

   private static void vertex(VertexConsumer buffer, com.mojang.blaze3d.vertex.PoseStack.Pose pp, Vector3f p, float[] uv, Vector3f n, int light, int color) {
      buffer.addVertex(pp, p.x, p.y, p.z)
         .setColor(color)
         .setUv(uv[0], uv[1])
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(light)
         .setNormal(pp, n.x, n.y, n.z);
   }

   public record Anim(float length, boolean loop, boolean linear, float[] times, Map<Integer, float[][]> channels) {
   }

   record Bone(String name, int parent, float[] pivot, float[] rest) {
   }

   record Face(int bone, float[][] corners, float u1, float v1, float u2, float v2, MechModel.Liquid liquid, int cube) {
   }

   record Liquid(int dir, float[] from, float[] to, Matrix4f rotation) {
   }

   public final class Pose {
      final float[][] rot = new float[MechModel.this.bones.size()][3];
      final float[][] pos = new float[MechModel.this.bones.size()][3];
      final float[][] scl = new float[MechModel.this.bones.size()][3];
      public float liquid = 1.0F;
      public float glow = 1.0F;
      public int lost = 0;

      public Pose() {
         for (float[] s : this.scl) {
            s[0] = 1.0F;
            s[1] = 1.0F;
            s[2] = 1.0F;
         }
      }

      public MechModel.Pose blend(MechModel.Anim a, float t, float w) {
         if (a != null && !(w <= 0.0F)) {
            for (int b = 0; b < MechModel.this.bones.size(); b++) {
               float[][] tr = a.channels().get(b);
               float[] r = tr != null && tr[0] != null ? MechModel.sample(a, tr[0], t) : null;
               float[] p = tr != null && tr[1] != null ? MechModel.sample(a, tr[1], t) : null;
               float[] s = tr != null && tr[2] != null ? MechModel.sample(a, tr[2], t) : null;

               for (int k = 0; k < 3; k++) {
                  this.rot[b][k] = this.rot[b][k] + ((r != null ? r[k] : 0.0F) - this.rot[b][k]) * w;
                  this.pos[b][k] = this.pos[b][k] + ((p != null ? p[k] : 0.0F) - this.pos[b][k]) * w;
                  this.scl[b][k] = this.scl[b][k] + ((s != null ? s[k] : 1.0F) - this.scl[b][k]) * w;
               }
            }

            return this;
         } else {
            return this;
         }
      }

      public float posY(String bone) {
         int b = MechModel.this.bone(bone);
         return b < 0 ? 0.0F : this.pos[b][1];
      }

      public float[] pos(String bone) {
         int b = MechModel.this.bone(bone);
         return b < 0 ? new float[3] : this.pos[b];
      }

      public float[] rot(String bone) {
         int b = MechModel.this.bone(bone);
         return b < 0 ? new float[3] : this.rot[b];
      }
   }
}
