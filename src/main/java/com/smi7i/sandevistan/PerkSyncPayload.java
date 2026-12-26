package com.smi7i.sandevistan;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record PerkSyncPayload(PerkData data, int eventKind) implements CustomPacketPayload {
   public static final int EVENT_SYNC = 0;
   public static final int EVENT_CRED_LEVEL_UP = 1;
   public static final int EVENT_BLOOD_DANCE_RESET = 2;
   public static final int EVENT_OVERCLOCK_FLASH = 3;
   public static final int EVENT_EDGERUNNER_FURY = 4;
   public static final Type<PerkSyncPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("sandevistan", "perk_sync"));
   public static final StreamCodec<RegistryFriendlyByteBuf, PerkSyncPayload> CODEC = StreamCodec.composite(
      PerkData.STREAM_CODEC, PerkSyncPayload::data, ByteBufCodecs.VAR_INT, PerkSyncPayload::eventKind, PerkSyncPayload::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
