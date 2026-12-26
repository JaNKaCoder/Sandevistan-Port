package com.smi7i.sandevistan;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record PlsTogglePayload() implements CustomPacketPayload {
   public static final Type<PlsTogglePayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("sandevistan", "pls_toggle"));
   public static final StreamCodec<RegistryFriendlyByteBuf, PlsTogglePayload> CODEC = StreamCodec.unit(new PlsTogglePayload());

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
