package com.smi7i.sandevistan.mech;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record MechFxPayload(int kind, double x, double y, double z, float yaw, int power, int ground, long[] blocks, int[] states)
   implements CustomPacketPayload {
   public static final int LAND = 0;
   public static final int HIT = 1;
   public static final int SLAM = 2;
   public static final int WAVE = 3;
   public static final int EJECT = 4;
   public static final int DASH = 5;
   public static final int DASH_END = 6;
   public static final int SUIT_EXPLODE = 7;
   public static final int LEVITATE = 8;
   public static final int ABSORB = 9;
   public static final int PULL = 10;
   public static final Type<MechFxPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_fx"));
   public static final StreamCodec<RegistryFriendlyByteBuf, MechFxPayload> CODEC = StreamCodec.of((buf, p) -> {
      buf.writeByte(p.kind);
      buf.writeDouble(p.x);
      buf.writeDouble(p.y);
      buf.writeDouble(p.z);
      buf.writeFloat(p.yaw);
      buf.writeByte(p.power);
      buf.writeVarInt(p.ground);
      buf.writeVarInt(p.blocks.length);

      for (int i = 0; i < p.blocks.length; i++) {
         buf.writeLong(p.blocks[i]);
         buf.writeVarInt(p.states[i]);
      }
   }, buf -> {
      int kind = buf.readByte();
      double x = buf.readDouble();
      double y = buf.readDouble();
      double z = buf.readDouble();
      float yaw = buf.readFloat();
      int power = buf.readByte();
      int ground = buf.readVarInt();
      int n = Math.min(buf.readVarInt(), 4096);
      long[] blocks = new long[n];
      int[] states = new int[n];

      for (int i = 0; i < n; i++) {
         blocks[i] = buf.readLong();
         states[i] = buf.readVarInt();
      }

      return new MechFxPayload(kind, x, y, z, yaw, power, ground, blocks, states);
   });

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
