package com.smi7i.sandevistan;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record QuickhackUploadPayload(int targetEntityId, int quickhackOrdinal) implements CustomPacketPayload {
   public static final Type<QuickhackUploadPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("sandevistan", "quickhack_upload"));
   public static final StreamCodec<RegistryFriendlyByteBuf, QuickhackUploadPayload> CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT,
      QuickhackUploadPayload::targetEntityId,
      ByteBufCodecs.VAR_INT,
      QuickhackUploadPayload::quickhackOrdinal,
      QuickhackUploadPayload::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
