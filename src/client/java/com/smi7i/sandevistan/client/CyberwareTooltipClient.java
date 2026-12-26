package com.smi7i.sandevistan.client;

import com.smi7i.sandevistan.CyberwareCapacity;
import com.smi7i.sandevistan.CyberwareTier;
import com.smi7i.sandevistan.CyberwareUpgradeData;
import com.smi7i.sandevistan.CyberwareUpgradeHelper;
import com.smi7i.sandevistan.ImplantSlot;
import com.smi7i.sandevistan.ModBlocks;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.CustomData;

public final class CyberwareTooltipClient {
   private CyberwareTooltipClient() {
   }

   public static void init() {
      ItemTooltipCallback.EVENT.register(CyberwareTooltipClient::appendCyberwareTooltip);
   }

   /** True if this exact stack instance is currently equipped in one of the implant slots. */
   public static boolean isEquippedReference(ItemStack stack) {
      Player player = Minecraft.getInstance().player;
      if (player == null) {
         return false;
      }
      for (ImplantSlot.Kind kind : ImplantSlot.Kind.values()) {
         if (CyberwareCapacity.getSlotItem(player, kind) == stack) {
            return true;
         }
      }
      return false;
   }

   private static void appendCyberwareTooltip(ItemStack stack, TooltipContext context, TooltipFlag flag, List<Component> lines) {
      if (!stack.isEmpty() && !lines.isEmpty()) {
         if (stack.is(ModBlocks.ARASAKA_CASE_ITEM)) {
            CustomData custom = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
            int tier = custom != null ? custom.copyTag().getInt("arasaka_loot_tier") : 0;
            lines.add(Component.literal("ARASAKA CORP. // БРОНИРОВАННЫЙ КЕЙС").withStyle(ChatFormatting.RED));
            if (tier >= 3) {
               lines.add(Component.literal("Запечатанный спецгруз (Эндгейм)").withStyle(new ChatFormatting[]{ChatFormatting.GOLD, ChatFormatting.BOLD}));
               lines.add(Component.literal("Поставьте на землю и откройте — шанс найти уникальный имплант Edgerunners!").withStyle(ChatFormatting.AQUA));
            } else if (tier > 0) {
               lines.add(Component.literal("Запечатанный кейс с компонентами (Ур. " + (tier == 2 ? "3–4" : "1–2") + ")").withStyle(ChatFormatting.YELLOW));
               lines.add(Component.literal("Поставьте на землю и откройте, чтобы получить содержимое.").withStyle(ChatFormatting.GRAY));
            } else {
               lines.add(Component.literal("Плоский защищённый контейнер на 9 слотов.").withStyle(ChatFormatting.GRAY));
            }
         } else if (ImplantSlot.isAnyImplant(stack)) {
            Player player = Minecraft.getInstance().player;
            if (CyberwareUpgradeHelper.isCapri(stack)) {
               int insertAt = 1;
               lines.add(
                  insertAt++,
                  Component.literal("УНИКАЛЬНЫЙ ИИ-ЧИП // БЕЗ ПРОКАЧКИ").withStyle(new ChatFormatting[]{ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD})
               );
               lines.add(insertAt++, Component.literal("Киберимпланты").withStyle(ChatFormatting.RED));
               lines.add(insertAt, Component.literal("Нагрузка киберпсихоза: 44 ед. (фиксированная)").withStyle(ChatFormatting.GOLD));
            } else {
               CyberwareUpgradeData data = CyberwareUpgradeHelper.getData(stack);
               if (data != null) {
                  CyberwareTier tier = data.tier();
                  boolean iconic = data.iconic();
                  int insertAt = 1;
                  if (iconic) {
                     lines.add(
                        insertAt++, Component.literal(tier.ruLabel + " / КУЛЬТОВОЕ").withStyle(new ChatFormatting[]{ChatFormatting.GOLD, ChatFormatting.BOLD})
                     );
                  } else {
                     lines.add(insertAt++, Component.literal(tier.ruLabel).withStyle(new ChatFormatting[]{tier.chatColor, ChatFormatting.BOLD}));
                  }

                  lines.add(insertAt++, Component.literal("Киберимпланты").withStyle(ChatFormatting.RED));
                  int rawCap = CyberwareCapacity.weightOf(stack);
                  int effCap = player != null ? CyberwareCapacity.weightOf(player, stack) : rawCap;
                  int iconicPenalty = CyberwareUpgradeHelper.iconicCapacityPenalty(stack);
                  String capText;
                  if (effCap != rawCap) {
                     capText = String.format(Locale.ROOT, "Нагрузка киберпсихоза: %d ед. (баз. %d)", effCap, rawCap);
                  } else if (iconicPenalty > 0) {
                     capText = String.format(Locale.ROOT, "Нагрузка киберпсихоза: %d ед. (культ. +%d)", effCap, iconicPenalty);
                  } else {
                     capText = String.format(Locale.ROOT, "Нагрузка киберпсихоза: %d ед. (%.2fx)", effCap, tier.capacityMult);
                  }

                  lines.add(insertAt++, Component.literal(capText).withStyle(ChatFormatting.GOLD));
                  int powerPct = Math.round(CyberwareUpgradeHelper.statMultiplier(stack) * 100.0F);
                  lines.add(insertAt, Component.literal("Эффективность хрома: " + powerPct + "%").withStyle(iconic ? ChatFormatting.YELLOW : tier.chatColor));
                  if (data.bonusHealth() > 0.05F) {
                     lines.add(Component.literal(String.format(Locale.ROOT, "+%.1f Здоровье", data.bonusHealth())).withStyle(ChatFormatting.AQUA));
                  }

                  if (data.bonusBlastRes() > 0.05F) {
                     lines.add(
                        Component.literal(String.format(Locale.ROOT, "+%.1f%% Сопротивление урону от взрывов", data.bonusBlastRes()))
                           .withStyle(ChatFormatting.AQUA)
                     );
                  }

                  if (data.bonusMeleeDmg() > 0.05F) {
                     lines.add(Component.literal(String.format(Locale.ROOT, "+%.1f%% Урон в ближнем бою", data.bonusMeleeDmg())).withStyle(ChatFormatting.AQUA));
                  }

                  if (data.bonusMeleeRes() > 0.05F) {
                     lines.add(
                        Component.literal(String.format(Locale.ROOT, "+%.1f%% Сопротивление урону в ближнем бою", data.bonusMeleeRes()))
                           .withStyle(ChatFormatting.AQUA)
                     );
                  }

                  if (CyberwareUpgradeHelper.canUpgrade(stack)) {
                     lines.add(Component.literal("Посетите рипера, чтобы улучшить импланты.").withStyle(ChatFormatting.RED));
                  }
               }
            }
         }
      }
   }
}
