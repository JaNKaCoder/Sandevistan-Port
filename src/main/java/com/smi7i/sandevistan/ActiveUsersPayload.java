package com.smi7i.sandevistan;

import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record ActiveUsersPayload(List<Integer> activeIds, List<Integer> psychosisIds) implements CustomPacketPayload {
   public static final Type<ActiveUsersPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("sandevistan", "active_users"));
   public static final StreamCodec<RegistryFriendlyByteBuf, ActiveUsersPayload> CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()),
      ActiveUsersPayload::activeIds,
      ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()),
      ActiveUsersPayload::psychosisIds,
      ActiveUsersPayload::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
