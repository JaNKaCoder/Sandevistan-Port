package com.smi7i.sandevistan.mech;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record InjectPayload() implements CustomPacketPayload {
   public static final Type<InjectPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_inject"));
   public static final StreamCodec<RegistryFriendlyByteBuf, InjectPayload> CODEC = StreamCodec.unit(new InjectPayload());

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
