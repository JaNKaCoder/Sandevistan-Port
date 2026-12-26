package com.smi7i.sandevistan;

import net.minecraft.ChatFormatting;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public enum GorillaVariant {
   PHYSICAL(
      "gorilla_arms",
      10.5,
      1.6,
      15.0F,
      false,
      14082283,
      16732754,
      ChatFormatting.WHITE,
      ResourceLocation.fromNamespaceAndPath("sandevistan", "gorilla_arm_gauntlet"),
      null
   ),
   THERMAL(
      "gorilla_arms_thermal",
      8.5,
      1.1,
      13.0F,
      true,
      16738842,
      16773792,
      ChatFormatting.GOLD,
      ResourceLocation.fromNamespaceAndPath("sandevistan", "gorilla_arm_gauntlet_thermal"),
      ResourceLocation.fromNamespaceAndPath("sandevistan", "gorilla_arm_gauntlet_thermal_glow")
   ),
   ELECTRIC(
      "gorilla_arms_electric",
      8.5,
      1.1,
      13.0F,
      true,
      2676991,
      12122367,
      ChatFormatting.AQUA,
      ResourceLocation.fromNamespaceAndPath("sandevistan", "gorilla_arm_gauntlet_electric"),
      ResourceLocation.fromNamespaceAndPath("sandevistan", "gorilla_arm_gauntlet_electric_glow")
   );

   public final String itemId;
   public final double damageBonus;
   public final double knockbackBonus;
   public final float slamDamage;
   public final boolean hasGlow;
   public final int hudColor;
   public final int hudPeakColor;
   public final ChatFormatting tooltipColor;
   public final ResourceLocation gauntletModel;
   @Nullable
   public final ResourceLocation gauntletGlowModel;

   GorillaVariant(
      String itemId,
      double damageBonus,
      double knockbackBonus,
      float slamDamage,
      boolean hasGlow,
      int hudColor,
      int hudPeakColor,
      ChatFormatting tooltipColor,
      ResourceLocation gauntletModel,
      @Nullable ResourceLocation gauntletGlowModel
   ) {
      this.itemId = itemId;
      this.damageBonus = damageBonus;
      this.knockbackBonus = knockbackBonus;
      this.slamDamage = slamDamage;
      this.hasGlow = hasGlow;
      this.hudColor = hudColor;
      this.hudPeakColor = hudPeakColor;
      this.tooltipColor = tooltipColor;
      this.gauntletModel = gauntletModel;
      this.gauntletGlowModel = gauntletGlowModel;
   }

   @Nullable
   public static GorillaVariant fromStack(@Nullable ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         return stack.getItem() instanceof GorillaArmsItem item ? item.getVariant() : null;
      } else {
         return null;
      }
   }

   public static GorillaVariant byOrdinal(int ord) {
      GorillaVariant[] vals = values();
      return ord >= 0 && ord < vals.length ? vals[ord] : PHYSICAL;
   }
}
