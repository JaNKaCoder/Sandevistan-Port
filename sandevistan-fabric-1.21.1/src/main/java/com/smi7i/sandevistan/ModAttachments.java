package com.smi7i.sandevistan;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

public class ModAttachments {
   public static final AttachmentType<ItemStack> IMPLANT = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "implant"),
      builder -> builder.persistent(ItemStack.OPTIONAL_CODEC)
         .initializer(() -> ItemStack.EMPTY)
         .copyOnDeath()
         .syncWith(ItemStack.OPTIONAL_STREAM_CODEC, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<ItemStack> HEAD_IMPLANT = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "head_implant"),
      builder -> builder.persistent(ItemStack.OPTIONAL_CODEC)
         .initializer(() -> ItemStack.EMPTY)
         .copyOnDeath()
         .syncWith(ItemStack.OPTIONAL_STREAM_CODEC, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<ItemStack> ARMS_IMPLANT = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "arms_implant"),
      builder -> builder.persistent(ItemStack.OPTIONAL_CODEC)
         .initializer(() -> ItemStack.EMPTY)
         .copyOnDeath()
         .syncWith(ItemStack.OPTIONAL_STREAM_CODEC, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<ItemStack> LEGS_IMPLANT = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "legs_implant"),
      builder -> builder.persistent(ItemStack.OPTIONAL_CODEC)
         .initializer(() -> ItemStack.EMPTY)
         .copyOnDeath()
         .syncWith(ItemStack.OPTIONAL_STREAM_CODEC, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<ItemStack> SKIN_IMPLANT = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "skin_implant"),
      builder -> builder.persistent(ItemStack.OPTIONAL_CODEC)
         .initializer(() -> ItemStack.EMPTY)
         .copyOnDeath()
         .syncWith(ItemStack.OPTIONAL_STREAM_CODEC, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<Boolean> COGNITIVE_SHIELD_ACTIVE = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "cognitive_shield_active"),
      builder -> builder.initializer(() -> false).syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<Integer> IMMUNOBLOCKER_TICKS = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "immunoblocker_ticks"),
      builder -> builder.initializer(() -> 0).syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<Boolean> DAVID_OVERLOAD = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "david_overload"),
      builder -> builder.initializer(() -> false).syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<PerkData> PERKS = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "perks"),
      builder -> builder.persistent(PerkData.CODEC)
         .initializer(() -> PerkData.EMPTY)
         .copyOnDeath()
         .syncWith(PerkData.STREAM_CODEC, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<Integer> EDGERUNNER_FURY_TICKS = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "edgerunner_fury_ticks"),
      builder -> builder.initializer(() -> 0).syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<Boolean> MECH = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "mech"),
      builder -> builder.persistent(Codec.BOOL).initializer(() -> false).syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<Integer> MECH_TICKS = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_ticks"), builder -> builder.persistent(Codec.INT).initializer(() -> 0)
   );
   public static final AttachmentType<Integer> MECH_DOSES = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_doses"),
      builder -> builder.persistent(Codec.INT).initializer(() -> 0).syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<Integer> MECH_LOST = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_lost"),
      builder -> builder.persistent(Codec.INT).initializer(() -> 0).syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<Long> MECH_ATTACK_START = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_attack_start"),
      builder -> builder.initializer(() -> 0L).syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<Integer> MECH_ATTACK_SPEED = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_attack_speed"),
      builder -> builder.initializer(() -> 1).syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<Long> MECH_EQUIP_START = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_equip_start"),
      builder -> builder.initializer(() -> 0L).syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<Long> MECH_BOARD_START = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_board_start"),
      builder -> builder.initializer(() -> 0L).syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<Long> MECH_SKILL_START = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_skill_start"),
      builder -> builder.initializer(() -> 0L).syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<Long> MECH_METEOR_START = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_meteor_start"),
      builder -> builder.initializer(() -> 0L).syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<Long> MECH_DEATH_START = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_death_start"),
      builder -> builder.initializer(() -> 0L).syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<Long> CYBERPSYCHOSIS_DEATH_START = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "cyberpsychosis_death_start"),
      builder -> builder.initializer(() -> 0L).persistent(Codec.LONG)
         .syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<Long> MECH_PUSH_START = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_push_start"),
      builder -> builder.initializer(() -> 0L).syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<Long> MECH_SING_START = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_sing_start"),
      builder -> builder.initializer(() -> 0L).syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<Long> MECH_SING_FIRE = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_sing_fire"),
      builder -> builder.initializer(() -> 0L).syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<Long> MECH_METEOR_DROP = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_meteor_drop"),
      builder -> builder.initializer(() -> 0L).syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<Long> MECH_SHOWDOWN_START = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_showdown_start"),
      builder -> builder.initializer(() -> 0L).persistent(Codec.LONG)
         .syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<Boolean> MECH_SHOWDOWN_DONE = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_showdown_done"),
      builder -> builder.initializer(() -> false).persistent(Codec.BOOL).syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<Boolean> MANTIS_ACTIVE = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "mantis_active"),
      builder -> builder.initializer(() -> false).syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<Integer> GORILLA_CHARGE = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "gorilla_charge"),
      builder -> builder.initializer(() -> 0).syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<Boolean> MONOWIRE_ACTIVE = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "monowire_active"),
      builder -> builder.initializer(() -> false).syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<Integer> MONOWIRE_CHARGE = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "monowire_charge"),
      builder -> builder.initializer(() -> 100).syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<Boolean> PLS_ACTIVE = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "pls_active"),
      builder -> builder.initializer(() -> false).syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<Float> CYBERDECK_RAM = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "cyberdeck_ram"),
      builder -> builder.initializer(() -> -1.0F).syncWith(ByteBufCodecs.FLOAT, AttachmentSyncPredicate.all())
   );
   public static final AttachmentType<Integer> SELECTED_QUICKHACK = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("sandevistan", "selected_quickhack"),
      builder -> builder.initializer(() -> 0).syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all())
   );

   public static boolean isCognitiveShieldActive(Entity entity) {
      return Boolean.TRUE.equals(entity.getAttached(COGNITIVE_SHIELD_ACTIVE));
   }

   public static int immunoblockerTicks(Entity entity) {
      Integer v = (Integer)entity.getAttached(IMMUNOBLOCKER_TICKS);
      return v != null ? v : 0;
   }

   public static boolean isDavidOverload(Entity entity) {
      return Boolean.TRUE.equals(entity.getAttached(DAVID_OVERLOAD));
   }

   public static int edgerunnerFuryTicks(Entity entity) {
      Integer v = (Integer)entity.getAttached(EDGERUNNER_FURY_TICKS);
      return v != null ? v : 0;
   }

   public static boolean isMantisActive(Entity entity) {
      return Boolean.TRUE.equals(entity.getAttached(MANTIS_ACTIVE));
   }

   public static int gorillaCharge(Entity entity) {
      Integer v = (Integer)entity.getAttached(GORILLA_CHARGE);
      return v != null ? v : 0;
   }

   public static boolean isMonowireActive(Entity entity) {
      return Boolean.TRUE.equals(entity.getAttached(MONOWIRE_ACTIVE));
   }

   public static int monowireCharge(Entity entity) {
      Integer v = (Integer)entity.getAttached(MONOWIRE_CHARGE);
      return v != null ? v : 100;
   }

   public static boolean isPlsActive(Entity entity) {
      return Boolean.TRUE.equals(entity.getAttached(PLS_ACTIVE));
   }

   public static float cyberdeckRam(Entity entity) {
      Float v = (Float)entity.getAttached(CYBERDECK_RAM);
      return v != null ? v : -1.0F;
   }

   public static int selectedQuickhack(Entity entity) {
      Integer v = (Integer)entity.getAttached(SELECTED_QUICKHACK);
      return v != null ? v : 0;
   }

   public static boolean hasMech(Entity entity) {
      return Boolean.TRUE.equals(entity.getAttached(MECH));
   }

   public static void init() {
   }
}
