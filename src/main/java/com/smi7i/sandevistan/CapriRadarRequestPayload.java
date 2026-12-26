package com.smi7i.sandevistan;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record CapriRadarRequestPayload(String query, int radius) implements CustomPacketPayload {
   public static final Type<CapriRadarRequestPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("sandevistan", "capri_radar_request"));
   public static final StreamCodec<RegistryFriendlyByteBuf, CapriRadarRequestPayload> CODEC = StreamCodec.of((buf, p) -> {
      buf.writeUtf(p.query == null ? "" : p.query, 64);
      buf.writeVarInt(p.radius);
   }, buf -> new CapriRadarRequestPayload(buf.readUtf(64), buf.readVarInt()));

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
