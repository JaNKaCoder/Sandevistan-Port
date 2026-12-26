package com.smi7i.sandevistan.mixin.client;

import com.smi7i.sandevistan.CyberwareUpgradeHelper;
import com.smi7i.sandevistan.ImplantContainer;
import com.smi7i.sandevistan.ImplantSlot;
import com.smi7i.sandevistan.OpenCyberwarePayload;
import com.smi7i.sandevistan.client.CyberwareTooltipCard;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {
   @Shadow
   @Final
   protected AbstractContainerMenu menu;
   @Shadow
   @Nullable
   protected Slot hoveredSlot;
   @Unique
   private static final int BTN_W = 60;
   @Unique
   private static final int BTN_H = 14;

   @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
   private void sandevistan$clickCyberwareButton(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
      if (this instanceof InventoryScreen && event.button() == 0) {
         AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor)this;
         int bx = acc.sandevistan$getLeftPos() + 176 - 60;
         int by = acc.sandevistan$getTopPos() - 14 - 3;
         if (event.x() >= bx && event.x() < bx + 60 && event.y() >= by && event.y() < by + 14) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
               mc.player.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 0.45F, 1.35F);
            }

            ClientPlayNetworking.send(new OpenCyberwarePayload());
            cir.setReturnValue(true);
         }
      }
   }

   @Inject(method = "extractTooltip", at = @At("HEAD"), cancellable = true)
   private void sandevistan$renderCyberwareCardTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfo ci) {
      if (this.hoveredSlot != null && this.hoveredSlot.hasItem()) {
         ItemStack stack = this.hoveredSlot.getItem();
         if (ImplantSlot.isAnyImplant(stack)) {
            if (this.menu.getCarried().isEmpty()) {
               boolean equipped = this.hoveredSlot instanceof ImplantSlot || this.hoveredSlot.container instanceof ImplantContainer;
               CyberwareTooltipCard.schedule(graphics, stack, equipped, mouseX, mouseY);
            }

            ci.cancel();
         }
      }
   }

   @Inject(method = "extractSlots", at = @At("TAIL"))
   private void sandevistan$drawUpgradeChevrons(GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfo ci) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && this.menu != null) {
         boolean pushedStratum = false;

         for (Slot slot : this.menu.slots) {
            if (slot.isActive() && slot.x >= -100 && slot.y >= -100) {
               ItemStack stack = slot.getItem();
               if (!stack.isEmpty() && CyberwareUpgradeHelper.hasEnoughComponents(mc.player, stack)) {
                  if (!pushedStratum) {
                     graphics.nextStratum();
                     pushedStratum = true;
                  }

                  sandevistan$drawChevronBadge(graphics, slot.x + 10, slot.y);
               }
            }
         }
      }
   }

   @Unique
   private static void sandevistan$drawChevronBadge(GuiGraphicsExtractor g, int x, int y) {
      int bg = -401207032;
      int border = -10200;
      int arrow = -4542;
      g.fill(x, y, x + 6, y + 6, bg);
      g.fill(x, y, x + 6, y + 1, border);
      g.fill(x, y + 5, x + 6, y + 6, border);
      g.fill(x, y, x + 1, y + 6, border);
      g.fill(x + 5, y, x + 6, y + 6, border);
      g.fill(x + 2, y + 2, x + 4, y + 3, arrow);
      g.fill(x + 1, y + 3, x + 3, y + 4, arrow);
      g.fill(x + 3, y + 3, x + 5, y + 4, arrow);
   }
}
