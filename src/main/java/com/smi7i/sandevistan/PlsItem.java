package com.smi7i.sandevistan;

import java.util.Locale;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;

public class PlsItem extends Item {
   private final PlsVariant variant;

   public PlsItem(PlsVariant variant, Properties properties) {
      super(properties);
      this.variant = variant;
   }

   public PlsVariant getVariant() {
      return this.variant;
   }

   public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
      tooltip.add(
         Component.literal(this.variant.iconic ? "ARASAKA // КУЛЬТОВЫЙ ИМПЛАНТ МЕЙНА (EDGERUNNERS)" : "MILITECH // СИСТЕМА ЗАПУСКА СНАРЯДОВ")
            .withStyle(this.variant.iconic ? ChatFormatting.GOLD : ChatFormatting.RED)
      );
      float mult = CyberwareUpgradeHelper.statMultiplier(stack);
      tooltip.add(
         Component.literal(
               String.format(
                  Locale.ROOT,
                  "Взрыв: %.1f (усил. %.1f)  •  КД: %.1f с",
                  this.variant.baseExplosionPower * mult,
                  this.variant.chargedExplosionPower * mult,
                  this.variant.baseCooldownTicks / 20.0F
               )
            )
            .withStyle(this.variant.tooltipColor)
      );

      String effectLine = switch (this.variant) {
         case PHYSICAL -> "Разрушает блоки • Сильный нокбэк; усиленный: -40% брони и кровотечение";
         case THERMAL -> "Разрушает и поджигает блоки • Поджог врагов на 5с";
         case ELECTRIC -> "Разрушает блоки • ×1.5 по големам/мехам/киборгам • ЭМИ-оглушение";
         case MAINE -> "Мощнее динамита (6.0f) • Прямая баллистика • +киберпсихоз при усилении";
      };
      tooltip.add(Component.literal(effectLine).withStyle(ChatFormatting.GRAY));
      tooltip.add(Component.literal("[C] Открыть/закрыть • [ПКМ / X] Выстрел (удержать — усил.) • [K] → НАВЫКИ").withStyle(ChatFormatting.DARK_AQUA));
   }
}
