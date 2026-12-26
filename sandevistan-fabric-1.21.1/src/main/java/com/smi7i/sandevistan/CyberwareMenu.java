package com.smi7i.sandevistan;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class CyberwareMenu extends AbstractContainerMenu {
   public static final MenuType<CyberwareMenu> TYPE = (MenuType<CyberwareMenu>)Registry.register(
      BuiltInRegistries.MENU, Sandevistan.id("cyberware"), new MenuType(CyberwareMenu::new, FeatureFlags.VANILLA_SET)
   );
   public static final int SCREEN_WIDTH = 344;
   public static final int SCREEN_HEIGHT = 228;
   public static final int ARMS_X = 94;
   public static final int ARMS_Y = 40;
   public static final int BACK_X = 94;
   public static final int BACK_Y = 90;
   public static final int HEAD_X = 244;
   public static final int HEAD_Y = 30;
   public static final int SKIN_X = 244;
   public static final int SKIN_Y = 68;
   public static final int LEGS_X = 244;
   public static final int LEGS_Y = 106;
   public static final int INV_X = 92;
   public static final int INV_Y = 148;
   public static final int HOTBAR_Y = 206;
   public static final int IMPLANT_START = 0;
   public static final int IMPLANT_END = 5;
   public static final int INV_START = 5;
   public static final int INV_END = 32;
   public static final int HOTBAR_START = 32;
   public static final int HOTBAR_END = 41;
   private final ImplantContainer implants;

   public CyberwareMenu(int containerId, Inventory playerInventory) {
      super(TYPE, containerId);
      this.implants = new ImplantContainer(playerInventory.player);
      this.addSlot(new ImplantSlot(this.implants, ImplantSlot.Kind.BACK, 94, 90));
      this.addSlot(new ImplantSlot(this.implants, ImplantSlot.Kind.HEAD, 244, 30));
      this.addSlot(new ImplantSlot(this.implants, ImplantSlot.Kind.ARMS, 94, 40));
      this.addSlot(new ImplantSlot(this.implants, ImplantSlot.Kind.LEGS, 244, 106));
      this.addSlot(new ImplantSlot(this.implants, ImplantSlot.Kind.SKIN, 244, 68));

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 92 + col * 18, 148 + row * 18));
         }
      }

      for (int col = 0; col < 9; col++) {
         this.addSlot(new Slot(playerInventory, col, 92 + col * 18, 206));
      }
   }

   public static void init() {
   }

   public static void openFor(ServerPlayer player) {
      if (!player.isSpectator() && player.isAlive()) {
         player.openMenu(new SimpleMenuProvider((syncId, inv, p) -> new CyberwareMenu(syncId, inv), Component.translatable("screen.sandevistan.cyberware")));
      }
   }

   public static int slotX(ImplantSlot.Kind kind) {
      return switch (kind) {
         case BACK -> 94;
         case HEAD -> 244;
         case ARMS -> 94;
         case LEGS -> 244;
         case SKIN -> 244;
      };
   }

   public static int slotY(ImplantSlot.Kind kind) {
      return switch (kind) {
         case BACK -> 90;
         case HEAD -> 30;
         case ARMS -> 40;
         case LEGS -> 106;
         case SKIN -> 68;
      };
   }

   public boolean stillValid(Player player) {
      return player.isAlive();
   }

   public ItemStack quickMoveStack(Player player, int index) {
      Slot slot = (Slot)this.slots.get(index);
      if (!slot.hasItem()) {
         return ItemStack.EMPTY;
      }

      ItemStack stack = slot.getItem();
      ItemStack original = stack.copy();
      if (index < 5) {
         if (!this.moveItemStackTo(stack, 5, 41, true)) {
            return ItemStack.EMPTY;
         }
      } else {
         int targetImplant = targetLocalSlotFor(stack);
         if (targetImplant >= 0
            && !((Slot)this.slots.get(targetImplant)).hasItem()
            && CyberwareCapacity.canEquipInSlot(player, ImplantSlot.Kind.values()[targetImplant], stack)) {
            if (!this.moveItemStackTo(stack, targetImplant, targetImplant + 1, false)) {
               return ItemStack.EMPTY;
            }
         } else if (index < 32) {
            if (!this.moveItemStackTo(stack, 32, 41, false)) {
               return ItemStack.EMPTY;
            }
         } else if (!this.moveItemStackTo(stack, 5, 32, false)) {
            return ItemStack.EMPTY;
         }
      }

      if (stack.isEmpty()) {
         slot.setByPlayer(ItemStack.EMPTY, original);
      } else {
         slot.setChanged();
      }

      if (stack.getCount() == original.getCount()) {
         return ItemStack.EMPTY;
      }

      slot.onTake(player, stack);
      return original;
   }

   private static int targetLocalSlotFor(ItemStack stack) {
      if (stack.is(ImplantSlot.IMPLANTS)) {
         return 0;
      } else if (stack.is(ImplantSlot.HEAD_IMPLANTS)) {
         return 1;
      } else if (stack.is(ImplantSlot.ARMS_IMPLANTS)) {
         return 2;
      } else if (stack.is(ImplantSlot.LEGS_IMPLANTS)) {
         return 3;
      } else {
         return stack.is(ImplantSlot.SKIN_IMPLANTS) ? 4 : -1;
      }
   }
}
