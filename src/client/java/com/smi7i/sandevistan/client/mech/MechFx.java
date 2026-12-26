package com.smi7i.sandevistan.client.mech;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.ModSounds;
import com.smi7i.sandevistan.client.GlowRender;
import com.smi7i.sandevistan.client.HitBurst;
import com.smi7i.sandevistan.client.HoloUi;
import com.smi7i.sandevistan.client.SlowMotionClient;
import com.smi7i.sandevistan.mech.MechFxPayload;
import com.smi7i.sandevistan.mech.MechMeteor;
import com.smi7i.sandevistan.mech.MechPush;
import com.smi7i.sandevistan.mech.MechSuitEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.Map.Entry;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.CollectSubmits;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class MechFx {
   private static final float SLOW_SPEED = 0.25F;
   private static final int MAX_PUFFS = 2200;
   private static final int MAX_CHUNKS = 500;
   private static final int DUST_BASE = 13222580;
   private static final float GROUND_MIX = 0.55F;
   private static final int MARK_RED = 16722474;
   private static final List<MechFx.Streak> STREAKS = new ArrayList<>();
   private static Vec3 dashFrom;
   private static final float STREAK_LIFE = 16.0F;
   private static final float STREAK_WIDTH = 1.1F;
   private static final float STREAK_HEIGHT = 1.3F;
   private static final int STREAK_GLOW = 2883420;
   private static final int STREAK_CORE = 13172690;
   private static final long DASH_FLASH_MS = 450L;
   private static final List<MechFx.Puff> PUFFS = new ArrayList<>();
   private static final List<MechFx.Chunk> CHUNKS = new ArrayList<>();
   private static final Random R = new Random();
   private static final List<MechFx.Chunk> NEW_CHUNKS = new ArrayList<>();
   private static boolean tickingChunks;
   private static final int VARIANTS = 4;
   private static final int TEX = 32;
   private static ResourceLocation smokeTexture;
   private static final float[][][] FACES = new float[][][]{
      {{0.0F, 1.0F, 0.0F}, {-1.0F, 1.0F, -1.0F}, {-1.0F, 1.0F, 1.0F}, {1.0F, 1.0F, 1.0F}, {1.0F, 1.0F, -1.0F}},
      {{0.0F, -1.0F, 0.0F}, {-1.0F, -1.0F, 1.0F}, {-1.0F, -1.0F, -1.0F}, {1.0F, -1.0F, -1.0F}, {1.0F, -1.0F, 1.0F}},
      {{0.0F, 0.0F, -1.0F}, {1.0F, 1.0F, -1.0F}, {1.0F, -1.0F, -1.0F}, {-1.0F, -1.0F, -1.0F}, {-1.0F, 1.0F, -1.0F}},
      {{0.0F, 0.0F, 1.0F}, {-1.0F, 1.0F, 1.0F}, {-1.0F, -1.0F, 1.0F}, {1.0F, -1.0F, 1.0F}, {1.0F, 1.0F, 1.0F}},
      {{-1.0F, 0.0F, 0.0F}, {-1.0F, 1.0F, -1.0F}, {-1.0F, -1.0F, -1.0F}, {-1.0F, -1.0F, 1.0F}, {-1.0F, 1.0F, 1.0F}},
      {{1.0F, 0.0F, 0.0F}, {1.0F, 1.0F, 1.0F}, {1.0F, -1.0F, 1.0F}, {1.0F, -1.0F, -1.0F}, {1.0F, 1.0F, -1.0F}}
   };
   private static final int ZONE_RED = 16719920;
   private static final int VORTEX_BLUE = 4180223;
   private static final int VORTEX_WHITE = 14219007;
   private static final Map<Integer, double[]> VORTEX_SEEN = new HashMap<>();
   private static final List<MechFx.Bolt> BOLTS = new ArrayList<>();
   private static final List<MechFx.Wave> WAVES = new ArrayList<>();
   private static final List<MechFx.Crack> CRACKS = new ArrayList<>();
   private static final float LEV_RISE = 12.0F;
   private static final float LEV_HOVER = 24.0F;
   private static final float LEV_GRAVITY = 0.12F;
   private static final int LEV_BLUE = 6269183;
   private static final int SEGMENTS = 48;
   private static final int FULL_BRIGHT = 15728880;
   private static final Map<Integer, double[]> METEOR_SEEN = new HashMap<>();
   private static final List<MechFx.Scorch> SCORCHES = new ArrayList<>();
   private static final float SCORCH_LIFE = 90.0F;
   private static final Map<Integer, Float> DEATH_SEEN = new HashMap<>();
   private static int printCounter;
   private static final List<MechFx.Footprint> FOOTPRINTS = new ArrayList<>();
   /** Footprints fade out after ~6 seconds instead of lingering for 30 seconds. */
   private static final int PRINT_LIFE = 120;
   private static final int PRINT_FADE = 40;
   private static final int PRINT_MAX = 120;
   private static final Map<Integer, Integer> LAST_HURT = new HashMap<>();
   private static final List<MechFx.Shoulder> SHOULDERS = new ArrayList<>();
   private static final float SHOULDER_LIFE = 18.0F;

   private MechFx() {
   }

   public static void init() {
      ClientPlayNetworking.registerGlobalReceiver(MechFxPayload.TYPE, (payload, context) -> spawn(payload));
      ClientTickEvents.END_CLIENT_TICK.register(MechFx::tick);
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(h, c) -> {
         PUFFS.clear();
         CHUNKS.clear();
         NEW_CHUNKS.clear();
         STREAKS.clear();
         BOLTS.clear();
         WAVES.clear();
         CRACKS.clear();
         VORTEX_SEEN.clear();
         METEOR_SEEN.clear();
         DEATH_SEEN.clear();
         FOOTPRINTS.clear();
         SCORCHES.clear();
         SHOULDERS.clear();
         LAST_HURT.clear();
      });
      LevelRenderEvents.COLLECT_SUBMITS.register((CollectSubmits)context -> {
         if (hasAny()) {
            float partial = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
            submit(context.submitNodeCollector(), context.levelState().cameraRenderState, partial);
         }
      });
   }

   public static boolean hasAny() {
      return !PUFFS.isEmpty()
         || !CHUNKS.isEmpty()
         || MechWreck.hasAny()
         || !STREAKS.isEmpty()
         || !BOLTS.isEmpty()
         || !VORTEX_SEEN.isEmpty()
         || !WAVES.isEmpty()
         || !CRACKS.isEmpty()
         || !METEOR_SEEN.isEmpty()
         || !SHOULDERS.isEmpty()
         || !SCORCHES.isEmpty()
         || !DEATH_SEEN.isEmpty()
         || !FOOTPRINTS.isEmpty()
         || Minecraft.getInstance().player != null && MechMeteor.isHidden(Minecraft.getInstance().player)
         || fallingSuit() != null;
   }

   private static void spawn(MechFxPayload p) {
      Minecraft mc = Minecraft.getInstance();
      ClientLevel level = mc.level;
      if (level != null) {
         Vec3 at = new Vec3(p.x(), p.y(), p.z());
         BlockState ground = Block.stateById(p.ground());
         int dust = dustColor(level, ground, BlockPos.containing(at).below());
         Vec3 fwd = Vec3.directionFromRotation(0.0F, p.yaw());
         int power = Math.max(1, p.power());
         switch (p.kind()) {
            case 0:
               ring(at, dust, 46, 0.42, 0.62, 1.3F, 2.1F, 55, 95);
               ring(at, dust, 26, 0.22, 0.35, 1.6F, 2.4F, 70, 110);
               column(at, dust, 14, 1.6F);
               fakeChunks(level, at, ground, 28, 0.25, 0.5, 0.45, 0.8, null);
               break;
            case 1:
               cone(at, fwd, dust, 9 * power, 0.25 + 0.1 * power, 0.7F + 0.2F * power);
               ring(at, dust, 10 * power, 0.12 + 0.05 * power, 0.22, 0.6F, 1.0F + 0.2F * power, 30, 60);
               brokenChunks(level, p, fwd, 2 + power, 0.25 + 0.08 * power, 0.35 + 0.1 * power);
               fakeChunks(level, at, ground, 5 * power, 0.12, 0.3, 0.3, 0.5, fwd);
               shock(mc, at, 5.0F + 2.0F * power, 0.7F + 0.3F * power, dust, 16771272);
               arcWaves(at, fwd, 9.0F + 2.0F * power, 16771272, 0.7F + 0.2F * power);
               break;
            case 2:
               ring(at, dust, 56, 0.45, 0.7, 1.4F, 2.3F, 60, 100);
               ring(at, dust, 30, 0.2, 0.32, 1.8F, 2.6F, 80, 120);
               column(at, dust, 18, 1.9F);
               cone(at, fwd, dust, 24, 0.55, 1.6F);
               brokenChunks(level, p, fwd, 3, 0.3, 0.55);
               fakeChunks(level, at, ground, 22, 0.25, 0.55, 0.5, 0.9, fwd);
               shock(mc, at, 10.0F, 1.6F, dust, 16771272);
               arcWaves(at, fwd, 16.0F, 16771272, 1.4F);
               break;
            case 3:
               Vec3 side = new Vec3(-fwd.z, 0.0, fwd.x);

               for (int i = 0; i < 3 + power * 2; i++) {
                  Vec3 o = at.add(side.scale((R.nextDouble() - 0.5) * power));
                  puff(
                     o.add(0.0, 0.3, 0.0),
                     fwd.scale(0.12 + R.nextDouble() * 0.1).add(rnd(0.08, 0.04, 0.08)).add(0.0, 0.05, 0.0),
                     0.9F + R.nextFloat() * 0.6F,
                     0.035F,
                     40 + R.nextInt(30),
                     dust,
                     0.85F
                  );
               }

               brokenChunks(level, p, fwd, 2, 0.2, 0.6);
               break;
            case 4:
               Vec3 c = at.add(0.0, 1.6, 0.0);

               for (int i = 0; i < 34; i++) {
                  puff(c.add(rnd(0.4, 0.5, 0.4)), rnd(0.25, 0.2, 0.25), 0.8F + R.nextFloat() * 0.5F, 0.04F, 40 + R.nextInt(30), shade(14211288, 0.15F), 0.9F);
               }

               fakeChunks(level, at, ground, 10, 0.2, 0.4, 0.3, 0.6, null);
               break;
            case 5:
               dashFrom = at;

               for (int i = 0; i < 22; i++) {
                  Vec3 o = at.add(rnd(0.7, 0.0, 0.7)).add(0.0, R.nextDouble() * 2.6, 0.0);
                  puff(
                     o,
                     fwd.scale(-0.04 - R.nextDouble() * 0.06).add(rnd(0.05, 0.03, 0.05)),
                     0.7F + R.nextFloat() * 0.6F,
                     0.04F,
                     20 + R.nextInt(20),
                     shade(dust, 0.15F),
                     0.8F
                  );
               }

               ring(at, dust, 12, 0.12, 0.2, 0.6F, 1.0F, 20, 40);
               break;
            case 6:
               ring(at, dust, 18, 0.18, 0.3, 0.7F, 1.2F, 25, 45);
               fakeChunks(level, at, ground, 6, 0.1, 0.25, 0.25, 0.45, null);
               if (dashFrom != null) {
                  MechFx.Streak s = new MechFx.Streak();
                  s.from = dashFrom;
                  s.to = at;
                  STREAKS.add(s);
                  if (mc.player != null && (mc.player.position().distanceTo(at) < 2.0 || mc.player.position().distanceTo(dashFrom) < 2.0)) {
                     MechLifeHud.greenFlash(450L);
                  }

                  dashFrom = null;
               }
               break;
            case 7:
               explodeSuit(level, at, dust);
               break;
            case 8:
               for (int i = 0; i < p.blocks().length && CHUNKS.size() < 500; i++) {
                  BlockPos bp = BlockPos.of(p.blocks()[i]);
                  BlockState st = Block.stateById(p.states()[i]);
                  if (!st.isAir()) {
                     TextureAtlasSprite sp = Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getParticleIcon(st);
                     MechFx.Chunk c8 = new MechFx.Chunk();
                     c8.lev = true;
                     c8.levState = st;
                     c8.levBase = Vec3.atCenterOf(bp);
                     c8.pos = c8.prevPos = c8.levBase;
                     c8.vel = Vec3.ZERO;
                     c8.levH = 1.6 + R.nextDouble() * 2.6;
                     c8.levDelay = R.nextFloat() * 6.0F;
                     c8.axis = new Vector3f(R.nextFloat() - 0.5F, R.nextFloat() - 0.5F, R.nextFloat() - 0.5F);
                     if (c8.axis.lengthSquared() < 1.0E-4F) {
                        c8.axis.set(0.0F, 1.0F, 0.0F);
                     }

                     c8.axis.normalize();
                     c8.angle = c8.prevAngle = 0.0F;
                     c8.spin = (2.0F + R.nextFloat() * 4.0F) * (R.nextBoolean() ? 1 : -1);
                     c8.size = 0.92F;
                     c8.life = 200.0F;
                     c8.texture = sp.atlasLocation();
                     c8.u0 = sp.getU0();
                     c8.v0 = sp.getV0();
                     c8.u1 = sp.getU1();
                     c8.v1 = sp.getV1();
                     c8.tint = -1;
                     addChunk(c8);
                     puff(c8.levBase.add(0.0, 0.3, 0.0), new Vec3(0.0, 0.05, 0.0), 0.9F, 0.04F, 24, shade(dust, 0.15F), 0.75F);
                  }
               }
               break;
            case 9:
               for (int i = 0; i < p.blocks().length && CHUNKS.size() < 500; i++) {
                  BlockPos bp = BlockPos.of(p.blocks()[i]);
                  BlockState st = Block.stateById(p.states()[i]);
                  if (!st.isAir()) {
                     TextureAtlasSprite sp = Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getParticleIcon(st);
                     MechFx.Chunk c9 = new MechFx.Chunk();
                     Vec3 rel = Vec3.atCenterOf(bp).subtract(at);
                     c9.sinkOwner = p.power();
                     c9.sinkR = Math.sqrt(rel.x * rel.x + rel.z * rel.z) + 1.5;
                     c9.sinkA = Math.atan2(rel.z, rel.x);
                     c9.sinkY = rel.y;
                     c9.levBase = at;
                     c9.pos = c9.prevPos = Vec3.atCenterOf(bp);
                     c9.vel = Vec3.ZERO;
                     c9.axis = new Vector3f(R.nextFloat() - 0.5F, R.nextFloat() - 0.5F, R.nextFloat() - 0.5F);
                     if (c9.axis.lengthSquared() < 1.0E-4F) {
                        c9.axis.set(0.0F, 1.0F, 0.0F);
                     }

                     c9.axis.normalize();
                     c9.spin = (4.0F + R.nextFloat() * 6.0F) * (R.nextBoolean() ? 1 : -1);
                     c9.size = 0.9F;
                     c9.life = 400.0F;
                     c9.texture = sp.atlasLocation();
                     c9.u0 = sp.getU0();
                     c9.v0 = sp.getV0();
                     c9.u1 = sp.getU1();
                     c9.v1 = sp.getV1();
                     c9.tint = -1;
                     addChunk(c9);
                  }
               }
               break;
            case 10:
               for (int i = 0; i < p.blocks().length && CHUNKS.size() < 500; i++) {
                  BlockPos bp = BlockPos.of(p.blocks()[i]);
                  BlockState st = Block.stateById(p.states()[i]);
                  if (!st.isAir()) {
                     TextureAtlasSprite sp = Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getParticleIcon(st);
                     MechFx.Chunk c10 = new MechFx.Chunk();
                     c10.magnetOwner = p.power();
                     c10.magA = R.nextDouble() * Math.PI * 2.0;
                     c10.magR = 0.9 + R.nextDouble() * 1.4;
                     c10.magY = (R.nextDouble() - 0.5) * 1.6;
                     c10.pos = c10.prevPos = Vec3.atCenterOf(bp).add(0.0, 0.6, 0.0);
                     c10.vel = new Vec3(0.0, 0.25, 0.0);
                     c10.axis = new Vector3f(R.nextFloat() - 0.5F, R.nextFloat() - 0.5F, R.nextFloat() - 0.5F);
                     if (c10.axis.lengthSquared() < 1.0E-4F) {
                        c10.axis.set(0.0F, 1.0F, 0.0F);
                     }

                     c10.axis.normalize();
                     c10.spin = (3.0F + R.nextFloat() * 5.0F) * (R.nextBoolean() ? 1 : -1);
                     c10.size = 0.45F + R.nextFloat() * 0.5F;
                     c10.life = 260.0F;
                     c10.texture = sp.atlasLocation();
                     c10.u0 = sp.getU0();
                     c10.v0 = sp.getV0();
                     c10.u1 = sp.getU1();
                     c10.v1 = sp.getV1();
                     c10.tint = -1;
                     addChunk(c10);
                     puff(Vec3.atCenterOf(bp).add(0.0, 0.6, 0.0), new Vec3(0.0, 0.08, 0.0), 0.9F, 0.04F, 20, shade(dustColor(level, st, bp), 0.1F), 0.7F);
                  }
               }
         }
      }
   }

   private static void explodeSuit(ClientLevel level, Vec3 at, int dust) {
      Vec3 c = at.add(0.0, 1.4, 0.0);
      int[] fire = new int[]{16774336, 16765008, 16751146, 16734746, 14692378};

      for (int i = 0; i < 46; i++) {
         Vec3 dir = rnd(1.0, 1.0, 1.0).normalize();
         int col = fire[Math.min(fire.length - 1, (int)(R.nextFloat() * fire.length))];
         MechFx.Puff p = puff(
            c.add(dir.scale(R.nextDouble() * 0.6)),
            dir.scale(0.12 + R.nextDouble() * 0.22).add(0.0, 0.04, 0.0),
            1.0F + R.nextFloat() * 1.2F,
            0.07F,
            10 + R.nextInt(14),
            col,
            1.0F
         );
         if (p != null) {
            p.glow = true;
         }
      }

      for (int i = 0; i < 40; i++) {
         puff(
            c.add(rnd(0.9, 0.8, 0.9)),
            rnd(0.12, 0.0, 0.12).add(0.0, 0.08 + R.nextDouble() * 0.18, 0.0),
            1.4F + R.nextFloat() * 1.4F,
            0.06F,
            60 + R.nextInt(60),
            shade(2763312, 0.3F),
            0.9F
         );
      }

      ring(at, dust, 40, 0.35, 0.6, 1.2F, 2.0F, 45, 80);
      MechModel model = MechModel.get();

      for (int i = 0; i < 48 && CHUNKS.size() < 500; i++) {
         Vec3 dir = rnd(1.0, 0.4, 1.0).normalize();
         MechFx.Chunk k = new MechFx.Chunk();
         k.pos = k.prevPos = c.add(dir.scale(0.3 + R.nextDouble() * 0.6)).add(0.0, R.nextDouble() * 1.2 - 0.6, 0.0);
         k.vel = dir.scale(0.25 + R.nextDouble() * 0.45).add(0.0, 0.35 + R.nextDouble() * 0.6, 0.0);
         k.axis = new Vector3f(R.nextFloat() - 0.5F, R.nextFloat() - 0.5F, R.nextFloat() - 0.5F);
         if (k.axis.lengthSquared() < 1.0E-4F) {
            k.axis.set(0.0F, 1.0F, 0.0F);
         }

         k.axis.normalize();
         k.angle = k.prevAngle = R.nextFloat() * 360.0F;
         k.spin = (12.0F + R.nextFloat() * 30.0F) * (R.nextBoolean() ? 1 : -1);
         k.size = 0.18F + R.nextFloat() * (i < 8 ? 0.6F : 0.32F);
         k.life = 90 + R.nextInt(70);
         float[] uv = model.randomFaceUv(R);
         k.texture = MechModel.TEXTURE;
         k.u0 = uv[0];
         k.v0 = uv[1];
         k.u1 = uv[2];
         k.v1 = uv[3];
         k.glow = R.nextFloat() < 0.2F;
         k.tint = k.glow ? -20368 : -1;
         addChunk(k);
      }

      for (int i = 0; i < 4; i++) {
         HitBurst.spawn(c.add(rnd(0.8, 0.8, 0.8)), rnd(1.0, 0.5, 1.0).normalize());
      }

      MechShake.explosion(at);
   }

   public static void groundShards(Vec3 at) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         BlockPos below = BlockPos.containing(at.x, at.y - 0.6, at.z);
         BlockState gs = mc.level.getBlockState(below);

         for (int i = 0; i < 3 && gs.isAir(); i++) {
            below = below.below();
            gs = mc.level.getBlockState(below);
         }

         if (!gs.isAir()) {
            Vec3 g = new Vec3(at.x, below.getY() + 1.0, at.z);
            fakeChunks(mc.level, g, gs, 2, 0.08, 0.22, 0.25, 0.5, null);
            puff(
               g.add(rnd(0.4, 0.0, 0.4)).add(0.0, 0.2, 0.0),
               rnd(0.04, 0.02, 0.04),
               0.7F + R.nextFloat() * 0.4F,
               0.03F,
               20 + R.nextInt(14),
               shade(dustColor(mc.level, gs, below), 0.15F),
               0.65F
            );
         }
      }
   }

   private static void ring(Vec3 at, int rgb, int count, double speedMin, double speedMax, float sizeMin, float sizeMax, int lifeMin, int lifeMax) {
      for (int i = 0; i < count; i++) {
         double a = (Math.PI * 2) * (i + R.nextDouble() * 0.6) / count;
         double s = speedMin + R.nextDouble() * (speedMax - speedMin);
         Vec3 dir = new Vec3(Math.cos(a), 0.0, Math.sin(a));
         puff(
            at.add(dir.scale(0.6)).add(0.0, 0.25 + R.nextDouble() * 0.4, 0.0),
            dir.scale(s).add(0.0, 0.015 + R.nextDouble() * 0.04, 0.0),
            sizeMin + R.nextFloat() * (sizeMax - sizeMin),
            0.05F,
            lifeMin + R.nextInt(lifeMax - lifeMin + 1),
            shade(rgb, 0.18F),
            0.95F
         );
      }
   }

   private static void column(Vec3 at, int rgb, int count, float size) {
      for (int i = 0; i < count; i++) {
         puff(
            at.add(rnd(0.9, 0.2, 0.9)).add(0.0, 0.5, 0.0),
            rnd(0.08, 0.0, 0.08).add(0.0, 0.12 + R.nextDouble() * 0.22, 0.0),
            size * (0.7F + R.nextFloat() * 0.6F),
            0.06F,
            60 + R.nextInt(50),
            shade(rgb, 0.2F),
            0.85F
         );
      }
   }

   private static void cone(Vec3 at, Vec3 fwd, int rgb, int count, double speed, float size) {
      for (int i = 0; i < count; i++) {
         Vec3 dir = fwd.add(rnd(0.7, 0.0, 0.7)).normalize();
         puff(
            at.add(0.0, 0.3 + R.nextDouble() * 0.5, 0.0),
            dir.scale(speed * (0.5 + R.nextDouble())).add(0.0, 0.03 + R.nextDouble() * 0.06, 0.0),
            size * (0.6F + R.nextFloat() * 0.6F),
            0.045F,
            35 + R.nextInt(35),
            shade(rgb, 0.2F),
            0.9F
         );
      }
   }

   private static MechFx.Puff puff(Vec3 pos, Vec3 vel, float size, float grow, int life, int rgb, float alpha) {
      if (PUFFS.size() >= 2200) {
         return null;
      }

      MechFx.Puff p = new MechFx.Puff();
      p.pos = p.prevPos = pos;
      p.vel = vel;
      p.size = p.prevSize = size;
      p.grow = grow;
      p.life = life;
      p.roll = R.nextFloat() * 360.0F;
      p.rollSpeed = (R.nextFloat() - 0.5F) * 4.0F;
      p.rgb = rgb;
      p.maxAlpha = alpha;
      p.variant = R.nextInt(4);
      PUFFS.add(p);
      return p;
   }

   private static void brokenChunks(ClientLevel level, MechFxPayload p, Vec3 fwd, int perBlock, double out, double up) {
      for (int i = 0; i < p.blocks().length; i++) {
         BlockPos pos = BlockPos.of(p.blocks()[i]);
         BlockState st = Block.stateById(p.states()[i]);
         Vec3 c = Vec3.atCenterOf(pos);
         Vec3 away = new Vec3(c.x - p.x(), 0.0, c.z - p.z());
         away = away.lengthSqr() > 1.0E-4 ? away.normalize() : fwd;
         Vec3 dir = away.add(fwd).normalize();

         for (int k = 0; k < perBlock; k++) {
            Vec3 v = dir.scale(out * (0.6 + R.nextDouble() * 0.8)).add(rnd(0.12, 0.0, 0.12)).add(0.0, up * (0.7 + R.nextDouble() * 0.6), 0.0);
            chunk(level, c.add(rnd(0.3, 0.3, 0.3)), v, st, pos, 0.2F + R.nextFloat() * 0.25F);
         }

         puff(
            c.add(0.0, 0.4, 0.0),
            new Vec3(0.0, 0.04, 0.0).add(rnd(0.05, 0.0, 0.05)),
            0.8F + R.nextFloat() * 0.4F,
            0.04F,
            30 + R.nextInt(25),
            shade(dustColor(level, st, pos), 0.15F),
            0.8F
         );
      }
   }

   private static void fakeChunks(ClientLevel level, Vec3 at, BlockState ground, int count, double outMin, double outMax, double upMin, double upMax, Vec3 fwd) {
      if (!ground.isAir()) {
         BlockPos gp = BlockPos.containing(at).below();

         for (int i = 0; i < count; i++) {
            double a = R.nextDouble() * Math.PI * 2.0;
            Vec3 dir = new Vec3(Math.cos(a), 0.0, Math.sin(a));
            if (fwd != null) {
               dir = dir.scale(0.6).add(fwd).normalize();
            }

            double out = outMin + R.nextDouble() * (outMax - outMin);
            double up = upMin + R.nextDouble() * (upMax - upMin);
            chunk(
               level,
               at.add(dir.scale(0.4 + R.nextDouble() * 0.8)).add(0.0, 0.2, 0.0),
               dir.scale(out).add(0.0, up, 0.0),
               ground,
               gp,
               0.14F + R.nextFloat() * 0.26F
            );
         }
      }
   }

   private static void chunk(ClientLevel level, Vec3 pos, Vec3 vel, BlockState state, BlockPos from, float size) {
      if (CHUNKS.size() < 500 && !state.isAir()) {
         MechFx.Chunk c = new MechFx.Chunk();
         c.pos = c.prevPos = pos;
         c.vel = vel;
         c.axis = new Vector3f(R.nextFloat() - 0.5F, R.nextFloat() - 0.5F, R.nextFloat() - 0.5F);
         if (c.axis.lengthSquared() < 1.0E-4F) {
            c.axis.set(1.0F, 0.0F, 0.0F);
         }

         c.axis.normalize();
         c.angle = c.prevAngle = R.nextFloat() * 360.0F;
         c.spin = (8.0F + R.nextFloat() * 22.0F) * (R.nextBoolean() ? 1 : -1);
         c.size = size;
         c.life = 70 + R.nextInt(50);
         TextureAtlasSprite sprite = Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getParticleIcon(state);
         float uw = (sprite.getU1() - sprite.getU0()) * 0.5F;
         float vw = (sprite.getV1() - sprite.getV0()) * 0.5F;
         c.texture = sprite.atlasLocation();
         c.u0 = sprite.getU0() + R.nextInt(8) / 7.0F * uw;
         c.v0 = sprite.getV0() + R.nextInt(8) / 7.0F * vw;
         c.u1 = c.u0 + uw;
         c.v1 = c.v0 + vw;
         c.tint = !state.is(BlockTags.LEAVES) && !state.is(Blocks.SHORT_GRASS) ? -1 : 0xFF000000 | state.getMapColor(level, from).col;
         addChunk(c);
      }
   }

   private static void addChunk(MechFx.Chunk c) {
      if (tickingChunks) {
         NEW_CHUNKS.add(c);
      } else {
         CHUNKS.add(c);
      }
   }

   private static void tick(Minecraft mc) {
      if (!mc.isPaused() && mc.level != null) {
         tickingChunks = true;

         try {
            tickInner(mc);
         } finally {
            tickingChunks = false;
            CHUNKS.addAll(NEW_CHUNKS);
            NEW_CHUNKS.clear();
         }
      }
   }

   private static void tickInner(Minecraft mc) {
      float dt = SlowMotionClient.isSlowMotion() ? 0.25F : 1.0F;
      tickVortex(mc);
      tickMeteor(mc);
      tickShoulders();
      tickScorches();
      tickDeath(mc);
      tickDamage(mc);
      Iterator it = STREAKS.iterator();

      while (it.hasNext()) {
         MechFx.Streak s = (MechFx.Streak)it.next();
         s.prevAge = s.age;
         s.age += dt;
         if (s.age >= 16.0F) {
            it.remove();
         }
      }

      it = PUFFS.iterator();

      while (it.hasNext()) {
         MechFx.Puff p = (MechFx.Puff)it.next();
         p.prevPos = p.pos;
         p.prevSize = p.size;
         p.prevAge = p.age;
         p.age += dt;
         p.pos = p.pos.add(p.vel.scale(dt));
         p.vel = p.vel.scale(Math.pow(0.9, dt)).add(0.0, 0.0025 * dt, 0.0);
         p.size = p.size + p.grow * dt * (1.0F - p.age / p.life);
         p.roll = p.roll + p.rollSpeed * dt;
         if (p.age >= p.life) {
            it.remove();
         }
      }

      List<MechFx.Chunk> trail = new ArrayList<>();
      Iterator itx = CHUNKS.iterator();

      while (itx.hasNext()) {
         MechFx.Chunk c = (MechFx.Chunk)itx.next();
         c.prevPos = c.pos;
         c.prevAngle = c.angle;
         c.prevAge = c.age;
         c.age += dt;
         if (c.lev) {
            if (tickLevitate(mc, c, dt)) {
               itx.remove();
            }
         } else if (c.sinkOwner >= 0) {
            if (sinkChunk(c, dt)) {
               itx.remove();
            }
         } else if (c.magnetOwner < 0 || !magnetChunk(c, dt)) {
            if (c.orbitOwner >= 0) {
               orbitChunk(mc, c, dt);
               if (c.age >= c.life) {
                  itx.remove();
               }
            } else {
               if (!c.resting) {
                  c.vel = c.vel.add(0.0, -0.06 * dt, 0.0).scale(Math.pow(0.985, dt));
                  Vec3 next = c.pos.add(c.vel.scale(dt));
                  BlockPos below = BlockPos.containing(next.x, next.y - c.size / 2.0F, next.z);
                  BlockState st = mc.level.getBlockState(below);
                  if (c.vel.y < 0.0 && !st.getCollisionShape(mc.level, below).isEmpty()) {
                     double top = below.getY() + st.getCollisionShape(mc.level, below).max(Axis.Y);
                     next = new Vec3(next.x, top + c.size / 2.0F, next.z);
                     c.vel = new Vec3(c.vel.x * 0.55, -c.vel.y * 0.3, c.vel.z * 0.55);
                     c.spin *= 0.55F;
                     if (Math.abs(c.vel.y) < 0.06) {
                        c.resting = true;
                        c.vel = Vec3.ZERO;
                     }
                  }

                  c.pos = next;
                  c.angle = c.angle + c.spin * dt;
                  if (c.vel.lengthSqr() > 0.04 && ++c.trail % 3 == 0) {
                     trail.add(c);
                  }
               }

               if (c.age >= c.life) {
                  itx.remove();
               }
            }
         }
      }

      for (MechFx.Chunk c : trail) {
         puff(c.pos, c.vel.scale(0.1), 0.25F + c.size * 0.6F, 0.02F, 14 + R.nextInt(8), shade(12103842, 0.1F), 0.55F);
      }
   }

   private static ResourceLocation smoke() {
      if (smokeTexture != null) {
         return smokeTexture;
      }

      NativeImage img = new NativeImage(128, 32, true);
      Random r = new Random(1337L);

      for (int v = 0; v < 4; v++) {
         float[][] blobs = new float[6][];

         for (int b = 0; b < blobs.length; b++) {
            blobs[b] = new float[]{0.5F + (r.nextFloat() - 0.5F) * 0.4F, 0.5F + (r.nextFloat() - 0.5F) * 0.4F, 0.18F + r.nextFloat() * 0.16F};
         }

         for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
               float fx = (x + 0.5F) / 32.0F;
               float fy = (y + 0.5F) / 32.0F;
               float d = 0.0F;

               for (float[] b : blobs) {
                  float dx = fx - b[0];
                  float dy = fy - b[1];
                  d = Math.max(d, 1.0F - (float)Math.sqrt(dx * dx + dy * dy) / b[2]);
               }

               float edge = 1.0F - Math.min(1.0F, (float)Math.hypot(fx - 0.5F, fy - 0.5F) * 2.0F);
               float noise = 0.75F + 0.25F * valueNoise(x * 0.35F + v * 17, y * 0.35F, 99 + v);
               float a = Mth.clamp(d * 1.6F, 0.0F, 1.0F) * Mth.clamp(edge * 2.5F, 0.0F, 1.0F) * noise;
               a = a * a * (3.0F - 2.0F * a);
               int lum = Math.round(255.0F * (0.82F + 0.18F * (1.0F - fy)) * (0.9F + 0.1F * noise));
               lum = Mth.clamp(lum, 0, 255);
               img.setPixelRGBA(v * 32 + x, y, Math.round(a * 255.0F) << 24 | lum << 16 | lum << 8 | lum);
            }
         }
      }

      smokeTexture = ResourceLocation.fromNamespaceAndPath("sandevistan", "dynamic/mech_smoke");
      Minecraft.getInstance().getTextureManager().register(smokeTexture, new DynamicTexture(img));
      return smokeTexture;
   }

   private static float valueNoise(float x, float y, int seed) {
      int xi = Mth.floor(x);
      int yi = Mth.floor(y);
      float tx = x - xi;
      float ty = y - yi;
      tx = tx * tx * (3.0F - 2.0F * tx);
      ty = ty * ty * (3.0F - 2.0F * ty);
      float a = hash(xi, yi, seed);
      float b = hash(xi + 1, yi, seed);
      float c = hash(xi, yi + 1, seed);
      float d = hash(xi + 1, yi + 1, seed);
      return Mth.lerp(ty, Mth.lerp(tx, a, b), Mth.lerp(tx, c, d));
   }

   private static float hash(int x, int y, int seed) {
      int h = x * 374761393 + y * 668265263 + seed * 982451653;
      h = (h ^ h >>> 13) * 1274126177;
      return ((h ^ h >>> 16) & 65535) / 65535.0F;
   }

   public static void submit(SubmitNodeCollector collector, CameraRenderState camera, float partial) {
      Minecraft mc = Minecraft.getInstance();
      ClientLevel level = mc.level;
      if (level != null) {
         Vec3 cam = camera.pos;
         submitMarker(collector, cam, partial);
         submitStreaks(collector, cam, partial);
         submitFootprints(collector, cam);
         submitMeteorZone(collector, cam, partial);
         submitMeteorExtras(collector, cam, partial);
         submitVortex(collector, cam, partial);
         submitChunks(collector, level, cam, partial);
         MechWreck.submit(collector, level, cam, partial);
         submitLevGlow(collector, cam, partial);
         submitPuffs(collector, level, camera, partial);
      }
   }

   private static void submitChunks(SubmitNodeCollector collector, ClientLevel level, Vec3 cam, float partial) {
      if (!CHUNKS.isEmpty()) {
         Map<ResourceLocation, List<MechFx.Chunk>> byAtlas = new HashMap<>();

         for (MechFx.Chunk c : CHUNKS) {
            byAtlas.computeIfAbsent(c.texture, k -> new ArrayList<>()).add(c);
         }

         for (Entry<ResourceLocation, List<MechFx.Chunk>> e : byAtlas.entrySet()) {
            RenderType type = RenderTypes.entityCutout(e.getKey());
            List<MechFx.Chunk> list = e.getValue();
            collector.submitCustomGeometry(new PoseStack(), type, (pose, buffer) -> {
               for (MechFx.Chunk c : list) {
                  cube(pose, buffer, level, c, cam, partial);
               }
            });
         }
      }
   }

   private static void cube(Pose base, VertexConsumer buffer, ClientLevel level, MechFx.Chunk c, Vec3 cam, float partial) {
      float age = Mth.lerp(partial, c.prevAge, c.age);
      float shrink = Mth.clamp((c.life - age) / 15.0F, 0.0F, 1.0F);
      if (!(shrink <= 0.0F)) {
         Vec3 p = c.prevPos.lerp(c.pos, partial);
         float half = c.size / 2.0F * shrink;
         Quaternionf q = new Quaternionf().rotateAxis((float)Math.toRadians(Mth.lerp(partial, c.prevAngle, c.angle)), c.axis);
         BlockPos lp = BlockPos.containing(p);
         int light = c.glow ? 15728880 : LightTexture.pack(level.getBrightness(LightLayer.BLOCK, lp), level.getBrightness(LightLayer.SKY, lp));
         float[][] uv = new float[][]{{c.u0, c.v0}, {c.u0, c.v1}, {c.u1, c.v1}, {c.u1, c.v0}};
         Vector3f v = new Vector3f();

         for (float[][] f : FACES) {
            Vector3f n = new Vector3f(f[0][0], f[0][1], f[0][2]).rotate(q);

            for (int k = 0; k < 4; k++) {
               v.set(f[k + 1][0] * half, f[k + 1][1] * half, f[k + 1][2] * half).rotate(q);
               buffer.addVertex(base, (float)(p.x - cam.x) + v.x, (float)(p.y - cam.y) + v.y, (float)(p.z - cam.z) + v.z)
                  .setColor(c.tint)
                  .setUv(uv[k][0], uv[k][1])
                  .setOverlay(OverlayTexture.NO_OVERLAY)
                  .setLight(light)
                  .setNormal(base, n.x, n.y, n.z);
            }
         }
      }
   }

   private static void submitPuffs(SubmitNodeCollector collector, ClientLevel level, CameraRenderState camera, float partial) {
      if (!PUFFS.isEmpty()) {
         Vec3 cam = camera.pos;
         List<MechFx.Puff> sorted = new ArrayList<>(PUFFS);
         sorted.sort(Comparator.comparingDouble(p -> -p.pos.distanceToSqr(cam)));
         Quaternionf face = new Quaternionf(camera.orientation);
         collector.submitCustomGeometry(
            new PoseStack(),
            RenderTypes.entityTranslucent(smoke()),
            (pose, buffer) -> {
               Vector3f v = new Vector3f();

               for (MechFx.Puff p : sorted) {
                  float age = Mth.lerp(partial, p.prevAge, p.age);
                  float t = Mth.clamp(age / p.life, 0.0F, 1.0F);
                  float fadeIn = Mth.clamp(age / 3.0F, 0.0F, 1.0F);
                  float fadeOut = t < 0.35F ? 1.0F : 1.0F - (t - 0.35F) / 0.65F;
                  float alpha = p.maxAlpha * fadeIn * fadeOut * fadeOut;
                  if (!(alpha <= 0.01F)) {
                     Vec3 pos = p.prevPos.lerp(p.pos, partial);
                     double dist = pos.distanceTo(cam);
                     alpha *= (float)Mth.clamp((dist - 0.6) / 2.0, 0.0, 1.0);
                     if (!(alpha <= 0.01F)) {
                        float size = Mth.lerp(partial, p.prevSize, p.size) / 2.0F;
                        BlockPos lp = BlockPos.containing(pos);
                        int light = p.glow
                           ? 15728880
                           : LightTexture.pack(level.getBrightness(LightLayer.BLOCK, lp), level.getBrightness(LightLayer.SKY, lp));
                        int color = HoloUi.argb(alpha, p.rgb);
                        Quaternionf q = new Quaternionf(face).rotateZ((float)Math.toRadians(p.roll));
                        float u0 = p.variant / 4.0F;
                        float u1 = (p.variant + 1) / 4.0F;
                        float[][] corners = new float[][]{{-1.0F, -1.0F, u0, 1.0F}, {-1.0F, 1.0F, u0, 0.0F}, {1.0F, 1.0F, u1, 0.0F}, {1.0F, -1.0F, u1, 1.0F}};
                        Vector3f n = new Vector3f(0.0F, 0.0F, 1.0F).rotate(q);

                        for (float[] k : corners) {
                           v.set(k[0] * size, k[1] * size, 0.0F).rotate(q);
                           buffer.addVertex(pose, (float)(pos.x - cam.x) + v.x, (float)(pos.y - cam.y) + v.y, (float)(pos.z - cam.z) + v.z)
                              .setColor(color)
                              .setUv(k[2], k[3])
                              .setOverlay(OverlayTexture.NO_OVERLAY)
                              .setLight(light)
                              .setNormal(pose, n.x, n.y, n.z);
                        }
                     }
                  }
               }
            }
         );
      }
   }

   private static void submitStreaks(SubmitNodeCollector collector, Vec3 cam, float partial) {
      if (!STREAKS.isEmpty()) {
         List<float[]> quads = new ArrayList<>();

         for (MechFx.Streak s : STREAKS) {
            float t = Mth.clamp(Mth.lerp(partial, s.prevAge, s.age) / 16.0F, 0.0F, 1.0F);
            float fade = (1.0F - t) * (1.0F - t);
            float width = 1.1F * (1.0F - 0.7F * t);
            Vec3 a = s.from.add(0.0, 1.3F, 0.0).subtract(cam);
            Vec3 b = s.to.add(0.0, 1.3F, 0.0).subtract(cam);
            float[][] layers = new float[][]{{1.0F, 0.18F, 0.0F}, {0.55F, 0.35F, 0.0F}, {0.18F, 0.8F, 1.0F}};

            for (float[] l : layers) {
               int rgb = l[2] > 0.0F ? 13172690 : 2883420;
               int tail = HoloUi.argb(1.0F, scale(rgb, l[1] * fade * 0.25F));
               int head = HoloUi.argb(1.0F, scale(rgb, l[1] * fade));
               ribbon(quads, a, b, width * l[0] / 2.0F, tail, head);
            }
         }

         collector.submitCustomGeometry(new PoseStack(), GlowRender.type(), (pose, buffer) -> {
            for (float[] q : quads) {
               int c0 = Float.floatToRawIntBits(q[12]);
               int c1 = Float.floatToRawIntBits(q[13]);
               int[] colors = new int[]{c0, c0, c1, c1};
               int[] order = new int[]{0, 1, 2, 3, 3, 2, 1, 0};

               for (int k : order) {
                  GlowRender.vertex(buffer, pose, q[k * 3], q[k * 3 + 1], q[k * 3 + 2], colors[k]);
               }
            }
         });
      }
   }

   private static void ribbon(List<float[]> out, Vec3 a, Vec3 b, float half, int colorA, int colorB) {
      Vec3 dir = b.subtract(a);
      Vec3 mid = a.add(b).scale(0.5);
      Vec3 side = dir.cross(mid);
      if (!(side.lengthSqr() < 1.0E-8)) {
         side = side.normalize().scale(half);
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
               Float.intBitsToFloat(colorA),
               Float.intBitsToFloat(colorB)
            }
         );
      }
   }

   private static void shock(Minecraft mc, Vec3 at, float radius, float strength, int dust, int rgb) {
      Vec3 g = at.add(0.0, 0.08, 0.0);
      wave(g, radius, 12.0F, 0.9F * strength, scale(rgb, 0.55F), true);
      wave(g, radius * 0.6F, 16.0F, 0.5F * strength, scale(rgb, 0.35F), true);
      wave(at.add(0.0, 0.9, 0.0), radius * 0.55F, 9.0F, 0.35F * strength, scale(rgb, 0.45F), false);
      ring(at, dust, (int)(10.0F + radius * 3.0F), 0.25 + radius * 0.04, 0.4 + radius * 0.05, 0.7F, 1.2F, 18, 34);
      if (mc.player != null) {
         double dist = mc.player.position().distanceTo(at);
         float far = 10.0F + radius * 3.0F;
         if (dist < far) {
            float k = 1.0F - (float)(dist / far);
            MechShake.kick(1.6F * strength * k * k);
         }
      }
   }

   private static void arcWaves(Vec3 at, Vec3 fwd, float reach, int rgb, float strength) {
      float dir = (float)Math.atan2(fwd.z, fwd.x);
      Vec3 g = at.add(0.0, 0.08, 0.0);

      for (int i = 0; i < 3; i++) {
         MechFx.Wave w = new MechFx.Wave();
         w.c = g.subtract(fwd.scale(1.0));
         w.maxR = reach * (1.0F - 0.18F * i);
         w.life = 12 + 4 * i;
         w.width = (0.9F - 0.2F * i) * strength;
         w.rgb = scale(rgb, 0.6F - 0.12F * i);
         w.ground = true;
         w.dirAngle = dir;
         w.arc = 0.85F - 0.1F * i;
         WAVES.add(w);
      }
   }

   private static void wave(Vec3 c, float maxR, float life, float width, int rgb, boolean ground) {
      MechFx.Wave w = new MechFx.Wave();
      w.c = c;
      w.maxR = maxR;
      w.life = life;
      w.width = width;
      w.rgb = rgb;
      w.ground = ground;
      WAVES.add(w);
   }

   private static void tickVortex(Minecraft mc) {
      ClientLevel level = mc.level;
      Set<Integer> alive = new HashSet<>();

      for (AbstractClientPlayer p : level.players()) {
         long start = (Long)p.getAttachedOrElse(ModAttachments.MECH_SKILL_START, 0L);
         if (start > 0L) {
            long age = level.getGameTime() - start;
            if (age >= 0L && age <= 110L) {
               alive.add(p.getId());
               double[] st = VORTEX_SEEN.get(p.getId());
               if (st == null || st[0] != start) {
                  st = new double[]{start, p.getY(), -1.0};
                  VORTEX_SEEN.put(p.getId(), st);
               }

               long prev = (long)st[2];
               st[2] = age;
               Vec3 ground = new Vec3(p.getX(), st[1], p.getZ());
               Vec3 center = p.position().add(0.0, 1.6, 0.0);
               BlockState gs = level.getBlockState(BlockPos.containing(ground).below());
               int dust = dustColor(level, gs, BlockPos.containing(ground).below());
               if (prev < 0L && age >= 0L) {
                  shoulderWaves(p, 4);

                  for (int i = 0; i < 26; i++) {
                     double a = (Math.PI * 2) * i / 26.0;
                     Vec3 d = new Vec3(Math.cos(a), 0.0, Math.sin(a));
                     MechFx.Puff f = puff(
                        ground.add(d.scale(2.0 + R.nextDouble() * 6.5)).add(0.0, 0.15, 0.0), d.scale(0.05), 0.9F, 0.03F, 12 + R.nextInt(8), 16724032, 0.55F
                     );
                     if (f != null) {
                        f.glow = true;
                     }
                  }
               }

               if (crossed(prev, age, 12L)) {
                  ring(ground, dust, 34, 0.3, 0.5, 1.0F, 1.7F, 35, 60);
                  MechFx.Bolt beam = new MechFx.Bolt();
                  beam.pts = new Vec3[]{center, center.add(0.0, 40.0, 0.0)};
                  beam.life = 10.0F;
                  BOLTS.add(beam);
                  if (!gs.isAir()) {
                     for (int i = 0; i < 18 && CHUNKS.size() < 500; i++) {
                        MechFx.Chunk c = newChunk(gs, BlockPos.containing(ground).below(), 0.45F + R.nextFloat() * (i < 5 ? 0.9F : 0.45F));
                        if (c == null) {
                           break;
                        }

                        c.orbitOwner = p.getId();
                        c.orbitR = 3.5 + R.nextDouble() * 5.0;
                        c.orbitH = 0.5 + R.nextDouble() * 4.5;
                        c.orbitA = R.nextDouble() * Math.PI * 2.0;
                        c.orbitSpeed = 0.06 + R.nextDouble() * 0.06;
                        c.orbitGround = st[1];
                        c.pos = c.prevPos = ground.add(Math.cos(c.orbitA) * c.orbitR, 0.2, Math.sin(c.orbitA) * c.orbitR);
                        c.life = 200.0F;
                     }
                  }
               }

               if (age >= 0L && age < 72L) {
                  boolean charging = age < 12L;

                  for (int i = 0; i < (charging ? 4 : 3); i++) {
                     double a = R.nextDouble() * Math.PI * 2.0;
                     double r = 9.0 - R.nextDouble();
                     Vec3 at = ground.add(Math.cos(a) * r, 0.2 + R.nextDouble() * (charging ? 0.5 : 3.5), Math.sin(a) * r);
                     Vec3 in = center.subtract(at).normalize().scale(0.38).add(new Vec3(-Math.sin(a), 0.0, Math.cos(a)).scale(0.18));
                     MechFx.Puff s = puff(
                        at, in, 0.22F + R.nextFloat() * 0.18F, -0.004F, 18 + R.nextInt(6), charging ? 16728144 : (R.nextBoolean() ? 4180223 : 16777215), 0.95F
                     );
                     if (s != null) {
                        s.glow = true;
                     }
                  }
               }

               if (age >= 12L && age < 72L) {
                  float build = (float)(age - 12L) / 60.0F;
                  if (R.nextFloat() < 0.25F + 0.6F * build) {
                     Vec3 d = rnd(1.0, 0.8, 1.0).normalize();
                     MechFx.Bolt b = new MechFx.Bolt();
                     int n = 5;
                     b.pts = new Vec3[n];

                     for (int i = 0; i < n; i++) {
                        b.pts[i] = center.add(d.scale(0.6 + 1.8 * i / (n - 1))).add(i == 0 ? Vec3.ZERO : rnd(0.25, 0.25, 0.25));
                     }

                     b.life = 3 + R.nextInt(2);
                     BOLTS.add(b);
                  }

                  for (int i = 0; i < 2; i++) {
                     MechFx.Puff f = puff(
                        center.add(rnd(0.6, 0.8, 0.6)),
                        rnd(0.03, 0.03, 0.03),
                        1.6F + R.nextFloat() * 1.2F,
                        0.06F,
                        8 + R.nextInt(6),
                        R.nextBoolean() ? 4180223 : 14219007,
                        0.35F
                     );
                     if (f != null) {
                        f.glow = true;
                     }
                  }

                  double a = R.nextDouble() * Math.PI * 2.0;
                  double r = 2.5 + R.nextDouble() * 4.0;
                  Vec3 at = ground.add(Math.cos(a) * r, 0.3 + R.nextDouble() * 4.0, Math.sin(a) * r);
                  Vec3 tangent = new Vec3(-Math.sin(a), 0.04, Math.cos(a)).scale(0.35).add(Math.cos(a) * -0.08, 0.0, Math.sin(a) * -0.08);
                  MechFx.Puff w = puff(at, tangent, 0.5F + R.nextFloat() * 0.5F, 0.02F, 14 + R.nextInt(10), 14219007, 0.45F);
                  if (w != null) {
                     w.glow = true;
                  }

                  if (age % 2L == 0L) {
                     puff(ground.add(Math.cos(a) * r, 0.2, Math.sin(a) * r), tangent.scale(0.6), 0.9F, 0.04F, 25, shade(dust, 0.15F), 0.6F);
                  }
               }

               if (crossed(prev, age, 72L)) {
                  slamFx(mc, p, ground, center, gs, dust);
                  shoulderWaves(p, 2);
               }
            }
         }
      }

      VORTEX_SEEN.keySet().retainAll(alive);
      Iterator it = WAVES.iterator();

      while (it.hasNext()) {
         MechFx.Wave w = (MechFx.Wave)it.next();
         w.prevAge = w.age;
         if (++w.age >= w.life) {
            it.remove();
         }
      }

      it = CRACKS.iterator();

      while (it.hasNext()) {
         MechFx.Crack c = (MechFx.Crack)it.next();
         c.prevAge = c.age;
         if (++c.age >= c.life) {
            it.remove();
         }
      }

      it = BOLTS.iterator();

      while (it.hasNext()) {
         MechFx.Bolt b = (MechFx.Bolt)it.next();
         b.age++;
         if (b.age >= b.life) {
            it.remove();
         }
      }
   }

   private static boolean crossed(long prev, long now, long mark) {
      return prev < mark && mark <= now;
   }

   private static void slamFx(Minecraft mc, Entity p, Vec3 ground, Vec3 center, BlockState gs, int dust) {
      for (int i = 0; i < 40; i++) {
         Vec3 d = rnd(1.0, 0.6, 1.0).normalize();
         MechFx.Puff f = puff(
            center.add(d.scale(R.nextDouble())),
            d.scale(0.2 + R.nextDouble() * 0.35),
            1.6F + R.nextFloat() * 1.8F,
            0.1F,
            12 + R.nextInt(12),
            R.nextInt(3) == 0 ? 16777215 : 4180223,
            0.9F
         );
         if (f != null) {
            f.glow = true;
         }
      }

      for (int i = 0; i < 30; i++) {
         puff(
            ground.add(rnd(2.5, 0.3, 2.5)).add(0.0, 0.6, 0.0),
            rnd(0.2, 0.0, 0.2).add(0.0, 0.05 + R.nextDouble() * 0.15, 0.0),
            1.6F + R.nextFloat() * 1.6F,
            0.07F,
            50 + R.nextInt(50),
            shade(5270150, 0.25F),
            0.85F
         );
      }

      ring(ground, dust, 60, 0.5, 0.85, 1.3F, 2.3F, 50, 90);
      fakeChunks(mc.level, ground.add(0.0, 0.3, 0.0), gs, 24, 0.25, 0.6, 0.4, 0.9, null);

      for (int i = 0; i < 12; i++) {
         BOLTS.add(bolt(center, 3.0 + R.nextDouble() * 7.0, 8 + R.nextInt(8)));
      }

      MechFx.Bolt pillar = new MechFx.Bolt();
      pillar.pts = new Vec3[]{ground, ground.add(0.0, 60.0, 0.0)};
      pillar.life = 16.0F;
      BOLTS.add(pillar);
      Vec3 g = ground.add(0.0, 0.06, 0.0);
      wave(g, 26.0F, 16.0F, 1.3F, 14219007, true);
      wave(g, 16.0F, 26.0F, 2.4F, 4180223, true);
      wave(g, 34.0F, 30.0F, 0.8F, 8417535, true);
      wave(center, 12.0F, 9.0F, 0.9F, 14219007, false);
      wave(center, 20.0F, 14.0F, 0.5F, 4180223, false);

      for (int i = 0; i < 16; i++) {
         Vec3 d = rnd(1.0, 0.5, 1.0).normalize();
         MechFx.Bolt ray = new MechFx.Bolt();
         ray.pts = new Vec3[]{center, center.add(d.scale(12.0 + R.nextDouble() * 12.0))};
         ray.life = 6 + R.nextInt(4);
         BOLTS.add(ray);
      }

      for (int i = 0; i < 12; i++) {
         MechFx.Crack c = new MechFx.Crack();
         double a = (Math.PI * 2) * i / 12.0 + R.nextDouble() * 0.4;
         int n = 9;
         c.pts = new Vec3[n];
         double len = 5.0 + R.nextDouble() * 6.0;

         for (int k = 0; k < n; k++) {
            double r = len * k / (n - 1);
            double aa = a + (k == 0 ? 0.0 : (R.nextDouble() - 0.5) * 0.35);
            c.pts[k] = g.add(Math.cos(aa) * r, 0.01, Math.sin(aa) * r);
         }

         c.life = 50 + R.nextInt(30);
         CRACKS.add(c);
      }

      for (int i = 0; i < 50; i++) {
         Vec3 at = ground.add(rnd(5.0, 0.0, 5.0)).add(0.0, 0.3 + R.nextDouble() * 1.5, 0.0);
         MechFx.Puff e = puff(
            at,
            rnd(0.02, 0.0, 0.02).add(0.0, 0.03 + R.nextDouble() * 0.05, 0.0),
            0.18F + R.nextFloat() * 0.2F,
            -0.002F,
            40 + R.nextInt(40),
            R.nextInt(3) == 0 ? 16777215 : 4180223,
            0.9F
         );
         if (e != null) {
            e.glow = true;
         }
      }

      if (mc.player != null && mc.player.distanceTo(p) < 40.0F) {
         MechShake.rumble(mc.player == p ? 1.6F : 1.1F, 2.2F);
      }

      if (mc.player != null && mc.player.distanceTo(p) < 28.0F) {
         MechLifeHud.colorFlash(8382207, 650L);
         MechShake.kick(mc.player == p ? 3.0F : 2.2F);
      }
   }

   private static MechFx.Bolt bolt(Vec3 from, double len, int life) {
      MechFx.Bolt b = new MechFx.Bolt();
      Vec3 dir = rnd(1.0, 0.7, 1.0).normalize();
      int n = 7;
      b.pts = new Vec3[n];
      b.pts[0] = from;

      for (int i = 1; i < n; i++) {
         b.pts[i] = from.add(dir.scale(len * i / (n - 1))).add(rnd(0.5, 0.5, 0.5));
      }

      b.life = life;
      return b;
   }

   private static void orbitChunk(Minecraft mc, MechFx.Chunk c, float dt) {
      Entity owner = mc.level.getEntity(c.orbitOwner);
      long start = owner instanceof Player pl ? (Long)pl.getAttachedOrElse(ModAttachments.MECH_SKILL_START, 0L) : 0L;
      long age = start > 0L ? mc.level.getGameTime() - start : Long.MAX_VALUE;
      c.prevPos = c.pos;
      c.prevAngle = c.angle;
      if (owner != null && age < 72L) {
         float k = Mth.clamp((float)(age - 12L) / 20.0F, 0.0F, 1.0F);
         c.orbitA = c.orbitA + c.orbitSpeed * (1.0 + 1.5 * (age - 12L) / 60.0) * dt;
         double y = c.orbitGround + 0.2 + c.orbitH * k + 0.3 * Math.sin(age * 0.2 + c.orbitA);
         c.pos = new Vec3(owner.getX() + Math.cos(c.orbitA) * c.orbitR, y, owner.getZ() + Math.sin(c.orbitA) * c.orbitR);
         c.angle = c.angle + c.spin * 0.5F * dt;
      } else {
         c.orbitOwner = -1;
         c.vel = new Vec3((R.nextDouble() - 0.5) * 0.3, -1.4, (R.nextDouble() - 0.5) * 0.3);
         c.life = c.age + 60.0F + R.nextInt(40);
      }
   }

   private static boolean tickLevitate(Minecraft mc, MechFx.Chunk c, float dt) {
      c.prevPos = c.pos;
      c.prevAngle = c.angle;
      float a = c.age;
      c.blue = (float)Mth.clamp((a - 8.0F) / 14.0, 0.0, 1.0);
      int col = lerpColor(c.blue, 16777215, 6269183);
      c.tint = 0xFF000000 | col;
      c.glow = c.blue > 0.3F;
      if (a < 12.0F) {
         double k = a / 12.0F;
         k = 1.0 - (1.0 - k) * (1.0 - k);
         c.pos = c.levBase.add(0.0, c.levH * k, 0.0);
         c.angle = c.angle + c.spin * dt;
         return false;
      }

      if (a < 36.0F + c.levDelay) {
         c.pos = c.levBase.add(0.0, c.levH + 0.12 * Math.sin(a * 0.35 + c.levH * 3.0), 0.0);
         c.angle = c.angle + c.spin * 0.5F * dt;
         return false;
      }

      if (c.vel.y > -0.6) {
         c.vel = new Vec3(0.0, -0.6, 0.0);
      }

      c.vel = c.vel.add(0.0, -0.48F * dt, 0.0);
      c.pos = c.pos.add(c.vel.scale(dt));
      if (c.pos.y <= c.levBase.y) {
         Vec3 at = new Vec3(c.pos.x, c.levBase.y - 0.4, c.pos.z);
         fakeChunks(mc.level, at, c.levState, 7, 0.12, 0.3, 0.25, 0.55, null);

         for (int i = 0; i < 5; i++) {
            MechFx.Puff f = puff(at.add(rnd(0.4, 0.1, 0.4)).add(0.0, 0.3, 0.0), rnd(0.08, 0.04, 0.08), 0.9F, 0.05F, 18 + R.nextInt(10), 6269183, 0.8F);
            if (f != null) {
               f.glow = true;
            }
         }

         int d = dustColor(mc.level, c.levState, BlockPos.containing(at));
         ring(at, d, 14, 0.18, 0.32, 0.8F, 1.3F, 22, 40);
         fakeChunks(mc.level, at, c.levState, 6, 0.25, 0.5, 0.45, 0.8, null);
         mc.level.playLocalSound(at.x, at.y, at.z, ModSounds.MECH_LAND, SoundSource.PLAYERS, 1.1F, 1.2F + R.nextFloat() * 0.35F, false);
         mc.level.playLocalSound(at.x, at.y, at.z, ModSounds.MECH_SLAM, SoundSource.PLAYERS, 0.55F, 1.35F + R.nextFloat() * 0.3F, false);
         mc.level.playLocalSound(at.x, at.y, at.z, ModSounds.BOOM_COLLISION, SoundSource.PLAYERS, 0.7F, 1.15F + R.nextFloat() * 0.3F, false);
         shock(mc, at.add(0.0, 0.4, 0.0), 4.5F, 1.1F, d, 6269183);
         return true;
      } else {
         return false;
      }
   }

   private static int lerpColor(float k, int a, int b) {
      int r = Math.round((a >> 16 & 0xFF) * (1.0F - k) + (b >> 16 & 0xFF) * k);
      int g = Math.round((a >> 8 & 0xFF) * (1.0F - k) + (b >> 8 & 0xFF) * k);
      int bl = Math.round((a & 0xFF) * (1.0F - k) + (b & 0xFF) * k);
      return r << 16 | g << 8 | bl;
   }

   private static void submitLevGlow(SubmitNodeCollector collector, Vec3 cam, float partial) {
      List<float[]> q = new ArrayList<>();

      for (MechFx.Chunk c : CHUNKS) {
         if (c.lev && !(c.blue <= 0.02F)) {
            Vec3 p = c.prevPos.lerp(c.pos, partial).subtract(cam);
            Vec3 toCam = p.scale(-1.0).normalize();
            Vec3 u = toCam.cross(new Vec3(0.0, 1.0, 0.0));
            if (u.lengthSqr() < 1.0E-6) {
               u = new Vec3(1.0, 0.0, 0.0);
            }

            float pulse = 0.85F + 0.15F * Mth.sin(c.age * 0.6F);

            for (float[] layer : new float[][]{{1.9F, 0.22F}, {1.25F, 0.4F}}) {
               Vec3 uu = u.normalize().scale(layer[0] / 2.0F);
               Vec3 vv = uu.cross(toCam).normalize().scale(layer[0] / 2.0F);
               int col = HoloUi.argb(1.0F, scale(6269183, layer[1] * c.blue * pulse));
               Vec3 a = p.subtract(uu).add(vv);
               Vec3 b = p.add(uu).add(vv);
               Vec3 d = p.add(uu).subtract(vv);
               Vec3 e = p.subtract(uu).subtract(vv);
               q.add(
                  new float[]{
                     (float)a.x,
                     (float)a.y,
                     (float)a.z,
                     (float)b.x,
                     (float)b.y,
                     (float)b.z,
                     (float)d.x,
                     (float)d.y,
                     (float)d.z,
                     (float)e.x,
                     (float)e.y,
                     (float)e.z,
                     Float.intBitsToFloat(col),
                     Float.intBitsToFloat(col)
                  }
               );
            }
         }
      }

      if (!q.isEmpty()) {
         collector.submitCustomGeometry(new PoseStack(), GlowRender.type(), (pose, buffer) -> {
            for (float[] f : q) {
               int c0 = Float.floatToRawIntBits(f[12]);
               int[] order = new int[]{0, 1, 2, 3, 3, 2, 1, 0};

               for (int k : order) {
                  GlowRender.vertex(buffer, pose, f[k * 3], f[k * 3 + 1], f[k * 3 + 2], c0);
               }
            }
         });
      }
   }

   private static MechFx.Chunk newChunk(BlockState state, BlockPos from, float size) {
      int before = CHUNKS.size();
      chunk(Minecraft.getInstance().level, Vec3.atCenterOf(from), Vec3.ZERO, state, from, size);
      return CHUNKS.size() == before ? null : CHUNKS.get(CHUNKS.size() - 1);
   }

   private static void submitVortex(SubmitNodeCollector collector, Vec3 cam, float partial) {
      Minecraft mc = Minecraft.getInstance();
      List<float[]> glowQuads = new ArrayList<>();

      for (Entry<Integer, double[]> e : VORTEX_SEEN.entrySet()) {
         Entity p = mc.level.getEntity(e.getKey());
         if (p != null) {
            double[] st = e.getValue();
            float age = (float)(mc.level.getGameTime() - st[0]) + partial;
            Vec3 ground = new Vec3(p.getX(), st[1], p.getZ()).subtract(cam).add(0.0, 0.05, 0.0);
            float zoneIn = Math.min(1.0F, age / 5.0F);
            float zoneOut = 1.0F - Mth.clamp((age - 70.0F) / 6.0F, 0.0F, 1.0F);
            float zone = zoneIn * zoneOut;
            if (zone > 0.0F) {
               float flash = age < 6.0F ? 1.6F - age / 10.0F : 1.0F;
               float R0 = 9.0F;
               float spin = age * 0.02F;
               collector.submitCustomGeometry(
                  new PoseStack(),
                  RenderTypes.textBackground(),
                  (pose, buffer) -> {
                     disk(pose, buffer, ground, 0.0F, R0, HoloUi.argb(Math.min(1.0F, 0.2F * zone * flash), 16719920));
                     ringQuad(pose, buffer, ground.add(0.0, 0.01, 0.0), R0 - 0.25F, R0, HoloUi.argb(0.9F * zone, 16719920));
                     ringQuad(pose, buffer, ground.add(0.0, 0.01, 0.0), 2.6F, 2.8F, HoloUi.argb(0.6F * zone, 16719920));

                     for (int ix = 0; ix < 14; ix++) {
                        double ax = spin + (Math.PI * 2) * ix / 14.0;
                        float cx = (float)Math.cos(ax);
                        float s = (float)Math.sin(ax);
                        float tc = -s;
                        float ts = cx;
                        float r1 = R0 - 2.6F;
                        float r2 = R0 - 0.8F;
                        float wd = 0.7F;
                        quad(
                           pose,
                           buffer,
                           ground.add(0.0, 0.015, 0.0),
                           cx * r1 - tc * wd,
                           s * r1 - ts * wd,
                           cx * r2 - tc * wd * 0.6F,
                           s * r2 - ts * wd * 0.6F,
                           cx * r2 + tc * wd * 0.6F,
                           s * r2 + ts * wd * 0.6F,
                           cx * r1 + tc * wd,
                           s * r1 + ts * wd,
                           HoloUi.argb(0.75F * zone, 16728144),
                           true
                        );
                     }
                  }
               );
               int glowCol = HoloUi.argb(1.0F, scale(16719920, 0.35F * zone));
               collector.submitCustomGeometry(
                  new PoseStack(),
                  GlowRender.type(),
                  (pose, buffer) -> ringQuadNoLight(pose, buffer, ground.add(0.0, 0.02, 0.0), R0 - 0.7F, R0 + 0.4F, glowCol)
               );
            }

            float orbit = Mth.clamp((age - 12.0F) / 6.0F, 0.0F, 1.0F) * (1.0F - Mth.clamp((age - 72.0F) / 4.0F, 0.0F, 1.0F));
            if (orbit > 0.0F) {
               Vec3 c = p.getPosition(partial).add(0.0, 1.6, 0.0).subtract(cam);
               float rr = 2.3F + 0.1F * Mth.sin(age * 1.3F);
               billboardRing(glowQuads, c, rr, 0.35F, scale(4180223, 0.55F * orbit));
               billboardRing(glowQuads, c, rr - 0.12F, 0.1F, scale(14219007, 0.8F * orbit));

               for (int k = 0; k < 4; k++) {
                  double a0 = age * (0.18 + 0.04 * k) + k * 1.7;
                  double rad = 2.6 + 0.5 * k;
                  double h = -1.0 + 0.9 * k;
                  Vec3 prevPt = null;

                  for (int j = 0; j <= 10; j++) {
                     double a = a0 + j * 0.24;
                     Vec3 pt = c.add(Math.cos(a) * rad, h + 0.25 * Math.sin(a * 2.0), Math.sin(a) * rad);
                     if (prevPt != null) {
                        float fade = j / 10.0F;
                        ribbon(
                           glowQuads,
                           prevPt,
                           pt,
                           0.07F + 0.06F * fade,
                           HoloUi.argb(1.0F, scale(14219007, 0.6F * orbit * (fade - 0.1F))),
                           HoloUi.argb(1.0F, scale(14219007, 0.6F * orbit * fade))
                        );
                     }

                     prevPt = pt;
                  }
               }
            }
         }
      }

      for (MechFx.Bolt b : BOLTS) {
         float k = 1.0F - b.age / b.life;
         if (!(R.nextFloat() < 0.25F)) {
            for (int i = 1; i < b.pts.length; i++) {
               Vec3 a = b.pts[i - 1].subtract(cam);
               Vec3 bb = b.pts[i].subtract(cam);
               float wdt = b.pts.length == 2 ? 0.5F * k : 0.12F * k;
               ribbon(glowQuads, a, bb, wdt * 2.5F, HoloUi.argb(1.0F, scale(4180223, 0.5F * k)), HoloUi.argb(1.0F, scale(4180223, 0.5F * k)));
               ribbon(glowQuads, a, bb, wdt, HoloUi.argb(1.0F, scale(16777215, k)), HoloUi.argb(1.0F, scale(16777215, k)));
            }
         }
      }

      for (MechFx.Wave w : WAVES) {
         if (!w.ground) {
            float t = Mth.clamp(Mth.lerp(partial, w.prevAge, w.age) / w.life, 0.0F, 1.0F);
            float r = w.maxR * (1.0F - (1.0F - t) * (1.0F - t));
            billboardRing(glowQuads, w.c.subtract(cam), r, w.width * (1.0F - t * 0.6F), scale(w.rgb, (1.0F - t) * 0.9F));
         }
      }

      for (MechFx.Crack c : CRACKS) {
         float t = Mth.clamp(Mth.lerp(partial, c.prevAge, c.age) / c.life, 0.0F, 1.0F);
         float grow = Mth.clamp(Mth.lerp(partial, c.prevAge, c.age) / 5.0F, 0.0F, 1.0F);
         float glow = (1.0F - t) * (1.0F - t) * (0.85F + 0.15F * Mth.sin(c.age * 1.7F));
         int shown = Math.max(1, Math.round((c.pts.length - 1) * grow));

         for (int i = 1; i <= shown; i++) {
            Vec3 a = c.pts[i - 1].subtract(cam);
            Vec3 b = c.pts[i].subtract(cam);
            float wdt = 0.16F * (1.0F - (float)i / c.pts.length) + 0.04F;
            flatRibbon(glowQuads, a, b, wdt * 2.4F, scale(4180223, 0.45F * glow));
            flatRibbon(glowQuads, a, b, wdt, scale(14219007, glow));
         }
      }

      if (!WAVES.isEmpty()) {
         List<MechFx.Wave> groundWaves = new ArrayList<>();

         for (MechFx.Wave w : WAVES) {
            if (w.ground) {
               groundWaves.add(w);
            }
         }

         if (!groundWaves.isEmpty()) {
            collector.submitCustomGeometry(new PoseStack(), GlowRender.type(), (pose, buffer) -> {
               for (MechFx.Wave wx : groundWaves) {
                  float t = Mth.clamp(Mth.lerp(partial, wx.prevAge, wx.age) / wx.life, 0.0F, 1.0F);
                  float r = wx.maxR * (1.0F - (1.0F - t) * (1.0F - t));
                  float wd = wx.width * (1.0F - t * 0.5F);
                  int col = HoloUi.argb(1.0F, scale(wx.rgb, (1.0F - t) * 0.9F));
                  if (wx.arc > 0.0F) {
                     arcQuadNoLight(pose, buffer, wx.c.subtract(cam), Math.max(0.0F, r - wd), r, wx.dirAngle, wx.arc, col);
                  } else {
                     ringQuadNoLight(pose, buffer, wx.c.subtract(cam), Math.max(0.0F, r - wd), r, col);
                  }
               }
            });
         }
      }

      submitShoulders(glowQuads, cam, partial);
      if (!glowQuads.isEmpty()) {
         collector.submitCustomGeometry(new PoseStack(), GlowRender.type(), (pose, buffer) -> {
            for (float[] q : glowQuads) {
               int c0 = Float.floatToRawIntBits(q[12]);
               int c1 = Float.floatToRawIntBits(q[13]);
               int[] colors = new int[]{c0, c0, c1, c1};
               int[] order = new int[]{0, 1, 2, 3, 3, 2, 1, 0};

               for (int kx : order) {
                  GlowRender.vertex(buffer, pose, q[kx * 3], q[kx * 3 + 1], q[kx * 3 + 2], colors[kx]);
               }
            }
         });
      }
   }

   private static void flatRibbon(List<float[]> out, Vec3 a, Vec3 b, float width, int rgb) {
      Vec3 d = b.subtract(a);
      Vec3 side = new Vec3(-d.z, 0.0, d.x);
      if (!(side.lengthSqr() < 1.0E-8)) {
         side = side.normalize().scale(width / 2.0F);
         int col = HoloUi.argb(1.0F, rgb);
         out.add(
            new float[]{
               (float)(a.x - side.x),
               (float)a.y,
               (float)(a.z - side.z),
               (float)(a.x + side.x),
               (float)a.y,
               (float)(a.z + side.z),
               (float)(b.x + side.x),
               (float)b.y,
               (float)(b.z + side.z),
               (float)(b.x - side.x),
               (float)b.y,
               (float)(b.z - side.z),
               Float.intBitsToFloat(col),
               Float.intBitsToFloat(col)
            }
         );
      }
   }

   private static void billboardRing(List<float[]> out, Vec3 c, float radius, float width, int rgb) {
      Vec3 toCam = c.scale(-1.0).normalize();
      Vec3 u = toCam.cross(new Vec3(0.0, 1.0, 0.0));
      if (u.lengthSqr() < 1.0E-6) {
         u = new Vec3(1.0, 0.0, 0.0);
      }

      u = u.normalize();
      Vec3 v = u.cross(toCam).normalize();
      int col = HoloUi.argb(1.0F, rgb);
      int seg = 40;

      for (int i = 0; i < seg; i++) {
         double a0 = (Math.PI * 2) * i / seg;
         double a1 = (Math.PI * 2) * (i + 1) / seg;
         Vec3 d0 = u.scale(Math.cos(a0)).add(v.scale(Math.sin(a0)));
         Vec3 d1 = u.scale(Math.cos(a1)).add(v.scale(Math.sin(a1)));
         Vec3 i0 = c.add(d0.scale(radius - width / 2.0F));
         Vec3 o0 = c.add(d0.scale(radius + width / 2.0F));
         Vec3 i1 = c.add(d1.scale(radius - width / 2.0F));
         Vec3 o1 = c.add(d1.scale(radius + width / 2.0F));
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

   private static MechSuitEntity fallingSuit() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return null;
      }

      for (Entity e : mc.level.entitiesForRendering()) {
         if (e instanceof MechSuitEntity suit && suit.getSpawnTime() > 0L && mc.level.getGameTime() - suit.getSpawnTime() < 54L) {
            return suit;
         }
      }

      return null;
   }

   private static void submitMarker(SubmitNodeCollector collector, Vec3 cam, float partial) {
      Minecraft mc = Minecraft.getInstance();

      for (Entity e : mc.level.entitiesForRendering()) {
         if (e instanceof MechSuitEntity suit && suit.getSpawnTime() > 0L) {
            float age = (float)(mc.level.getGameTime() - suit.getSpawnTime()) + partial;
            if (!(age >= 54.0F)) {
               float t = Mth.clamp(age / 50.0F, 0.0F, 1.0F);
               float fade = age > 50.0F ? 1.0F - (age - 50.0F) / 4.0F : Math.min(1.0F, age / 4.0F);
               float pulse = 0.7F + 0.3F * Mth.sin(age * 0.9F);
               Vec3 c = suit.position().subtract(cam).add(0.0, 0.04, 0.0);
               float r = 1.5F;
               float closing = r + (4.5F - r) * (1.0F - t) * (1.0F - t);
               int solid = HoloUi.argb(0.85F * fade * pulse, 16722474);
               int soft = HoloUi.argb(0.22F * fade, 16722474);
               int glow = HoloUi.argb(1.0F, scale(16722474, 0.35F * fade * pulse));
               collector.submitCustomGeometry(new PoseStack(), RenderTypes.textBackground(), (pose, buffer) -> {
                  disk(pose, buffer, c, 0.0F, r, soft);
                  ringQuad(pose, buffer, c, r - 0.09F, r, solid);
                  ringQuad(pose, buffer, c, closing - 0.06F, closing, HoloUi.argb(0.7F * fade, 16722474));
                  rect(pose, buffer, c, -0.5F, -0.04F, 0.5F, 0.04F, solid);
                  rect(pose, buffer, c, -0.04F, -0.5F, 0.04F, 0.5F, solid);
               });
               collector.submitCustomGeometry(new PoseStack(), GlowRender.type(), (pose, buffer) -> ringQuadNoLight(pose, buffer, c, r - 0.3F, r + 0.25F, glow));
            }
         }
      }
   }

   private static void ringQuad(Pose pose, VertexConsumer b, Vec3 c, float r0, float r1, int color) {
      for (int i = 0; i < 48; i++) {
         double a0 = (Math.PI * 2) * i / 48.0;
         double a1 = (Math.PI * 2) * (i + 1) / 48.0;
         quad(
            pose,
            b,
            c,
            (float)Math.cos(a0) * r0,
            (float)Math.sin(a0) * r0,
            (float)Math.cos(a0) * r1,
            (float)Math.sin(a0) * r1,
            (float)Math.cos(a1) * r1,
            (float)Math.sin(a1) * r1,
            (float)Math.cos(a1) * r0,
            (float)Math.sin(a1) * r0,
            color,
            true
         );
      }
   }

   private static void ringQuadNoLight(Pose pose, VertexConsumer b, Vec3 c, float r0, float r1, int color) {
      for (int i = 0; i < 48; i++) {
         double a0 = (Math.PI * 2) * i / 48.0;
         double a1 = (Math.PI * 2) * (i + 1) / 48.0;
         quad(
            pose,
            b,
            c,
            (float)Math.cos(a0) * r0,
            (float)Math.sin(a0) * r0,
            (float)Math.cos(a0) * r1,
            (float)Math.sin(a0) * r1,
            (float)Math.cos(a1) * r1,
            (float)Math.sin(a1) * r1,
            (float)Math.cos(a1) * r0,
            (float)Math.sin(a1) * r0,
            color,
            false
         );
      }
   }

   private static void arcQuadNoLight(Pose pose, VertexConsumer b, Vec3 c, float r0, float r1, float dir, float half, int color) {
      int seg = 16;

      for (int i = 0; i < seg; i++) {
         double a0 = dir - half + 2.0F * half * i / seg;
         double a1 = dir - half + 2.0F * half * (i + 1) / seg;
         float edge = (float)Math.min(1.0, Math.min(i + 1, seg - i) / 3.0);
         int col = color & 0xFF000000 | scale(color & 16777215, edge) & 16777215;
         quad(
            pose,
            b,
            c,
            (float)Math.cos(a0) * r0,
            (float)Math.sin(a0) * r0,
            (float)Math.cos(a0) * r1,
            (float)Math.sin(a0) * r1,
            (float)Math.cos(a1) * r1,
            (float)Math.sin(a1) * r1,
            (float)Math.cos(a1) * r0,
            (float)Math.sin(a1) * r0,
            col,
            false
         );
      }
   }

   private static void disk(Pose pose, VertexConsumer b, Vec3 c, float r0, float r1, int color) {
      ringQuad(pose, b, c, r0, r1, color);
   }

   private static void rect(Pose pose, VertexConsumer b, Vec3 c, float x0, float z0, float x1, float z1, int color) {
      quad(pose, b, c, x0, z0, x0, z1, x1, z1, x1, z0, color, true);
   }

   private static void quad(
      Pose pose, VertexConsumer b, Vec3 c, float x0, float z0, float x1, float z1, float x2, float z2, float x3, float z3, int color, boolean light
   ) {
      float[][] v = new float[][]{{x0, z0}, {x1, z1}, {x2, z2}, {x3, z3}};
      int[] order = new int[]{0, 1, 2, 3, 3, 2, 1, 0};

      for (int k : order) {
         if (!light) {
            GlowRender.vertex(b, pose, (float)c.x + v[k][0], (float)c.y, (float)c.z + v[k][1], color);
         } else {
            b.addVertex(pose, (float)c.x + v[k][0], (float)c.y, (float)c.z + v[k][1]).setColor(color).setLight(15728880);
         }
      }
   }

   private static void tickMeteor(Minecraft mc) {
      ClientLevel level = mc.level;
      Set<Integer> alive = new HashSet<>();
      long gt = level.getGameTime();
      int launch = 14;
      int aim = 22;

      for (AbstractClientPlayer p : level.players()) {
         long s = MechMeteor.startTime(p);
         if (s > 0L) {
            alive.add(p.getId());
            double[] st = METEOR_SEEN.get(p.getId());
            if (st == null || st[0] != s) {
               st = new double[]{s, -1.0, -1.0, p.getY(), p.getX(), p.getZ(), p.getYRot()};
               METEOR_SEEN.put(p.getId(), st);
               shoulderWaves(p, 3);
            }

            long age = gt - s;
            long prev = (long)st[1];
            st[1] = age;
            if (crossed(prev, age, launch)) {
               vanishFx(mc, p, new Vec3(p.getX(), st[3], p.getZ()));
            }

            long d = MechMeteor.dropTime(p);
            if (d > 0L) {
               long since = gt - d;
               long ps = (long)st[2];
               if (ps < 0L && since >= 0L) {
                  st[3] = MechClient.groundUnder(level, p.getX(), p.getZ());
                  st[4] = p.getX();
                  st[5] = p.getZ();
                  st[6] = p.getYRot();
                  appearFx(mc, p);
                  shoulderWaves(p, 4);
               }

               Vec3 zc = new Vec3(st[4], st[3], st[5]);
               if (since >= 0L && since < aim) {
                  double R0 = 10.0;

                  for (int i = 0; i < 4; i++) {
                     double a = R.nextDouble() * Math.PI * 2.0;
                     Vec3 at = zc.add(Math.cos(a) * R0, 0.2 + R.nextDouble() * 0.4, Math.sin(a) * R0);
                     MechFx.Puff f = puff(
                        at,
                        zc.subtract(at).normalize().scale(0.35).add(0.0, 0.03, 0.0),
                        0.25F + R.nextFloat() * 0.2F,
                        -0.004F,
                        16 + R.nextInt(6),
                        R.nextInt(4) == 0 ? 16777215 : 16724040,
                        0.95F
                     );
                     if (f != null) {
                        f.glow = true;
                     }
                  }
               }

               if (crossed(ps, since, aim)) {
                  meteorSlamFx(mc, p, zc);
                  shoulderWaves(p, 2);
               }

               st[2] = since;
            }
         }
      }

      METEOR_SEEN.keySet().retainAll(alive);
   }

   private static void vanishFx(Minecraft mc, Entity p, Vec3 ground) {
      BlockState gs = mc.level.getBlockState(BlockPos.containing(ground).below());
      int dust = dustColor(mc.level, gs, BlockPos.containing(ground).below());
      Vec3 g = ground.add(0.0, 0.06, 0.0);
      wave(g, 7.0F, 9.0F, 0.7F, 13158600, true);
      wave(g, 4.0F, 14.0F, 1.2F, 6316128, true);
      ring(ground, dust, 40, 0.35, 0.6, 1.0F, 1.8F, 30, 55);
      fakeChunks(mc.level, ground.add(0.0, 0.3, 0.0), gs, 12, 0.2, 0.45, 0.4, 0.8, null);

      for (int i = 0; i < 6; i++) {
         MechFx.Crack c = new MechFx.Crack();
         double a = (Math.PI * 2) * i / 6.0 + R.nextDouble() * 0.6;
         int n = 6;
         c.pts = new Vec3[n];
         double len = 2.5 + R.nextDouble() * 2.5;

         for (int k = 0; k < n; k++) {
            double r = len * k / (n - 1);
            double aa = a + (k == 0 ? 0.0 : (R.nextDouble() - 0.5) * 0.4);
            c.pts[k] = g.add(Math.cos(aa) * r, 0.01, Math.sin(aa) * r);
         }

         c.life = 30 + R.nextInt(15);
         CRACKS.add(c);
      }

      Vec3 body = p.position().add(0.0, 1.4, 0.0);
      MechFx.Streak s = new MechFx.Streak();
      s.from = ground.add(0.0, 1.0, 0.0);
      s.to = body.add(0.0, 34.0, 0.0);
      STREAKS.add(s);

      for (int i = 0; i < 26; i++) {
         MechFx.Puff f = puff(
            body.add(rnd(0.7, 1.2, 0.7)),
            rnd(0.06, 0.0, 0.06).add(0.0, 0.25 + R.nextDouble() * 0.5, 0.0),
            0.4F + R.nextFloat() * 0.5F,
            -0.01F,
            8 + R.nextInt(8),
            R.nextBoolean() ? 3800938 : 15269872,
            0.9F
         );
         if (f != null) {
            f.glow = true;
         }
      }

      if (p == mc.player) {
         MechLifeHud.greenFlash(380L);
         MechShake.kick(1.4F);
      } else if (mc.player != null && mc.player.distanceTo(p) < 20.0F) {
         MechShake.kick(0.8F);
      }
   }

   private static void appearFx(Minecraft mc, Entity p) {
      Vec3 c = p.position().add(0.0, 1.6, 0.0);

      for (int i = 0; i < 28; i++) {
         Vec3 d = rnd(1.0, 1.0, 1.0).normalize();
         MechFx.Puff f = puff(
            c.add(d.scale(0.4)),
            d.scale(0.12 + R.nextDouble() * 0.2),
            0.5F + R.nextFloat() * 0.6F,
            -0.01F,
            8 + R.nextInt(8),
            R.nextInt(3) == 0 ? 16777215 : 16724040,
            0.9F
         );
         if (f != null) {
            f.glow = true;
         }
      }

      wave(c, 4.5F, 8.0F, 0.35F, 16724040, false);
      MechFx.Streak s = new MechFx.Streak();
      s.from = c.add(0.0, 30.0, 0.0);
      s.to = c;
      STREAKS.add(s);
      if (p == mc.player) {
         MechLifeHud.colorFlash(16724040, 300L);
      }
   }

   private static void meteorSlamFx(Minecraft mc, Entity p, Vec3 ground) {
      BlockState gs = mc.level.getBlockState(BlockPos.containing(ground).below());
      int dust = dustColor(mc.level, gs, BlockPos.containing(ground).below());
      slamFx(mc, p, ground, ground.add(0.0, 1.6, 0.0), gs, dust);
      float R0 = 10.0F;

      for (int i = 0; i < 60; i++) {
         double a = R.nextDouble() * Math.PI * 2.0;
         double sp = 0.25 + R.nextDouble() * 0.55;
         puff(
            ground.add(Math.cos(a) * 0.8, 0.4 + R.nextDouble() * 1.5, Math.sin(a) * 0.8),
            new Vec3(Math.cos(a) * sp, 0.04 + R.nextDouble() * 0.12, Math.sin(a) * sp),
            1.8F + R.nextFloat() * 2.0F,
            0.08F,
            50 + R.nextInt(50),
            dust,
            0.9F
         );
      }

      column(ground, dust, 22, 2.2F);
      ring(ground, dust, 70, 0.6, 1.0, 1.4F, 2.6F, 50, 90);
      fakeChunks(mc.level, ground.add(0.0, 0.3, 0.0), gs, 40, 0.35, 0.9, 0.6, 1.3, null);
      Vec3 g = ground.add(0.0, 0.07, 0.0);
      wave(g, R0 * 2.6F, 22.0F, 2.2F, 8022616, true);
      wave(g, R0 * 1.4F, 14.0F, 1.0F, 16777215, true);
      wave(g, R0, 10.0F, 0.8F, 16724040, true);

      for (int i = 0; i < 6; i++) {
         BOLTS.add(bolt(ground.add(rnd(R0 * 0.6, 0.0, R0 * 0.6)).add(0.0, 0.5, 0.0), 3.0 + R.nextDouble() * 5.0, 6 + R.nextInt(6)));
      }

      scorch(ground);
   }

   private static void submitMeteorZone(SubmitNodeCollector collector, Vec3 cam, float partial) {
      Minecraft mc = Minecraft.getInstance();
      int aim = 22;

      for (Entry<Integer, double[]> e : METEOR_SEEN.entrySet()) {
         double[] st = e.getValue();
         if (mc.level.getEntity(e.getKey()) instanceof Player p) {
            long d = MechMeteor.dropTime(p);
            if (d > 0L && !(st[2] < 0.0)) {
               float since = (float)(mc.level.getGameTime() - d) + partial;
               if (!(since < 0.0F) && !(since > aim + 4)) {
                  float grow = Mth.clamp(since / 6.0F, 0.0F, 1.0F);
                  grow = 1.0F - (1.0F - grow) * (1.0F - grow);
                  float zone = Mth.clamp(since / 3.0F, 0.0F, 1.0F) * (1.0F - Mth.clamp((since - aim) / 4.0F, 0.0F, 1.0F));
                  float pulse = 0.72F + 0.28F * Mth.sin(since * (0.6F + 0.04F * since));
                  float R0 = 10.0F * (0.35F + 0.65F * grow);
                  Vec3 c = new Vec3(st[4], st[3] + 0.05, st[5]).subtract(cam);
                  double yaw = Math.toRadians(st[6]);
                  float fx = (float)(-Math.sin(yaw));
                  float fz = (float)Math.cos(yaw);
                  float rx = (float)(-Math.cos(yaw));
                  float rz = (float)(-Math.sin(yaw));
                  float spin = since * 0.03F;
                  float zz = zone;
                  float pp = pulse;
                  float RR = R0;
                  float gg = grow;
                  float sn = since;
                  collector.submitCustomGeometry(
                     new PoseStack(),
                     RenderTypes.textBackground(),
                     (pose, buffer) -> {
                        disk(pose, buffer, c, 0.0F, RR, HoloUi.argb(0.26F * zz * pp, 16719920));
                        ringQuad(pose, buffer, c.add(0.0, 0.01, 0.0), RR - 0.35F, RR, HoloUi.argb(0.95F * zz, 16719920));
                        ringQuad(pose, buffer, c.add(0.0, 0.01, 0.0), RR * 0.62F, RR * 0.62F + 0.12F, HoloUi.argb(0.7F * zz, 16719920));
                        int n = 40;

                        for (int i = 0; i < n; i += 2) {
                           double a0 = spin + (Math.PI * 2) * i / n;
                           double a1 = spin + (Math.PI * 2) * (i + 1) / n;
                           float r1 = RR - 1.5F;
                           float r2 = RR - 0.6F;
                           quad(
                              pose,
                              buffer,
                              c.add(0.0, 0.012, 0.0),
                              (float)Math.cos(a0) * r1,
                              (float)Math.sin(a0) * r1,
                              (float)Math.cos(a0 + 0.06) * r2,
                              (float)Math.sin(a0 + 0.06) * r2,
                              (float)Math.cos(a1 + 0.06) * r2,
                              (float)Math.sin(a1 + 0.06) * r2,
                              (float)Math.cos(a1) * r1,
                              (float)Math.sin(a1) * r1,
                              HoloUi.argb(0.8F * zz * pp, 16728144),
                              true
                           );
                        }

                        float ts = 2.9F * gg;
                        float[][] tri = new float[][]{
                           {fx * ts * 1.15F, fz * ts * 1.15F},
                           {-fx * ts * 0.6F + rx * ts, -fz * ts * 0.6F + rz * ts},
                           {-fx * ts * 0.6F - rx * ts, -fz * ts * 0.6F - rz * ts}
                        };
                        int tc = HoloUi.argb(0.95F * zz, 16732256);

                        for (int i = 0; i < 3; i++) {
                           line(pose, buffer, c.add(0.0, 0.014, 0.0), tri[i], tri[(i + 1) % 3], 0.32F * gg, tc);
                        }

                        line(
                           pose,
                           buffer,
                           c.add(0.0, 0.014, 0.0),
                           new float[]{fx * ts * 0.62F, fz * ts * 0.62F},
                           new float[]{-fx * ts * 0.05F, -fz * ts * 0.05F},
                           0.38F * gg,
                           tc
                        );
                        line(
                           pose,
                           buffer,
                           c.add(0.0, 0.014, 0.0),
                           new float[]{-fx * ts * 0.22F, -fz * ts * 0.22F},
                           new float[]{-fx * ts * 0.36F, -fz * ts * 0.36F},
                           0.38F * gg,
                           tc
                        );

                        for (int i = 0; i < 12; i++) {
                           double a = -spin * 2.0F + (Math.PI * 2) * i / 12.0;
                           float rr = RR + 0.6F + (1.8F - sn * 0.18F % 1.8F);
                           float cx = (float)Math.cos(a);
                           float cz = (float)Math.sin(a);
                           float tx = -cz;
                           float tz = cx;
                           float[] tip = new float[]{cx * (rr - 0.5F), cz * (rr - 0.5F)};
                           line(
                              pose,
                              buffer,
                              c.add(0.0, 0.013, 0.0),
                              new float[]{cx * rr + tx * 0.5F, cz * rr + tz * 0.5F},
                              tip,
                              0.16F,
                              HoloUi.argb(0.7F * zz, 16728144)
                           );
                           line(
                              pose,
                              buffer,
                              c.add(0.0, 0.013, 0.0),
                              new float[]{cx * rr - tx * 0.5F, cz * rr - tz * 0.5F},
                              tip,
                              0.16F,
                              HoloUi.argb(0.7F * zz, 16728144)
                           );
                        }
                     }
                  );
                  int glowCol = HoloUi.argb(1.0F, scale(16719920, 0.45F * zone * pulse));
                  float flashR = since < 8.0F ? RR + (8.0F - since) * 1.6F : -1.0F;
                  int flashCol = HoloUi.argb(1.0F, scale(16732256, 0.6F * Math.max(0.0F, 1.0F - since / 8.0F)));
                  collector.submitCustomGeometry(new PoseStack(), GlowRender.type(), (pose, buffer) -> {
                     ringQuadNoLight(pose, buffer, c.add(0.0, 0.02, 0.0), RR - 0.8F, RR + 0.5F, glowCol);
                     if (flashR > 0.0F) {
                        ringQuadNoLight(pose, buffer, c.add(0.0, 0.03, 0.0), flashR - 0.5F, flashR, flashCol);
                     }
                  });
               }
            }
         }
      }
   }

   private static void line(Pose pose, VertexConsumer b, Vec3 c, float[] a, float[] e, float w, int color) {
      float dx = e[0] - a[0];
      float dz = e[1] - a[1];
      float len = (float)Math.sqrt(dx * dx + dz * dz);
      if (!(len < 1.0E-4F)) {
         float nx = -dz / len * w / 2.0F;
         float nz = dx / len * w / 2.0F;
         quad(pose, b, c, a[0] - nx, a[1] - nz, a[0] + nx, a[1] + nz, e[0] + nx, e[1] + nz, e[0] - nx, e[1] - nz, color, true);
      }
   }

   private static void tickScorches() {
      Iterator it = SCORCHES.iterator();

      while (it.hasNext()) {
         MechFx.Scorch s = (MechFx.Scorch)it.next();
         s.prevAge = s.age++;
         if (s.age < 63.0F) {
            for (int i = 0; i < 2; i++) {
               double a = R.nextDouble() * Math.PI * 2.0;
               double r = R.nextDouble() * 3.2;
               MechFx.Puff e = puff(
                  s.c.add(Math.cos(a) * r, 0.15, Math.sin(a) * r),
                  rnd(0.015, 0.0, 0.015).add(0.0, 0.03 + R.nextDouble() * 0.05, 0.0),
                  0.12F + R.nextFloat() * 0.15F,
                  -0.002F,
                  25 + R.nextInt(25),
                  R.nextInt(3) == 0 ? 16765056 : 16734752,
                  0.95F
               );
               if (e != null) {
                  e.glow = true;
               }
            }
         }

         if (s.age >= 90.0F) {
            it.remove();
         }
      }
   }

   private static void submitGlowList(SubmitNodeCollector collector, List<float[]> quads) {
      if (!quads.isEmpty()) {
         collector.submitCustomGeometry(new PoseStack(), GlowRender.type(), (pose, buffer) -> {
            for (float[] q : quads) {
               int c0 = Float.floatToRawIntBits(q[12]);
               int c1 = Float.floatToRawIntBits(q[13]);
               int[] colors = new int[]{c0, c0, c1, c1};
               int[] order = new int[]{0, 1, 2, 3, 3, 2, 1, 0};

               for (int k : order) {
                  GlowRender.vertex(buffer, pose, q[k * 3], q[k * 3 + 1], q[k * 3 + 2], colors[k]);
               }
            }
         });
      }
   }

   private static void submitMeteorExtras(SubmitNodeCollector collector, Vec3 cam, float partial) {
      Minecraft mc = Minecraft.getInstance();
      List<float[]> glow = new ArrayList<>();
      Vec3 ex = new Vec3(1.0, 0.0, 0.0);
      Vec3 ez = new Vec3(0.0, 0.0, 1.0);
      float time = (float)mc.level.getGameTime() + partial;
      LocalPlayer me = mc.player;
      if (me != null && MechMeteor.isHidden(me)) {
         Vec3 pos = me.getPosition(partial);
         double gy = MechClient.groundUnder(mc.level, pos.x, pos.z);
         Vec3 c = new Vec3(pos.x, gy + 0.07, pos.z).subtract(cam);
         float R0 = 10.0F;
         float pulse = 0.75F + 0.25F * Mth.sin(time * 0.25F);
         float spin = time * 0.04F;

         for (int i = 0; i < 18; i++) {
            double a0 = spin + (Math.PI * 2) * i / 18.0;
            planeArc(glow, c, ex, ez, R0 - 0.12F, R0, a0, a0 + 0.21642082724729686, scale(16724040, 0.42F * pulse));
         }

         planeArc(glow, c, ex, ez, R0 + 0.35F, R0 + 0.4F, 0.0, Math.PI * 2, scale(16724040, 0.18F));
         planeArc(glow, c, ex, ez, R0 * 0.38F, R0 * 0.38F + 0.08F, 0.0, Math.PI * 2, scale(16736368, 0.4F * pulse));

         for (int k = 0; k < 4; k++) {
            double a = -spin * 0.5 + k * Math.PI / 2.0;
            planeArc(glow, c, ex, ez, R0 * 0.48F, R0 * 0.86F, a - 0.012, a + 0.012, scale(16728144, 0.5F * pulse));
            planeArc(glow, c, ex, ez, R0 * 0.9F, R0 * 1.06F, a + (Math.PI / 4) - 0.05, a + (Math.PI / 4) + 0.05, scale(16728144, 0.6F));
         }

         planeArc(glow, c, ex, ez, 0.0F, 0.35F, 0.0, Math.PI * 2, scale(16777215, 0.5F * pulse));
      }

      int aim = 22;

      for (Entry<Integer, double[]> e : METEOR_SEEN.entrySet()) {
         double[] st = e.getValue();
         if (mc.level.getEntity(e.getKey()) instanceof Player p) {
            long d = MechMeteor.dropTime(p);
            if (d > 0L && !(st[2] < 0.0)) {
               float since = (float)(mc.level.getGameTime() - d) + partial;
               Vec3 zc = new Vec3(st[4], st[3] + 0.08, st[5]).subtract(cam);
               Vec3 body = p.getPosition(partial).add(0.0, 1.4, 0.0).subtract(cam);
               if (since >= 1.0F && since < aim - 2) {
                  float k = Mth.clamp((since - 1.0F) / 4.0F, 0.0F, 1.0F);
                  float beat = 0.6F + 0.4F * Mth.sin(since * (0.8F + 0.06F * since));
                  ribbon(glow, body, zc, 0.35F * k, HoloUi.argb(1.0F, scale(16719920, 0.35F * beat)), HoloUi.argb(1.0F, scale(16719920, 0.5F * beat)));
                  ribbon(glow, body, zc, 0.07F * k, HoloUi.argb(1.0F, scale(16765136, 0.9F * beat)), HoloUi.argb(1.0F, scale(16777215, 0.9F * beat)));
                  planeArc(glow, zc, ex, ez, 0.0F, 0.6F * k, 0.0, Math.PI * 2, scale(16777215, 0.6F * beat));
               }

               if (since >= aim - 5 && since < aim) {
                  float k = (since - (aim - 5)) / 5.0F;
                  float r = 10.0F * (1.0F - k * k);
                  planeArc(glow, zc, ex, ez, Math.max(0.0F, r - 0.6F), r, 0.0, Math.PI * 2, scale(16777215, 0.5F + 0.5F * k));
                  planeArc(glow, zc, ex, ez, Math.max(0.0F, r - 1.6F), Math.max(0.0F, r - 0.6F), 0.0, Math.PI * 2, scale(16724040, 0.6F));
               }

               if (since >= aim - 4 && since < aim + 2) {
                  float k = 1.0F - Mth.clamp((since - aim) / 2.0F, 0.0F, 1.0F);
                  Vec3 top = body.add(0.0, 9.0, 0.0);
                  ribbon(glow, body, top, 0.9F * k, HoloUi.argb(1.0F, scale(4180223, 0.6F * k)), HoloUi.argb(1.0F, 0));
                  ribbon(glow, body, top, 0.3F * k, HoloUi.argb(1.0F, scale(16777215, 0.9F * k)), HoloUi.argb(1.0F, 0));
               }
            }
         }
      }

      for (MechFx.Scorch s : SCORCHES) {
         float t = Mth.lerp(partial, s.prevAge, s.age) / 90.0F;
         float heat = (1.0F - t) * (1.0F - t);
         Vec3 c = s.c.add(0.0, 0.05, 0.0).subtract(cam);

         for (int i = 0; i < 5; i++) {
            float r0 = i * 0.7F;
            float r1 = r0 + 0.7F;
            float fall = 1.0F - i / 5.0F;
            planeArc(glow, c, ex, ez, r0, r1, 0.0, Math.PI * 2, scale(i < 2 ? 16752704 : 16728088, 0.55F * heat * fall));
         }

         planeArc(glow, c, ex, ez, 3.4F, 3.6F + 1.2F * t, 0.0, Math.PI * 2, scale(16724000, 0.5F * heat));
      }

      submitGlowList(collector, glow);
   }

   private static void scorch(Vec3 ground) {
      MechFx.Scorch s = new MechFx.Scorch();
      s.c = ground;
      SCORCHES.add(s);
   }

   private static void tickDeath(Minecraft mc) {
      Set<Integer> alive = new HashSet<>();

      for (AbstractClientPlayer p : mc.level.players()) {
         float t = MechShowdownClient.deathTime(p, 0.0F);
         if (!(t < 0.0F) && !(t > 12.0F)) {
            alive.add(p.getId());
            float prev = DEATH_SEEN.getOrDefault(p.getId(), -1.0F);
            DEATH_SEEN.put(p.getId(), t);
            double yaw = Math.toRadians(MechMotion.bodyYaw(p, 1.0F));
            Vec3 f = new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
            Vec3 r = new Vec3(-Math.cos(yaw), 0.0, -Math.sin(yaw));
            float sink = Math.min(1.0F, t / 3.4F);
            Vec3 base = p.position();

            for (int side = -1; side <= 1; side += 2) {
               Vec3 pod = base.add(r.scale(0.95 * side)).add(0.0, 2.05 - 0.6 * sink, 0.0).subtract(f.scale(0.15 + 0.4 * sink));
               float sparkChance = t < 1.3F ? 0.55F : 0.12F * Math.max(0.0F, 1.0F - (t - 1.3F) / 3.0F);
               if (R.nextFloat() < sparkChance) {
                  for (int i = 0; i < 6; i++) {
                     Vec3 v = rnd(0.18, 0.1, 0.18).add(0.0, 0.12 + R.nextDouble() * 0.12, 0.0);
                     MechFx.Puff s = puff(
                        pod.add(rnd(0.3, 0.3, 0.3)), v, 0.08F + R.nextFloat() * 0.08F, -0.003F, 8 + R.nextInt(8), R.nextInt(3) == 0 ? 16777215 : 16756800, 1.0F
                     );
                     if (s != null) {
                        s.glow = true;
                     }
                  }
               }

               if (R.nextFloat() < (t < 1.3F ? 0.25F : 0.05F * Math.max(0.0F, 1.0F - (t - 1.3F) / 2.5F))) {
                  MechFx.Bolt b = new MechFx.Bolt();
                  int n = 4;
                  b.pts = new Vec3[n];
                  Vec3 dir = rnd(1.0, 0.8, 1.0).normalize();

                  for (int i = 0; i < n; i++) {
                     b.pts[i] = pod.add(dir.scale(0.15 + 0.35 * i)).add(i == 0 ? Vec3.ZERO : rnd(0.12, 0.12, 0.12));
                  }

                  b.life = 2 + R.nextInt(2);
                  BOLTS.add(b);
               }

               if (t > 0.8F && R.nextFloat() < 0.6F) {
                  puff(
                     pod.add(rnd(0.25, 0.15, 0.25)).subtract(f.scale(0.2)),
                     rnd(0.015, 0.0, 0.015).add(0.0, 0.035 + R.nextDouble() * 0.03, 0.0),
                     0.5F + R.nextFloat() * 0.4F,
                     0.03F,
                     50 + R.nextInt(40),
                     R.nextBoolean() ? 2763310 : 3947066,
                     0.75F
                  );
               }
            }

            float[] hits = new float[]{2.2F, 3.4F, 4.4F};

            for (int h = 0; h < hits.length; h++) {
               if (prev < hits[h] && t >= hits[h]) {
                  Vec3 at = h == 2 ? base.add(f.scale(1.5)) : base.add(r.scale(h == 0 ? 0.45 : -0.45)).add(f.scale(-0.2));
                  BlockState gs = mc.level.getBlockState(BlockPos.containing(at).below());
                  int dust = dustColor(mc.level, gs, BlockPos.containing(at).below());
                  ring(at, dust, h == 2 ? 22 : 30, 0.15, 0.32, 0.8F, 1.4F, 30, 55);
                  fakeChunks(mc.level, at.add(0.0, 0.2, 0.0), gs, h == 2 ? 6 : 10, 0.1, 0.3, 0.25, 0.5, null);
                  if (mc.player != null && mc.player.distanceTo(p) < 24.0F) {
                     MechShake.kick(h == 2 ? 0.8F : 1.6F);
                  }
               }
            }
         }
      }

      DEATH_SEEN.keySet().retainAll(alive);
   }

   private static boolean magnetChunk(MechFx.Chunk c, float dt) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level.getEntity(c.magnetOwner) instanceof Player p && MechPush.isActive(p)) {
         long age = mc.level.getGameTime() - MechPush.startTime(p);
         Vec3 ball = MechPush.ball(p);
         if (age >= 55L) {
            Vec3 f = MechPush.forward(p);
            c.magnetOwner = -1;
            c.vel = f.scale(0.9 + R.nextDouble() * 0.9).add(rnd(0.45, 0.1, 0.45)).add(0.0, 0.35 + R.nextDouble() * 0.4, 0.0);
            c.glow = true;
            c.tint = -28576;
            c.resting = false;
            return false;
         }

         c.prevPos = c.pos;
         c.prevAngle = c.angle;
         c.magA += 0.22 * dt;
         Vec3 target = ball.add(Math.cos(c.magA) * c.magR, c.magY + 0.3 * Math.sin(c.magA * 1.7), Math.sin(c.magA) * c.magR);
         double k = Math.min(1.0, 0.12 * dt);
         c.pos = c.pos.add(target.subtract(c.pos).scale(k));
         c.angle = c.angle + c.spin * dt;
         if (c.pos.distanceTo(ball) < 3.0) {
            c.glow = true;
            c.tint = -36768;
         }

         return true;
      } else {
         c.magnetOwner = -1;
         c.vel = rnd(0.2, 0.1, 0.2);
         return false;
      }
   }

   public static void footprint(Vec3 pos, double yaw) {
      ClientLevel level = Minecraft.getInstance().level;
      if (level != null) {
         FOOTPRINTS.removeIf(o -> o.pos.distanceToSqr(pos) < 0.25);
         MechFx.Footprint f = new MechFx.Footprint();
         f.pos = pos;
         f.yaw = yaw;
         f.born = level.getGameTime();
         f.lift = 0.02 + printCounter++ % 24 * 0.0015;
         FOOTPRINTS.add(f);
         if (FOOTPRINTS.size() > PRINT_MAX) {
            FOOTPRINTS.remove(0);
         }
      }
   }

   private static void submitFootprints(SubmitNodeCollector collector, Vec3 cam) {
      if (!FOOTPRINTS.isEmpty()) {
         long now = Minecraft.getInstance().level.getGameTime();
         FOOTPRINTS.removeIf(f -> now - f.born > PRINT_LIFE);
         List<MechFx.Footprint> list = new ArrayList<>(FOOTPRINTS);
         collector.submitCustomGeometry(new PoseStack(), RenderTypes.textBackground(), (pose, buffer) -> {
            for (MechFx.Footprint f : list) {
               long age = now - f.born;
               float a = 0.42F * Math.min(1.0F, Math.max(0.0F, (float)(PRINT_LIFE - age) / PRINT_FADE));
               if (!(a <= 0.01F)) {
                  Vec3 c = f.pos.subtract(cam).add(0.0, f.lift, 0.0);
                  double fx = -Math.sin(f.yaw);
                  double fz = Math.cos(f.yaw);
                  double rx = -Math.cos(f.yaw);
                  double rz = -Math.sin(f.yaw);
                  printRect(pose, buffer, c, fx, fz, rx, rz, -0.32, 0.33, -0.235, 0.235, HoloUi.argb(a, 1380362));
               }
            }
         });
      }
   }

   private static void printRect(
      Pose pose, VertexConsumer b, Vec3 c, double fx, double fz, double rx, double rz, double f0, double f1, double r0, double r1, int color
   ) {
      float x0 = (float)(fx * f0 + rx * r0);
      float z0 = (float)(fz * f0 + rz * r0);
      float x1 = (float)(fx * f1 + rx * r0);
      float z1 = (float)(fz * f1 + rz * r0);
      float x2 = (float)(fx * f1 + rx * r1);
      float z2 = (float)(fz * f1 + rz * r1);
      float x3 = (float)(fx * f0 + rx * r1);
      float z3 = (float)(fz * f0 + rz * r1);
      quad(pose, b, c, x0, z0, x1, z1, x2, z2, x3, z3, color, true);
   }

   private static void tickDamage(Minecraft mc) {
      for (AbstractClientPlayer p : mc.level.players()) {
         if (ModAttachments.hasMech(p) && p.isAlive()) {
            float hp = p.getHealth() / Math.max(1.0F, p.getMaxHealth());
            double yaw = Math.toRadians(MechMotion.bodyYaw(p, 1.0F));
            Vec3 r = new Vec3(-Math.cos(yaw), 0.0, -Math.sin(yaw));
            Vec3 podL = p.position().add(0.0, 2.35, 0.0).add(r.scale(-0.94));
            Vec3 podR = p.position().add(0.0, 2.35, 0.0).add(r.scale(0.94));
            if (hp < 0.5F && R.nextFloat() < (0.5F - hp) * 1.6F) {
               Vec3 at = (R.nextBoolean() ? podL : podR).add(rnd(0.3, 0.1, 0.3));
               puffAt(
                  at,
                  new Vec3(0.0, 0.05 + R.nextDouble() * 0.04, 0.0).add(rnd(0.01, 0.0, 0.01)),
                  0.7F + R.nextFloat() * (1.2F - hp),
                  0.04F,
                  50 + R.nextInt(40),
                  hp < 0.25F ? 1973276 : 3815480,
                  0.75F,
                  false
               );
            }

            if (hp < 0.3F) {
               if (R.nextFloat() < 0.1F) {
                  sparks((R.nextBoolean() ? podL : podR).add(rnd(0.4, 0.4, 0.4)), 7);
               }

               if (R.nextFloat() < 0.05F) {
                  Vec3 o = R.nextBoolean() ? podL : podR;
                  MechFx.Bolt b = new MechFx.Bolt();
                  b.pts = new Vec3[4];
                  Vec3 dir = rnd(1.0, 0.8, 1.0).normalize();

                  for (int i = 0; i < 4; i++) {
                     b.pts[i] = o.add(dir.scale(0.15 + 0.35 * i)).add(i == 0 ? Vec3.ZERO : rnd(0.12, 0.12, 0.12));
                  }

                  b.life = 2 + R.nextInt(2);
                  BOLTS.add(b);
               }
            }

            int prev = LAST_HURT.getOrDefault(p.getId(), 0);
            LAST_HURT.put(p.getId(), p.hurtTime);
            if (p.hurtTime > prev) {
               sparks(p.position().add(0.0, 1.2 + R.nextDouble() * 1.4, 0.0).add(r.scale((R.nextDouble() - 0.5) * 1.6)), 14);
               mc.level
                  .playLocalSound(p.getX(), p.getY() + 1.5, p.getZ(), ModSounds.BOOM_COLLISION, SoundSource.PLAYERS, 0.45F, 1.5F + R.nextFloat() * 0.3F, false);
               if (p == mc.player) {
                  MechShake.kick(1.0F);
               }
            }
         } else {
            LAST_HURT.remove(p.getId());
         }
      }
   }

   private static void sparks(Vec3 at, int n) {
      for (int i = 0; i < n; i++) {
         MechFx.Puff s = puff(
            at,
            rnd(0.18, 0.12, 0.18).add(0.0, 0.08, 0.0),
            0.07F + R.nextFloat() * 0.07F,
            -0.003F,
            8 + R.nextInt(8),
            R.nextInt(3) == 0 ? 16777215 : 16752688,
            1.0F
         );
         if (s != null) {
            s.glow = true;
         }
      }
   }

   private static boolean sinkChunk(MechFx.Chunk c, float dt) {
      double rH = MechSingularityClient.holeRadius(c.sinkOwner, 0.0F);
      Vec3 center = MechSingularityClient.holeCenter(c.sinkOwner);
      if (!(rH <= 0.0) && center != null) {
         c.prevPos = c.pos;
         c.prevAngle = c.angle;
         double rr = Math.max(c.sinkR, 0.01);
         c.sinkA += (0.03 + 0.9 / (rr / rH + 0.4) * 0.1) * dt;
         c.sinkR -= (0.025 * rH + 0.18 * rH / rr) * dt;
         c.sinkY = c.sinkY * Math.pow(0.93, dt);
         c.pos = center.add(Math.cos(c.sinkA) * c.sinkR, c.sinkY, Math.sin(c.sinkA) * c.sinkR);
         c.angle = (float)(c.angle + c.spin * (1.0 + 3.0 * rH / rr) * dt);
         c.size = (float)Math.max(0.12, 0.9 * Math.min(1.0, (c.sinkR - rH) / (1.5 * rH)));
         c.glow = c.sinkR < rH * 1.8;
         if (c.glow) {
            c.tint = -16256;
         }

         if (c.sinkR < rH * 1.02) {
            MechFx.Puff f = puff(c.pos, Vec3.ZERO, 0.4F, -0.02F, 6, 16760928, 0.9F);
            if (f != null) {
               f.glow = true;
            }

            return true;
         } else {
            return false;
         }
      } else {
         return true;
      }
   }

   public static void glowPuff(Vec3 pos, Vec3 vel, float size, float grow, int life, int rgb, float alpha) {
      MechFx.Puff p = puff(pos, vel, size, grow, life, rgb, alpha);
      if (p != null) {
         p.glow = true;
      }
   }

   public static void puffAt(Vec3 pos, Vec3 vel, float size, float grow, int life, int rgb, float alpha, boolean glow) {
      MechFx.Puff p = puff(pos, vel, size, grow, life, rgb, alpha);
      if (p != null) {
         p.glow = glow;
      }
   }

   public static void dustPuff(Vec3 pos, Vec3 vel, float size, float grow, int life, float alpha) {
      ClientLevel level = Minecraft.getInstance().level;
      if (level != null) {
         BlockPos below = BlockPos.containing(pos).below();
         puff(pos, vel, size, grow, life, dustColor(level, level.getBlockState(below), below), alpha);
      }
   }

   public static void waveAt(Vec3 c, float maxR, float life, float width, int rgb, boolean ground) {
      wave(c, maxR, life, width, rgb, ground);
   }

   public static void dustRingAt(Vec3 at, int count, double sMin, double sMax, float sizeMin, float sizeMax, int lifeMin, int lifeMax) {
      ClientLevel level = Minecraft.getInstance().level;
      if (level != null) {
         BlockPos below = BlockPos.containing(at).below();
         ring(at, dustColor(level, level.getBlockState(below), below), count, sMin, sMax, sizeMin, sizeMax, lifeMin, lifeMax);
      }
   }

   public static void groundChunks(Vec3 at, int count) {
      ClientLevel level = Minecraft.getInstance().level;
      if (level != null) {
         fakeChunks(level, at.add(0.0, 0.3, 0.0), level.getBlockState(BlockPos.containing(at).below()), count, 0.5, 1.4, 0.6, 1.4, null);
      }
   }

   public static void shoulderWaves(Entity p, int count) {
      if (p instanceof Player pl && ModAttachments.hasMech(pl)) {
         for (int i = 0; i < count; i++) {
            MechFx.Shoulder s = new MechFx.Shoulder();
            s.id = p.getId();
            s.delay = i * 4;
            SHOULDERS.add(s);
         }
      }
   }

   private static void tickShoulders() {
      Iterator it = SHOULDERS.iterator();

      while (it.hasNext()) {
         MechFx.Shoulder s = (MechFx.Shoulder)it.next();
         s.prevAge = s.age;
         if (++s.age > s.delay + 18.0F) {
            it.remove();
         }
      }
   }

   private static void submitShoulders(List<float[]> out, Vec3 cam, float partial) {
      Minecraft mc = Minecraft.getInstance();

      for (MechFx.Shoulder s : SHOULDERS) {
         float t = (Mth.lerp(partial, s.prevAge, s.age) - s.delay) / 18.0F;
         if (!(t < 0.0F) && !(t > 1.0F) && mc.level.getEntity(s.id) instanceof Player e && !e.isInvisible()) {
            double yaw = Math.toRadians(MechMotion.bodyYaw(e, partial));
            Vec3 f = new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
            Vec3 r = new Vec3(-Math.cos(yaw), 0.0, -Math.sin(yaw));
            Vec3 up = new Vec3(0.0, 1.0, 0.0);
            Vec3 base = e.getPosition(partial).subtract(cam);
            float ease = 1.0F - (1.0F - t) * (1.0F - t);
            float a = (float)Math.pow(1.0F - t, 1.4) * (0.85F + 0.15F * Mth.sin((s.age + s.id) * 2.7F));
            float radius = 0.35F + 1.9F * ease;

            for (int side = -1; side <= 1; side += 2) {
               Vec3 c = base.add(up.scale(2.05)).add(r.scale(0.94 * side)).subtract(f.scale(0.35 + 0.9 * ease));
               float rot = t * 2.4F * side;

               for (int i = 0; i < 24; i++) {
                  if (i % 4 != 3) {
                     double a0 = rot + (Math.PI * 2) * i / 24.0;
                     double a1 = rot + (Math.PI * 2) * (i + 0.8) / 24.0;
                     planeArc(out, c, r, up, radius - 0.07F - 0.08F * (1.0F - t), radius + 0.07F, a0, a1, scale(16721984, 0.9F * a));
                  }
               }

               planeArc(out, c, r, up, radius * 0.68F - 0.03F, radius * 0.68F + 0.03F, 0.0, Math.PI * 2, scale(16740480, 0.6F * a));

               for (int i = 0; i < 8; i++) {
                  double aa = -rot + (Math.PI * 2) * i / 8.0;
                  planeArc(out, c, r, up, radius + 0.12F, radius + 0.38F, aa - 0.04, aa + 0.04, scale(16728144, 0.8F * a));
               }

               planeArc(out, c, r, up, radius * 1.15F, radius * 1.15F + 0.02F, 0.0, Math.PI * 2, scale(16721984, 0.35F * a));
            }
         }
      }
   }

   private static void planeArc(List<float[]> out, Vec3 c, Vec3 u, Vec3 v, float r0, float r1, double a0, double a1, int rgb) {
      int seg = Math.max(1, (int)Math.ceil((a1 - a0) / (Math.PI / 20)));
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

   private static int dustColor(ClientLevel level, BlockState state, BlockPos pos) {
      int g = state.isAir() ? 13222580 : state.getMapColor(level, pos).col;
      return mix(13222580, g, 0.55F);
   }

   private static int mix(int a, int b, float k) {
      int r = Math.round((a >> 16 & 0xFF) * (1.0F - k) + (b >> 16 & 0xFF) * k);
      int g = Math.round((a >> 8 & 0xFF) * (1.0F - k) + (b >> 8 & 0xFF) * k);
      int bl = Math.round((a & 0xFF) * (1.0F - k) + (b & 0xFF) * k);
      return r << 16 | g << 8 | bl;
   }

   private static int shade(int rgb, float amount) {
      float k = 1.0F + (R.nextFloat() * 2.0F - 1.0F) * amount;
      return scale(rgb, k);
   }

   private static int scale(int rgb, float k) {
      int r = Mth.clamp(Math.round((rgb >> 16 & 0xFF) * k), 0, 255);
      int g = Mth.clamp(Math.round((rgb >> 8 & 0xFF) * k), 0, 255);
      int b = Mth.clamp(Math.round((rgb & 0xFF) * k), 0, 255);
      return r << 16 | g << 8 | b;
   }

   private static Vec3 rnd(double x, double y, double z) {
      return new Vec3((R.nextDouble() - 0.5) * 2.0 * x, (R.nextDouble() - 0.5) * 2.0 * y, (R.nextDouble() - 0.5) * 2.0 * z);
   }

   private static final class Bolt {
      Vec3[] pts;
      float age;
      float life;
   }

   private static final class Chunk {
      Vec3 pos;
      Vec3 prevPos;
      Vec3 vel;
      Vector3f axis;
      float angle;
      float prevAngle;
      float spin;
      float size;
      float age;
      float prevAge;
      float life;
      ResourceLocation texture;
      float u0;
      float v0;
      float u1;
      float v1;
      int tint;
      boolean glow;
      boolean lev;
      Vec3 levBase;
      double levH;
      float levDelay;
      float blue;
      BlockState levState;
      int orbitOwner = -1;
      int sinkOwner = -1;
      int magnetOwner = -1;
      double magA;
      double magR;
      double magY;
      double sinkR;
      double sinkA;
      double sinkY;
      double orbitR;
      double orbitH;
      double orbitA;
      double orbitSpeed;
      double orbitGround;
      boolean resting;
      int trail;
   }

   private static final class Crack {
      Vec3[] pts;
      float age;
      float prevAge;
      float life;
   }

   private static final class Footprint {
      Vec3 pos;
      double yaw;
      long born;
      double lift;
   }

   private static final class Puff {
      Vec3 pos;
      Vec3 prevPos;
      Vec3 vel;
      float size;
      float prevSize;
      float grow;
      float age;
      float prevAge;
      float life;
      float roll;
      float rollSpeed;
      float maxAlpha;
      int rgb;
      int variant;
      boolean glow;
   }

   private static final class Scorch {
      Vec3 c;
      float age;
      float prevAge;
   }

   private static final class Shoulder {
      int id;
      float age;
      float prevAge;
      float delay;
   }

   private static final class Streak {
      Vec3 from;
      Vec3 to;
      float age;
      float prevAge;
   }

   private static final class Wave {
      Vec3 c;
      float age;
      float prevAge;
      float life;
      float maxR;
      float width;
      int rgb;
      boolean ground;
      float dirAngle;
      float arc;
   }
}
