package com.smi7i.sandevistan.mech;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record SingularityFxPayload(int player, double x, double y, double z, long fireTime) implements CustomPacketPayload {
   public static final Type<SingularityFxPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_singularity_fx"));
   public static final StreamCodec<RegistryFriendlyByteBuf, SingularityFxPayload> CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT,
      SingularityFxPayload::player,
      ByteBufCodecs.DOUBLE,
      SingularityFxPayload::x,
      ByteBufCodecs.DOUBLE,
      SingularityFxPayload::y,
      ByteBufCodecs.DOUBLE,
      SingularityFxPayload::z,
      ByteBufCodecs.VAR_LONG,
      SingularityFxPayload::fireTime,
      SingularityFxPayload::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
