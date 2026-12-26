package com.smi7i.sandevistan;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;

public class SkinImplantItem extends Item {
   private final SkinImplantType type;

   public SkinImplantItem(SkinImplantType type, Properties properties) {
      super(properties);
      this.type = type;
   }

   public SkinImplantType getType() {
      return this.type;
   }

   public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
      String prefix = "item.sandevistan." + this.type.itemId;
      tooltip.add(Component.translatable("item.sandevistan.skin.corp").withStyle(ChatFormatting.RED));
      tooltip.add(Component.translatable(prefix + ".desc").withStyle(ChatFormatting.GRAY));
      tooltip.add(Component.translatable(prefix + ".stats").withStyle(this.type.tooltipColor));
   }
}
