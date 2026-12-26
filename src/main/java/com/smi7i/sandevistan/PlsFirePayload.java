package com.smi7i.sandevistan;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record PlsFirePayload(boolean charged) implements CustomPacketPayload {
   public static final Type<PlsFirePayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("sandevistan", "pls_fire"));
   public static final StreamCodec<RegistryFriendlyByteBuf, PlsFirePayload> CODEC = StreamCodec.of(
      (buf, p) -> buf.writeBoolean(p.charged), buf -> new PlsFirePayload(buf.readBoolean())
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
