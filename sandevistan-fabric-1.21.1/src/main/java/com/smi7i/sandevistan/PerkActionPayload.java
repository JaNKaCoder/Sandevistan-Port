package com.smi7i.sandevistan;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record PerkActionPayload(int action, String nodeId) implements CustomPacketPayload {
   public static final int ACTION_UPGRADE = 0;
   public static final int ACTION_CONVERT_XP = 1;
   public static final int ACTION_RESPEC = 2;
   public static final Type<PerkActionPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("sandevistan", "perk_action"));
   public static final StreamCodec<RegistryFriendlyByteBuf, PerkActionPayload> CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT, PerkActionPayload::action, ByteBufCodecs.STRING_UTF8, PerkActionPayload::nodeId, PerkActionPayload::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
