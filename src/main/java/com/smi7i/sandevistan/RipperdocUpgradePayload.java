package com.smi7i.sandevistan;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record RipperdocUpgradePayload(boolean equipped, int slotIndex) implements CustomPacketPayload {
   public static final Type<RipperdocUpgradePayload> TYPE = new Type(Sandevistan.id("ripperdoc_upgrade"));
   public static final StreamCodec<RegistryFriendlyByteBuf, RipperdocUpgradePayload> CODEC = StreamCodec.composite(
      ByteBufCodecs.BOOL, RipperdocUpgradePayload::equipped, ByteBufCodecs.VAR_INT, RipperdocUpgradePayload::slotIndex, RipperdocUpgradePayload::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
