package com.smi7i.sandevistan.mech;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record MechStatePayload(
   int ticks,
   int doses,
   int attackCooldown,
   int summonCooldown,
   int dashCooldown,
   int skillCooldown,
   int meteorCooldown,
   int singularityCooldown,
   int pushCooldown
) implements CustomPacketPayload {
   public static final Type<MechStatePayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_state"));
   public static final StreamCodec<RegistryFriendlyByteBuf, MechStatePayload> CODEC = StreamCodec.of(
      (buf, payload) -> {
         buf.writeVarInt(payload.ticks());
         buf.writeVarInt(payload.doses());
         buf.writeVarInt(payload.attackCooldown());
         buf.writeVarInt(payload.summonCooldown());
         buf.writeVarInt(payload.dashCooldown());
         buf.writeVarInt(payload.skillCooldown());
         buf.writeVarInt(payload.meteorCooldown());
         buf.writeVarInt(payload.singularityCooldown());
         buf.writeVarInt(payload.pushCooldown());
      },
      buf -> new MechStatePayload(
         buf.readVarInt(),
         buf.readVarInt(),
         buf.readVarInt(),
         buf.readVarInt(),
         buf.readVarInt(),
         buf.readVarInt(),
         buf.readVarInt(),
         buf.readVarInt(),
         buf.readVarInt()
      )
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
