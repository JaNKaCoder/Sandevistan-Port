package com.smi7i.sandevistan;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;

public class CyberdeckItem extends Item {
   private final CyberdeckTier tier;

   public CyberdeckItem(CyberdeckTier tier, Properties properties) {
      super(properties);
      this.tier = tier;
   }

   public CyberdeckTier getTier() {
      return this.tier;
   }

   public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
      String prefix = "item.sandevistan." + this.tier.itemId;
      String corpKey = this.tier == CyberdeckTier.CAPRI ? "item.sandevistan.cyberdeck_capri.corp" : "item.sandevistan.cyberdeck.corp";
      tooltip.add(Component.translatable(corpKey).withStyle(this.tier == CyberdeckTier.CAPRI ? ChatFormatting.GOLD : ChatFormatting.RED));
      tooltip.add(Component.translatable(prefix + ".desc").withStyle(ChatFormatting.GRAY));
      tooltip.add(Component.translatable(prefix + ".stats").withStyle(this.tier.tooltipColor));
      if (this.tier == CyberdeckTier.CAPRI) {
         tooltip.add(Component.translatable("item.sandevistan.cyberdeck_capri.passive").withStyle(ChatFormatting.GOLD));
      }

      tooltip.add(Component.translatable("item.sandevistan.cyberdeck.controls").withStyle(ChatFormatting.DARK_AQUA));
   }
}
