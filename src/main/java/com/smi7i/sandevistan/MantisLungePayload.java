package com.smi7i.sandevistan;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record MantisLungePayload(int targetEntityId) implements CustomPacketPayload {
   public static final Type<MantisLungePayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("sandevistan", "mantis_lunge"));
   public static final StreamCodec<RegistryFriendlyByteBuf, MantisLungePayload> CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT, MantisLungePayload::targetEntityId, MantisLungePayload::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
