package com.smi7i.sandevistan;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record KiroshiStatePayload(boolean scannerActive, int priorityTargetId) implements CustomPacketPayload {
   public static final Type<KiroshiStatePayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("sandevistan", "kiroshi_state"));
   public static final StreamCodec<RegistryFriendlyByteBuf, KiroshiStatePayload> CODEC = StreamCodec.composite(
      ByteBufCodecs.BOOL, KiroshiStatePayload::scannerActive, ByteBufCodecs.VAR_INT, KiroshiStatePayload::priorityTargetId, KiroshiStatePayload::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
