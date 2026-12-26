package com.smi7i.sandevistan;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record CapriRedstoneHackPayload(BlockPos pos, int mode) implements CustomPacketPayload {
   public static final int MODE_TOGGLE = 0;
   public static final int MODE_OVERLOAD_LOCK = 1;
   public static final Type<CapriRedstoneHackPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("sandevistan", "capri_redstone_hack"));
   public static final StreamCodec<RegistryFriendlyByteBuf, CapriRedstoneHackPayload> CODEC = StreamCodec.of((buf, p) -> {
      buf.writeBlockPos(p.pos);
      buf.writeVarInt(p.mode);
   }, buf -> new CapriRedstoneHackPayload(buf.readBlockPos(), buf.readVarInt()));

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
