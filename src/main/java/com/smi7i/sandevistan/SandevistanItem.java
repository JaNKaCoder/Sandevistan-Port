package com.smi7i.sandevistan;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;

public class SandevistanItem extends Item {
   private final boolean david;

   public SandevistanItem(boolean david, Properties properties) {
      super(properties);
      this.david = david;
   }

   public boolean isDavid() {
      return this.david;
   }

   public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
      if (this.david) {
         tooltip.add(Component.translatable("item.sandevistan.sandevistan_david.corp").withStyle(ChatFormatting.YELLOW));
         tooltip.add(Component.translatable("item.sandevistan.sandevistan_david.desc").withStyle(ChatFormatting.GRAY));
         tooltip.add(Component.translatable("item.sandevistan.sandevistan_david.stats").withStyle(ChatFormatting.GREEN));
         tooltip.add(Component.translatable("item.sandevistan.sandevistan_david.warning").withStyle(ChatFormatting.RED));
      } else {
         tooltip.add(Component.translatable("item.sandevistan.sandevistan.corp").withStyle(ChatFormatting.AQUA));
         tooltip.add(Component.translatable("item.sandevistan.sandevistan.desc").withStyle(ChatFormatting.GRAY));
         tooltip.add(Component.translatable("item.sandevistan.sandevistan.stats").withStyle(ChatFormatting.GREEN));
      }
   }
}
