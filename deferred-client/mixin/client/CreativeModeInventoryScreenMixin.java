package com.smi7i.sandevistan.mixin.client;

import com.smi7i.sandevistan.ModCreativeCategory;
import com.smi7i.sandevistan.ModItems;
import com.smi7i.sandevistan.OpenCyberwarePayload;
import com.smi7i.sandevistan.client.CyberpunkCreativeUi;
import com.smi7i.sandevistan.client.HoloUi;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen.ItemPickerMenu;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.CreativeModeTab.Row;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CreativeModeInventoryScreen.class, priority = 1100)
public abstract class CreativeModeInventoryScreenMixin {
   @Shadow
   private float scrollOffs;
   @Unique
   private static final int BTN_W = 60;
   @Unique
   private static final int BTN_H = 14;

   @Shadow
   private boolean canScroll() {
      return false;
   }

   @Shadow
   private int getTabX(CreativeModeTab tab) {
      return 0;
   }

   @Unique
   private boolean sandevistan$isCyberwareTabOpen() {
      CreativeModeInventoryScreen self = (CreativeModeInventoryScreen)this;
      return CyberpunkCreativeUi.isCyberwareTab(self.getSelectedTab());
   }

   @Unique
   private boolean sandevistan$showCyberwareButton() {
      CreativeModeInventoryScreen self = (CreativeModeInventoryScreen)this;
      return self.isInventoryOpen() || this.sandevistan$isCyberwareTabOpen();
   }

   @Unique
   private int sandevistan$btnX() {
      AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor)this;
      return acc.sandevistan$getLeftPos() + 195 - 60;
   }

   @Unique
   private int sandevistan$btnY() {
      AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor)this;
      return acc.sandevistan$getTopPos() - 14 - 30;
   }

   @Inject(
      method = "extractBackground",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen;extractTabButton(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IILnet/minecraft/world/item/CreativeModeTab;)V",
         ordinal = 1
      )
   )
   private void sandevistan$drawCyberpunkBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a, CallbackInfo ci) {
      if (this.sandevistan$isCyberwareTabOpen()) {
         CreativeModeInventoryScreen self = (CreativeModeInventoryScreen)this;
         AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor)this;
         CyberpunkCreativeUi.drawCreativeWindow(
            g, self, acc.sandevistan$getLeftPos(), acc.sandevistan$getTopPos(), mouseX, mouseY, this.scrollOffs, this.canScroll()
         );
      }
   }

   @Inject(method = "extractLabels", at = @At("HEAD"), cancellable = true)
   private void sandevistan$hideVanillaLabelOnCyberTab(GuiGraphicsExtractor g, int xm, int ym, CallbackInfo ci) {
      if (this.sandevistan$isCyberwareTabOpen()) {
         ci.cancel();
      }
   }

   @Inject(method = "extractTabButton", at = @At("HEAD"), cancellable = true)
   private void sandevistan$drawCyberTabButton(GuiGraphicsExtractor g, int mouseX, int mouseY, CreativeModeTab tab, CallbackInfo ci) {
      if (CyberpunkCreativeUi.isCyberwareTab(tab)) {
         CreativeModeInventoryScreen self = (CreativeModeInventoryScreen)this;
         if (self.getTabsOnPage(self.getCurrentPage()).contains(tab)) {
            AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor)this;
            boolean selected = self.getSelectedTab() == tab;
            boolean isTop = tab.row() == Row.TOP;
            int x = acc.sandevistan$getLeftPos() + this.getTabX(tab);
            int y = acc.sandevistan$getTopPos() - (isTop ? 28 : -132);
            CyberpunkCreativeUi.drawCyberTabButton(g, tab, selected, x, y, isTop, mouseX, mouseY);
            ci.cancel();
         }
      }
   }

   @Inject(method = "selectTab", at = @At("TAIL"))
   private void sandevistan$filterItemsOnSelectTab(CreativeModeTab tab, CallbackInfo ci) {
      if (CyberpunkCreativeUi.isCyberwareTab(tab)) {
         this.sandevistan$applySubTabFilter();
      }
   }

   @Unique
   private void sandevistan$applySubTabFilter() {
      CreativeModeInventoryScreen self = (CreativeModeInventoryScreen)this;
      ItemPickerMenu menu = (ItemPickerMenu)self.getMenu();
      menu.items.clear();

      for (ItemStack stack : ModItems.CYBERWARE_TAB.getDisplayItems()) {
         if (CyberpunkCreativeUi.matchesActiveCategory(stack)) {
            menu.items.add(stack);
         }
      }

      this.scrollOffs = 0.0F;
      menu.scrollTo(0.0F);
   }

   @Inject(method = "extractBackground", at = @At("TAIL"))
   private void sandevistan$drawCyberwareButton(GuiGraphicsExtractor g, int mouseX, int mouseY, float a, CallbackInfo ci) {
      AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor)this;
      if (this.sandevistan$isCyberwareTabOpen()) {
         CyberpunkCreativeUi.drawSubTabButtons(g, acc.sandevistan$getLeftPos(), acc.sandevistan$getTopPos(), mouseX, mouseY);
      }

      if (this.sandevistan$showCyberwareButton()) {
         int bx = this.sandevistan$btnX();
         int by = this.sandevistan$btnY();
         boolean hovered = mouseX >= bx && mouseX < bx + 60 && mouseY >= by && mouseY < by + 14;
         int accent = hovered ? 2943221 : 14166846;
         HoloUi.glow(g, bx, by, bx + 60, by + 14, accent, hovered ? 0.24F : 0.12F, 2);
         g.fill(bx, by, bx + 60, by + 14, hovered ? -401597404 : -602797809);
         g.fill(bx, by, bx + 60, by + 1, HoloUi.argb(0.9F, accent));
         g.fill(bx, by + 14 - 1, bx + 60 - 3, by + 14, HoloUi.argb(0.7F, accent));
         g.fill(bx, by, bx + 2, by + 14, HoloUi.argb(0.95F, accent));
         g.fill(bx + 60 - 1, by, bx + 60, by + 14 - 3, HoloUi.argb(0.7F, accent));
         Minecraft mc = Minecraft.getInstance();
         String label = "ИМПЛАНТЫ";
         float scale = 0.72F;
         int tw = Math.round(mc.font.width(label) * scale);
         g.pose().pushMatrix();
         g.pose().translate(bx + (60 - tw) * 0.5F + 1.0F, by + 4.0F);
         g.pose().scale(scale, scale);
         HoloUi.text(g, mc.font, label, 0, 0, hovered ? 2943221 : 16770794, 0.95F);
         g.pose().popMatrix();
      }
   }

   @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
   private void sandevistan$clickCyberwareButton(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
      if (event.button() == 0) {
         if (this.sandevistan$isCyberwareTabOpen()) {
            AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor)this;
            ModCreativeCategory hit = CyberpunkCreativeUi.hitTestSubTab(acc.sandevistan$getLeftPos(), acc.sandevistan$getTopPos(), event.x(), event.y());
            if (hit != null) {
               if (hit != CyberpunkCreativeUi.getActiveCategory()) {
                  CyberpunkCreativeUi.setActiveCategory(hit);
                  this.sandevistan$applySubTabFilter();
                  Minecraft mc = Minecraft.getInstance();
                  if (mc.player != null) {
                     mc.player.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 0.45F, 1.38F);
                  }
               }

               cir.setReturnValue(true);
               return;
            }
         }

         if (this.sandevistan$showCyberwareButton()) {
            int bx = this.sandevistan$btnX();
            int by = this.sandevistan$btnY();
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
   }
}
