package com.smi7i.sandevistan.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;

public final class PsychosisSoul {
   public static final boolean ENABLED = true;
   private static final double WALK_SPEED = 0.2;
   private static final double SPRINT_SPEED = 0.28;
   private static final double JUMP = 0.42;
   private static final double GRAVITY = 0.08;
   private static final double LEAVE_BACK = 1.5;
   private static final double LEAVE_UP = 0.6;
   private static final int SOUL_ENTITY_ID = -23117;
   private static RemotePlayer soul;
   private static final double EYE_HEIGHT = 1.62;
   private static Vec3 prevPos = Vec3.ZERO;
   private static Vec3 curPos = Vec3.ZERO;

   private PsychosisSoul() {
   }

   public static void init() {
      ClientTickEvents.END_CLIENT_TICK.register(PsychosisSoul::tick);
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> soul = null);
   }

   public static boolean active() {
      return soul != null;
   }

   public static RemotePlayer soul() {
      return soul;
   }

   private static void tick(Minecraft mc) {
      LocalPlayer player = mc.player;
      boolean want = SandevistanConfig.get().soulMode && ClientSandevistanState.psychosis() && player != null && mc.level != null && player.isAlive();
      if (want && soul == null) {
         leaveBody(mc, player);
      } else if (!want && soul != null) {
         soul = null;
         if (player != null) {
            mc.setCameraEntity(player);
         }

         return;
      }

      if (soul != null) {
         if (soul.level() != mc.level) {
            soul = null;
            mc.setCameraEntity(player);
         } else {
            if (mc.getCameraEntity() != soul) {
               mc.setCameraEntity(soul);
            }

            prevPos = soul.position();
            move(mc.options);
            if (soul.getY() < mc.level.getMinBuildHeight() - 5) {
               soul.setPos(player.getX(), player.getY(), player.getZ());
               soul.setDeltaMovement(Vec3.ZERO);
               soul.setOldPosAndRot();
               prevPos = soul.position();
            }

            curPos = soul.position();
         }
      }
   }

   private static void leaveBody(Minecraft mc, LocalPlayer player) {
      RemotePlayer s = new RemotePlayer(mc.level, player.getGameProfile());
      s.setId(-23117);
      s.noPhysics = false;
      float yaw = player.getYRot();
      Vec3 back = Vec3.directionFromRotation(0.0F, yaw).scale(-1.5);
      s.setPos(player.getX(), player.getY(), player.getZ());
      s.move(MoverType.SELF, new Vec3(back.x, 0.6, back.z));
      s.setYRot(yaw);
      s.setXRot(player.getXRot() + 10.0F);
      s.setYHeadRot(yaw);
      s.setOldPosAndRot();
      soul = s;
      prevPos = curPos = s.position();
      mc.setCameraEntity(s);
   }

   private static void move(Options options) {
      soul.setOldPosAndRot();
      // 1.21.1 has no separate remote avatar render state; movement is updated on the RemotePlayer itself.
      float forward = (options.keyUp.isDown() ? 1 : 0) - (options.keyDown.isDown() ? 1 : 0);
      float strafe = (options.keyLeft.isDown() ? 1 : 0) - (options.keyRight.isDown() ? 1 : 0);
      double speed = options.keySprint.isDown() && forward > 0.0F ? 0.28 : 0.2;
      double len = Math.sqrt(forward * forward + strafe * strafe);
      double tx = 0.0;
      double tz = 0.0;
      if (len > 0.0) {
         float yawRad = soul.getYRot() * (float) (Math.PI / 180.0);
         double f = forward / len * speed;
         double s = strafe / len * speed;
         tx = s * Mth.cos(yawRad) - f * Mth.sin(yawRad);
         tz = f * Mth.cos(yawRad) + s * Mth.sin(yawRad);
      }

      Vec3 v = soul.getDeltaMovement();
      double vx = v.x + (tx - v.x) * 0.5;
      double vz = v.z + (tz - v.z) * 0.5;
      double vy = soul.onGround() && options.keyJump.isDown() ? 0.42 : (v.y - 0.08) * 0.98;
      soul.setDeltaMovement(vx, vy, vz);
      soul.move(MoverType.SELF, soul.getDeltaMovement());
      if (soul.onGround() && soul.getDeltaMovement().y < 0.0) {
         soul.setDeltaMovement(soul.getDeltaMovement().x, 0.0, soul.getDeltaMovement().z);
      }

      float bob = soul.onGround() ? (float)Math.min(0.1, soul.getDeltaMovement().horizontalDistance()) : 0.0F;
      // Walk bobbing is derived by the native renderer from the entity's walk animation.
   }

   public static float yaw() {
      return soul != null ? soul.getYRot() : 0.0F;
   }

   public static float pitch() {
      return soul != null ? soul.getXRot() : 0.0F;
   }

   public static Vec3 eyePosition(float partialTick) {
      return prevPos.lerp(curPos, partialTick).add(0.0, 1.62, 0.0);
   }

   public static void turn(double dx, double dy) {
      if (soul != null) {
         soul.turn(dx, dy);
         soul.setYHeadRot(soul.getYRot());
      }
   }
}
