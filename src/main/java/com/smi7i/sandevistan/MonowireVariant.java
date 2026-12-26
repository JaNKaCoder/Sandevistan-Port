package com.smi7i.sandevistan;

import net.minecraft.ChatFormatting;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public enum MonowireVariant {
   PHYSICAL(
      "monowire",
      10.0F,
      1.45F,
      16765096,
      16727576,
      16732712,
      16773832,
      ChatFormatting.RED,
      ResourceLocation.fromNamespaceAndPath("sandevistan", "monowire_emitter"),
      ResourceLocation.fromNamespaceAndPath("sandevistan", "monowire_emitter_glow")
   ),
   THERMAL(
      "monowire_thermal",
      8.5F,
      1.2F,
      16775352,
      16738816,
      16742932,
      16774568,
      ChatFormatting.GOLD,
      ResourceLocation.fromNamespaceAndPath("sandevistan", "monowire_emitter_thermal"),
      ResourceLocation.fromNamespaceAndPath("sandevistan", "monowire_emitter_thermal_glow")
   ),
   ELECTRIC(
      "monowire_electric",
      8.5F,
      1.2F,
      15269887,
      1889535,
      2676991,
      13434879,
      ChatFormatting.AQUA,
      ResourceLocation.fromNamespaceAndPath("sandevistan", "monowire_emitter_electric"),
      ResourceLocation.fromNamespaceAndPath("sandevistan", "monowire_emitter_electric_glow")
   );

   public final String itemId;
   public final float baseDamage;
   public final float highChargeCritMult;
   public final int wireCoreColor;
   public final int wireGlowColor;
   public final int hudColor;
   public final int hudPeakColor;
   public final ChatFormatting tooltipColor;
   public final ResourceLocation emitterModel;
   public final ResourceLocation emitterGlowModel;

   MonowireVariant(
      String itemId,
      float baseDamage,
      float highChargeCritMult,
      int wireCoreColor,
      int wireGlowColor,
      int hudColor,
      int hudPeakColor,
      ChatFormatting tooltipColor,
      ResourceLocation emitterModel,
      ResourceLocation emitterGlowModel
   ) {
      this.itemId = itemId;
      this.baseDamage = baseDamage;
      this.highChargeCritMult = highChargeCritMult;
      this.wireCoreColor = wireCoreColor;
      this.wireGlowColor = wireGlowColor;
      this.hudColor = hudColor;
      this.hudPeakColor = hudPeakColor;
      this.tooltipColor = tooltipColor;
      this.emitterModel = emitterModel;
      this.emitterGlowModel = emitterGlowModel;
   }

   @Nullable
   public static MonowireVariant fromStack(@Nullable ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         return stack.getItem() instanceof MonowireItem item ? item.getVariant() : null;
      } else {
         return null;
      }
   }

   public static MonowireVariant byOrdinal(int ord) {
      MonowireVariant[] vals = values();
      return ord >= 0 && ord < vals.length ? vals[ord] : PHYSICAL;
   }
}
