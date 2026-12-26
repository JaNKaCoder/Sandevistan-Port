package com.smi7i.sandevistan.client;

import com.smi7i.sandevistan.FreezePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.minecraft.network.protocol.Packet;
import net.minecraft.util.Mth;

public final class PlayerFreeze {
   private static volatile float timeScale = 1.0F;

   private PlayerFreeze() {
   }

   public static void init() {
      ClientPlayNetworking.registerGlobalReceiver(FreezePayload.TYPE, (payload, context) -> timeScale = Mth.clamp(payload.timeScale(), 0.1F, 1.0F));
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> timeScale = 1.0F);
   }

   public static float timeScale() {
      return timeScale;
   }

   public static boolean isSlowed() {
      return timeScale < 0.99F;
   }

   public static boolean frozen() {
      return false;
   }

   public static boolean shouldBuffer(Packet<?> packet, Object listener) {
      return false;
   }

   public static boolean replaying() {
      return false;
   }
}
