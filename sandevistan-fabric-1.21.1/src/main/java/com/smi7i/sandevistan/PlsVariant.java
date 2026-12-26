package com.smi7i.sandevistan;

import net.minecraft.ChatFormatting;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public enum PlsVariant {
   PHYSICAL(
      "pls_physical",
      "ФИЗИЧЕСКАЯ",
      12,
      2.5F,
      3.5F,
      18.0F,
      24.0F,
      180,
      16751656,
      16769690,
      ChatFormatting.GOLD,
      false,
      ResourceLocation.fromNamespaceAndPath("sandevistan", "pls_arm_physical")
   ),
   THERMAL(
      "pls_thermal",
      "ОГНЕННАЯ",
      14,
      2.5F,
      3.5F,
      16.0F,
      22.0F,
      190,
      16731668,
      16758860,
      ChatFormatting.RED,
      false,
      ResourceLocation.fromNamespaceAndPath("sandevistan", "pls_arm_thermal")
   ),
   ELECTRIC(
      "pls_electric",
      "ЭЛЕКТРИЧЕСКАЯ (ЭМИ)",
      16,
      2.5F,
      3.5F,
      15.0F,
      20.5F,
      200,
      2680063,
      12122367,
      ChatFormatting.AQUA,
      false,
      ResourceLocation.fromNamespaceAndPath("sandevistan", "pls_arm_electric")
   ),
   MAINE(
      "pls_maine",
      "КУЛЬТОВАЯ // МЕЙН",
      24,
      4.5F,
      6.0F,
      32.0F,
      42.0F,
      170,
      16718908,
      16107576,
      ChatFormatting.RED,
      true,
      ResourceLocation.fromNamespaceAndPath("sandevistan", "pls_arm_maine")
   );

   public final String itemId;
   public final String ruTag;
   public final int capacityWeight;
   public final float baseExplosionPower;
   public final float chargedExplosionPower;
   public final float baseBonusDamage;
   public final float chargedBonusDamage;
   public final int baseCooldownTicks;
   public final int primaryColor;
   public final int glowColor;
   public final ChatFormatting tooltipColor;
   public final boolean iconic;
   public final ResourceLocation armModel;

   PlsVariant(
      String itemId,
      String ruTag,
      int capacityWeight,
      float baseExplosionPower,
      float chargedExplosionPower,
      float baseBonusDamage,
      float chargedBonusDamage,
      int baseCooldownTicks,
      int primaryColor,
      int glowColor,
      ChatFormatting tooltipColor,
      boolean iconic,
      ResourceLocation armModel
   ) {
      this.itemId = itemId;
      this.ruTag = ruTag;
      this.capacityWeight = capacityWeight;
      this.baseExplosionPower = baseExplosionPower;
      this.chargedExplosionPower = chargedExplosionPower;
      this.baseBonusDamage = baseBonusDamage;
      this.chargedBonusDamage = chargedBonusDamage;
      this.baseCooldownTicks = baseCooldownTicks;
      this.primaryColor = primaryColor;
      this.glowColor = glowColor;
      this.tooltipColor = tooltipColor;
      this.iconic = iconic;
      this.armModel = armModel;
   }

   public float explosionPower(boolean charged) {
      return charged ? this.chargedExplosionPower : this.baseExplosionPower;
   }

   public float bonusDamage(boolean charged) {
      return charged ? this.chargedBonusDamage : this.baseBonusDamage;
   }

   @Nullable
   public static PlsVariant fromStack(@Nullable ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         return stack.getItem() instanceof PlsItem item ? item.getVariant() : null;
      } else {
         return null;
      }
   }

   public static PlsVariant byOrdinal(int ord) {
      PlsVariant[] vals = values();
      return ord >= 0 && ord < vals.length ? vals[ord] : PHYSICAL;
   }
}
