package com.smi7i.sandevistan;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record CapriWaypointPayload(boolean found, String displayName, int x, int y, int z) implements CustomPacketPayload {
   public static final Type<CapriWaypointPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("sandevistan", "capri_waypoint"));
   public static final StreamCodec<RegistryFriendlyByteBuf, CapriWaypointPayload> CODEC = StreamCodec.of((buf, p) -> {
      buf.writeBoolean(p.found);
      buf.writeUtf(p.displayName == null ? "" : p.displayName, 128);
      buf.writeInt(p.x);
      buf.writeInt(p.y);
      buf.writeInt(p.z);
   }, buf -> new CapriWaypointPayload(buf.readBoolean(), buf.readUtf(128), buf.readInt(), buf.readInt(), buf.readInt()));

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
