package com.smi7i.sandevistan;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.level.Level;

public class ImmunoblockerItem extends Item {
   public ImmunoblockerItem(Properties properties) {
      super(properties);
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
         SandevistanManager.applyImmunoblocker(serverPlayer);
         if (!serverPlayer.getAbilities().instabuild) {
            stack.shrink(1);
         }

         serverPlayer.getCooldowns().addCooldown(stack.getItem(), 12);
      }

      return InteractionResultHolder.success(stack);
   }

   public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
      tooltip.add(Component.translatable("item.sandevistan.immunoblocker.corp").withStyle(ChatFormatting.AQUA));
      tooltip.add(Component.translatable("item.sandevistan.immunoblocker.desc").withStyle(ChatFormatting.GRAY));
      tooltip.add(Component.translatable("item.sandevistan.immunoblocker.stats").withStyle(ChatFormatting.GREEN));
      tooltip.add(Component.translatable("item.sandevistan.immunoblocker.warning").withStyle(ChatFormatting.GOLD));
   }
}
