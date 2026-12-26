package com.smi7i.sandevistan;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;

public class GorillaArmsItem extends Item {
   private final GorillaVariant variant;

   public GorillaArmsItem(GorillaVariant variant, Properties properties) {
      super(properties);
      this.variant = variant;
   }

   public GorillaVariant getVariant() {
      return this.variant;
   }

   public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
      String prefix = "item.sandevistan." + this.variant.itemId;
      tooltip.add(Component.translatable("item.sandevistan.gorilla_arms.corp").withStyle(ChatFormatting.RED));
      tooltip.add(Component.translatable(prefix + ".desc").withStyle(ChatFormatting.GRAY));
      tooltip.add(Component.translatable(prefix + ".stats").withStyle(this.variant.tooltipColor));
      tooltip.add(Component.translatable("item.sandevistan.gorilla_arms.controls").withStyle(ChatFormatting.DARK_AQUA));
   }
}
