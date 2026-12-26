package com.smi7i.sandevistan.client.mech;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.GpuBufferSlice.MappedView;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.ModSounds;
import com.smi7i.sandevistan.Sandevistan;
import com.smi7i.sandevistan.client.GlowRender;
import com.smi7i.sandevistan.client.HoloUi;
import com.smi7i.sandevistan.client.IrisCompat;
import com.smi7i.sandevistan.mech.MechSingularity;
import com.smi7i.sandevistan.mech.SingularityFxPayload;
import com.smi7i.sandevistan.mech.SingularityPayload;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.CollectSubmits;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public final class MechSingularityClient {
   public static KeyMapping KEY;
   private static final Random R = new Random();
   private static final int RED = 16722490;
   private static final int BLUE = 4172031;
   private static final int WHITE = 16777215;
   private static final int VIOLET = 10510591;
   private static final int FULL_BRIGHT = 15728880;
   public static final double NOVA_FX = 100.0;
   public static final int NOVA_FX_TICKS = 44;
   private static final RenderPipeline LENS = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[]{RenderPipelines.GLOBALS_SNIPPET})
         .withLocation(ResourceLocation.fromNamespaceAndPath("sandevistan", "pipeline/lens"))
         .withVertexShader("core/screenquad")
         .withFragmentShader(ResourceLocation.fromNamespaceAndPath("sandevistan", "core/lens"))
         .withBindGroupLayout(BindGroupLayout.builder().withSampler("InSampler").withUniform("LensInfo", UniformType.UNIFORM_BUFFER).build())
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   private static TextureTarget lensCopy;
   private static MappableRingBuffer lensUbo;
   private static boolean lensBroken;
   private static final Map<Integer, MechSingularityClient.Hole> HOLES = new HashMap<>();
   private static final List<MechSingularityClient.Bolt> BOLTS = new ArrayList<>();
   private static final List<MechSingularityClient.Pillar> PILLARS = new ArrayList<>();
   private static final List<MechSingularityClient.Spark> SPARKS = new ArrayList<>();
   private static final Map<Integer, Long> SEEN_START = new HashMap<>();
   private static double hoverGround = Double.NaN;
   private static CameraType previousCamera;
   private static boolean cameraForced;
   static int cooldown;
   private static final double TILT = Math.toRadians(12.0);

   private MechSingularityClient() {
   }

   public static void init(Category category) {
      KEY = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.sandevistan.mech_singularity", Type.KEYSYM, 85, category));
      ClientPlayNetworking.registerGlobalReceiver(SingularityFxPayload.TYPE, (p, context) -> {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null) {
            MechSingularityClient.Hole h = new MechSingularityClient.Hole();
            h.owner = p.player();
            h.center = new Vec3(p.x(), p.y(), p.z());
            h.fire = p.fireTime();
            h.seed = p.fireTime() * 31L + p.player();
            h.groundY = p.y() - 3.0;
            HOLES.put(h.owner, h);
         }
      });
      ClientTickEvents.START_CLIENT_TICK.register(MechSingularityClient::hoverTick);
      ClientTickEvents.END_CLIENT_TICK.register(MechSingularityClient::tick);
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(h, c) -> {
         HOLES.clear();
         BOLTS.clear();
         SPARKS.clear();
      });
      LevelRenderEvents.COLLECT_SUBMITS.register((CollectSubmits)context -> {
         if (IrisCompat.shadersActive() && hasAny()) {
            float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
            submitDark(context.submitNodeCollector(), context.levelState().cameraRenderState, partial);
            submitGlow(context.submitNodeCollector(), context.levelState().cameraRenderState, partial);
         }
      });
   }

   public static boolean hasAny() {
      Minecraft mc = Minecraft.getInstance();
      return HOLES.isEmpty() && BOLTS.isEmpty() && SPARKS.isEmpty() && PILLARS.isEmpty() ? mc.player != null && MechSingularity.isActive(mc.player) : true;
   }

   public static double holeRadius(int ownerId, float partial) {
      MechSingularityClient.Hole h = HOLES.get(ownerId);
      Minecraft mc = Minecraft.getInstance();
      return h != null && mc.level != null ? MechSingularity.radius((float)(mc.level.getGameTime() - h.fire) + partial) : -1.0;
   }

   public static Vec3 holeCenter(int ownerId) {
      MechSingularityClient.Hole h = HOLES.get(ownerId);
      return h == null ? null : h.center;
   }

   private static void hoverTick(Minecraft mc) {
      LocalPlayer player = mc.player;
      if (player != null && mc.level != null) {
         long s = MechSingularity.startTime(player);
         if (s <= 0L) {
            if (!Double.isNaN(hoverGround)) {
               player.setNoGravity(false);
            }

            hoverGround = Double.NaN;
         } else {
            if (Double.isNaN(hoverGround)) {
               hoverGround = player.getY();
            }

            player.setNoGravity(true);
            player.fallDistance = 0.0;
            long now = mc.level.getGameTime();
            float up = smooth((float)(now - s) / 40.0F);
            long f = MechSingularity.fireTime(player);
            float down = 0.0F;
            if (f > 0L) {
               down = smooth((float)(now - f - 306L) / 40.0F);
            }

            double target = hoverGround + 7.0 * up * (1.0F - down) + 0.15 * Math.sin(now * 0.12) * up * (1.0F - down);
            player.setDeltaMovement(0.0, (target - player.getY()) * 0.2, 0.0);
         }
      }
   }

   private static void tick(Minecraft mc) {
      if (cooldown > 0) {
         cooldown--;
      }

      if (mc.level != null && mc.player != null) {
         if (!mc.isPaused()) {
            while (KEY.consumeClick()) {
               Player me = mc.player;
               if (!MechSingularity.isActive(me)) {
                  if (ModAttachments.hasMech(me) && cooldown <= 0 && !MechClient.localAttacking()) {
                     ClientPlayNetworking.send(new SingularityPayload(0));
                  }
               } else if (MechSingularity.fireTime(me) <= 0L && mc.level.getGameTime() - MechSingularity.startTime(me) >= 50L) {
                  ClientPlayNetworking.send(new SingularityPayload(1));
               }
            }

            cinematicCamera(mc);
            long now = mc.level.getGameTime();

            for (Player p : mc.level.players()) {
               long s = MechSingularity.startTime(p);
               if (s <= 0L) {
                  SEEN_START.remove(p.getId());
               } else {
                  Long seen = SEEN_START.put(p.getId(), s);
                  if (seen == null || seen != s) {
                     MechFx.shoulderWaves(p, 6);
                     if (p == mc.player) {
                        MechLifeHud.colorFlash(11550975, 300L);
                     }
                  }

                  long age = now - s;
                  long f = MechSingularity.fireTime(p);
                  if (f <= 0L || now - f <= 44L) {
                     float intensity = f > 0L ? 0.5F : (age < 50L ? 0.6F + 0.4F * (float)age / 50.0F : 0.45F);
                     if (R.nextFloat() < intensity) {
                        skyStrike(mc, p, R.nextBoolean());
                     }

                     if (R.nextFloat() < intensity) {
                        podArc(p, R.nextBoolean());
                     }

                     if (age < 50L && R.nextFloat() < 0.45F) {
                        groundStrike(mc, p);
                     }

                     if (f <= 0L && age == 40L) {
                        MechSingularityClient.Pillar pl = new MechSingularityClient.Pillar();
                        pl.bottom = p.position().add(0.0, 1.6, 0.0);
                        pl.top = pl.bottom.add(0.0, 90.0, 0.0);
                        pl.life = 22.0F;
                        PILLARS.add(pl);
                        MechFx.waveAt(p.position().add(0.0, -5.540000000000001, 0.0), 16.0F, 14.0F, 1.2F, 12615935, true);

                        for (int i = 0; i < 8; i++) {
                           groundStrike(mc, p);
                        }

                        if (mc.player != null && mc.player.distanceTo(p) < 60.0F) {
                           MechShake.kick(2.2F);
                           if (p == mc.player) {
                              MechLifeHud.colorFlash(13148415, 350L);
                           }

                           mc.level.playLocalSound(p.getX(), p.getY(), p.getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 0.8F, 0.6F, false);
                        }
                     }
                  }
               }
            }

            Iterator<MechSingularityClient.Hole> it = HOLES.values().iterator();

            while (it.hasNext()) {
               MechSingularityClient.Hole h = it.next();
               long t = now - h.fire;
               long prev = h.lastT;
               h.lastT = t;
               if (t > 538L) {
                  it.remove();
               } else {
                  if (t <= 44L && mc.level.getEntity(h.owner) instanceof Player op) {
                     if (t <= 10L) {
                        float k = Math.min(1.0F, (float)(t + 1L) / 10.0F);

                        for (int side = -1; side <= 1; side += 2) {
                           Vec3 from = pod(op, side, 1.0F);
                           Vec3 to = from.lerp(h.center, k);
                           BOLTS.add(bolt(from, to, 14, 0.9, side < 0 ? 16722490 : 4172031, 3, 0.35F));
                        }
                     } else {
                        Vec3[] orbs = orbs(h, (float)t);
                        if (R.nextFloat() < 0.8F) {
                           BOLTS.add(bolt(orbs[0], orbs[1], 8, 0.5, R.nextBoolean() ? 16722490 : 4172031, 2, 0.15F));
                        }

                        if (R.nextFloat() < 0.4F) {
                           BOLTS.add(
                              bolt(
                                 orbs[R.nextInt(2)],
                                 h.center.add(rnd(6.0, 0.0, 6.0)).add(0.0, -3.0, 0.0),
                                 10,
                                 0.8,
                                 R.nextBoolean() ? 16722490 : 4172031,
                                 3,
                                 0.2F
                              )
                           );
                        }

                        for (int i = 0; i < 3; i++) {
                           MechFx.glowPuff(orbs[i % 2], rnd(0.2, 0.2, 0.2), 0.3F, -0.01F, 8 + R.nextInt(6), i % 2 == 0 ? 16722490 : 4172031, 0.9F);
                        }
                     }
                  }

                  if (prev < 44L && t >= 44L) {
                     birth(mc, h);
                  }

                  double rH = MechSingularity.radius(t);
                  if (rH > 0.0) {
                     for (int i = 0; i < 4; i++) {
                        MechSingularityClient.Spark sp = new MechSingularityClient.Spark();
                        sp.h = h;
                        sp.r = sp.pr = rH * (2.0 + R.nextDouble() * 2.6);
                        sp.a = sp.pa = R.nextDouble() * Math.PI * 2.0;
                        sp.y = sp.py = (R.nextDouble() - 0.5) * 0.25 * rH;
                        sp.rgb = R.nextInt(4) == 0 ? 16777215 : (R.nextBoolean() ? 16756800 : 16738848);
                        SPARKS.add(sp);
                     }

                     if (R.nextFloat() < 0.6F) {
                        double a = R.nextDouble() * Math.PI * 2.0;
                        double d = rH * (1.8 + R.nextDouble() * 2.5);
                        Vec3 g = new Vec3(h.center.x + Math.cos(a) * d, h.groundY + 0.3, h.center.z + Math.sin(a) * d);
                        MechFx.dustPuff(g, h.center.subtract(g).normalize().scale(0.25).add(-Math.sin(a) * 0.2, 0.05, Math.cos(a) * 0.2), 1.0F, 0.03F, 30, 0.7F);
                     }

                     if (R.nextFloat() < 0.12F) {
                        double a = R.nextDouble() * Math.PI * 2.0;
                        Vec3 o = h.center.add(Math.cos(a) * rH * 2.5, 0.0, Math.sin(a) * rH * 2.5);
                        BOLTS.add(bolt(o, h.center.add(rnd(rH, rH * 0.4, rH)), 8, 0.7, R.nextBoolean() ? 16722490 : 4172031, 3, 0.15F));
                     }
                  }

                  if (prev < 298L && t >= 298L) {
                     nova(mc, h);
                  }

                  if (t >= 298L && t < 398L) {
                     novaTick(mc, h, t - 298L);
                  }
               }
            }

            it = BOLTS.iterator();

            while (it.hasNext()) {
               MechSingularityClient.Bolt b = (MechSingularityClient.Bolt)it.next();
               if (++b.age >= b.life) {
                  it.remove();
               }
            }

            it = PILLARS.iterator();

            while (it.hasNext()) {
               if (++((MechSingularityClient.Pillar)it.next()).age >= 22.0F) {
                  it.remove();
               }
            }

            it = SPARKS.iterator();

            while (it.hasNext()) {
               MechSingularityClient.Spark s = (MechSingularityClient.Spark)it.next();
               double rH = MechSingularity.radius(now - s.h.fire);
               s.pr = s.r;
               s.pa = s.a;
               s.py = s.y;
               if (!(rH <= 0.0) && HOLES.containsValue(s.h)) {
                  s.a = s.a + (0.04 + 1.1 / (s.r / rH + 0.3) * 0.12);
                  s.r = s.r - (0.02 * rH + 0.22 * rH / s.r);
                  s.y *= 0.92;
                  if (s.r < rH * 1.05) {
                     it.remove();
                  }
               } else {
                  it.remove();
               }
            }
         }
      }
   }

   private static void birth(Minecraft mc, MechSingularityClient.Hole h) {
      mc.level.playLocalSound(h.center.x, h.center.y, h.center.z, ModSounds.BOOM_FLASH, SoundSource.PLAYERS, 6.0F, 0.8F, false);

      for (int i = 0; i < 50; i++) {
         Vec3 d = rnd(1.0, 1.0, 1.0).normalize();
         MechFx.glowPuff(
            h.center.add(d.scale(0.5)),
            d.scale(0.2 + R.nextDouble() * 0.5),
            0.6F + R.nextFloat() * 0.8F,
            -0.01F,
            10 + R.nextInt(14),
            R.nextInt(3) == 0 ? 16777215 : (R.nextBoolean() ? 16722490 : 4172031),
            0.95F
         );
      }

      MechFx.waveAt(h.center, 16.0F, 12.0F, 1.0F, 14735615, false);
      MechFx.waveAt(new Vec3(h.center.x, h.groundY + 0.06, h.center.z), 22.0F, 18.0F, 1.4F, 8413376, true);

      for (int i = 0; i < 10; i++) {
         BOLTS.add(
            bolt(
               h.center, h.center.add(rnd(1.0, 0.7, 1.0).normalize().scale(4.0 + R.nextDouble() * 8.0)), 8, 0.8, R.nextBoolean() ? 16722490 : 4172031, 5, 0.2F
            )
         );
      }

      if (mc.player != null) {
         double d = mc.player.position().distanceTo(h.center);
         if (d < 80.0) {
            MechShake.kick((float)(3.0 * (1.0 - d / 80.0)));
            MechLifeHud.colorFlash(15788287, 260L);
         }
      }
   }

   private static void nova(Minecraft mc, MechSingularityClient.Hole h) {
      Vec3 g = new Vec3(h.center.x, h.groundY, h.center.z);
      int[] cols = new int[]{16722490, 4172031, 10510591, 16777215, 16738848};

      for (int i = 0; i < 160; i++) {
         Vec3 d = rnd(1.0, 0.7, 1.0).normalize();
         MechFx.glowPuff(
            h.center.add(d.scale(R.nextDouble() * 4.0)),
            d.scale(0.3 + R.nextDouble() * 1.1),
            3.0F + R.nextFloat() * 5.0F,
            0.08F,
            70 + R.nextInt(90),
            cols[R.nextInt(cols.length)],
            0.5F
         );
      }

      MechFx.dustRingAt(g, 160, 1.4, 2.6, 3.0F, 5.0F, 80, 150);
      MechFx.groundChunks(g, 90);
      MechFx.waveAt(g.add(0.0, 0.08, 0.0), 100.0F, 50.0F, 6.0F, 14731424, true);
      MechFx.waveAt(g.add(0.0, 0.1, 0.0), 70.0F, 36.0F, 3.0F, 10510591, true);
      MechFx.waveAt(g.add(0.0, 0.12, 0.0), 30.0F, 18.0F, 2.0F, 16777215, true);

      for (int i = 0; i < 36; i++) {
         BOLTS.add(bolt(h.center, h.center.add(rnd(1.0, 0.6, 1.0).normalize().scale(15.0 + R.nextDouble() * 45.0)), 16, 2.4, cols[R.nextInt(3)], 10, 0.7F));
      }

      if (mc.player != null) {
         double d = mc.player.position().distanceTo(h.center);
         if (d < 220.0) {
            float k = (float)Math.max(0.15, 1.0 - d / 220.0);
            MechShake.rumble(6.0F * k, 7.0F);
            MechShake.kick(4.0F);
            MechLifeHud.colorFlash(16777215, (long)(900.0F + 1500.0F * k));
            mc.level
               .playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 1.3F, 0.5F, false);
         }
      }
   }

   private static void novaTick(Minecraft mc, MechSingularityClient.Hole h, long n) {
      Vec3 g = new Vec3(h.center.x, h.groundY, h.center.z);
      if (n < 50L) {
         double k = Math.min(1.0, n / 44.0);
         double r = 100.0 * (1.0 - Math.pow(1.0 - k, 2.0));

         for (int i = 0; i < 18; i++) {
            double a = R.nextDouble() * Math.PI * 2.0;
            Vec3 at = g.add(Math.cos(a) * r, 0.3 + R.nextDouble() * 2.5, Math.sin(a) * r);
            MechFx.dustPuff(
               at, new Vec3(Math.cos(a) * 0.45, 0.12 + R.nextDouble() * 0.2, Math.sin(a) * 0.45), 3.5F + R.nextFloat() * 3.0F, 0.12F, 50 + R.nextInt(40), 0.75F
            );
         }

         if (mc.player != null) {
            double d = Math.hypot(mc.player.getX() - g.x, mc.player.getZ() - g.z);
            double rPrev = 100.0 * (1.0 - Math.pow(1.0 - Math.min(1.0, (n - 1L) / 44.0), 2.0));
            if (d > rPrev && d <= r) {
               mc.level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(), ModSounds.BOOM_SONIC, SoundSource.PLAYERS, 1.6F, 0.7F, false);
               MechShake.kick(4.0F);
               MechShake.rumble(3.0F, 2.5F);
               MechLifeHud.colorFlash(16769200, 220L);
            }
         }
      }

      if (n < 90L) {
         double stem = Math.min(34.0, n * 0.6);

         for (int i = 0; i < 4; i++) {
            double y = R.nextDouble() * stem;
            Vec3 at = g.add(rnd(2.5 - y * 0.03, 0.0, 2.5 - y * 0.03)).add(0.0, y, 0.0);
            MechFx.puffAt(
               at,
               new Vec3(0.0, 0.25 + R.nextDouble() * 0.15, 0.0).add(rnd(0.05, 0.0, 0.05)),
               2.5F + R.nextFloat() * 2.0F,
               0.06F,
               30 + R.nextInt(30),
               R.nextBoolean() ? 16742944 : 16756800,
               0.7F,
               true
            );
            MechFx.puffAt(
               at.add(rnd(1.5, 0.0, 1.5)),
               new Vec3(0.0, 0.22, 0.0).add(rnd(0.06, 0.0, 0.06)),
               3.0F + R.nextFloat() * 2.5F,
               0.07F,
               60 + R.nextInt(40),
               R.nextBoolean() ? 2762278 : 4864564,
               0.8F,
               false
            );
         }

         if (n > 18L) {
            double capR = Math.min(26.0, 4.0 + (n - 18L) * 0.4);

            for (int i = 0; i < 5; i++) {
               double a = R.nextDouble() * Math.PI * 2.0;
               double rr = capR * Math.sqrt(R.nextDouble());
               Vec3 at = g.add(Math.cos(a) * rr, stem + 2.0 + R.nextDouble() * 5.0 - rr * 0.15, Math.sin(a) * rr);
               boolean under = R.nextInt(3) == 0;
               MechFx.puffAt(
                  at,
                  new Vec3(Math.cos(a) * 0.18, 0.05, Math.sin(a) * 0.18),
                  4.0F + R.nextFloat() * 3.5F,
                  0.08F,
                  70 + R.nextInt(50),
                  under ? 16734752 : (R.nextBoolean() ? 3813938 : 5917252),
                  under ? 0.6F : 0.85F,
                  under
               );
            }
         }
      }

      if (n < 80L) {
         int[] cols = new int[]{16722490, 4172031, 10510591};

         for (int i = 0; i < 3; i++) {
            Vec3 dome = h.center.add(rnd(1.0, 0.5, 1.0).normalize().scale(20.0 + R.nextDouble() * 50.0 * Math.min(1.0, n / 30.0 + 0.3)));
            BOLTS.add(bolt(h.center, dome, 14, 2.0, cols[R.nextInt(3)], 4, 0.5F));
         }

         if (R.nextFloat() < 0.6F) {
            double a = R.nextDouble() * Math.PI * 2.0;
            double d = 15.0 + R.nextDouble() * 70.0;
            Vec3 hit = g.add(Math.cos(a) * d, 0.0, Math.sin(a) * d);
            int top = mc.level.getHeight(Types.MOTION_BLOCKING, (int)Math.floor(hit.x), (int)Math.floor(hit.z));
            hit = new Vec3(hit.x, top, hit.z);
            BOLTS.add(bolt(hit.add(rnd(6.0, 0.0, 6.0)).add(0.0, 60.0, 0.0), hit, 18, 2.6, cols[R.nextInt(3)], 4, 0.6F));
            MechFx.glowPuff(hit.add(0.0, 0.5, 0.0), new Vec3(0.0, 0.08, 0.0), 2.5F, 0.08F, 14, R.nextBoolean() ? 16722490 : 4172031, 0.8F);
            if (R.nextFloat() < 0.3F) {
               mc.level.playLocalSound(hit.x, hit.y, hit.z, ModSounds.BOOM_ZAP, SoundSource.PLAYERS, 2.0F, 0.75F + R.nextFloat() * 0.4F, false);
            }
         }
      }
   }

   public static void addBolt(Vec3 a, Vec3 b, int rgb) {
      BOLTS.add(bolt(a, b, 12, 1.2, rgb, 5, 0.35F));
   }

   private static MechSingularityClient.Bolt bolt(Vec3 a, Vec3 b, int n, double jitter, int rgb, int life, float width) {
      MechSingularityClient.Bolt main = boltRaw(a, b, n, jitter, rgb, life, width);
      if (n >= 6) {
         int branches = 1 + R.nextInt(3);
         double len = a.distanceTo(b);

         for (int i = 0; i < branches; i++) {
            Vec3 from = main.pts[1 + R.nextInt(n - 1)];
            Vec3 dir = b.subtract(a).normalize().add(rnd(0.9, 0.9, 0.9)).normalize();
            BOLTS.add(
               boltRaw(
                  from, from.add(dir.scale(len * (0.15 + R.nextDouble() * 0.25))), Math.max(3, n / 3), jitter * 0.5, rgb, Math.max(1, life - 1), width * 0.45F
               )
            );
         }
      }

      return main;
   }

   private static MechSingularityClient.Bolt boltRaw(Vec3 a, Vec3 b, int n, double jitter, int rgb, int life, float width) {
      MechSingularityClient.Bolt bo = new MechSingularityClient.Bolt();
      bo.pts = new Vec3[n + 1];

      for (int i = 0; i <= n; i++) {
         double k = (double)i / n;
         double j = jitter * Math.sin(Math.PI * k);
         bo.pts[i] = a.lerp(b, k).add(i != 0 && i != n ? rnd(j, j, j) : Vec3.ZERO);
      }

      bo.rgb = rgb;
      bo.life = life + R.nextInt(2);
      bo.width = width;
      return bo;
   }

   private static void skyStrike(Minecraft mc, Player p, boolean red) {
      Vec3 to = pod(p, red ? -1 : 1, 1.0F);
      Vec3 from = p.position().add(rnd(7.0, 0.0, 7.0)).add(0.0, 22.0 + R.nextDouble() * 8.0, 0.0);
      BOLTS.add(bolt(from, to, 16, 1.6, red ? 16722490 : 4172031, 3, 0.3F));
      if (R.nextFloat() < 0.12F && mc.player != null && mc.player.distanceTo(p) < 64.0F) {
         mc.level.playLocalSound(to.x, to.y, to.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 0.3F, 0.8F + R.nextFloat() * 0.4F, false);
      } else if (R.nextFloat() < 0.25F && mc.player != null && mc.player.distanceTo(p) < 48.0F) {
         mc.level.playLocalSound(to.x, to.y, to.z, ModSounds.BOOM_ZAP, SoundSource.PLAYERS, 0.8F, 0.9F + R.nextFloat() * 0.3F, false);
      }
   }

   private static void podArc(Player p, boolean red) {
      Vec3 o = pod(p, red ? -1 : 1, 1.0F);
      BOLTS.add(bolt(o, o.add(rnd(1.0, 1.0, 1.0).normalize().scale(1.2 + R.nextDouble() * 1.8)), 5, 0.35, red ? 16722490 : 4172031, 2, 0.12F));
   }

   private static void groundStrike(Minecraft mc, Player p) {
      double a = R.nextDouble() * Math.PI * 2.0;
      double d = 3.0 + R.nextDouble() * 6.0;
      Vec3 g = new Vec3(p.getX() + Math.cos(a) * d, p.getY(), p.getZ() + Math.sin(a) * d);
      int top = mc.level.getHeight(Types.MOTION_BLOCKING, (int)Math.floor(g.x), (int)Math.floor(g.z));
      g = new Vec3(g.x, top, g.z);
      boolean red = R.nextBoolean();
      BOLTS.add(bolt(pod(p, red ? -1 : 1, 1.0F), g, 10, 1.0, red ? 16722490 : 4172031, 3, 0.22F));
      MechFx.glowPuff(g.add(0.0, 0.3, 0.0), new Vec3(0.0, 0.05, 0.0), 1.2F, 0.05F, 10, red ? 16722490 : 4172031, 0.8F);
   }

   private static Vec3 pod(Player p, int side, float partial) {
      double yaw = Math.toRadians(MechMotion.bodyYaw(p, partial));
      Vec3 f = new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
      Vec3 r = new Vec3(-Math.cos(yaw), 0.0, -Math.sin(yaw));
      return p.getPosition(partial).add(0.0, 2.05, 0.0).add(r.scale(0.94 * side)).subtract(f.scale(0.3));
   }

   private static Vec3[] orbs(MechSingularityClient.Hole h, float t) {
      float k = Mth.clamp((t - 10.0F) / 34.0F, 0.0F, 1.0F);
      double rad = 4.0 * Math.pow(1.0F - k, 1.4) + 0.05;
      double ang = (Math.PI * 2) * (1.5 * k + 3.5 * k * k * k);
      Vec3 o = new Vec3(Math.cos(ang) * rad, 0.4 * Math.sin(ang * 0.5) * rad * 0.3, Math.sin(ang) * rad);
      return new Vec3[]{h.center.add(o), h.center.subtract(o)};
   }

   private static void cinematicCamera(Minecraft mc) {
      boolean want = riseCamera(mc, 1.0F) != null;
      if (want && !cameraForced) {
         previousCamera = mc.options.getCameraType();
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         cameraForced = true;
      } else if (!want && cameraForced) {
         if (previousCamera != null) {
            mc.options.setCameraType(previousCamera);
         }

         cameraForced = false;
      }
   }

   public static double[] riseCamera(Minecraft mc, float partial) {
      if (mc.player != null && mc.level != null) {
         long s = MechSingularity.startTime(mc.player);
         if (s > 0L && MechSingularity.fireTime(mc.player) <= 0L) {
            float age = (float)(mc.level.getGameTime() - s) + partial;
            if (age >= 50.0F) {
               return null;
            }

            float k = age / 50.0F;
            double yaw = Math.toRadians(MechMotion.bodyYaw(mc.player, partial));
            Vec3 f = new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
            Vec3 side = new Vec3(-Math.cos(yaw), 0.0, -Math.sin(yaw));
            double a = Math.toRadians(-35.0F + 70.0F * smooth(k));
            Vec3 dir = f.scale(Math.cos(a)).add(side.scale(Math.sin(a)));
            Vec3 p = mc.player.getPosition(partial);
            Vec3 target = p.add(0.0, 2.0, 0.0);
            Vec3 cam = p.add(dir.scale(9.5 - 2.0 * k)).add(0.0, 0.5 + 1.0 * k, 0.0).add(0.0, 0.05 * Math.sin(age * 1.7), 0.0);
            BlockHitResult hit = mc.level.clip(new ClipContext(target, cam, Block.VISUAL, Fluid.NONE, mc.player));
            if (hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS) {
               cam = hit.getLocation().add(target.subtract(hit.getLocation()).normalize().scale(0.3));
            }

            Vec3 d = target.subtract(cam);
            double cy = Math.toDegrees(Math.atan2(-d.x, d.z));
            double cp = -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
            return new double[]{cam.x, cam.y, cam.z, cy, cp};
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   public static void lensPass(Minecraft mc, CameraRenderState camera, float partial) {
      if (!lensBroken && mc.level != null) {
         MechSingularityClient.Hole best = null;
         double bestD = Double.MAX_VALUE;

         for (MechSingularityClient.Hole h : HOLES.values()) {
            double t = (float)(mc.level.getGameTime() - h.fire) + partial;
            boolean on = MechSingularity.radius(t) > 0.0 || t >= 298.0 && t < 342.0;
            if (on) {
               double d = h.center.distanceTo(camera.pos);
               if (d < bestD) {
                  bestD = d;
                  best = h;
               }
            }
         }

         if (best == null) {
            pushLens(mc, camera, partial);
         } else {
            double t = (float)(mc.level.getGameTime() - best.fire) + partial;
            double rH = MechSingularity.radius(t);
            Vec3 rel = best.center.subtract(camera.pos);
            Vector4f clip = new Matrix4f(camera.projectionMatrix)
               .mul(camera.viewRotationMatrix)
               .transform(new Vector4f((float)rel.x, (float)rel.y, (float)rel.z, 1.0F));
            if (!(clip.w < 0.2F)) {
               float cx = clip.x / clip.w * 0.5F + 0.5F;
               float cy = clip.y / clip.w * 0.5F + 0.5F;
               float scale = camera.projectionMatrix.m11() / clip.w * 0.5F;
               float rs = (float)(rH * scale);
               float ringR = 0.0F;
               float ringW = 0.0F;
               float ringK = 0.0F;
               if (t >= 298.0) {
                  double k = Mth.clamp((t - 298.0) / 44.0, 0.0, 1.0);
                  double shell = 100.0 * (1.0 - Math.pow(1.0 - k, 3.0));
                  if (bestD > shell + 2.0) {
                     ringR = (float)(shell * scale);
                     ringW = Math.max(0.01F, ringR * 0.12F);
                     ringK = (float)(0.05 * (1.0 - k));
                  }
               }

               if (!(rs <= 0.0F) || !(ringK <= 0.0F)) {
                  float collapse = t > 284.0 ? 1.6F : 1.0F;
                  runLens(mc, cx, cy, rs, 1.15F * collapse, ringR, ringW, ringK, (float)(t / 20.0), 0.55F * collapse, rs > 0.0F ? 1.0F : 0.0F);
               }
            }
         }
      }
   }

   private static void pushLens(Minecraft mc, CameraRenderState camera, float partial) {
      double[] pl = MechPushClient.lens(mc, partial);
      if (pl != null) {
         Vec3 rel = new Vec3(pl[0], pl[1], pl[2]).subtract(camera.pos);
         Vector4f clip = new Matrix4f(camera.projectionMatrix)
            .mul(camera.viewRotationMatrix)
            .transform(new Vector4f((float)rel.x, (float)rel.y, (float)rel.z, 1.0F));
         if (!(clip.w < 0.2F)) {
            float cx = clip.x / clip.w * 0.5F + 0.5F;
            float cy = clip.y / clip.w * 0.5F + 0.5F;
            float scale = camera.projectionMatrix.m11() / clip.w * 0.5F;
            float rs = (float)(pl[3] * scale);
            float ringR = (float)(pl[5] * scale);
            float ringK = (float)pl[6];
            if (!(rs <= 0.0F) || !(ringK <= 0.0F)) {
               runLens(
                  mc, cx, cy, rs, (float)pl[4], ringR, Math.max(0.01F, ringR * 0.15F), ringK, ((float)mc.level.getGameTime() + partial) / 20.0F, 0.12F, 0.0F
               );
            }
         }
      }
   }

   private static void runLens(
      Minecraft mc, float cx, float cy, float rs, float strength, float ringR, float ringW, float ringK, float time, float swirl, float horizon
   ) {
      RenderTarget main = mc.gameRenderer.mainRenderTarget();

      try {
         if (lensCopy == null || lensCopy.width != main.width || lensCopy.height != main.height) {
            if (lensCopy != null) {
               lensCopy.destroyBuffers();
            }

            lensCopy = new TextureTarget("sandevistan lens", main.width, main.height, false, GpuFormat.RGBA8_UNORM);
         }

         if (lensUbo == null) {
            lensUbo = new MappableRingBuffer(() -> "sandevistan LensInfo", 130, 48);
         }

         CommandEncoder enc = RenderSystem.getDevice().createCommandEncoder();
         enc.copyTextureToTexture(main.getColorTexture(), lensCopy.getColorTexture(), 0, 0, 0, 0, 0, main.width, main.height);
         MappedView view = lensUbo.currentBuffer().map(false, true);

         try {
            Std140Builder.intoBuffer(view.data())
               .putVec4(cx, cy, rs, strength)
               .putVec4(ringR, ringW, ringK, (float)main.width / main.height)
               .putVec4(time, swirl, horizon, 0.0F);
         } catch (Throwable var19) {
            if (view != null) {
               try {
                  view.close();
               } catch (Throwable var17) {
                  var19.addSuppressed(var17);
               }
            }

            throw var19;
         }

         if (view != null) {
            view.close();
         }

         RenderPass pass = enc.createRenderPass(() -> "sandevistan lens", main.getColorTextureView(), Optional.empty());

         try {
            pass.setPipeline(LENS);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("LensInfo", lensUbo.currentBuffer());
            pass.bindTexture("InSampler", lensCopy.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            pass.draw(3, 1, 0, 0);
         } catch (Throwable var18) {
            if (pass != null) {
               try {
                  pass.close();
               } catch (Throwable var16) {
                  var18.addSuppressed(var16);
               }
            }

            throw var18;
         }

         if (pass != null) {
            pass.close();
         }

         lensUbo.rotate();
      } catch (Throwable e) {
         lensBroken = true;
         Sandevistan.LOGGER.error("Sandevistan: искажение света выключено", e);
      }
   }

   public static void submitDark(SubmitNodeCollector collector, CameraRenderState camera, float partial) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         Vec3 cam = camera.pos;

         for (MechSingularityClient.Hole h : HOLES.values()) {
            double t = (float)(mc.level.getGameTime() - h.fire) + partial;
            double rH = MechSingularity.radius(t);
            if (!(rH <= 0.0)) {
               Vec3 c = h.center.subtract(cam);
               Vec3[] uv = billboardAxes(c);
               float r = (float)rH;
               collector.submitCustomGeometry(new PoseStack(), RenderTypes.textBackground(), (pose, buffer) -> {
                  int seg = 64;

                  for (int i = 0; i < seg; i++) {
                     double a0 = (Math.PI * 2) * i / seg;
                     double a1 = (Math.PI * 2) * (i + 1) / seg;
                     ringSeg(pose, buffer, c, uv, r * 0.99F, r * 2.3F, a0, a1, -1946157056, 0);
                     ringSeg(pose, buffer, c, uv, 0.0F, r, a0, a1, -16777216, -16777216);
                  }
               });
            }
         }
      }
   }

   private static void ringSeg(Pose pose, VertexConsumer b, Vec3 c, Vec3[] uv, float r0, float r1, double a0, double a1, int cIn, int cOut) {
      Vec3 d0 = uv[0].scale(Math.cos(a0)).add(uv[1].scale(Math.sin(a0)));
      Vec3 d1 = uv[0].scale(Math.cos(a1)).add(uv[1].scale(Math.sin(a1)));
      Vec3[] v = new Vec3[]{c.add(d0.scale(r0)), c.add(d0.scale(r1)), c.add(d1.scale(r1)), c.add(d1.scale(r0))};
      int[] col = new int[]{cIn, cOut, cOut, cIn};
      int[] order = new int[]{0, 1, 2, 3, 3, 2, 1, 0};

      for (int k : order) {
         b.addVertex(pose, (float)v[k].x, (float)v[k].y, (float)v[k].z).setColor(col[k]).setLight(15728880);
      }
   }

   public static void submitGlow(SubmitNodeCollector collector, CameraRenderState camera, float partial) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         Vec3 cam = camera.pos;
         List<float[]> q = new ArrayList<>();
         float time = (float)mc.level.getGameTime() + partial;

         for (MechSingularityClient.Bolt b : BOLTS) {
            float k = 1.0F - b.age / b.life;

            for (int i = 1; i < b.pts.length; i++) {
               Vec3 a = b.pts[i - 1].subtract(cam);
               Vec3 e = b.pts[i].subtract(cam);
               ribbon(q, a, e, b.width * 2.6F * k, scale(b.rgb, 0.45F * k));
               ribbon(q, a, e, b.width * 0.7F * k, scale(mix(b.rgb, 16777215, 0.6F), 0.95F * k));
            }
         }

         for (MechSingularityClient.Pillar pl : PILLARS) {
            float k = Mth.clamp((pl.age + partial) / pl.life, 0.0F, 1.0F);
            float fade = (1.0F - k) * (1.0F - k);
            Vec3 b0 = pl.bottom.subtract(cam);
            Vec3 t0 = pl.top.subtract(cam);
            ribbon(q, b0, t0, 4.5F * fade, scale(10510591, 0.35F * fade));
            ribbon(q, b0, t0, 1.1F * fade, scale(16777215, 0.95F * fade));

            for (int s = 0; s < 2; s++) {
               Vec3 prevP = null;

               for (int i = 0; i <= 48; i++) {
                  double y = i / 48.0 * 90.0;
                  double a = time * 0.6 + y * 0.22 + s * Math.PI;
                  double rr = 1.8 * (1.0 - y / 130.0);
                  Vec3 pt = b0.add(Math.cos(a) * rr, y, Math.sin(a) * rr);
                  if (prevP != null) {
                     ribbon(q, prevP, pt, 0.55F * fade, scale(s == 0 ? 16722490 : 4172031, 0.95F * fade));
                  }

                  prevP = pt;
               }
            }
         }

         Player me = mc.player;
         if (me != null && MechSingularity.isActive(me) && MechSingularity.fireTime(me) <= 0L && mc.level.getGameTime() - MechSingularity.startTime(me) >= 50L) {
            HitResult hit = me.pick(70.0, partial, false);
            if (hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS) {
               Vec3 g = hit.getLocation().subtract(cam).add(0.0, 0.06, 0.0);
               Vec3 ex = new Vec3(1.0, 0.0, 0.0);
               Vec3 ez = new Vec3(0.0, 0.0, 1.0);
               float pulse = 0.7F + 0.3F * Mth.sin(time * 0.4F);

               for (int i = 0; i < 16; i++) {
                  double a0 = time * 0.05 + (Math.PI * 2) * i / 16.0;
                  planeArc(q, g, ex, ez, 4.6F, 4.9F, a0, a0 + 0.25, scale(16722490, 0.6F * pulse));
                  double b0 = -time * 0.07 + (Math.PI * 2) * i / 16.0;
                  planeArc(q, g, ex, ez, 3.0F, 3.2F, b0, b0 + 0.22, scale(4172031, 0.6F * pulse));
               }

               planeArc(q, g, ex, ez, 0.0F, 0.6F, 0.0, Math.PI * 2, scale(16777215, 0.6F * pulse));
               planeArc(q, g, ex, ez, 9.92F, 10.0F, 0.0, Math.PI * 2, scale(10510591, 0.35F));
               Vec3 top = g.add(0.0, 30.0, 0.0);
               ribbon(q, g, top, 0.5F, scale(10510591, 0.35F * pulse));
               ribbon(q, g, top, 0.12F, scale(16777215, 0.7F * pulse));
               Vec3 hc = g.add(0.0, 3.0, 0.0);
               billboardRing(q, hc, 1.0F, 0.06F, scale(16777215, 0.6F * pulse));
            }
         }

         for (MechSingularityClient.Hole h : HOLES.values()) {
            double t = (float)(mc.level.getGameTime() - h.fire) + partial;
            Vec3 c = h.center.subtract(cam);
            if (t >= 10.0 && t < 45.0) {
               for (int s = 0; s < 2; s++) {
                  int col = s == 0 ? 16722490 : 4172031;

                  for (int j = 12; j >= 1; j--) {
                     Vec3 p0 = orbs(h, (float)(t - j * 0.6))[s].subtract(cam);
                     Vec3 p1 = orbs(h, (float)(t - (j - 1) * 0.6))[s].subtract(cam);
                     ribbon(q, p0, p1, 0.35F * (1.0F - j / 13.0F), scale(col, 0.5F * (1.0F - j / 13.0F)));
                  }

                  Vec3 o = orbs(h, (float)t)[s].subtract(cam);
                  billboardDisk(q, o, 1.1F, scale(col, 0.5F));
                  billboardDisk(q, o, 0.45F, scale(mix(col, 16777215, 0.7F), 0.95F));
               }

               float k = (float)((t - 10.0) / 34.0);
               billboardDisk(q, c, 0.4F + 2.0F * k * k, scale(10510591, 0.35F * k));
            }

            double rH = MechSingularity.radius(t);
            if (rH > 0.0) {
               holeGlow(q, h, c, (float)rH, t, time);
            }

            if (t >= 298.0) {
               novaGlow(q, h, c, cam, t);
            }
         }

         for (MechSingularityClient.Spark s : SPARKS) {
            double r = Mth.lerp(partial, s.pr, s.r);
            double a = Mth.lerp(partial, s.pa, s.a);
            double y = Mth.lerp(partial, s.py, s.y);
            Vec3 p = s.h.center.add(diskPoint(a, r)).add(0.0, y, 0.0).subtract(cam);
            billboardDisk(q, p, 0.09F, scale(s.rgb, 0.9F));
         }

         if (!q.isEmpty()) {
            collector.submitCustomGeometry(new PoseStack(), GlowRender.type(), (pose, buffer) -> {
               for (float[] f : q) {
                  int c0 = Float.floatToRawIntBits(f[12]);
                  int c1 = Float.floatToRawIntBits(f[13]);
                  int[] colors = new int[]{c0, c0, c1, c1};
                  int[] order = new int[]{0, 1, 2, 3, 3, 2, 1, 0};

                  for (int k : order) {
                     GlowRender.vertex(buffer, pose, f[k * 3], f[k * 3 + 1], f[k * 3 + 2], colors[k]);
                  }
               }
            });
         }
      }
   }

   private static Vec3 diskPoint(double a, double r) {
      return new Vec3(Math.cos(a) * r, -Math.sin(TILT) * Math.sin(a) * r, Math.cos(TILT) * Math.sin(a) * r);
   }

   private static void holeGlow(List<float[]> q, MechSingularityClient.Hole h, Vec3 c, float rH, double t, float time) {
      double collapse = Mth.clamp((t - 44.0 - 240.0) / 14.0, 0.0, 1.0);
      float boost = (float)(1.0 + 2.2 * collapse);
      Vec3 toCam = c.scale(-1.0).normalize();
      double rIn = rH * (1.55 - 0.3 * collapse);
      double rOut = rH * 4.2;
      int rings = 12;
      int seg = 84;

      for (int i = 0; i < rings; i++) {
         double r0 = rIn + (rOut - rIn) * i / rings;
         double r1 = rIn + (rOut - rIn) * (i + 1) / rings;
         double rm = (r0 + r1) / 2.0;
         double temp = Math.pow(rIn / rm, 1.7);
         float g = (float)((rm - rIn) / (rOut - rIn));
         int col = g < 0.15F
            ? mix(16774888, 16765562, g / 0.15F)
            : (g < 0.5F ? mix(16765562, 16742944, (g - 0.15F) / 0.35F) : mix(16742944, 7344136, (g - 0.5F) / 0.5F));
         double omega = 0.9 / Math.pow(rm / rH, 1.5) * (1.0 + 3.0 * collapse);

         for (int j = 0; j < seg; j++) {
            double a0 = (Math.PI * 2) * j / seg;
            double a1 = (Math.PI * 2) * (j + 1) / seg;
            double am = (a0 + a1) / 2.0;
            Vec3 pm = diskPoint(am, rm);
            double along = pm.dot(toCam);
            Vec3 perp = pm.subtract(toCam.scale(along));
            if (!(along < 0.0) || !(perp.length() < rH * 1.02)) {
               Vec3 tang = diskPoint(am + (Math.PI / 2), 1.0);
               double doppler = 1.0 + 0.65 * tang.dot(toCam);
               double phase = am - time * 0.05 * omega;
               double streak = 0.55 + 0.25 * Math.sin(phase * 7.0 + rm * 2.3) + 0.2 * Math.sin(phase * 19.0 + rm * 5.1 + h.seed);
               float k = (float)Math.min(1.6, 0.85 * temp * streak * doppler * boost);
               Vec3 v0 = c.add(diskPoint(a0, r0));
               Vec3 v1 = c.add(diskPoint(a0, r1));
               Vec3 v2 = c.add(diskPoint(a1, r1));
               Vec3 v3 = c.add(diskPoint(a1, r0));
               int cc = HoloUi.argb(1.0F, scale(col, Math.min(1.0F, k)));
               q.add(
                  new float[]{
                     (float)v0.x,
                     (float)v0.y,
                     (float)v0.z,
                     (float)v1.x,
                     (float)v1.y,
                     (float)v1.z,
                     (float)v2.x,
                     (float)v2.y,
                     (float)v2.z,
                     (float)v3.x,
                     (float)v3.y,
                     (float)v3.z,
                     Float.intBitsToFloat(cc),
                     Float.intBitsToFloat(cc)
                  }
               );
            }
         }
      }

      Vec3[] uv = billboardAxes(c);
      Vec3 front = c.add(toCam.scale(rH * 0.3));
      int segs = 96;

      for (int j = 0; j < segs; j++) {
         double a0 = (Math.PI * 2) * j / segs;
         double a1 = (Math.PI * 2) * (j + 1) / segs;
         double am = (a0 + a1) / 2.0;
         double s = Math.sin(am);
         double arch = (s > 0.0 ? 1.0 : 0.65) * (0.22 + 0.78 * Math.pow(Math.abs(s), 2.5));
         double streak = 0.7 + 0.3 * Math.sin(am * 11.0 - time * 0.12 * boost + h.seed);

         for (int band = 0; band < 3; band++) {
            float r0 = rH * (1.05F + band * 0.2F);
            float r1 = rH * (1.25F + band * 0.2F);
            float k = (float)(arch * streak * (1.0 - band * 0.32) * boost);
            int col = band == 0 ? 16770736 : (band == 1 ? 16756816 : 16738848);
            planeArc(q, front, uv[0], uv[1], r0, r1, a0, a1, scale(col, Math.min(1.0F, 0.85F * k)));
         }
      }

      planeArc(q, front, uv[0], uv[1], rH * 0.99F, rH * 1.05F, 0.0, Math.PI * 2, scale(16773336, Math.min(1.0F, 0.95F * boost)));
      Vec3 axis = new Vec3(0.0, Math.cos(TILT), Math.sin(TILT));
      float jet = (float)(0.75 + 0.25 * Math.sin(time * 0.9 + h.seed));

      for (int s = -1; s <= 1; s += 2) {
         Vec3 a0 = c.add(axis.scale(s * rH * 1.05));
         Vec3 a1 = c.add(axis.scale(s * rH * (6.5 + 1.5 * jet)));
         ribbon(q, a0, a1, rH * 0.9F, scale(6269183, 0.25F * jet * boost));
         ribbon(q, a0, a1, rH * 0.35F, scale(10148095, 0.55F * jet * boost));
         ribbon(q, a0, a0.lerp(a1, 0.6), rH * 0.12F, scale(16777215, Math.min(1.0F, 0.9F * jet * boost)));
      }

      for (int k = 0; k < 3; k++) {
         double ph = (t + k * 10) % 30.0 / 30.0;
         billboardRing(q, front, (float)(rH * (1.3 + 5.0 * ph)), (float)(0.1 + 0.25 * (1.0 - ph)) * rH * 0.4F, scale(8417535, (float)(0.22 * (1.0 - ph))));
      }

      planeArc(q, front, uv[0], uv[1], rH * 1.6F, rH * 3.2F, 0.0, Math.PI * 2, scale(16742960, 0.06F * boost));
      if (collapse > 0.0) {
         billboardDisk(q, front, rH * 0.5F * (float)collapse, scale(16777215, (float)collapse));
      }
   }

   private static void novaGlow(List<float[]> q, MechSingularityClient.Hole h, Vec3 c, Vec3 cam, double t) {
      double n = t - 298.0;
      double k = Mth.clamp(n / 44.0, 0.0, 1.0);
      double late = Mth.clamp(n / 220.0, 0.0, 1.0);
      float fade = (float)Math.pow(1.0 - k, 1.2);
      Vec3[] uv = billboardAxes(c);
      Vec3 g = new Vec3(h.center.x, h.groundY, h.center.z).subtract(cam);
      double dk = Mth.clamp(n / 12.0, 0.0, 1.0);
      float domeR = (float)(3.0 + 31.0 * (1.0 - Math.pow(1.0 - dk, 3.0)));
      float domeA = (float)(1.0 - Mth.clamp((n - 10.0) / 30.0, 0.0, 1.0));
      if (domeA > 0.0F) {
         billboardDisk(q, c, domeR, scale(16054527, 0.85F * domeA));
         billboardRing(q, c, domeR, 2.5F + domeR * 0.08F, scale(11069695, domeA));
         billboardDisk(q, c, domeR * 1.6F, scale(8417535, 0.25F * domeA));
      }

      billboardDisk(q, c, (float)(3.0 + 18.0 * Math.sqrt(k)) * fade, scale(16777215, fade));
      int[] cols = new int[]{16777215, 7334143, 10510591, 16722490};

      for (int i = 0; i < 4; i++) {
         double ki = Mth.clamp(k - i * 0.07, 0.0, 1.0);
         if (!(ki <= 0.0)) {
            float rr = (float)(100.0 * (1.0 - Math.pow(1.0 - ki, 3.0)));
            billboardRing(q, c, rr, (float)(2.0 + 6.0 * ki), scale(cols[i], 0.7F * (float)Math.pow(1.0 - ki, 1.3)));
         }
      }

      double ca = Mth.clamp((n - 3.0) / 6.0, 0.0, 1.0) * (1.0 - Mth.clamp((n - 45.0) / 45.0, 0.0, 1.0));
      if (ca > 0.0) {
         float flick = (float)(ca * (0.85 + 0.15 * Math.sin(n * 2.3)));
         Vec3 top = g.add(0.0, 170.0, 0.0);
         ribbon(q, g, top, 16.0F * flick, scale(16722490, 0.3F * flick));
         ribbon(q, g, top, 6.0F * flick, scale(16738944, 0.6F * flick));
         ribbon(q, g, top, 2.2F * flick, scale(16777215, 0.95F * flick));
         Vec3 bar = c.add(0.0, 26.0, 0.0);
         Vec3 l = bar.add(uv[0].scale(-70.0));
         Vec3 r = bar.add(uv[0].scale(70.0));
         ribbon(q, l, r, 12.0F * flick, scale(16722490, 0.28F * flick));
         ribbon(q, l, r, 4.5F * flick, scale(16738944, 0.55F * flick));
         ribbon(q, l, r, 1.6F * flick, scale(16777215, 0.9F * flick));
      }

      double ck = Mth.clamp((n - 4.0) / 60.0, 0.0, 1.0);
      if (ck > 0.0 && ck < 1.0) {
         float rc = (float)(10.0 + 80.0 * (1.0 - Math.pow(1.0 - ck, 2.0)));
         planeArc(
            q,
            g.add(0.0, 22.0, 0.0),
            new Vec3(1.0, 0.0, 0.0),
            new Vec3(0.0, 0.0, 1.0),
            rc - 3.5F * (float)(1.0 - ck) - 0.5F,
            rc,
            0.0,
            Math.PI * 2,
            scale(15791359, 0.4F * (float)(1.0 - ck))
         );
      }

      Random rays = new Random(h.seed);

      for (int i = 0; i < 48; i++) {
         Vec3 d = new Vec3(rays.nextDouble() - 0.5, (rays.nextDouble() - 0.35) * 0.8, rays.nextDouble() - 0.5).normalize();
         float len = (float)(15.0 + 115.0 * Math.sqrt(k));
         int col = i % 4 == 0 ? 10148095 : (i % 4 == 1 ? 16744592 : 16777215);
         ribbon(q, c, c.add(d.scale(len)), (float)(1.6 * (1.0 - k) + 0.15), scale(col, 0.5F * fade));
      }

      float rem = (float)(1.0 - late);
      billboardDisk(q, c, 30.0F, scale(10510591, 0.12F * rem));
      billboardDisk(q, c, 16.0F, scale(7334143, 0.1F * rem));
      billboardDisk(q, c, 8.0F, scale(16756848, 0.12F * rem));
   }

   private static Vec3[] billboardAxes(Vec3 c) {
      Vec3 toCam = c.scale(-1.0).normalize();
      Vec3 u = toCam.cross(new Vec3(0.0, 1.0, 0.0));
      if (u.lengthSqr() < 1.0E-6) {
         u = new Vec3(1.0, 0.0, 0.0);
      }

      u = u.normalize();
      Vec3 v = u.cross(toCam).normalize();
      return new Vec3[]{u, v};
   }

   private static void billboardDisk(List<float[]> q, Vec3 c, float r, int rgb) {
      Vec3[] uv = billboardAxes(c);
      planeArc(q, c, uv[0], uv[1], 0.0F, r, 0.0, Math.PI * 2, rgb);
   }

   private static void billboardRing(List<float[]> q, Vec3 c, float r, float w, int rgb) {
      Vec3[] uv = billboardAxes(c);
      planeArc(q, c, uv[0], uv[1], Math.max(0.0F, r - w / 2.0F), r + w / 2.0F, 0.0, Math.PI * 2, rgb);
   }

   private static void planeArc(List<float[]> out, Vec3 c, Vec3 u, Vec3 v, float r0, float r1, double a0, double a1, int rgb) {
      int seg = Math.max(1, (int)Math.ceil((a1 - a0) / 0.1308996938995747));
      int col = HoloUi.argb(1.0F, rgb);

      for (int i = 0; i < seg; i++) {
         double b0 = a0 + (a1 - a0) * i / seg;
         double b1 = a0 + (a1 - a0) * (i + 1) / seg;
         Vec3 d0 = u.scale(Math.cos(b0)).add(v.scale(Math.sin(b0)));
         Vec3 d1 = u.scale(Math.cos(b1)).add(v.scale(Math.sin(b1)));
         Vec3 i0 = c.add(d0.scale(r0));
         Vec3 o0 = c.add(d0.scale(r1));
         Vec3 i1 = c.add(d1.scale(r0));
         Vec3 o1 = c.add(d1.scale(r1));
         out.add(
            new float[]{
               (float)i0.x,
               (float)i0.y,
               (float)i0.z,
               (float)o0.x,
               (float)o0.y,
               (float)o0.z,
               (float)o1.x,
               (float)o1.y,
               (float)o1.z,
               (float)i1.x,
               (float)i1.y,
               (float)i1.z,
               Float.intBitsToFloat(col),
               Float.intBitsToFloat(col)
            }
         );
      }
   }

   private static void ribbon(List<float[]> out, Vec3 a, Vec3 b, float width, int rgb) {
      Vec3 dir = b.subtract(a);
      Vec3 side = dir.cross(a.add(b).scale(0.5));
      if (!(side.lengthSqr() < 1.0E-10)) {
         side = side.normalize().scale(width / 2.0F);
         int col = HoloUi.argb(1.0F, rgb);
         out.add(
            new float[]{
               (float)(a.x - side.x),
               (float)(a.y - side.y),
               (float)(a.z - side.z),
               (float)(a.x + side.x),
               (float)(a.y + side.y),
               (float)(a.z + side.z),
               (float)(b.x + side.x),
               (float)(b.y + side.y),
               (float)(b.z + side.z),
               (float)(b.x - side.x),
               (float)(b.y - side.y),
               (float)(b.z - side.z),
               Float.intBitsToFloat(col),
               Float.intBitsToFloat(col)
            }
         );
      }
   }

   public static void renderHud(GuiGraphicsExtractor g) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.level != null) {
         novaOverlay(g, mc);
         if (MechSingularity.isActive(mc.player)) {
            long now = System.currentTimeMillis();
            int w = mc.getWindow().getGuiScaledWidth();
            int h = mc.getWindow().getGuiScaledHeight();
            float age = (float)(mc.level.getGameTime() - MechSingularity.startTime(mc.player));
            long f = MechSingularity.fireTime(mc.player);
            if (f <= 0L && age < 50.0F) {
               int bar = Math.round(h * 0.11F);
               g.fill(0, 0, w, bar, -16777216);
               g.fill(0, h - bar, w, h, -16777216);
               float k = Mth.clamp((age - 10.0F) / 15.0F, 0.0F, 1.0F) * (1.0F - Mth.clamp((age - 42.0F) / 8.0F, 0.0F, 1.0F));
               if (k > 0.0F) {
                  g.pose().pushMatrix();
                  g.pose().translate(w / 2.0F, h - bar - 34);
                  g.pose().scale(2.2F, 2.2F);
                  float fl = HoloUi.flicker(now, 77);
                  HoloUi.centeredText(g, mc.font, "◆ СИНГУЛЯРНОСТЬ ◆", 0, 0, now / 120L % 2L == 0L ? 16730714 : 7323903, k * fl);
                  g.pose().popMatrix();
                  HoloUi.centeredText(g, mc.font, "синхронизация полюсов: красный ⟷ синий", w / 2, h - bar - 12, 13158655, 0.8F * k);
               }
            } else {
               if (f <= 0L) {
                  float left = (150.0F - age) / 20.0F;
                  float fill = Mth.clamp(left / 5.0F, 0.0F, 1.0F);
                  int pw = 200;
                  int x0 = (w - pw) / 2;
                  int y0 = h / 2 + 46;
                  float fl = HoloUi.flicker(now, 53);
                  int col = left < 1.5F && now / 120L % 2L == 0L ? 16724040 : 12615935;
                  HoloUi.centeredText(g, mc.font, String.format(Locale.ROOT, "НАВЕДЕНИЕ  %.1f с", Math.max(0.0F, left)), w / 2, y0, col, fl);
                  g.fill(x0, y0 + 12, x0 + pw, y0 + 15, HoloUi.argb(0.4F, 1050656));
                  g.fill(x0, y0 + 12, x0 + Math.round(pw * fill), y0 + 15, HoloUi.argb(0.9F, col));
                  HoloUi.glow(g, x0, y0 + 12, x0 + Math.round(pw * fill), y0 + 15, col, 0.3F, 2);
                  HoloUi.centeredText(g, mc.font, "[" + HoloUi.key(KEY) + "] — огонь", w / 2, y0 + 20, 14209279, 0.75F * fl);
                  int cx = w / 2;
                  int cy = h / 2;

                  for (int i = 0; i < 24; i++) {
                     double a = now / 500.0 + (Math.PI * 2) * i / 24.0;
                     double b = -now / 380.0 + (Math.PI * 2) * i / 24.0;
                     if (i % 3 != 2) {
                        int x = cx + (int)Math.round(Math.cos(a) * 16.0);
                        int y = cy + (int)Math.round(Math.sin(a) * 16.0);
                        g.fill(x, y, x + 1, y + 1, HoloUi.argb(0.85F, 16724040));
                        int x2 = cx + (int)Math.round(Math.cos(b) * 11.0);
                        int y2 = cy + (int)Math.round(Math.sin(b) * 11.0);
                        g.fill(x2, y2, x2 + 1, y2 + 1, HoloUi.argb(0.85F, 4172031));
                     }
                  }
               }
            }
         }
      }
   }

   private static void novaOverlay(GuiGraphicsExtractor g, Minecraft mc) {
      int w = mc.getWindow().getGuiScaledWidth();
      int h = mc.getWindow().getGuiScaledHeight();

      for (MechSingularityClient.Hole hole : HOLES.values()) {
         double n = mc.level.getGameTime() - hole.fire - 298L;
         double d = mc.player.position().distanceTo(hole.center);
         if (!(d > 220.0) && !(n < -10.0) && !(n > 140.0)) {
            float near = (float)Math.max(0.3, 1.0 - d / 220.0);
            if (n < 0.0) {
               float k = (float)((n + 10.0) / 10.0) * near;

               for (int i = 0; i < 12; i++) {
                  int m = i * Math.max(4, w / 60);
                  int c = HoloUi.argb(0.09F * k, 0);
                  g.fill(0, m, w, m + Math.max(4, w / 60), c);
                  g.fill(0, h - m - Math.max(4, w / 60), w, h - m, c);
               }

               g.fill(0, 0, w, h, HoloUi.argb(0.35F * k, 327690));
            } else {
               float k = (float)(1.0 - n / 140.0) * near;
               g.fill(0, 0, w, h, HoloUi.argb(0.22F * k * k, 16751184));
               int band = Math.max(6, h / 10);
               g.fill(0, 0, w, band, HoloUi.argb(0.25F * k, 7352512));
               g.fill(0, h - band, w, h, HoloUi.argb(0.25F * k, 7352512));
            }
         }
      }
   }

   private static float smooth(float x) {
      x = Math.max(0.0F, Math.min(1.0F, x));
      return x * x * (3.0F - 2.0F * x);
   }

   private static Vec3 rnd(double x, double y, double z) {
      return new Vec3((R.nextDouble() - 0.5) * 2.0 * x, (R.nextDouble() - 0.5) * 2.0 * y, (R.nextDouble() - 0.5) * 2.0 * z);
   }

   private static int scale(int rgb, float k) {
      k = Math.max(0.0F, Math.min(1.0F, k));
      int r = Math.round((rgb >> 16 & 0xFF) * k);
      int gg = Math.round((rgb >> 8 & 0xFF) * k);
      int b = Math.round((rgb & 0xFF) * k);
      return r << 16 | gg << 8 | b;
   }

   private static int mix(int a, int b, float k) {
      k = Math.max(0.0F, Math.min(1.0F, k));
      int r = Math.round((a >> 16 & 0xFF) * (1.0F - k) + (b >> 16 & 0xFF) * k);
      int gg = Math.round((a >> 8 & 0xFF) * (1.0F - k) + (b >> 8 & 0xFF) * k);
      int bl = Math.round((a & 0xFF) * (1.0F - k) + (b & 0xFF) * k);
      return r << 16 | gg << 8 | bl;
   }

   private static final class Bolt {
      Vec3[] pts;
      int rgb;
      float age;
      float life;
      float width;
   }

   private static final class Hole {
      int owner;
      Vec3 center;
      double groundY;
      long fire;
      long lastT = -1L;
      long seed;
   }

   private static final class Pillar {
      Vec3 top;
      Vec3 bottom;
      float age;
      float life;
   }

   private static final class Spark {
      MechSingularityClient.Hole h;
      double r;
      double a;
      double y;
      double pr;
      double pa;
      double py;
      int rgb;
   }
}
