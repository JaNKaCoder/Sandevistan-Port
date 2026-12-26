package com.smi7i.sandevistan;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record GorillaSlamPayload(boolean airborne) implements CustomPacketPayload {
   public static final Type<GorillaSlamPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("sandevistan", "gorilla_slam"));
   public static final StreamCodec<RegistryFriendlyByteBuf, GorillaSlamPayload> CODEC = StreamCodec.composite(
      ByteBufCodecs.BOOL, GorillaSlamPayload::airborne, GorillaSlamPayload::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
