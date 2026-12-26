package com.smi7i.sandevistan.client;

import com.smi7i.sandevistan.client.mech.MechClient;
import com.smi7i.sandevistan.client.mech.MechShowdownClient;
import com.smi7i.sandevistan.mech.ParryPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class ParryClient {
   private ParryClient() {
   }

   public static void init() {
      ClientTickEvents.START_CLIENT_TICK.register(ParryClient::tick);
   }

   private static boolean enabled(Minecraft mc) {
      if (mc.player == null || mc.level == null || !mc.player.isAlive() || mc.gui.screen() != null) {
         return false;
      } else {
         return !ClientSandevistanState.psychosis() && !MechShowdownClient.locked() ? ClientSandevistanState.active || MechClient.localInMech() : false;
      }
   }

   private static void tick(Minecraft mc) {
      if (enabled(mc)) {
         Projectile target = find(mc);
         if (target != null) {
            boolean bat = false;
            boolean reflect = false;

            while (mc.options.keyAttack.consumeClick()) {
               bat = true;
            }

            while (mc.options.keyUse.consumeClick()) {
               reflect = true;
            }

            if (bat || reflect) {
               ClientPlayNetworking.send(new ParryPayload(target.getId(), reflect));
               Vec3 eye = mc.player.getEyePosition();
               HitBurst.spawn(target.position(), target.position().subtract(eye).normalize());
            }
         }
      }
   }

   private static Projectile find(Minecraft mc) {
      Vec3 eye = mc.player.getEyePosition();
      Vec3 look = mc.player.getLookAngle();
      double reach = 8.0;
      Projectile best = null;
      double bestScore = Double.MAX_VALUE;

      for (Projectile p : mc.level.getEntitiesOfClass(Projectile.class, new AABB(eye, eye).inflate(reach))) {
         if (p.isAlive() && p.getOwner() != mc.player) {
            Vec3 v = p.getDeltaMovement();
            if (!(v.lengthSqr() < 0.0025)) {
               Vec3 to = p.position().subtract(eye);
               double d = to.length();
               if (!(d > reach)) {
                  double dot = d < 1.5 ? 1.0 : to.normalize().dot(look);
                  if (!(dot < 0.55)) {
                     double score = d * (1.6 - dot);
                     if (score < bestScore) {
                        bestScore = score;
                        best = p;
                     }
                  }
               }
            }
         }
      }

      return best;
   }
}
