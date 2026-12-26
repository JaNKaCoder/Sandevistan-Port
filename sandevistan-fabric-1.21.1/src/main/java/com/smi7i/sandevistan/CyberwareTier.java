package com.smi7i.sandevistan;

import net.minecraft.ChatFormatting;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

public enum CyberwareTier {
   TIER_1("УРОВЕНЬ 1", "1", ChatFormatting.GRAY, 12107976, 0.72F, 0.5F, 10, 1),
   TIER_2("УРОВЕНЬ 2", "2", ChatFormatting.GREEN, 3795051, 0.86F, 0.75F, 15, 2),
   TIER_3("УРОВЕНЬ 3", "3", ChatFormatting.AQUA, 3844351, 1.0F, 1.0F, 20, 3),
   TIER_4("УРОВЕНЬ 4", "4", ChatFormatting.LIGHT_PURPLE, 12737535, 1.15F, 1.25F, 25, 4),
   TIER_5("УРОВЕНЬ 5", "5", ChatFormatting.GOLD, 16747556, 1.32F, 1.5F, 30, 5),
   TIER_5_PLUS("УРОВЕНЬ 5+", "5+", ChatFormatting.GOLD, 16754724, 1.44F, 1.75F, 45, 5),
   TIER_5_PLUS_PLUS("УРОВЕНЬ 5++", "5++", ChatFormatting.YELLOW, 16766011, 1.58F, 2.0F, 0, 0);

   public final String ruLabel;
   public final String shortLabel;
   public final ChatFormatting chatColor;
   public final int rgbColor;
   public final float statMult;
   public final float capacityMult;
   public final int upgradeCost;
   public final int requiredComponentTier;

   CyberwareTier(
      String ruLabel, String shortLabel, ChatFormatting chatColor, int rgbColor, float statMult, float capacityMult, int upgradeCost, int requiredComponentTier
   ) {
      this.ruLabel = ruLabel;
      this.shortLabel = shortLabel;
      this.chatColor = chatColor;
      this.rgbColor = rgbColor;
      this.statMult = statMult;
      this.capacityMult = capacityMult;
      this.upgradeCost = upgradeCost;
      this.requiredComponentTier = requiredComponentTier;
   }

   public boolean isMax() {
      return this == TIER_5_PLUS_PLUS;
   }

   @Nullable
   public CyberwareTier next() {
      int nextOrd = this.ordinal() + 1;
      CyberwareTier[] vals = values();
      return nextOrd < vals.length ? vals[nextOrd] : null;
   }

   @Nullable
   public Item requiredComponentItem() {
      return componentItemForTier(this.requiredComponentTier);
   }

   @Nullable
   public static Item componentItemForTier(int tier) {
      return switch (tier) {
         case 1 -> ModItems.ITEM_COMPONENT_TIER1;
         case 2 -> ModItems.ITEM_COMPONENT_TIER2;
         case 3 -> ModItems.ITEM_COMPONENT_TIER3;
         case 4 -> ModItems.ITEM_COMPONENT_TIER4;
         case 5 -> ModItems.ITEM_COMPONENT_TIER5;
         default -> null;
      };
   }

   public static CyberwareTier byOrdinal(int ord) {
      CyberwareTier[] vals = values();
      if (ord < 0) {
         return TIER_1;
      } else {
         return ord >= vals.length ? TIER_5_PLUS_PLUS : vals[ord];
      }
   }
}
