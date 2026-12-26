package com.smi7i.sandevistan;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public enum ModCreativeCategory {
   CYBERWARE("creative.sandevistan.subtab.cyberware", 2943221, () -> new ItemStack(ModItems.KIROSHI_OPTICS)),
   EDGERUNNERS("creative.sandevistan.subtab.edgerunners", 16766011, () -> new ItemStack(ModItems.SANDEVISTAN_DAVID)),
   MISC("creative.sandevistan.subtab.misc", 14166846, () -> new ItemStack(ModItems.ITEM_COMPONENT_TIER5));

   private static final Map<Item, ModCreativeCategory> ITEM_CATEGORIES = new IdentityHashMap<>();
   public final String translationKey;
   public final int accentColor;
   private final Supplier<ItemStack> iconSupplier;
   private ItemStack cachedIcon;

   ModCreativeCategory(String translationKey, int accentColor, Supplier<ItemStack> iconSupplier) {
      this.translationKey = translationKey;
      this.accentColor = accentColor;
      this.iconSupplier = iconSupplier;
   }

   public Component displayName() {
      return Component.translatable(this.translationKey);
   }

   public ItemStack icon() {
      if (this.cachedIcon == null) {
         this.cachedIcon = this.iconSupplier.get();
      }

      return this.cachedIcon;
   }

   public static <T extends Item> T assign(T item, ModCreativeCategory category) {
      ITEM_CATEGORIES.put(item, category);
      return item;
   }

   public static ModCreativeCategory categoryOf(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         ModCreativeCategory explicit = ITEM_CATEGORIES.get(stack.getItem());
         if (explicit != null) {
            return explicit;
         } else if (ImplantSlot.isAnyImplant(stack)) {
            return CyberwareUpgradeHelper.isIconic(stack) ? EDGERUNNERS : CYBERWARE;
         } else {
            return MISC;
         }
      } else {
         return MISC;
      }
   }
}
