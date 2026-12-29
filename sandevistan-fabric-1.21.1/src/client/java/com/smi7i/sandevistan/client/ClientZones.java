package com.smi7i.sandevistan.client;

import com.smi7i.sandevistan.ActiveUsersPayload;
import com.smi7i.sandevistan.TimeDilation;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class ClientZones {
   private static final Set<Integer> ACTIVE = new HashSet<>();
   private static final Set<Integer> PSYCHOSIS = new HashSet<>();
   private static final List<Vec3> CENTERS = new ArrayList<>();
   private static long counter;
   private static boolean stepTick = true;

   private ClientZones() {
   }

   public static void init() {
      ClientPlayNetworking.registerGlobalReceiver(ActiveUsersPayload.TYPE, (payload, context) -> {
         ACTIVE.clear();
         ACTIVE.addAll(payload.activeIds());
         PSYCHOSIS.clear();
         PSYCHOSIS.addAll(payload.psychosisIds());
      });
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> {
         ACTIVE.clear();
         PSYCHOSIS.clear();
         CENTERS.clear();
      });
      ClientTickEvents.START_CLIENT_TICK.register(ClientZones::tick);
      TimeDilation.clientFrozen = e -> !stepTick && inZone(e);
      TimeDilation.clientInZone = ClientZones::inZone;
   }

   private static void tick(Minecraft mc) {
      CENTERS.clear();
      if (mc.level != null && mc.player != null) {
         // Real cyberpsychosis runs Sandevistan forced-active, so the local player must create a
         // slow-motion zone too (hack-induced psychosis has active=false and adds no center).
         if (ClientSandevistanState.active) {
            CENTERS.add(mc.player.position());
         }

         for (int id : ACTIVE) {
            if (id != mc.player.getId()) {
               Entity e = mc.level.getEntity(id);
               if (e != null) {
                  CENTERS.add(e.position());
               }
            }
         }

         boolean was = stepTick;
         counter++;
         stepTick = CENTERS.isEmpty() || counter % 20L == 0L;
         if (!CENTERS.isEmpty() && stepTick) {
            SlowMotionClient.onStep();
         }

         if (CENTERS.isEmpty() && !was) {
            SlowMotionClient.onStep();
         }
      }
   }

   public static boolean isActive(int entityId) {
      return ACTIVE.contains(entityId);
   }

   public static boolean isPsychosis(int entityId) {
      return PSYCHOSIS.contains(entityId);
   }

   public static boolean anyZone() {
      return !CENTERS.isEmpty();
   }

   public static boolean isStepTick() {
      return stepTick;
   }

   public static boolean inZone(Vec3 pos) {
      double r2 = 900.0;

      for (Vec3 c : CENTERS) {
         if (c.distanceToSqr(pos) <= r2) {
            return true;
         }
      }

      return false;
   }

   public static boolean inZone(Entity e) {
      return !CENTERS.isEmpty() && !(e instanceof Player) && e.countPlayerPassengers() <= 0 ? inZone(e.position()) : false;
   }

   public static boolean localInZone() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null && !CENTERS.isEmpty() && inZone(mc.player.position());
   }
}
