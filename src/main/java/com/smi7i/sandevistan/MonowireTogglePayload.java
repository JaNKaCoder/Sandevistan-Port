package com.smi7i.sandevistan;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record MonowireTogglePayload() implements CustomPacketPayload {
   public static final Type<MonowireTogglePayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("sandevistan", "monowire_toggle"));
   public static final StreamCodec<RegistryFriendlyByteBuf, MonowireTogglePayload> CODEC = StreamCodec.unit(new MonowireTogglePayload());

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
