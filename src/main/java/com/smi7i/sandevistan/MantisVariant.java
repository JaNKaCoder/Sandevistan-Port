package com.smi7i.sandevistan;

import net.minecraft.ChatFormatting;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public enum MantisVariant {
   PHYSICAL(
      "mantis_blades",
      10.0,
      14.0F,
      8.5F,
      false,
      14082283,
      16728654,
      ChatFormatting.WHITE,
      ResourceLocation.fromNamespaceAndPath("sandevistan", "mantis_blade_base_physical"),
      ResourceLocation.fromNamespaceAndPath("sandevistan", "mantis_blade_arm_physical"),
      ResourceLocation.fromNamespaceAndPath("sandevistan", "mantis_blade_edge_physical"),
      null
   ),
   THERMAL(
      "mantis_blades_thermal",
      8.0,
      12.0F,
      7.0F,
      true,
      16738842,
      16773792,
      ChatFormatting.GOLD,
      ResourceLocation.fromNamespaceAndPath("sandevistan", "mantis_blade_base"),
      ResourceLocation.fromNamespaceAndPath("sandevistan", "mantis_blade_arm"),
      ResourceLocation.fromNamespaceAndPath("sandevistan", "mantis_blade_edge"),
      ResourceLocation.fromNamespaceAndPath("sandevistan", "mantis_blade_edge_glow")
   ),
   ELECTRIC(
      "mantis_blades_electric",
      8.0,
      12.0F,
      7.0F,
      true,
      2676991,
      12122367,
      ChatFormatting.AQUA,
      ResourceLocation.fromNamespaceAndPath("sandevistan", "mantis_blade_base_electric"),
      ResourceLocation.fromNamespaceAndPath("sandevistan", "mantis_blade_arm_electric"),
      ResourceLocation.fromNamespaceAndPath("sandevistan", "mantis_blade_edge_electric"),
      ResourceLocation.fromNamespaceAndPath("sandevistan", "mantis_blade_edge_electric_glow")
   );

   public final String itemId;
   public final double damageBonus;
   public final float lungeDamage;
   public final float lungeCleaveDamage;
   public final boolean hasGlow;
   public final int hudColor;
   public final int hudPeakColor;
   public final ChatFormatting tooltipColor;
   public final ResourceLocation baseModel;
   public final ResourceLocation armModel;
   public final ResourceLocation edgeModel;
   @Nullable
   public final ResourceLocation edgeGlowModel;

   MantisVariant(
      String itemId,
      double damageBonus,
      float lungeDamage,
      float lungeCleaveDamage,
      boolean hasGlow,
      int hudColor,
      int hudPeakColor,
      ChatFormatting tooltipColor,
      ResourceLocation baseModel,
      ResourceLocation armModel,
      ResourceLocation edgeModel,
      @Nullable ResourceLocation edgeGlowModel
   ) {
      this.itemId = itemId;
      this.damageBonus = damageBonus;
      this.lungeDamage = lungeDamage;
      this.lungeCleaveDamage = lungeCleaveDamage;
      this.hasGlow = hasGlow;
      this.hudColor = hudColor;
      this.hudPeakColor = hudPeakColor;
      this.tooltipColor = tooltipColor;
      this.baseModel = baseModel;
      this.armModel = armModel;
      this.edgeModel = edgeModel;
      this.edgeGlowModel = edgeGlowModel;
   }

   @Nullable
   public static MantisVariant fromStack(@Nullable ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         return stack.getItem() instanceof MantisBladesItem item ? item.getVariant() : null;
      } else {
         return null;
      }
   }
}
