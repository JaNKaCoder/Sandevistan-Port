package com.smi7i.sandevistan;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record StatePayload(boolean active, int ticksLeft, int streak, int overheatTicks, int psychosisTicks, int defragTicks) implements CustomPacketPayload {
   public static final Type<StatePayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("sandevistan", "state"));
   public static final StreamCodec<RegistryFriendlyByteBuf, StatePayload> CODEC = StreamCodec.composite(
      ByteBufCodecs.BOOL,
      StatePayload::active,
      ByteBufCodecs.VAR_INT,
      StatePayload::ticksLeft,
      ByteBufCodecs.VAR_INT,
      StatePayload::streak,
      ByteBufCodecs.VAR_INT,
      StatePayload::overheatTicks,
      ByteBufCodecs.VAR_INT,
      StatePayload::psychosisTicks,
      ByteBufCodecs.VAR_INT,
      StatePayload::defragTicks,
      StatePayload::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
