package com.smi7i.sandevistan;

import net.minecraft.ChatFormatting;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public enum KiroshiType {
   BASIC("kiroshi_optics", 3, 18.5, 24.0, new float[]{1.0F, 2.0F, 4.0F}, 2810048, 15086658, ChatFormatting.AQUA, "KIROSHI MK.I"),
   SENTRY("kiroshi_sentry", 5, 36.0, 36.0, new float[]{1.0F, 2.0F, 4.0F}, 16723540, 16723540, ChatFormatting.RED, "KIROSHI // ЧАСОВОЙ"),
   ORACLE("kiroshi_oracle", 6, 18.5, 24.0, new float[]{1.0F, 2.0F, 4.0F}, 14215256, 15255626, ChatFormatting.GOLD, "KIROSHI // ОРАКУЛ"),
   BASILISK("kiroshi_basilisk", 6, 18.5, 24.0, new float[]{1.0F, 2.0F, 4.0F, 8.0F}, 16764968, 16764968, ChatFormatting.YELLOW, "KIROSHI // ВАСИЛИСК");

   public final String itemId;
   public final int capacityWeight;
   public final double quickhackRange;
   public final double dataScanRange;
   public final float[] zoomLevels;
   public final int visorRgb;
   public final int scannerFrameRgb;
   public final ChatFormatting tooltipColor;
   public final String hudTag;

   KiroshiType(
      String itemId,
      int capacityWeight,
      double quickhackRange,
      double dataScanRange,
      float[] zoomLevels,
      int visorRgb,
      int scannerFrameRgb,
      ChatFormatting tooltipColor,
      String hudTag
   ) {
      this.itemId = itemId;
      this.capacityWeight = capacityWeight;
      this.quickhackRange = quickhackRange;
      this.dataScanRange = dataScanRange;
      this.zoomLevels = zoomLevels;
      this.visorRgb = visorRgb;
      this.scannerFrameRgb = scannerFrameRgb;
      this.tooltipColor = tooltipColor;
      this.hudTag = hudTag;
   }

   public float maxZoom() {
      return this.zoomLevels[this.zoomLevels.length - 1];
   }

   @Nullable
   public static KiroshiType fromStack(@Nullable ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         return stack.getItem() instanceof KiroshiItem item ? item.getType() : null;
      } else {
         return null;
      }
   }
}
