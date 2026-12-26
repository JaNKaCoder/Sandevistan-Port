package com.smi7i.sandevistan.mech;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record SummonMechPayload() implements CustomPacketPayload {
   public static final Type<SummonMechPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("sandevistan", "summon_mech"));
   public static final StreamCodec<RegistryFriendlyByteBuf, SummonMechPayload> CODEC = StreamCodec.unit(new SummonMechPayload());

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
