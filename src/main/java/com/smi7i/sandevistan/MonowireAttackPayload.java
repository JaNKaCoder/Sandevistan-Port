package com.smi7i.sandevistan;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record MonowireAttackPayload(boolean heavy, boolean swingRight) implements CustomPacketPayload {
   public static final Type<MonowireAttackPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("sandevistan", "monowire_attack"));
   public static final StreamCodec<RegistryFriendlyByteBuf, MonowireAttackPayload> CODEC = StreamCodec.composite(
      ByteBufCodecs.BOOL, MonowireAttackPayload::heavy, ByteBufCodecs.BOOL, MonowireAttackPayload::swingRight, MonowireAttackPayload::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
