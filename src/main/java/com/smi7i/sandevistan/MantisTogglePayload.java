package com.smi7i.sandevistan;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record MantisTogglePayload() implements CustomPacketPayload {
   public static final Type<MantisTogglePayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("sandevistan", "mantis_toggle"));
   public static final StreamCodec<RegistryFriendlyByteBuf, MantisTogglePayload> CODEC = StreamCodec.unit(new MantisTogglePayload());

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
