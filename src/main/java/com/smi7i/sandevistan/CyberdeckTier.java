package com.smi7i.sandevistan;

import net.minecraft.ChatFormatting;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public enum CyberdeckTier {
   PARALINE(
      "cyberdeck_paraline",
      "МИЛИТЕХ ПАРАЛАЙН",
      8,
      0.55F,
      1.0F,
      2812112,
      3800986,
      ChatFormatting.AQUA,
      ResourceLocation.fromNamespaceAndPath("sandevistan", "cyberdeck_paraline_glow")
   ),
   RIPPLER(
      "cyberdeck_rippler",
      "ТЕТРАТРОНИК РИППЛЕР",
      12,
      0.715F,
      1.25F,
      12078335,
      3992575,
      ChatFormatting.LIGHT_PURPLE,
      ResourceLocation.fromNamespaceAndPath("sandevistan", "cyberdeck_rippler_glow")
   ),
   CAPRI(
      "cyberdeck_capri",
      "КАПРИ // ЧЁРНЫЙ ЗАСЛОН",
      14,
      0.85F,
      1.35F,
      16720452,
      16107576,
      ChatFormatting.RED,
      ResourceLocation.fromNamespaceAndPath("sandevistan", "cyberdeck_capri_glow")
   );

   public final String itemId;
   public final String hudName;
   public final int maxRam;
   public final float ramRegenPerSec;
   public final float combatDamageMult;
   public final int primaryColor;
   public final int accentColor;
   public final ChatFormatting tooltipColor;
   public final ResourceLocation glowModel;

   CyberdeckTier(
      String itemId,
      String hudName,
      int maxRam,
      float ramRegenPerSec,
      float combatDamageMult,
      int primaryColor,
      int accentColor,
      ChatFormatting tooltipColor,
      ResourceLocation glowModel
   ) {
      this.itemId = itemId;
      this.hudName = hudName;
      this.maxRam = maxRam;
      this.ramRegenPerSec = ramRegenPerSec;
      this.combatDamageMult = combatDamageMult;
      this.primaryColor = primaryColor;
      this.accentColor = accentColor;
      this.tooltipColor = tooltipColor;
      this.glowModel = glowModel;
   }

   @Nullable
   public static CyberdeckTier fromStack(@Nullable ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         return stack.getItem() instanceof CyberdeckItem item ? item.getTier() : null;
      } else {
         return null;
      }
   }
}
