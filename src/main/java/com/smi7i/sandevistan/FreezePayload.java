package com.smi7i.sandevistan;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record FreezePayload(float timeScale) implements CustomPacketPayload {
   public static final Type<FreezePayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("sandevistan", "freeze"));
   public static final StreamCodec<RegistryFriendlyByteBuf, FreezePayload> CODEC = StreamCodec.composite(
      ByteBufCodecs.FLOAT, FreezePayload::timeScale, FreezePayload::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
