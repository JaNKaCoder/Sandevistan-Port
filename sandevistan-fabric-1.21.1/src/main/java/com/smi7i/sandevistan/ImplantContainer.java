package com.smi7i.sandevistan;

import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class ImplantContainer implements Container {
   private final Player player;

   public ImplantContainer(Player player) {
      this.player = player;
   }

   public Player getPlayer() {
      return this.player;
   }

   private AttachmentType<ItemStack> attachmentFor(int slot) {
      return switch (slot) {
         case 1 -> ModAttachments.HEAD_IMPLANT;
         case 2 -> ModAttachments.ARMS_IMPLANT;
         case 3 -> ModAttachments.LEGS_IMPLANT;
         case 4 -> ModAttachments.SKIN_IMPLANT;
         default -> ModAttachments.IMPLANT;
      };
   }

   public int getContainerSize() {
      return 5;
   }

   public boolean isEmpty() {
      for (int i = 0; i < 5; i++) {
         if (!this.getItem(i).isEmpty()) {
            return false;
         }
      }

      return true;
   }

   public ItemStack getItem(int slot) {
      return (ItemStack)this.player.getAttachedOrCreate(this.attachmentFor(slot));
   }

   public ItemStack removeItem(int slot, int amount) {
      ItemStack stack = this.getItem(slot);
      if (stack.isEmpty()) {
         return ItemStack.EMPTY;
      }

      ItemStack result = stack.split(amount);
      this.setItem(slot, stack);
      return result;
   }

   public ItemStack removeItemNoUpdate(int slot) {
      ItemStack stack = this.getItem(slot);
      this.setItem(slot, ItemStack.EMPTY);
      return stack;
   }

   public void setItem(int slot, ItemStack stack) {
      this.player.setAttached(this.attachmentFor(slot), stack);
   }

   public void setChanged() {
   }

   public boolean stillValid(Player p) {
      return true;
   }

   public void clearContent() {
      for (int i = 0; i < 5; i++) {
         this.setItem(i, ItemStack.EMPTY);
      }
   }
}
