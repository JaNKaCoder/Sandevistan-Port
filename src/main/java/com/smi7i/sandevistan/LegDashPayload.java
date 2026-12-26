package com.smi7i.sandevistan;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record LegDashPayload(boolean sandevistanBoosted) implements CustomPacketPayload {
   public static final Type<LegDashPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("sandevistan", "leg_dash"));
   public static final StreamCodec<RegistryFriendlyByteBuf, LegDashPayload> CODEC = StreamCodec.composite(
      ByteBufCodecs.BOOL, LegDashPayload::sandevistanBoosted, LegDashPayload::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
