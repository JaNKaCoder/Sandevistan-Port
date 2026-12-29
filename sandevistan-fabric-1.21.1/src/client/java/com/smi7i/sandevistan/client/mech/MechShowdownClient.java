package com.smi7i.sandevistan.client.mech;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.ModSounds;
import com.smi7i.sandevistan.client.AfterimagePalette;
import com.smi7i.sandevistan.client.AfterimageRenderState;
import com.smi7i.sandevistan.client.GlowRender;
import com.smi7i.sandevistan.client.SandevistanConfig;
import com.smi7i.sandevistan.client.HoloUi;
import com.smi7i.sandevistan.client.SandevistanAfterimages;
import com.smi7i.sandevistan.client.SandevistanSounds;
import com.smi7i.sandevistan.mech.ShowdownClonesPayload;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import com.smi7i.sandevistan.shim.LevelRenderEvents;
import com.smi7i.sandevistan.shim.LevelRenderEvents.CollectSubmits;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import com.smi7i.sandevistan.shim.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import com.smi7i.sandevistan.shim.SubmitNodeCollector;
import com.smi7i.sandevistan.shim.RenderTypes;
import com.smi7i.sandevistan.shim.CameraRenderState;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.resources.ResourceLocation;
import com.smi7i.sandevistan.shim.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.Util;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.entity.EquipmentSlot;
import java.util.UUID;

public final class MechShowdownClient {
   private static final int FACE_END = 50;
   private static final int BLACK1_END = 70;
   private static final int MOON_END = 170;
   private static final int DARK_RED_END = 180;
   private static final int BLACK2_END = 210;
   private static final int RED_END = 220;
   private static final int SHAKE_END = 250;
   private static final int SCREAM_END = 260;
   private static final int CLONES_END = 280;
   private static final int BLACK3_END = 290;
   private static final float LETTERBOX = 0.09F;
   private static final double HOVER = 1.0;
   private static final double CAM_BACK = 5.0;
   private static final double CAM_UP = 2.5;
   public static final float RUN_FOV_BOOST = 0.0F;
   private static final int CLONE_LAG = 5;
   private static final double CLONE_SIDE = 2.2;
   public static final ResourceLocation PARTNER_SKIN = ResourceLocation.fromNamespaceAndPath("sandevistan", "textures/entity/showdown_partner.png");
   private static long started;
   private static float lastShowdownAge = -1.0F;
   private static CameraType previousCamera;
   private static boolean cameraForced;
   private static final Map<Integer, ArrayDeque<Vec3>> TRAIL = new HashMap<>();
   private static final Random R = new Random();
   private static final int SHOWDOWN_GREEN = 0x4CFFB0;
   private static boolean diedInShowdown;
   private static long genericStarted;
   private static final Map<Integer, double[][]> CLONES = new HashMap<>();
   private static final Map<Long, Vec3> CLONE_TRAIL_LAST = new HashMap<>();
   private static final Map<Long, Integer> CLONE_TRAIL_STEP = new HashMap<>();
   private static final Map<Long, CloneView> CLONE_VIEWS = new HashMap<>();
   public static boolean lastDeathShowdown = true;
   private static Vec3 stage;
   private static final double STAGE_Y = 1000.0;
   private static final int FULL_BRIGHT = 15728880;
   private static final int GROUND_R = 72;
   private static final float LEAN = 20.0F;
   private static final double BACKDROP = 40.0;
   private static final double SKY = 46.0;
   private static final double BOX = 52.0;
   private static final float SKY_K = 0.30666667F;
   private static final float FL = 0.2857143F;
   private static final double MOON_CURVE = 70.0;
   private static int[][] heights;
   private static BlockState[][] blocks;
   private static final int EARTH_SIZE = 512;
   private static final int MOON_W = 512;
   private static final int MOON_H = 128;
   private static ResourceLocation earthTex;
   private static ResourceLocation moonTex;
   private static final int VIEW_W = 1280;
   private static final int VIEW_H = 720;
   private static ResourceLocation earthViewTex;
   private static ResourceLocation softDotTex;
   private static ResourceLocation starSpikesTex;
   private static ResourceLocation softRingTex;
   private static ResourceLocation nebulaTex;
   private static ResourceLocation milkyTex;
   private static ResourceLocation regolithTex;
   private static boolean stageSitting;
   private static StageFigure STAGE_PILOT;
   private static StageFigure STAGE_PARTNER;

   /** True while the showdown stage renders the two seated figures; drives the sit pose. */
   public static boolean stageSittingActive() {
      return stageSitting;
   }

   private MechShowdownClient() {
   }

   public static boolean customDeathScreen() {
      return diedInShowdown;
   }

   private static void tickCloneTrails(Minecraft mc, Player p) {
      double[][] st = CLONES.get(p.getId());
      if (st == null || !(p instanceof AbstractClientPlayer acp) || st[1].length < 8) {
         return;
      }

      long keyBase = (long)p.getId() * 4L;

      for (int i = 0; i < 2; i++) {
         int o = i * 4;
         Vec3 pos = new Vec3(st[1][o], st[1][o + 1], st[1][o + 2]);
         float yaw = (float)st[1][o + 3];
         long key = keyBase + i;
         Vec3 last = CLONE_TRAIL_LAST.get(key);
         if (last == null || pos.distanceToSqr(last) >= 0.65 * 0.65) {
            CLONE_TRAIL_LAST.put(key, pos);
            int step = CLONE_TRAIL_STEP.merge(key, 1, Integer::sum) - 1;
            // Same palette snapshot sequence as the player's own Sandevistan afterimages:
            // consecutive trail copies advance the palette index by one, producing the exact
            // same rainbow trail (and using the same real mech/skin textures) as the pilot.
            AfterimageRenderState state = cloneRenderState(mc, acp, pos, yaw, 1.0F, 1.0F);
            state.index = i * 4 + step;
            state.ownerEntityId = -10000 - p.getId() * 4 - i;
            SandevistanAfterimages.addExternal(state);
         }
      }
   }

   /**
    * Builds a cyber-skeleton clone state. The exoskeleton pose is captured unconditionally (not
    * gated on the player's attachment) and re-oriented to the clone's facing direction; the bright
    * silhouette texture keeps the suit readable instead of letting only the pilot show.
    */
   private static AfterimageRenderState cloneRenderState(Minecraft mc, AbstractClientPlayer source, Vec3 pos,
                                                         float yaw, float partial, float scale) {
      AfterimageRenderState state = SandevistanAfterimages.snapshot(mc, source, false);
      MechWornRenderer.GhostPose pose = MechWornRenderer.captureGhost(source, partial);
      state.mechGhost = new MechWornRenderer.GhostPose(pose.pose(), pose.climb(), yaw);
      applyClonePose(state, yaw);
      state.x = pos.x;
      state.y = pos.y;
      state.z = pos.z;
      state.scale = scale;
      state.david = true;
      state.psychosis = false;
      state.forcedRgb = -1;
      state.headOnly = false;
      state.solid = false;
      return state;
   }

   private static void clearCloneTrail(Player p) {
      long keyBase = (long)p.getId() * 4L;
      CLONE_TRAIL_LAST.remove(keyBase);
      CLONE_TRAIL_LAST.remove(keyBase + 1L);
      CLONE_TRAIL_STEP.remove(keyBase);
      CLONE_TRAIL_STEP.remove(keyBase + 1L);
      CLONE_VIEWS.remove(keyBase);
      CLONE_VIEWS.remove(keyBase + 1L);
   }

   private static final class CloneView {
      double x;
      double y;
      double z;
      float yaw;
      long nanos;

      CloneView(double x, double y, double z, float yaw, long nanos) {
         this.x = x;
         this.y = y;
         this.z = z;
         this.yaw = yaw;
         this.nanos = nanos;
      }
   }

   private static void applyClonePose(AfterimageRenderState state, float yaw) {
      state.yRot = yaw;
      state.yRotO = yaw;
      state.bodyRot = yaw;
      state.bodyRotO = yaw;
      state.headRot = yaw;
      state.headRotO = yaw;
      state.xRot = 0.0F;
      state.xRotO = 0.0F;
      state.swinging = false;
      state.swingTime = 0;
      state.attackAnim = 0.0F;
      state.oAttackAnim = 0.0F;
      state.scale = 1.0F;
   }

   public static void init() {
      ClientPlayNetworking.registerGlobalReceiver(ShowdownClonesPayload.TYPE, (payload, context) -> {
         double[][] st = CLONES.get(payload.playerId());
         double[] prev = st != null ? st[1] : payload.data();
         CLONES.put(payload.playerId(), new double[][]{prev, payload.data()});
      });
      ClientTickEvents.START_CLIENT_TICK.register(MechShowdownClient::tick);
      LevelRenderEvents.COLLECT_SUBMITS.register((CollectSubmits)context -> {
         if (hasStage()) {
            float partial = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
            submitStage(context.submitNodeCollector(), context.levelState().cameraRenderState, partial);
         }
      });
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(h, c) -> {
         started = 0L;
         lastShowdownAge = -1.0F;
         TRAIL.clear();
         CLONES.clear();
         CLONE_TRAIL_LAST.clear();
         CLONE_TRAIL_STEP.clear();
         CLONE_VIEWS.clear();
      });
   }

   public static float age(Player p, float partial) {
      if (p == null) {
         return -1.0F;
      }

      long s = (Long)p.getAttachedOrElse(ModAttachments.MECH_SHOWDOWN_START, 0L);
      if (s <= 0L) {
         return -1.0F;
      }

      float a = (float)(p.level().getGameTime() - s) + partial;
      return a < 725.0F ? a : -1.0F;
   }

   public static boolean hideHud() {
      Player p = Minecraft.getInstance().player;
      return age(p, 0.0F) >= 0.0F || genericDeath(p, 0.0F) >= 0.0F;
   }

   public static float genericDeath(Player p, float partial) {
      if (p == null) {
         return -1.0F;
      }

      long s = (Long)p.getAttachedOrElse(ModAttachments.MECH_DEATH_START, 0L);
      return s > 0L ? (float)(p.level().getGameTime() - s) + partial : -1.0F;
   }

   public static boolean locked() {
      float a = age(Minecraft.getInstance().player, 0.0F);
      return a >= 0.0F && a < 300.0F || a >= 600.0F || genericDeath(Minecraft.getInstance().player, 0.0F) >= 0.0F;
   }

   public static boolean running(Player p) {
      float a = age(p, 0.0F);
      return a >= 300.0F && a < 600.0F;
   }

   public static float deathTime(Player p, float partial) {
      if (p == null) {
         return -1.0F;
      }

      float g = genericDeath(p, partial);
      if (g >= 0.0F) {
         return g / 20.0F;
      }

      long s = (Long)p.getAttachedOrElse(ModAttachments.MECH_SHOWDOWN_START, 0L);
      if (s <= 0L) {
         return -1.0F;
      }

      float a = (float)(p.level().getGameTime() - s) + partial;
      return a >= 600.0F ? (a - 600.0F) / 20.0F : -1.0F;
   }

   public static float silence() {
      return locked() ? 1.0F : 0.0F;
   }

   private static void tick(Minecraft mc) {
      LocalPlayer player = mc.player;
      if (player != null && mc.level != null) {
         for (Player p : mc.level.players()) {
            if (running(p)) {
               tickCloneTrails(mc, p);
            } else {
               clearCloneTrail(p);
            }
         }

         if (age(player, 0.0F) >= 600.0F) {
            diedInShowdown = true;
            lastDeathShowdown = true;
         }

         long gs = (Long)player.getAttachedOrElse(ModAttachments.MECH_DEATH_START, 0L);
         if (gs > 0L) {
            diedInShowdown = true;
            lastDeathShowdown = false;
            if (gs != genericStarted) {
               genericStarted = gs;
               SandevistanSounds.play(mc, ModSounds.MECH_HOLLOW, 0.8F);
               SandevistanSounds.play(mc, ModSounds.MECH_FLATLINE, 0.55F);
            }
         }

         if (diedInShowdown && mc.screen instanceof DeathScreen) {
            mc.setScreen(new ShowdownDeathScreen());
            diedInShowdown = false;
         } else if (diedInShowdown && player.isAlive() && age(player, 0.0F) < 0.0F && gs <= 0L) {
            diedInShowdown = false;
            if (mc.screen instanceof ShowdownDeathScreen) {
               mc.setScreen(null);
            }
         }

         long s = (Long)player.getAttachedOrElse(ModAttachments.MECH_SHOWDOWN_START, 0L);
         float a = age(player, 0.0F);
         float previousAge = lastShowdownAge;
         lastShowdownAge = s > 0L && a >= 0.0F ? a : -1.0F;
         if (s > 0L && s != started && a >= 0.0F) {
            started = s;
            stage = null;
            mc.getSoundManager().stop();
            if (a < 300.0F) {
               // Resume the cutscene track at the current scene position after rejoining.
               SandevistanSounds.play(mc, ModSounds.MECH_SHOWDOWN, 1.0F, a / 20.0);
            } else if (a < 600.0F) {
               SandevistanSounds.play(mc, ModSounds.MECH_SHOWDOWN_SONG, 1.0F, (a - 300.0F) / 20.0);
            } else {
               SandevistanSounds.play(mc, ModSounds.MECH_HOLLOW, 0.8F);
               SandevistanSounds.play(mc, ModSounds.MECH_FLATLINE, 0.55F);
            }
            if (a < 2.0F) {
               MechFx.shoulderWaves(player, 5);
            }
         }

         if (s > 0L && previousAge >= 0.0F && previousAge < 300.0F && a >= 300.0F && a < 305.0F) {
            SandevistanSounds.play(mc, ModSounds.MECH_SHOWDOWN_SONG, 1.0F);
         }

         if (s > 0L && previousAge >= 0.0F && previousAge < 600.0F && a >= 600.0F && a < 605.0F) {
            SandevistanSounds.play(mc, ModSounds.MECH_HOLLOW, 0.8F);
            SandevistanSounds.play(mc, ModSounds.MECH_FLATLINE, 0.55F);
         }

         boolean cinematic = a >= 0.0F && a < 300.0F || a >= 600.0F || gs > 0L;
         if (cinematic && !cameraForced) {
            previousCamera = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            cameraForced = true;
         } else if (!cinematic && cameraForced) {
            if (previousCamera != null) {
               mc.options.setCameraType(previousCamera);
            }

            cameraForced = false;
         }
      }
   }

   private static void hover(Minecraft mc) {
      LocalPlayer p = mc.player;
      double ground = Double.NaN;
      MutableBlockPos pos = new MutableBlockPos();

      for (int dy = 0; dy < 8; dy++) {
         pos.set(p.getX(), p.getY() + 0.5 - dy, p.getZ());
         BlockState st = mc.level.getBlockState(pos);
         VoxelShape shape = st.getCollisionShape(mc.level, pos);
         if (!shape.isEmpty()) {
            ground = pos.getY() + shape.max(Axis.Y);
            break;
         }
      }

      double target = Double.isNaN(ground) ? p.getY() - 0.4 : ground + 1.0 + 0.08 * Math.sin(p.tickCount * 0.35);
      Vec3 v = p.getDeltaMovement();
      p.setDeltaMovement(v.x, Mth.clamp((target - p.getY()) * 0.45, -0.7, 0.7), v.z);
      p.fallDistance = 0.0F;
   }

   private static Vec3 clonePos(Player p, int i, float partial) {
      double[][] st = CLONES.get(p.getId());
      if (st != null && st[1].length >= (i + 1) * 4) {
         double[] a = st[0].length >= (i + 1) * 4 ? st[0] : st[1];
         double[] b = st[1];
         int o = i * 4;
         return new Vec3(Mth.lerp(partial, a[o], b[o]), Mth.lerp(partial, a[o + 1], b[o + 1]), Mth.lerp(partial, a[o + 2], b[o + 2]));
      } else {
         return null;
      }
   }

   private static float cloneYaw(Player p, int i, float partial) {
      double[][] st = CLONES.get(p.getId());
      if (st != null && st[1].length >= (i + 1) * 4) {
         double[] a = st[0].length >= (i + 1) * 4 ? st[0] : st[1];
         return Mth.rotLerp(partial, (float)a[i * 4 + 3], (float)st[1][i * 4 + 3]);
      } else {
         return p.getYRot();
      }
   }

   /**
    * Per-frame showdown ghosts. During the scream the local player is multiplied into a green
    * afterimage collage; during the run the two server-driven David clones are rendered in green
    * (their trails are fed into the normal afterimage queue by {@link #tickCloneTrails}).
    */
   public static boolean renderGhosts(Minecraft mc, MultiBufferSource buffers, Vec3 camPos, float partial) {
      if (mc.level == null || mc.player == null) {
         return false;
      }
      boolean drew = false;
      for (Player p : mc.level.players()) {
         float a = age(p, partial);
         if (a < 0.0F || !(p instanceof AbstractClientPlayer acp)) {
            continue;
         }

         if (p == mc.player && a >= 260.0F && a < 290.0F) {
            drew |= renderScreamAfterimages(mc, acp, buffers, camPos, partial, a);
         }

         if (a >= 300.0F && a < 600.0F && CLONES.containsKey(p.getId())) {
            for (int i = 0; i < 2; i++) {
               Vec3 targetPos = clonePos(p, i, partial);
               if (targetPos == null) {
                  continue;
               }

               float targetYaw = cloneYaw(p, i, partial);
               // Smooth the per-tick network snapshots over render frames: raw 20 Hz payloads
               // with slight arrival jitter made solid clones vibrate while moving/kicked.
               long key = (long)p.getId() * 4L + i;
               long now = System.nanoTime();
               CloneView view = CLONE_VIEWS.get(key);
               if (view == null) {
                  view = new CloneView(targetPos.x, targetPos.y, targetPos.z, targetYaw, now);
                  CLONE_VIEWS.put(key, view);
               } else {
                  double dt = Mth.clamp((now - view.nanos) / 1.0E9, 0.0, 0.05);
                  view.nanos = now;
                  double dx = targetPos.x - view.x;
                  double dy = targetPos.y - view.y;
                  double dz = targetPos.z - view.z;
                  if (dx * dx + dy * dy + dz * dz > 36.0) {
                     view.x = targetPos.x;
                     view.y = targetPos.y;
                     view.z = targetPos.z;
                     view.yaw = targetYaw;
                  } else {
                     float k = dt <= 0.0 ? 1.0F : (float)(1.0 - Math.exp(-dt * 28.0));
                     view.x += dx * k;
                     view.y += dy * k;
                     view.z += dz * k;
                     view.yaw = Mth.rotLerp(k, view.yaw, targetYaw);
                  }
               }
               Vec3 cp = new Vec3(view.x, view.y, view.z);
               float yaw = view.yaw;
               // Exact solid copy of the pilot (normal player model + exoskeleton, no tint).
               AfterimageRenderState g = cloneRenderState(mc, acp, cp, yaw, partial, 1.0F);
               g.ownerEntityId = -10000 - p.getId() * 4 - i;
               g.solid = true;
               SandevistanAfterimages.renderGhostState(mc, buffers, camPos, g, partial, -1);
               drew = true;
            }
         }
      }
      return drew;
   }

   /**
    * Cyberpsychosis scream visualization: floating rainbow afterimages of the pilot's screaming
    * head radiate outwards in four directions (right, left, up, down). They expand from the face
    * as the scream begins and fade with the beat.
    */
   private static boolean renderScreamAfterimages(
      Minecraft mc, AbstractClientPlayer p, MultiBufferSource buffers, Vec3 camPos, float partial, float a
   ) {
      // Only start when the scream/Sandevistan activation beat begins (a == 260).
      float fade = Mth.clamp((a - 260.0F) / 2.0F, 0.0F, 1.0F) * Mth.clamp((286.0F - a) / 9.0F, 0.0F, 1.0F);
      if (fade <= 0.01F) {
         return false;
      }

      // Anchor the collage on the cutscene camera target (the screaming pilot's head).
      Vec3 focus = p.getEyePosition(partial).add(0.0, -0.05, 0.0);
      Vec3 toFocus = focus.subtract(camPos);
      double distance = toFocus.length();
      if (distance < 0.1) {
         return false;
      }

      Vec3 fwd = toFocus.scale(1.0 / distance);
      Vec3 right = fwd.cross(new Vec3(0.0, 1.0, 0.0));
      if (right.lengthSqr() < 1.0E-5) {
         right = new Vec3(1.0, 0.0, 0.0);
      }
      right = right.normalize();
      Vec3 up = right.cross(fwd).normalize();

      AfterimagePalette palette = SandevistanConfig.get().effectiveAfterimagePalette();
      float startAlpha = palette == AfterimagePalette.ORIGINAL
         ? SandevistanAfterimages.START_ALPHA : SandevistanAfterimages.CURATED_ALPHA;
      AfterimageRenderState base = SandevistanAfterimages.snapshot(mc, p, false);
      base.mechGhost = null;
      base.headOnly = true;
      base.david = true;
      base.psychosis = false;
      base.solid = false;
      base.forcedRgb = -1;
      base.ownerEntityId = -20000 - p.getId();

      long ms = Util.getMillis();
      float screamAge = a - 260.0F;
      double[][] dirs = new double[][]{{1.0, 0.0}, {-1.0, 0.0}, {0.0, 1.0}, {0.0, -1.0}};
      // Head centre height of the standalone player model (0.9375 * (1.501 + 0.25)).
      double headCentre = 1.6416D;
      int lanes = 12;

      // Continuous outward streams: each lane cycles from the head to the edge of the view and
      // fades at both ends, so the echoes visibly flow away in all four directions. Twelve lanes
      // per direction give roughly three times the density of the previous four-lane version.
      for (int d = 0; d < 4; d++) {
         for (int lane = 0; lane < lanes; lane++) {
            float phase = (screamAge * 0.07F + lane / (float)lanes + d * 0.13F) % 1.0F;
            float alphaIn = Mth.clamp(phase / 0.12F, 0.0F, 1.0F);
            float alphaOut = Mth.clamp((1.0F - phase) / 0.38F, 0.0F, 1.0F);
            float alpha = startAlpha * 0.55F * alphaIn * alphaOut * fade;
            if (alpha <= 0.01F) {
               continue;
            }

            float spread = 0.20F + phase * 0.78F;
            float scale = 1.08F + phase * 0.34F;
            // Straight radial flight along each of the four directions (no wave/splay wobble).
            double off = spread * distance;
            double sx = dirs[d][0] * off;
            double sy = dirs[d][1] * off;

            // Keep the echoes a little in front of the chest so the lower stream stays visible.
            double behind = -(0.08 + phase * 0.16);
            Vec3 at = focus.add(right.scale(sx)).add(up.scale(sy)).add(fwd.scale(behind));
            float yaw = (float)Math.toDegrees(Math.atan2(at.x - camPos.x, camPos.z - at.z));
            applyClonePose(base, yaw);
            base.xRot = -35.0F;
            base.xRotO = -35.0F;
            base.headRot = yaw;
            base.headRotO = yaw;
            base.scale = scale;
            base.x = at.x;
            base.y = at.y - headCentre * scale;
            base.z = at.z;
            base.tickCount = p.tickCount;
            base.index = d * lanes + lane;
            float flicker = 0.88F + 0.12F * Mth.sin(ms * 0.02F + d * 2.3F + lane * 0.6F);
            int rgb = palette.rgbFor(base);
            SandevistanAfterimages.renderGhostState(mc, buffers, camPos, base, partial, ARGB.color(alpha * flicker, rgb));
         }
      }

      return true;
   }


   public static double[] runCamera(float partial) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && !(deathTime(mc.player, partial) < 0.0F)) {
         Vec3 p = mc.player.getPosition(partial);
         float yaw = mc.player.getViewYRot(partial);
         float death = deathTime(mc.player, partial);
         if (death >= 0.0F) {
            double[] shot = deathShot(mc, p, death, partial);
            if (shot != null) {
               return shot;
            }
         }

         if (death >= 0.0F) {
            yaw += 25.0F + 40.0F * Math.min(1.0F, death / 3.5F);
         }

         Vec3 back = Vec3.directionFromRotation(0.0F, yaw).scale(-5.0 * (death >= 0.0F ? 0.85 : 1.0));
         Vec3 target = p.add(0.0, death >= 0.0F ? 0.9 : 1.4, 0.0);
         Vec3 cam = p.add(back).add(0.0, death >= 0.0F ? 1.375 : 2.5, 0.0);
         BlockHitResult hit = mc.level.clip(new ClipContext(target, cam, Block.VISUAL, Fluid.NONE, mc.player));
         if (hit.getType() != Type.MISS) {
            cam = hit.getLocation().add(target.subtract(hit.getLocation()).normalize().scale(0.3));
         }

         Vec3 d = target.subtract(cam);
         double cy = Math.toDegrees(Math.atan2(-d.x, d.z));
         double cp = -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
         return new double[]{cam.x, cam.y, cam.z, cy, cp};
      } else {
         return null;
      }
   }

   private static double[] deathShot(Minecraft mc, Vec3 p, float t, float partial) {
      double yawB = Math.toRadians(MechMotion.bodyYaw(mc.player, partial));
      Vec3 f = new Vec3(-Math.sin(yawB), 0.0, Math.cos(yawB));
      Vec3 side = new Vec3(-Math.cos(yawB), 0.0, -Math.sin(yawB));
      Vec3 cam;
      Vec3 target;
      if (t < 1.5F) {
         float k = t / 1.5F;
         Vec3 head = p.add(0.0, 2.55, 0.0);
         double dist = 2.5 - 0.6 * k;
         cam = head.add(f.scale(dist)).add(side.scale(0.55)).add(0.0, -0.45 + 0.03 * Math.sin(t * 40.0F) * (1.0F - k), 0.0);
         target = head.add(0.0, -0.1, 0.0);
      } else if (t < 3.9F) {
         float k = (t - 1.5F) / 2.4F;
         double a = Math.toRadians(-10.0F + 22.0F * k);
         Vec3 dir = f.scale(Math.cos(a)).add(side.scale(Math.sin(a) + 0.75)).normalize();
         cam = p.add(dir.scale(6.4 - 0.6 * k)).add(0.0, 0.35, 0.0);
         target = p.add(0.0, 1.5 - 0.4 * k, 0.0);
      } else {
         float k = smooth01((t - 3.9F) / 3.0F);
         Vec3 dir = f.scale(-0.45).add(side.scale(-0.9)).normalize();
         cam = p.add(dir.scale(4.5 + 4.0 * k)).add(0.0, 1.4 + 4.6 * k, 0.0);
         target = p.add(0.0, 1.0, 0.0);
      }

      BlockHitResult hit = mc.level.clip(new ClipContext(target, cam, Block.VISUAL, Fluid.NONE, mc.player));
      if (hit.getType() != Type.MISS) {
         cam = hit.getLocation().add(target.subtract(hit.getLocation()).normalize().scale(0.3));
      }

      Vec3 d = target.subtract(cam);
      double cy = Math.toDegrees(Math.atan2(-d.x, d.z));
      double cp = -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
      return new double[]{cam.x, cam.y, cam.z, cy, cp};
   }

   private static float smooth01(float x) {
      x = Math.max(0.0F, Math.min(1.0F, x));
      return x * x * (3.0F - 2.0F * x);
   }

   private static void deathOverlay(GuiGraphicsExtractor g, Minecraft mc, int w, int h, float a) {
      float t = (a - 600.0F) / 20.0F;
      float k = (a - 600.0F) / 125.0F;
      vignette(g, w, h, 0.45F + 0.45F * k);
      if (t < 3.2F) {
         g.fill(0, 0, w, h, ARGB.color(0.18F * MechWornLayer.deathGlow(t) * (1.0F - t / 3.2F), 10485776));
      }

      int x0 = w / 2 - 110;
      int x1 = w / 2 + 110;
      int y0 = h - Math.round(h * 0.09F) - 34;
      float alpha = Math.min(1.0F, t / 0.4F) * (1.0F - Mth.clamp((t - 5.2F) / 0.8F, 0.0F, 1.0F));
      int col = t < 3.6F ? 3800938 : 16724040;
      float head = t * 70.0F % (x1 - x0);

      for (int x = x0; x < x1; x++) {
         float px = x - x0;
         float age = (head - px + (x1 - x0)) % (x1 - x0);
         float tt = t - age / 70.0F;
         if (!(tt < 0.0F)) {
            int y = y0;
            float beatGap = 0.7F + tt * 0.35F;
            float ph = tt % beatGap;
            if (tt < 3.6F && ph < 0.12F) {
               float amp = 14.0F * (1.0F - tt / 4.0F);
               y -= Math.round(amp * Mth.sin(ph / 0.12F * (float) Math.PI * 2.0F) * (ph < 0.06F ? 1.0F : -0.4F));
            }

            float fade = 1.0F - age / (x1 - x0);
            g.fill(x, y, x + 1, y + 1, ARGB.color(alpha * fade, col));
            if (age < 2.0F) {
               g.fill(x - 1, y - 1, x + 2, y + 2, ARGB.color(alpha, 16777215));
            }
         }
      }

      String label = t < 3.6F ? "ПУЛЬС ПИЛОТА" : "СИГНАЛ ПИЛОТА ПОТЕРЯН";
      float lf = t < 3.6F ? 0.7F : 0.6F + 0.4F * Mth.sin(t * 9.0F);
      HoloUi.centeredText(g, mc.font, label, w / 2, y0 - 26, col, alpha * lf);
      g.fill(0, 0, w, h, ARGB.color(Mth.clamp((t - 4.8F) / 1.2F, 0.0F, 1.0F), 0));
   }

   public static void render(GuiGraphicsExtractor g, float partial) {
      Minecraft mc = Minecraft.getInstance();
      float a = age(mc.player, partial);
      int w = mc.getWindow().getGuiScaledWidth();
      int h = mc.getWindow().getGuiScaledHeight();
      float dying = deathTime(mc.player, partial);
      if (!(dying >= 0.0F) || !(a < 0.0F) && !(a >= 600.0F)) {
         if (a < 0.0F && diedInShowdown && mc.player != null && mc.player.isDeadOrDying()) {
            g.fill(0, 0, w, h, -16777216);
         } else if (!(a < 0.0F)) {
            if (a < 300.0F) {
               cutscene(g, mc, partial, a, w, h);
            } else if (a < 600.0F) {
               speedLines(g, w, h, a, 1.0F);
            } else {
               deathOverlay(g, mc, w, h, a);
            }

            int bar = Math.round(h * 0.09F);
            g.fill(0, 0, w, bar, -16777216);
            g.fill(0, h - bar, w, h, -16777216);
         }
      } else {
         deathOverlay(g, mc, w, h, 600.0F + dying * 20.0F);
         int bar = Math.round(h * 0.09F);
         g.fill(0, 0, w, bar, -16777216);
         g.fill(0, h - bar, w, h, -16777216);
      }
   }

   private static void cutscene(GuiGraphicsExtractor g, Minecraft mc, float partial, float a, int w, int h) {
      long ms = Util.getMillis();
      if (a < 50.0F) {
         g.fill(0, 0, w, h, ARGB.color(0.3F, 529462));
         vignette(g, w, h, 0.7F);
         if (a > 38.0F) {
            dataGlitch(g, mc, w, h, ms, (a - 38.0F) / 12.0F);
         }

         fadeFromBlack(g, w, h, a / 6.0F);
      } else if (a < 70.0F) {
         g.fill(0, 0, w, h, -16777216);
         earthView();
         milkyWay();
         nebula();
         regolith();
         softDot();
         starSpikes();
         softRing();
      } else if (a < 170.0F) {
         vignette(g, w, h, 0.55F);
         Random grain = new Random(ms / 42L);

         for (int i = 0; i < 700; i++) {
            int gx = grain.nextInt(w);
            int gy = grain.nextInt(h);
            g.fill(gx, gy, gx + 1, gy + 1, ARGB.color(0.05F + grain.nextFloat() * 0.07F, grain.nextBoolean() ? 16777215 : 0));
         }

         if (a > 140.0F && a < 150.0F) {
            dataGlitch(g, mc, w, h, ms, 1.0F);
         }

         fadeFromBlack(g, w, h, (a - 70.0F) / 16.0F);
         float out = (a - 166.0F) / 4.0F;
         if (out > 0.0F) {
            g.fill(0, 0, w, h, ARGB.color(Mth.clamp(out, 0.0F, 1.0F), 0));
         }
      } else if (a < 180.0F) {
         g.fill(0, 0, w, h, ARGB.color(0.75F, 3801088));
         tearBars(g, w, h, ms, 16724000, 0.5F);
      } else if (a < 210.0F) {
         g.fill(0, 0, w, h, -16777216);
      } else if (a < 220.0F) {
         g.fill(0, 0, w, h, -2095096);
         tearBars(g, w, h, ms, 16736320, 0.6F);
      } else if (a < 250.0F) {
         float k = (a - 220.0F) / 30.0F;
         g.fill(0, 0, w, h, ARGB.color(0.5F * (1.0F - k), 12582912));
         vignette(g, w, h, 0.75F);
      } else if (a < 260.0F) {
         float scream = Mth.clamp((a - 246.0F) / 12.0F, 0.0F, 1.0F);
         g.fill(0, 0, w, h, ARGB.color(0.16F * scream, 0x16D98A));
         vignette(g, w, h, 0.42F);
         tearBars(g, w, h, ms, 16777215, 0.08F);
      } else if (a < 280.0F) {
         float k = Mth.clamp((280.0F - a) / 16.0F, 0.0F, 1.0F);
         g.fill(0, 0, w, h, ARGB.color(0.10F + 0.10F * k, 0x16D98A));
         vignette(g, w, h, 0.38F);
      } else if (a < 290.0F) {
         g.fill(0, 0, w, h, ARGB.color(0.35F, 0x04120B));
         vignette(g, w, h, 0.5F);
      } else {
         float k = (a - 290.0F) / 10.0F;
         g.fill(0, 0, w, h, ARGB.color(0.55F * (1.0F - k), 0));
         speedLines(g, w, h, a, k);
      }
   }

   public static double[] cutsceneCamera(float partial) {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer p = mc.player;
      float a = age(p, partial);
      if (a < 0.0F || a >= 300.0F) {
         return null;
      }

      if (a >= 70.0F && a < 170.0F) {
         Vec3 o = stageOrigin(p);
         float k = (a - 70.0F) / 100.0F;
         Vec3 cam = o.add(0.15, 0.85, 3.9 - 0.5 * k);
         return new double[]{cam.x, cam.y, cam.z, 180.0, -9.0 + 1.5 * k};
      }

      Vec3 eye = p.getEyePosition(partial);
      float yaw = p.getYRot();
      float shake = 0.0F;
      float zoom;
      if (a < 50.0F) {
         zoom = 1.0F + 0.15F * (a / 50.0F);
      } else if (a < 250.0F) {
         zoom = 1.25F;
         shake = 0.06F;
      } else if (a < 260.0F) {
         zoom = 1.7F;
         shake = 0.1F;
      } else {
         zoom = 1.08F;
      }

      double dist = 2.1 / zoom;
      Vec3 fwd = Vec3.directionFromRotation(0.0F, yaw);
      Vec3 cam = eye.add(fwd.scale(dist)).add(0.0, -0.35 / zoom, 0.0);
      if (shake > 0.0F) {
         cam = cam.add((R.nextDouble() - 0.5) * shake, (R.nextDouble() - 0.5) * shake, (R.nextDouble() - 0.5) * shake);
      }

      Vec3 d = eye.add(0.0, -0.05, 0.0).subtract(cam);
      double cy = Math.toDegrees(Math.atan2(-d.x, d.z));
      double cp = -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
      return new double[]{cam.x, cam.y, cam.z, cy, cp};
   }

   public static Float cutsceneFov() {
      Minecraft mc = Minecraft.getInstance();
      float a = age(mc.player, 0.0F);
      return !(a < 0.0F) && !(a >= 300.0F) ? a >= 70.0F && a < 170.0F ? 72.0F : 48.0F : null;
   }

   private static Vec3 stageOrigin(Player p) {
      if (stage == null) {
         stage = new Vec3(Math.floor(p.getX()) + 0.5, 1000.0, Math.floor(p.getZ()) + 0.5);
      }

      return stage;
   }

   public static boolean hasStage() {
      Minecraft mc = Minecraft.getInstance();
      float a = age(mc.player, 0.0F);
      return a >= 68.0F && a < 172.0F || a >= 260.0F && a < 281.0F;
   }

   private static void submitBurst(SubmitNodeCollector collector, CameraRenderState camera, float partial, float a) {
      Minecraft mc = Minecraft.getInstance();
      Vec3 head = mc.player.getEyePosition(partial).subtract(camera.pos);
      float k = Mth.clamp((a - 260.0F) / 20.0F, 0.0F, 1.0F);
      List<float[]> q = new ArrayList<>();
      Random r = new Random(9L);

      for (int i = 0; i < 70; i++) {
         Vec3 dir = new Vec3(r.nextGaussian(), r.nextGaussian() * 0.8, r.nextGaussian()).normalize();
         float delay = r.nextFloat() * 0.35F;
         float t = Mth.clamp((k - delay) / 0.55F, 0.0F, 1.0F);
         if (!(t <= 0.0F)) {
            double start = 0.25 + 3.5 * t * t;
            double len = 0.6 + 2.2 * (1.0F - t) * (0.5 + r.nextDouble());
            float fade = 1.0F - t;
            int rgb = Mth.hsvToRgb((0.3F + i * 0.07F) % 1.0F, 0.85F, 1.0F);
            Vec3 a0 = head.add(dir.scale(start));
            Vec3 a1 = head.add(dir.scale(start + len));
            ribbonQuad(q, a0, a1, 0.05F + 0.06F * fade, scaleRgb(rgb, fade));
            ribbonQuad(q, a0, a1, 0.18F + 0.1F * fade, scaleRgb(rgb, 0.3F * fade));
         }
      }

      float flash = Math.max(0.0F, 1.0F - k * 2.5F);
      if (flash > 0.0F) {
         billboard(q, head, 1.2F + 2.5F * k, scaleRgb(11599824, 0.8F * flash));
         billboard(q, head, 0.5F, scaleRgb(16777215, flash));
      }

      collector.submitCustomGeometry(new PoseStack(), GlowRender.type(), (pose, b) -> emitQuads(pose, b, q, false));
   }

   private static void ribbonQuad(List<float[]> out, Vec3 a, Vec3 b, float width, int rgb) {
      Vec3 side = b.subtract(a).cross(a.add(b).scale(0.5));
      if (!(side.lengthSqr() < 1.0E-8)) {
         side = side.normalize().scale(width / 2.0F);
         addQuad(out, a.subtract(side), a.add(side), b.add(side), b.subtract(side), rgb);
      }
   }

   public static void submitStage(SubmitNodeCollector collector, CameraRenderState camera, float partial) {
      Minecraft mc = Minecraft.getInstance();
      if (hasStage() && mc.player != null) {
         float phase = age(mc.player, partial);
         if (phase >= 260.0F) {
            // The scream activates the Sandevistan: the standard particle burst is replaced by
            // the green afterimage collage rendered from SandevistanAfterimages.renderGhosts.
            return;
         } else {
            Vec3 o = stageOrigin(mc.player);
            Vec3 cam = camera.pos;
            long ms = Util.getMillis();
            float a = age(mc.player, partial);
            float k = Mth.clamp((a - 70.0F) / 100.0F, 0.0F, 1.0F);
            PoseStack ps = new PoseStack();
            Vec3 c = o.subtract(cam);
            collector.submitCustomGeometry(
               ps,
               RenderTypes.textBackground(),
               (pose, b) -> {
                  int col = -16645367;
                  double r = 52.0;
                  double[][] f = new double[][]{
                     {-r, -r, -r, r, -r, -r, r, r, -r, -r, r, -r},
                     {-r, -r, r, -r, r, r, r, r, r, r, -r, r},
                     {-r, -r, -r, -r, r, -r, -r, r, r, -r, -r, r},
                     {r, -r, -r, r, -r, r, r, r, r, r, r, -r},
                     {-r, r, -r, r, r, -r, r, r, r, -r, r, r},
                     {-r, -r, -r, -r, -r, r, r, -r, r, r, -r, -r}
                  };

                  for (double[] q : f) {
                     for (int ixx = 0; ixx < 4; ixx++) {
                        b.addVertex(pose, (float)(c.x + q[ixx * 3]), (float)(c.y + q[ixx * 3 + 1]), (float)(c.z + q[ixx * 3 + 2]))
                           .setColor(col)
                           .setLight(15728880);
                     }

                     for (int ix = 3; ix >= 0; ix--) {
                        b.addVertex(pose, (float)(c.x + q[ix * 3]), (float)(c.y + q[ix * 3 + 1]), (float)(c.z + q[ix * 3 + 2]))
                           .setColor(col)
                           .setLight(15728880);
                     }
                  }
               }
            );
            double[] camData = cutsceneCamera(partial);
            Vec3 look = Vec3.directionFromRotation((float)camData[4], (float)camData[3]);
            Vec3 right = look.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
            Vec3 up = right.cross(look).normalize();
            double halfH = 40.0 * Math.tan(Math.toRadians(cutsceneFov().floatValue() / 2.0)) * 1.08;
            double aspect = (double)mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight());
            double halfW = halfH * aspect;
            List<float[]> milky = new ArrayList<>();
            Vec3 mwC = look.scale(46.0).add(up.scale(halfH * 0.15)).add(right.scale(-halfW * 0.1));
            Vec3 mwA = right.scale(Math.cos(0.42)).add(up.scale(Math.sin(0.42))).normalize().scale(halfW * 1.6);
            Vec3 mwB = right.scale(-Math.sin(0.42)).add(up.scale(Math.cos(0.42))).normalize().scale(halfH * 0.75);
            addQuad(milky, mwC.subtract(mwA).add(mwB), mwC.add(mwA).add(mwB), mwC.add(mwA).subtract(mwB), mwC.subtract(mwA).subtract(mwB), 16777215);
            collector.submitCustomGeometry(ps, RenderTypes.eyes(milkyWay()), (pose, b) -> emitTextured(pose, b, milky));
            List<float[]> stars = new ArrayList<>();
            List<float[]> bigStars = new ArrayList<>();
            Random sr = new Random(77L);
            int[] starCols = new int[]{10469375, 13162751, 16777215, 16774368, 16767400, 16756864};

            for (int i = 0; i < 1600; i++) {
               double th = sr.nextDouble() * Math.PI * 2.0;
               double ph = Math.acos(sr.nextDouble() * 1.7 - 0.7);
               Vec3 at = new Vec3(Math.sin(ph) * Math.cos(th), Math.cos(ph), Math.sin(ph) * Math.sin(th)).scale(46.0);
               double mag = Math.pow(sr.nextDouble(), 7.0);
               float tw = 0.75F + 0.25F * (float)Math.sin(ms / (300.0 + sr.nextInt(900)) + i * 1.7);
               int col = starCols[sr.nextInt(starCols.length)];
               float size = (float)(0.18 + 1.3 * mag) * 0.30666667F * 1.6F;
               float br = (float)(0.25 + 0.75 * Math.sqrt(mag)) * tw;
               texBillboard(stars, at, size, scaleRgb(col, br), 0.0F);
               if (mag > 0.35) {
                  texBillboard(bigStars, at, size * 7.0F, scaleRgb(col, 0.6F * br), (float)(sr.nextDouble() * 0.3));
               }
            }

            collector.submitCustomGeometry(ps, RenderTypes.eyes(softDot()), (pose, b) -> emitTextured(pose, b, stars));
            collector.submitCustomGeometry(ps, RenderTypes.eyes(starSpikes()), (pose, b) -> emitTextured(pose, b, bigStars));
            List<float[]> neb = new ArrayList<>();
            int[] nebCols = new int[]{2756680, 666180, 4198448, 1058896};

            for (int i = 0; i < 6; i++) {
               Vec3 at = new Vec3(Math.cos(i * 1.9 + 0.4), 0.2 + 0.25 * Math.sin(i * 1.3), Math.sin(i * 1.9 + 0.4)).normalize().scale(43.0);
               texBillboard(neb, at, (70 + 25 * (i % 3)) * 0.30666667F, nebCols[i % nebCols.length], i * 0.7F);
            }

            collector.submitCustomGeometry(ps, RenderTypes.eyes(nebula()), (pose, b) -> emitTextured(pose, b, neb));
            Vec3 bc = look.scale(40.0);
            Vec3 p0 = bc.subtract(right.scale(halfW)).add(up.scale(halfH));
            Vec3 p1 = bc.add(right.scale(halfW)).add(up.scale(halfH));
            Vec3 p2 = bc.add(right.scale(halfW)).subtract(up.scale(halfH));
            Vec3 p3 = bc.subtract(right.scale(halfW)).subtract(up.scale(halfH));
            collector.submitCustomGeometry(
               ps,
               RenderTypes.entityTranslucentEmissive(earthView()),
               (pose, b) -> {
                  Vec3[] pts = new Vec3[]{p0, p1, p2, p3};
                  float[][] uv = new float[][]{{0.0F, 0.0F}, {1.0F, 0.0F}, {1.0F, 1.0F}, {0.0F, 1.0F}};

                  for (int ix = 0; ix < 4; ix++) {
                     b.addVertex(pose, (float)pts[ix].x, (float)pts[ix].y, (float)pts[ix].z)
                        .setColor(-1)
                        .setUv(uv[ix][0], uv[ix][1])
                        .setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(15728880)
                        .setNormal(pose, 0.0F, 0.0F, 1.0F);
                  }
               }
            );
            double sunU = 0.8;
            double rad = 1.45;
            double cxU = 0.55;
            double cyV = 0.68 - rad * 1280.0 / 720.0;
            double dyLimb = Math.sqrt(Math.max(0.0, rad * rad - Math.pow((sunU - cxU) * 1.0, 2.0))) * 1280.0 / 720.0;
            double sunV = cyV + dyLimb + 0.012;
            Vec3 sun = bc.add(right.scale((sunU * 2.0 - 1.0) * halfW)).add(up.scale((1.0 - sunV * 2.0) * halfH)).scale(0.97);
            float rise = Mth.clamp(0.55F + 0.45F * k, 0.0F, 1.0F);
            float flick = 0.97F + 0.03F * (float)Math.sin(ms / 130.0);
            List<float[]> flareSoft = new ArrayList<>();
            List<float[]> flareSpikes = new ArrayList<>();
            List<float[]> flareRings = new ArrayList<>();
            texBillboard(flareSoft, sun, 20.0F * rise, scaleRgb(16756832, 0.35F * rise), 0.0F);
            texBillboard(flareSoft, sun, 7.4285717F * rise, scaleRgb(16770744, 0.85F * rise), 0.0F);
            texBillboard(flareSoft, sun, 2.0F * flick, scaleRgb(16777215, 1.0F), 0.0F);
            texBillboard(flareSpikes, sun, 17.142859F * rise, scaleRgb(16773336, 0.75F * rise), (float)(ms / 9000.0));
            texBillboard(flareSpikes, sun, 10.857143F * rise, scaleRgb(16777215, 0.5F * rise), (float)(0.4 - ms / 13000.0));
            Vec3 sAx = right.scale(halfW * 2.4);
            Vec3 sAy = up.scale(0.3142857283353806);
            addQuad(
               flareSoft,
               sun.subtract(sAx).add(sAy),
               sun.add(sAx).add(sAy),
               sun.add(sAx).subtract(sAy),
               sun.subtract(sAx).subtract(sAy),
               scaleRgb(7321855, 0.55F * rise)
            );
            Vec3 sAy2 = up.scale(0.10000000447034835);
            addQuad(
               flareSoft,
               sun.subtract(sAx.scale(0.5)).add(sAy2),
               sun.add(sAx.scale(0.5)).add(sAy2),
               sun.add(sAx.scale(0.5)).subtract(sAy2),
               sun.subtract(sAx.scale(0.5)).subtract(sAy2),
               scaleRgb(16777215, 0.6F * rise)
            );
            Vec3 center = look.scale(38.8);
            float[] ghostAt = new float[]{0.25F, 0.55F, 0.8F, 1.35F, 1.7F, 2.1F};
            float[] sz = new float[]{5.0F, 11.0F, 3.0F, 18.0F, 7.0F, 26.0F};
            int[] gc = new int[]{6356928, 5275903, 16760944, 8413439, 6344959, 16740496};

            for (int i = 0; i < ghostAt.length; i++) {
               Vec3 pnt = sun.lerp(center, ghostAt[i]);
               texBillboard(i % 2 == 0 ? flareSoft : flareRings, pnt, sz[i] * 0.2857143F, scaleRgb(gc[i], (i % 2 == 0 ? 0.12F : 0.2F) * rise), 0.0F);
            }

            collector.submitCustomGeometry(ps, RenderTypes.eyes(softDot()), (pose, b) -> emitTextured(pose, b, flareSoft));
            collector.submitCustomGeometry(ps, RenderTypes.eyes(starSpikes()), (pose, b) -> emitTextured(pose, b, flareSpikes));
            collector.submitCustomGeometry(ps, RenderTypes.eyes(softRing()), (pose, b) -> emitTextured(pose, b, flareRings));
            Vec3 sunDir = new Vec3(0.15, 0.62, 0.77).normalize();
            int gr0 = 44;
            List<float[]> ground = new ArrayList<>();

            for (int x = -gr0; x < gr0; x++) {
               for (int z = -gr0; z < 12; z++) {
                  float[] quad = new float[24];
                  int[][] corners = new int[][]{{x, z}, {x, z + 1}, {x + 1, z + 1}, {x + 1, z}};

                  for (int k2 = 0; k2 < 4; k2++) {
                     int gx = corners[k2][0];
                     int gz = corners[k2][1];
                     double hy = moonHeight(gx, gz);
                     double nx = moonHeight(gx - 1, gz) - moonHeight(gx + 1, gz);
                     double nz = moonHeight(gx, gz - 1) - moonHeight(gx, gz + 1);
                     Vec3 n = new Vec3(nx, 2.0, nz).normalize();
                     double lit = 0.42 + 0.68 * Math.max(0.0, n.dot(sunDir));
                     double dist = Math.hypot(gx, gz * 1.1);
                     double fade = Mth.clamp(1.0 - (dist - 14.0) / 30.0, 0.0, 1.0);
                     int g = (int)Mth.clamp(255.0 * lit * (0.06 + 0.94 * fade * fade), 0.0, 255.0);
                     quad[k2 * 6] = (float)(c.x + gx);
                     quad[k2 * 6 + 1] = (float)(c.y + hy);
                     quad[k2 * 6 + 2] = (float)(c.z + gz);
                     quad[k2 * 6 + 3] = gx * 0.25F;
                     quad[k2 * 6 + 4] = gz * 0.25F;
                     quad[k2 * 6 + 5] = Float.intBitsToFloat(0xFF000000 | g << 16 | g << 8 | Math.min(255, g + 3));
                  }

                  ground.add(quad);
               }
            }

            collector.submitCustomGeometry(
               ps,
               RenderTypes.entityCutout(regolith()),
               (pose, b) -> {
                  for (float[] q : ground) {
                     for (int k2 = 0; k2 < 4; k2++) {
                        b.addVertex(pose, q[k2 * 6], q[k2 * 6 + 1], q[k2 * 6 + 2])
                           .setColor(Float.floatToRawIntBits(q[k2 * 6 + 5]))
                           .setUv(q[k2 * 6 + 3], q[k2 * 6 + 4])
                           .setOverlay(OverlayTexture.NO_OVERLAY)
                           .setLight(15728880)
                           .setNormal(pose, 0.0F, 1.0F, 0.0F);
                     }
                  }
               }
            );
            List<float[]> dust = new ArrayList<>();
            Random dr = new Random(5L);
            double tSec = ms / 1000.0;

            for (int i = 0; i < 260; i++) {
               double bxp = dr.nextDouble() * 24.0 - 12.0;
               double byp = dr.nextDouble() * 9.0 - 2.0;
               double bzp = dr.nextDouble() * 24.0 - 20.0;
               double vx = (dr.nextDouble() - 0.5) * 0.25;
               double vy = 0.02 + dr.nextDouble() * 0.08;
               double vz = (dr.nextDouble() - 0.5) * 0.2;
               double px = wrap(bxp + vx * tSec, -12.0, 12.0);
               double py = wrap(byp + vy * tSec, -2.0, 7.0);
               double pz = wrap(bzp + vz * tSec, -20.0, 4.0);
               Vec3 pp = c.add(px, py, pz);
               double dist = pp.length();
               if (!(dist < 0.6)) {
                  float sparkle = (float)Math.pow(Math.max(0.0, Math.sin(tSec * (0.6 + dr.nextDouble()) + i)), 8.0);
                  float br = (float)Mth.clamp(0.25 + 0.75 * sparkle, 0.0, 1.0) * (float)Mth.clamp(1.4 - dist / 18.0, 0.15, 1.0);
                  texBillboard(dust, pp, (float)(0.02 + 0.03 * dr.nextDouble() + 0.05 * sparkle), scaleRgb(dr.nextInt(4) == 0 ? 16769216 : 14215423, br), 0.0F);
               }
            }

            collector.submitCustomGeometry(ps, RenderTypes.eyes(softDot()), (pose, b) -> emitTextured(pose, b, dust));

            for (int i = 0; i < 2; i++) {
               renderStageFigure(mc, collector, camera, partial, i == 1, o);
            }

            List<float[]> glints = new ArrayList<>();
            Random gr = new Random(ms / 140L);

            for (int i = 0; i < 2; i++) {
               if (!(gr.nextFloat() > 0.45F)) {
                  double fx = (i == 0 ? -1.05 : 1.0) + (gr.nextDouble() - 0.5) * 0.5;
                  Vec3 at = new Vec3(c.x + fx, c.y + 0.6 + gr.nextDouble() * 0.7, c.z + 0.15);
                  float s = 0.5F + gr.nextFloat() * 0.5F;
                  texBillboard(glints, at, s, scaleRgb(15398143, 0.9F), gr.nextFloat());
               }
            }

            if (!glints.isEmpty()) {
               collector.submitCustomGeometry(ps, RenderTypes.eyes(starSpikes()), (pose, b) -> emitTextured(pose, b, glints));
            }
         }
      }
   }

   private static double moonHeight(double x, double z) {
      double d2 = x * x + z * z;
      double curve = -d2 / 140.0;
      double calm = Mth.clamp((Math.sqrt(d2) - 6.0) / 10.0, 0.0, 1.0);
      double waves = (fbm(x * 0.06 + 5.0, z * 0.06 + 2.0, 3) - 0.5) * 1.6 * calm;
      return curve + waves;
   }

   /**
    * 1.21.1 replacement for the 26.2 AvatarRenderState figure submission: draws one seated stage
    * figure directly through the vanilla player renderer with the moon-stage skin.
    */
   private static void renderStageFigure(Minecraft mc, SubmitNodeCollector collector, CameraRenderState camera,
                                         float partial, boolean partner, Vec3 o) {
      MultiBufferSource buffers = collector.buffers();
      if (buffers == null || mc.player == null || mc.level == null) {
         return;
      }
      StageFigure dummy = stageFigure(mc, partner);
      dummy.tickCount = 0;
      dummy.setPos(o.x + (partner ? 1.0 : -1.05), o.y - 0.62, o.z);
      dummy.setYRot(partner ? -10.0F : 10.0F);
      dummy.setXRot(-12.0F);
      dummy.setYHeadRot(180.0F + (partner ? -10.0F : 10.0F));
      dummy.yBodyRot = 180.0F;
      dummy.yBodyRotO = 180.0F;
      dummy.yRotO = dummy.getYRot();
      dummy.xRotO = dummy.getXRot();
      dummy.yHeadRotO = dummy.getYHeadRot();
      dummy.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.GLASS));
      EntityRenderer<? super AbstractClientPlayer> renderer = mc.getEntityRenderDispatcher().getRenderer(dummy);
      if (!(renderer instanceof PlayerRenderer playerRenderer)) {
         return;
      }
      double fx = o.x + (partner ? 1.0 : -1.05);
      double fz = o.z;
      double fy = o.y - 0.62;
      PoseStack fps = new PoseStack();
      double hip = 0.7;
      fps.translate(fx - camera.pos.x, fy - camera.pos.y + hip, fz - camera.pos.z);
      fps.mulPose(com.mojang.math.Axis.XP.rotationDegrees(20.0F));
      fps.translate(0.0, -hip, 0.0);
      stageSitting = true;
      try {
         playerRenderer.render(dummy, dummy.getYRot(), partial, fps, buffers, FULL_BRIGHT);
      } finally {
         stageSitting = false;
         dummy.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
      }
   }

   private static StageFigure stageFigure(Minecraft mc, boolean partner) {
      StageFigure dummy = partner ? STAGE_PARTNER : STAGE_PILOT;
      if (dummy == null || dummy.level() != mc.level || mc.level == null) {
         GameProfile profile = mc.player != null ? mc.player.getGameProfile()
                 : new GameProfile(UUID.fromString("00000000-0000-0000-0000-000000000001"), "stage");
         StageFigure created = new StageFigure(mc.level, profile, partner);
         created.setId(partner ? -9102 : -9101);
         if (partner) {
            STAGE_PARTNER = created;
         } else {
            STAGE_PILOT = created;
         }
         dummy = created;
      }
      return dummy;
   }

   public static final class StageFigure extends RemotePlayer {
      private final boolean partner;
      private final PlayerSkin skin;

      StageFigure(ClientLevel level, GameProfile profile, boolean partner) {
         super(level, profile);
         this.partner = partner;
         this.skin = partner
                 ? new PlayerSkin(PARTNER_SKIN, null, null, null, PlayerSkin.Model.SLIM, false)
                 : super.getSkin();
      }

      @Override
      public PlayerSkin getSkin() {
         return this.partner ? this.skin : super.getSkin();
      }

      @Override
      public boolean shouldShowName() {
         return false;
      }

      @Override
      public boolean isSpectator() {
         return false;
      }
   }


   private static void buildGround() {
      if (heights == null) {
         int n = 145;
         heights = new int[n][n];
         blocks = new BlockState[n][n];
         BlockState white = Blocks.WHITE_CONCRETE_POWDER.defaultBlockState();
         BlockState gray = Blocks.LIGHT_GRAY_CONCRETE_POWDER.defaultBlockState();
         BlockState stone = Blocks.SMOOTH_STONE.defaultBlockState();
         BlockState rock = Blocks.ANDESITE.defaultBlockState();
         Random r = new Random(11L);
         double[][] craters = new double[18][];

         for (int i = 0; i < craters.length; i++) {
            craters[i] = new double[]{(r.nextDouble() - 0.5) * 120.0, -10.0 - r.nextDouble() * 60.0, 2.5 + r.nextDouble() * 5.0};
         }

         for (int x = 0; x < n; x++) {
            for (int z = 0; z < n; z++) {
               double wx = x - 72;
               double wz = z - 72;
               int h = 0;
               boolean inCrater = false;

               for (double[] cr : craters) {
                  double d = Math.hypot(wx - cr[0], wz - cr[1]);
                  if (d < cr[2]) {
                     h = -1;
                     inCrater = true;
                  } else if (d < cr[2] + 1.3 && !inCrater) {
                     h = 1;
                  }
               }

               if (h == 0 && r.nextInt(140) == 0) {
                  h = 1;
               }

               if (Math.abs(wx) <= 6.0 && wz >= -4.0 && wz <= 14.0) {
                  h = 0;
               }

               heights[x][z] = h;
               double n2 = fbm(wx * 0.11 + 20.0, wz * 0.11, 3);
               blocks[x][z] = h > 0 ? (r.nextBoolean() ? rock : stone) : (inCrater ? gray : (n2 > 0.55 ? white : gray));
            }
         }
      }
   }

   private static void groundFace(Pose pose, VertexConsumer b, float[] q) {
      float x = q[0];
      float y = q[1];
      float z = q[2];
      float u0 = q[3];
      float v0 = q[4];
      float u1 = q[5];
      float v1 = q[6];
      int kind = (int)q[7];
      float nx = 0.0F;
      float ny = 0.0F;
      float nz = 0.0F;
      float[][] v;
      int shade;
      switch (kind) {
         case 1:
            v = new float[][]{{x, y, z}, {x, y, z + 1.0F}, {x + 1.0F, y, z + 1.0F}, {x + 1.0F, y, z}};
            ny = 1.0F;
            shade = -855570;
            break;
         case 2:
            v = new float[][]{{x + 1.0F, y, z}, {x + 1.0F, y, z + 1.0F}, {x + 1.0F, y - 1.0F, z + 1.0F}, {x + 1.0F, y - 1.0F, z}};
            nx = 1.0F;
            shade = -5722952;
            break;
         case 3:
            v = new float[][]{{x, y, z + 1.0F}, {x, y, z}, {x, y - 1.0F, z}, {x, y - 1.0F, z + 1.0F}};
            nx = -1.0F;
            shade = -5722952;
            break;
         case 4:
            v = new float[][]{{x + 1.0F, y, z + 1.0F}, {x, y, z + 1.0F}, {x, y - 1.0F, z + 1.0F}, {x + 1.0F, y - 1.0F, z + 1.0F}};
            nz = 1.0F;
            shade = -2302492;
            break;
         default:
            v = new float[][]{{x, y, z}, {x + 1.0F, y, z}, {x + 1.0F, y - 1.0F, z}, {x, y - 1.0F, z}};
            nz = -1.0F;
            shade = -12697006;
      }

      float[][] uv = new float[][]{{u0, v0}, {u0, v1}, {u1, v1}, {u1, v0}};
      if (q.length > 8) {
         shade = ARGB.scaleRGB(shade, q[8]) | 0xFF000000;
      }

      for (int i = 0; i < 4; i++) {
         b.addVertex(pose, v[i][0], v[i][1], v[i][2])
            .setColor(shade)
            .setUv(uv[i][0], uv[i][1])
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(pose, nx, ny, nz);
      }
   }

   private static void billboard(List<float[]> out, Vec3 c, float size, int rgb) {
      Vec3 toCam = c.scale(-1.0).normalize();
      Vec3 u = toCam.cross(new Vec3(0.0, 1.0, 0.0));
      if (u.lengthSqr() < 1.0E-6) {
         u = new Vec3(1.0, 0.0, 0.0);
      }

      u = u.normalize().scale(size / 2.0F);
      Vec3 v = u.cross(toCam).normalize().scale(size / 2.0F);
      addQuad(out, c.subtract(u).add(v), c.add(u).add(v), c.add(u).subtract(v), c.subtract(u).subtract(v), rgb);
   }

   private static void billboardStreak(List<float[]> out, Vec3 c, float length, float width, int rgb, boolean horizontal) {
      Vec3 toCam = c.scale(-1.0).normalize();
      Vec3 u = toCam.cross(new Vec3(0.0, 1.0, 0.0));
      if (u.lengthSqr() < 1.0E-6) {
         u = new Vec3(1.0, 0.0, 0.0);
      }

      u = u.normalize();
      Vec3 v = u.cross(toCam).normalize();
      Vec3 a = horizontal ? u.scale(length / 2.0F) : v.scale(length / 2.0F);
      Vec3 bb = horizontal ? v.scale(width / 2.0F) : u.scale(width / 2.0F);
      addQuad(out, c.subtract(a).add(bb), c.add(a).add(bb), c.add(a).subtract(bb), c.subtract(a).subtract(bb), rgb);
   }

   private static void addQuad(List<float[]> out, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int rgb) {
      int col = 0xFF000000 | rgb;
      out.add(
         new float[]{
            (float)a.x,
            (float)a.y,
            (float)a.z,
            (float)b.x,
            (float)b.y,
            (float)b.z,
            (float)c.x,
            (float)c.y,
            (float)c.z,
            (float)d.x,
            (float)d.y,
            (float)d.z,
            Float.intBitsToFloat(col)
         }
      );
   }

   private static void emitQuads(Pose pose, VertexConsumer b, List<float[]> quads, boolean light) {
      for (float[] q : quads) {
         int col = Float.floatToRawIntBits(q[12]);
         int[] order = new int[]{0, 1, 2, 3, 3, 2, 1, 0};

         for (int k : order) {
            if (!light) {
               GlowRender.vertex(b, pose, q[k * 3], q[k * 3 + 1], q[k * 3 + 2], col);
            } else {
               b.addVertex(pose, q[k * 3], q[k * 3 + 1], q[k * 3 + 2]).setColor(col);
            }
         }
      }
   }

   private static int scaleRgb(int rgb, float k) {
      k = Mth.clamp(k, 0.0F, 1.0F);
      return Math.round((rgb >> 16 & 0xFF) * k) << 16 | Math.round((rgb >> 8 & 0xFF) * k) << 8 | Math.round((rgb & 0xFF) * k);
   }


   private static void fadeFromBlack(GuiGraphicsExtractor g, int w, int h, float k) {
      k = Mth.clamp(k, 0.0F, 1.0F);
      if (k < 1.0F) {
         g.fill(0, 0, w, h, ARGB.color(1.0F - k, 0));
      }
   }

   private static void vignette(GuiGraphicsExtractor g, int w, int h, float strength) {
      for (int i = 0; i < 10; i++) {
         float a = strength * 0.1F * (10 - i) / 10.0F;
         int e = Math.round(Math.min(w, h) * 0.32F * (i + 1) / 10.0F);
         int c = ARGB.color(a, 0);
         g.fill(0, 0, w, e, c);
         g.fill(0, h - e, w, h, c);
         g.fill(0, 0, e, h, c);
         g.fill(w - e, 0, w, h, c);
      }
   }

   private static void dataGlitch(GuiGraphicsExtractor g, Minecraft mc, int w, int h, long ms, float k) {
      Random gr = new Random(ms / 60L);

      for (int row = 0; row < 14; row++) {
         if (!(gr.nextFloat() > 0.65F)) {
            int y = Math.round(h * 0.1F) + row * 9 + gr.nextInt(3);
            StringBuilder sb = new StringBuilder();

            for (int j = 0; j < 40; j++) {
               sb.append(Integer.toHexString(gr.nextInt(16)).toUpperCase()).append(gr.nextInt(5) == 0 ? " " : "");
            }

            HoloUi.text(g, mc.font, sb.toString(), gr.nextInt(Math.max(1, w / 3)), y, 6287615, 0.75F * k);
         }
      }

      tearBars(g, w, h, ms, 4251903, 0.35F * k);
   }

   private static void tearBars(GuiGraphicsExtractor g, int w, int h, long ms, int rgb, float alpha) {
      Random gr = new Random(ms / 45L * 31L);

      for (int i = 0; i < 9; i++) {
         if (!(gr.nextFloat() > 0.6F)) {
            int y = gr.nextInt(h);
            int bh = 1 + gr.nextInt(5);
            int x = gr.nextInt(w / 2) - w / 4;
            g.fill(x, y, x + w / 3 + gr.nextInt(w), y + bh, ARGB.color(alpha * (0.4F + 0.6F * gr.nextFloat()), rgb));
         }
      }
   }

   private static void speedLines(GuiGraphicsExtractor g, int w, int h, float age, float strength) {
      Random lr = new Random((long)(age * 3.0F));
      float cx = w / 2.0F;
      float cy = h / 2.0F;

      for (int i = 0; i < 46; i++) {
         double ang = lr.nextDouble() * Math.PI * 2.0;
         float r0 = (float)(Math.max(w, h) * (0.32 + lr.nextDouble() * 0.2));
         float len = (float)(Math.max(w, h) * (0.12 + lr.nextDouble() * 0.22));
         float x0 = cx + (float)Math.cos(ang) * r0;
         float y0 = cy + (float)Math.sin(ang) * r0;
         int steps = Math.max(2, Math.round(len / 3.0F));
         int col = ARGB.color(strength * (0.18F + lr.nextFloat() * 0.25F), lr.nextInt(4) == 0 ? 11599808 : 16777215);

         for (int s = 0; s < steps; s++) {
            float t = (float)s / steps;
            int x = Math.round(x0 + (float)Math.cos(ang) * len * t);
            int y = Math.round(y0 + (float)Math.sin(ang) * len * t);
            g.fill(x, y, x + 1, y + 1, col);
         }
      }
   }

   private static ResourceLocation earth() {
      if (earthTex != null) {
         return earthTex;
      }

      NativeImage img = new NativeImage(512, 512, true);
      float c = 256.0F;
      float rad = 240.64F;
      Vector3f light = new Vector3f(-0.55F, 0.45F, 0.7F).normalize();

      for (int y = 0; y < 512; y++) {
         for (int x = 0; x < 512; x++) {
            float dx = (x - c) / rad;
            float dy = (y - c) / rad;
            float d2 = dx * dx + dy * dy;
            if (d2 > 1.0F) {
               float halo = 1.0F - (float)Math.sqrt(d2);
               float ha = Mth.clamp((halo + 0.07F) / 0.07F, 0.0F, 1.0F);
               if (ha > 0.0F) {
                  img.setPixelRGBA(x, y, ARGB.color(ha * ha * 0.7F, 7321855));
               }
            } else {
               float dz = (float)Math.sqrt(1.0F - d2);
               double lon = Math.atan2(dx, dz) * 1.6;
               double lat = Math.asin(-dy) * 1.6;
               double land = fbm(lon * 2.2 + 11.0, lat * 2.2 + 3.0, 5);
               double cloud = fbm(lon * 4.0 + 50.0, lat * 6.0 + 20.0, 5);
               int base;
               if (land > 0.56) {
                  double t = Mth.clamp((land - 0.56) / 0.2, 0.0, 1.0);
                  base = lerpRgb((float)t, 3042106, 9075282);
               } else {
                  base = lerpRgb((float)Mth.clamp((0.56 - land) / 0.3, 0.0, 1.0), 2782136, 732782);
               }

               double cl = Mth.clamp((cloud - 0.5) / 0.22, 0.0, 1.0);
               base = lerpRgb((float)(cl * 0.9), base, 15922938);
               float lambert = Math.max(0.0F, dx * -light.x() + dy * -light.y() + dz * light.z());
               lambert = Math.max(lambert, 0.07F);
               float rim = (float)Math.pow(1.0F - dz, 3.0) * 0.6F;
               int lit = ARGB.scaleRGB(base, Math.min(1.0F, 0.15F + lambert * 1.05F));
               lit = lerpRgb(rim, lit, 9423871);
               img.setPixelRGBA(x, y, ARGB.color(1.0F, lit));
            }
         }
      }

      earthTex = ResourceLocation.fromNamespaceAndPath("sandevistan", "dynamic/showdown_earth");
      Minecraft.getInstance().getTextureManager().register(earthTex, new DynamicTexture(img));
      return earthTex;
   }

   private static ResourceLocation earthView() {
      if (earthViewTex != null) {
         return earthViewTex;
      }

      NativeImage img = new NativeImage(1280, 720, true);
      double rad = 1856.0;
      double cx = 704.0;
      double cy = 489.6 - rad;
      double lx = 0.18;
      double ly = 0.7;
      double lz = 0.69;
      double ll = Math.sqrt(lx * lx + ly * ly + lz * lz);
      lx /= ll;
      ly /= ll;
      lz /= ll;
      double hx = lx;
      double hy = ly;
      double hz = lz + 1.0;
      double hl = Math.sqrt(hx * hx + hy * hy + hz * hz);
      hx /= hl;
      hy /= hl;
      hz /= hl;

      for (int y = 0; y < 720; y++) {
         for (int x = 0; x < 1280; x++) {
            double nx = (x - cx) / rad;
            double ny = (y - cy) / rad;
            double d2 = nx * nx + ny * ny;
            if (d2 > 1.0) {
               double out = (Math.sqrt(d2) - 1.0) * rad;
               double lit = Math.max(0.0, nx * lx + ny * ly) * 1.6 + 0.25;
               float ha = (float)(Math.exp(-out / 7.0) * 0.9 + Math.exp(-out / 30.0) * 0.25) * (float)Math.min(1.0, lit);
               if (ha > 0.003F) {
                  img.setPixelRGBA(x, y, ARGB.color(Math.min(1.0F, ha), 7128319));
               }
            } else {
               double nz = Math.sqrt(1.0 - d2);
               double lon = Math.atan2(nx, nz) * 3.0;
               double lat = Math.asin(ny) * 3.0;
               double land = fbm(lon * 2.0 + 11.0, lat * 2.6 + 3.0, 6);
               double swirl = fbm(lon * 2.0 + 9.0, lat * 2.0, 3);
               double cloud = fbm(lon * 3.2 + 50.0 + 0.7 * swirl, lat * 7.0 + 20.0 + 0.4 * swirl, 6);
               double cloudShadow = fbm(lon * 3.2 + 50.04 + 0.7 * swirl, lat * 7.0 + 20.06 + 0.4 * swirl, 4);
               boolean ocean = land <= 0.58;
               int base = !ocean ? lerpRgb((float)((land - 0.58) / 0.2), 2905392, 9074256) : lerpRgb((float)((0.58 - land) / 0.3), 1989262, 399928);
               if (!ocean && land > 0.74) {
                  base = lerpRgb((float)((land - 0.74) / 0.08), base, 12102026);
               }

               if (Math.abs(ny) > 0.72) {
                  base = lerpRgb((float)((Math.abs(ny) - 0.72) / 0.1), base, 15266038);
               }

               double cl = Mth.clamp((cloud - 0.46) / 0.2, 0.0, 1.0);
               double sh = Mth.clamp((cloudShadow - 0.46) / 0.2, 0.0, 1.0) * (1.0 - cl);
               base = ARGB.scaleRGB(base, (float)(1.0 - 0.35 * sh));
               base = lerpRgb((float)(cl * 0.96), base, 16184300);
               double lambert = Math.max(0.0, nx * lx + ny * ly + nz * lz);
               float light = (float)Math.min(1.25, 0.03 + Math.pow(lambert, 1.4) * 1.3);
               int lit = ARGB.scaleRGB(base, Math.min(1.0F, light));
               if (light > 0.85F) {
                  lit = lerpRgb((light - 0.85F) / 0.4F * 0.55F, lit, 16770740);
               }

               if (ocean && cl < 0.5) {
                  double spec = Math.pow(Math.max(0.0, nx * hx + ny * hy + nz * hz), 120.0) * (1.0 - cl * 2.0);
                  lit = lerpRgb((float)Math.min(1.0, spec * 1.4), lit, 16774362);
               }

               float rim = (float)Math.pow(1.0 - nz, 2.4);
               lit = lerpRgb(rim * (0.35F + 0.65F * Math.min(1.0F, light)), lit, 7325951);
               img.setPixelRGBA(x, y, ARGB.color(1.0F, lit));
            }
         }
      }

      return earthViewTex = register("earth_view", img);
   }

   private static void texBillboard(List<float[]> out, Vec3 c, float size, int rgb, float rot) {
      Vec3 toCam = c.scale(-1.0).normalize();
      Vec3 u = toCam.cross(new Vec3(0.0, 1.0, 0.0));
      if (u.lengthSqr() < 1.0E-6) {
         u = new Vec3(1.0, 0.0, 0.0);
      }

      u = u.normalize();
      Vec3 v = u.cross(toCam).normalize();
      double cs = Math.cos(rot);
      double sn = Math.sin(rot);
      Vec3 a = u.scale(cs).add(v.scale(sn)).scale(size / 2.0F);
      Vec3 bb = v.scale(cs).subtract(u.scale(sn)).scale(size / 2.0F);
      addQuad(out, c.subtract(a).add(bb), c.add(a).add(bb), c.add(a).subtract(bb), c.subtract(a).subtract(bb), rgb);
   }

   private static void emitTextured(Pose pose, VertexConsumer b, List<float[]> quads) {
      float[][] uv = new float[][]{{0.0F, 0.0F}, {1.0F, 0.0F}, {1.0F, 1.0F}, {0.0F, 1.0F}};

      for (float[] q : quads) {
         int col = Float.floatToRawIntBits(q[12]);

         for (int k = 0; k < 4; k++) {
            b.addVertex(pose, q[k * 3], q[k * 3 + 1], q[k * 3 + 2])
               .setColor(col)
               .setUv(uv[k][0], uv[k][1])
               .setOverlay(OverlayTexture.NO_OVERLAY)
               .setLight(15728880)
               .setNormal(pose, 0.0F, 1.0F, 0.0F);
         }
      }
   }

   private static double wrap(double v, double lo, double hi) {
      double span = hi - lo;
      return lo + ((v - lo) % span + span) % span;
   }

   private static ResourceLocation register(String name, NativeImage img) {
      ResourceLocation id = ResourceLocation.fromNamespaceAndPath("sandevistan", "dynamic/showdown_" + name);
      Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(img));
      return id;
   }

   private static int light(float v, int rgb) {
      v = Mth.clamp(v, 0.0F, 1.0F);
      return ARGB.color(v, ARGB.scaleRGB(rgb, v));
   }

   private static ResourceLocation softDot() {
      if (softDotTex != null) {
         return softDotTex;
      }

      int n = 64;
      NativeImage img = new NativeImage(n, n, true);

      for (int y = 0; y < n; y++) {
         for (int x = 0; x < n; x++) {
            double dx = (x + 0.5) / n * 2.0 - 1.0;
            double dy = (y + 0.5) / n * 2.0 - 1.0;
            double d2 = dx * dx + dy * dy;
            double v = Math.exp(-d2 * 9.0) + 0.25 * Math.exp(-d2 * 2.2) * (1.0 - Math.min(1.0, d2));
            img.setPixelRGBA(x, y, light((float)v, 16777215));
         }
      }

      return softDotTex = register("soft", img);
   }

   private static ResourceLocation starSpikes() {
      if (starSpikesTex != null) {
         return starSpikesTex;
      }

      int n = 256;
      NativeImage img = new NativeImage(n, n, true);

      for (int y = 0; y < n; y++) {
         for (int x = 0; x < n; x++) {
            double dx = (x + 0.5) / n * 2.0 - 1.0;
            double dy = (y + 0.5) / n * 2.0 - 1.0;
            double r = Math.sqrt(dx * dx + dy * dy);
            double core = Math.exp(-r * r * 160.0) + 0.35 * Math.exp(-r * r * 18.0);
            double ang = Math.atan2(dy, dx);
            double spikes = 0.0;

            for (int k = 0; k < 4; k++) {
               double a = ang - k * Math.PI / 2.0;
               double off = Math.abs(Math.sin(a)) * r;
               if (Math.cos(a) > 0.0) {
                  spikes += Math.exp(-off * off * 9000.0) * Math.pow(1.0 - Math.min(1.0, r), 2.2);
               }

               double a2 = ang - (Math.PI / 4) - k * Math.PI / 2.0;
               double off2 = Math.abs(Math.sin(a2)) * r;
               if (Math.cos(a2) > 0.0) {
                  spikes += 0.35 * Math.exp(-off2 * off2 * 14000.0) * Math.pow(1.0 - Math.min(1.0, r * 1.8), 2.0);
               }
            }

            img.setPixelRGBA(x, y, light((float)Math.min(1.0, core + spikes), 16777215));
         }
      }

      return starSpikesTex = register("spikes", img);
   }

   private static ResourceLocation softRing() {
      if (softRingTex != null) {
         return softRingTex;
      }

      int n = 128;
      NativeImage img = new NativeImage(n, n, true);

      for (int y = 0; y < n; y++) {
         for (int x = 0; x < n; x++) {
            double dx = (x + 0.5) / n * 2.0 - 1.0;
            double dy = (y + 0.5) / n * 2.0 - 1.0;
            double r = Math.sqrt(dx * dx + dy * dy);
            double v = Math.exp(-Math.pow((r - 0.78) / 0.07, 2.0)) + 0.18 * Math.max(0.0, 1.0 - r / 0.8);
            img.setPixelRGBA(x, y, light((float)(v * (r < 1.0 ? 1 : 0)), 16777215));
         }
      }

      return softRingTex = register("ring", img);
   }

   private static ResourceLocation nebula() {
      if (nebulaTex != null) {
         return nebulaTex;
      }

      int n = 256;
      NativeImage img = new NativeImage(n, n, true);

      for (int y = 0; y < n; y++) {
         for (int x = 0; x < n; x++) {
            double dx = (x + 0.5) / n * 2.0 - 1.0;
            double dy = (y + 0.5) / n * 2.0 - 1.0;
            double r = Math.sqrt(dx * dx + dy * dy);
            double cloud = fbm(x * 0.022 + 3.0, y * 0.022 + 9.0, 6);
            double v = Math.max(0.0, cloud - 0.38) * 2.2 * Math.max(0.0, 1.0 - r) * Math.max(0.0, 1.0 - r);
            img.setPixelRGBA(x, y, light((float)v, 16777215));
         }
      }

      return nebulaTex = register("nebula", img);
   }

   private static ResourceLocation milkyWay() {
      if (milkyTex != null) {
         return milkyTex;
      }

      int w = 1024;
      int h = 256;
      NativeImage img = new NativeImage(w, h, true);
      Random r = new Random(3L);

      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            double u = (double)x / w;
            double v = (double)y / h;
            double center = 0.5 + 0.06 * Math.sin(u * 6.2) + 0.03 * Math.sin(u * 17.0);
            double d = (v - center) / 0.2;
            double edge = Math.min(1.0, Math.min(u, 1.0 - u) * 6.0);
            double haze = Math.exp(-d * d * 2.2) * (0.55 + 0.45 * fbm(u * 18.0, v * 5.0, 6)) * edge;
            double lane = Math.exp(-Math.pow((v - center - 0.02) / 0.05, 2.0)) * Math.max(0.0, fbm(u * 30.0 + 7.0, v * 9.0, 5) - 0.35) * 2.4;
            haze = Math.max(0.0, haze - lane * 0.8);
            double core = Math.exp(-Math.pow((u - 0.58) / 0.12, 2.0)) * Math.exp(-d * d * 3.0);
            int col = lerpRgb((float)Mth.clamp(core * 1.4, 0.0, 1.0), lerpRgb((float)fbm(u * 6.0, v * 3.0, 3), 8293631, 12624127), 16767144);
            float val = (float)(haze * 0.55 + core * 0.35);
            if (r.nextInt(220) == 0) {
               val = Math.max(val, 0.7F + r.nextFloat() * 0.3F) * (float)Math.max(0.2, edge);
            }

            img.setPixelRGBA(x, y, light(val, col));
         }
      }

      return milkyTex = register("milky", img);
   }

   private static ResourceLocation regolith() {
      if (regolithTex != null) {
         return regolithTex;
      }

      int n = 256;
      NativeImage img = new NativeImage(n, n, true);
      Random r = new Random(21L);
      double[][] cr = new double[22][];

      for (int i = 0; i < cr.length; i++) {
         cr[i] = new double[]{r.nextDouble() * n, r.nextDouble() * n, 3.0 + Math.pow(r.nextDouble(), 2.0) * 22.0};
      }

      for (int y = 0; y < n; y++) {
         for (int x = 0; x < n; x++) {
            double base = 0.66 + 0.16 * (fbm(x * 0.03, y * 0.03, 5) - 0.5) + 0.07 * (fbm(x * 0.2 + 40.0, y * 0.2, 2) - 0.5);
            base += (r.nextDouble() - 0.5) * 0.08;

            for (double[] c : cr) {
               double dx = x - c[0];
               double dy = y - c[1];
               dx -= Math.round(dx / n) * n;
               dy -= Math.round(dy / n) * n;
               double d = Math.sqrt(dx * dx + dy * dy) / c[2];
               if (d < 1.0) {
                  base *= 0.78 + 0.22 * d - (dy > 0.0 ? 0.06 * (1.0 - d) : 0.0);
               } else if (d < 1.25) {
                  base *= 1.0 + 0.16 * (dy > 0.0 ? 1.0 : 0.4) * (1.25 - d) / 0.25;
               }
            }

            if (r.nextInt(90) == 0) {
               base *= 0.6;
            }

            if (r.nextInt(140) == 0) {
               base *= 1.25;
            }

            int g = Mth.clamp((int)Math.round(base * 255.0), 0, 255);
            img.setPixelRGBA(x, y, ARGB.color(255, g, g, Mth.clamp(g + 4, 0, 255)));
         }
      }

      return regolithTex = register("regolith", img);
   }

   private static ResourceLocation moonGround() {
      if (moonTex != null) {
         return moonTex;
      }

      NativeImage img = new NativeImage(512, 128, true);
      Random cr = new Random(5L);
      double[][] craters = new double[40][];

      for (int i = 0; i < craters.length; i++) {
         craters[i] = new double[]{cr.nextDouble() * 512.0, 10.0 + cr.nextDouble() * 118.0, 3.0 + cr.nextDouble() * 14.0};
      }

      for (int x = 0; x < 512; x++) {
         double edge = 4.0 + 4.0 * fbm(x * 0.03, 7.0, 3) * 2.0;

         for (int y = 0; y < 128; y++) {
            if (!(y < edge)) {
               double n = fbm(x * 0.05, y * 0.08, 4);
               float v = (float)(0.62 + 0.3 * n) * (0.82F + 0.18F * (1.0F - y / 128.0F));

               for (double[] c : craters) {
                  double dx = (x - c[0]) / (c[2] * 1.8);
                  double dy = (y - c[1]) / c[2];
                  double d = dx * dx + dy * dy;
                  if (d < 1.0) {
                     v *= (float)(d < 0.75 ? 0.78 : 1.18);
                  }
               }

               int g = Mth.clamp(Math.round(v * 255.0F), 0, 255);
               img.setPixelRGBA(x, y, ARGB.color(255, g, g, Mth.clamp(g + 6, 0, 255)));
            }
         }
      }

      moonTex = ResourceLocation.fromNamespaceAndPath("sandevistan", "dynamic/showdown_moon");
      Minecraft.getInstance().getTextureManager().register(moonTex, new DynamicTexture(img));
      return moonTex;
   }

   private static int lerpRgb(float k, int a, int b) {
      k = Mth.clamp(k, 0.0F, 1.0F);
      int r = Math.round((a >> 16 & 0xFF) * (1.0F - k) + (b >> 16 & 0xFF) * k);
      int g = Math.round((a >> 8 & 0xFF) * (1.0F - k) + (b >> 8 & 0xFF) * k);
      int bl = Math.round((a & 0xFF) * (1.0F - k) + (b & 0xFF) * k);
      return r << 16 | g << 8 | bl;
   }

   private static double fbm(double x, double y, int octaves) {
      double sum = 0.0;
      double amp = 0.5;
      double norm = 0.0;

      for (int i = 0; i < octaves; i++) {
         sum += amp * noise(x, y);
         norm += amp;
         x *= 2.03;
         y *= 2.03;
         amp *= 0.5;
      }

      return sum / norm;
   }

   private static double noise(double x, double y) {
      int xi = (int)Math.floor(x);
      int yi = (int)Math.floor(y);
      double tx = x - xi;
      double ty = y - yi;
      tx = tx * tx * (3.0 - 2.0 * tx);
      ty = ty * ty * (3.0 - 2.0 * ty);
      double a = hash(xi, yi);
      double b = hash(xi + 1, yi);
      double c = hash(xi, yi + 1);
      double d = hash(xi + 1, yi + 1);
      return Mth.lerp(ty, Mth.lerp(tx, a, b), Mth.lerp(tx, c, d));
   }

   private static double hash(int x, int y) {
      int h = x * 374761393 + y * 668265263;
      h = (h ^ h >>> 13) * 1274126177;
      return ((h ^ h >>> 16) & 65535) / 65535.0;
   }

}
