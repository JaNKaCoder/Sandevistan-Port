package com.smi7i.sandevistan;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;

public class MantisBladesItem extends Item {
   private final MantisVariant variant;

   public MantisBladesItem(MantisVariant variant, Properties properties) {
      super(properties);
      this.variant = variant;
   }

   public MantisVariant getVariant() {
      return this.variant;
   }

   public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
      String prefix = "item.sandevistan." + this.variant.itemId;
      tooltip.add(Component.translatable("item.sandevistan.mantis_blades.corp").withStyle(ChatFormatting.RED));
      tooltip.add(Component.translatable(prefix + ".desc").withStyle(ChatFormatting.GRAY));
      tooltip.add(Component.translatable(prefix + ".stats").withStyle(this.variant.tooltipColor));
      tooltip.add(Component.translatable("item.sandevistan.mantis_blades.controls").withStyle(ChatFormatting.DARK_AQUA));
   }
}
