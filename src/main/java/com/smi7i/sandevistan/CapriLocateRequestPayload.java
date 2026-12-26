package com.smi7i.sandevistan;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record CapriLocateRequestPayload(String category, String target) implements CustomPacketPayload {
   public static final Type<CapriLocateRequestPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("sandevistan", "capri_locate_request"));
   public static final StreamCodec<RegistryFriendlyByteBuf, CapriLocateRequestPayload> CODEC = StreamCodec.of((buf, p) -> {
      buf.writeUtf(p.category == null ? "" : p.category, 32);
      buf.writeUtf(p.target == null ? "" : p.target, 128);
   }, buf -> new CapriLocateRequestPayload(buf.readUtf(32), buf.readUtf(128)));

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
