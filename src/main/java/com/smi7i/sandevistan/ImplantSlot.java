package com.smi7i.sandevistan;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class ImplantSlot extends Slot {
   public static final int MENU_INDEX = 46;
   public static final int HEAD_MENU_INDEX = 47;
   public static final int ARMS_MENU_INDEX = 48;
   public static final int LEGS_MENU_INDEX = 49;
   public static final int SKIN_MENU_INDEX = 50;
   public static final int FIRST_MENU_INDEX = 46;
   public static final int LAST_MENU_INDEX = 50;
   public static final int SURVIVAL_COL_X = -22;
   public static final int CREATIVE_X = 127;
   public static final int CREATIVE_Y = 20;
   public static final TagKey<Item> IMPLANTS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("sandevistan", "implants"));
   public static final TagKey<Item> HEAD_IMPLANTS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("sandevistan", "head_implants"));
   public static final TagKey<Item> ARMS_IMPLANTS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("sandevistan", "arms_implants"));
   public static final TagKey<Item> LEGS_IMPLANTS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("sandevistan", "legs_implants"));
   public static final TagKey<Item> SKIN_IMPLANTS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("sandevistan", "skin_implants"));
   private final ImplantSlot.Kind kind;

   public ImplantSlot(Container container, ImplantSlot.Kind kind) {
      super(container, kind.containerIndex, kind.survivalX, kind.survivalY);
      this.kind = kind;
   }

   public ImplantSlot(Container container, ImplantSlot.Kind kind, int x, int y) {
      super(container, kind.containerIndex, x, y);
      this.kind = kind;
   }

   public ImplantSlot(Container container, int x, int y) {
      super(container, 0, x, y);
      this.kind = ImplantSlot.Kind.BACK;
   }

   public ImplantSlot.Kind getKind() {
      return this.kind;
   }

   public static int survivalColumnX(int leftPos, int screenWidth) {
      boolean recipeBookOpen = leftPos > (screenWidth - 176) / 2 + 1;
      return recipeBookOpen ? -173 : -22;
   }

   public static boolean isImplant(ItemStack stack) {
      return stack.is(IMPLANTS);
   }

   public static boolean isAnyImplant(ItemStack stack) {
      return stack.is(IMPLANTS) || stack.is(HEAD_IMPLANTS) || stack.is(ARMS_IMPLANTS) || stack.is(LEGS_IMPLANTS) || stack.is(SKIN_IMPLANTS);
   }

   public static int targetMenuIndexFor(ItemStack stack) {
      if (stack.is(IMPLANTS)) {
         return 46;
      } else if (stack.is(HEAD_IMPLANTS)) {
         return 47;
      } else if (stack.is(ARMS_IMPLANTS)) {
         return 48;
      } else if (stack.is(LEGS_IMPLANTS)) {
         return 49;
      } else {
         return stack.is(SKIN_IMPLANTS) ? 50 : -1;
      }
   }

   public static boolean isValidForMenuIndex(int menuIndex, ItemStack stack) {
      for (ImplantSlot.Kind k : ImplantSlot.Kind.values()) {
         if (k.menuIndex == menuIndex) {
            return stack.is(k.tag);
         }
      }

      return false;
   }

   public boolean mayPlace(ItemStack stack) {
      if (!stack.is(this.kind.tag)) {
         return false;
      } else {
         return this.container instanceof ImplantContainer ic ? CyberwareCapacity.canEquipInSlot(ic.getPlayer(), this.kind, stack) : true;
      }
   }

   public int getMaxStackSize() {
      return 1;
   }

   public enum Kind {
      BACK(0, 46, -22, 26, 127, 20, ImplantSlot.IMPLANTS, "Слот импланта: ОС / Спина"),
      HEAD(1, 47, -22, 8, 147, 5, ImplantSlot.HEAD_IMPLANTS, "Слот импланта: Голова"),
      ARMS(2, 48, -22, 44, 147, 27, ImplantSlot.ARMS_IMPLANTS, "Слот импланта: Руки"),
      LEGS(3, 49, -22, 62, 167, 20, ImplantSlot.LEGS_IMPLANTS, "Слот импланта: Ноги"),
      SKIN(4, 50, -22, 80, 167, 42, ImplantSlot.SKIN_IMPLANTS, "Слот импланта: Кожа");

      public final int containerIndex;
      public final int menuIndex;
      public final int survivalX;
      public final int survivalY;
      public final int creativeX;
      public final int creativeY;
      public final TagKey<Item> tag;
      public final String label;

      Kind(int containerIndex, int menuIndex, int survivalX, int survivalY, int creativeX, int creativeY, TagKey<Item> tag, String label) {
         this.containerIndex = containerIndex;
         this.menuIndex = menuIndex;
         this.survivalX = survivalX;
         this.survivalY = survivalY;
         this.creativeX = creativeX;
         this.creativeY = creativeY;
         this.tag = tag;
         this.label = label;
      }
   }
}
