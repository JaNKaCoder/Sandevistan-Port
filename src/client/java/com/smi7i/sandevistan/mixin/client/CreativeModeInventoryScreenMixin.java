package com.smi7i.sandevistan.mixin.client;

import com.smi7i.sandevistan.ModCreativeCategory;
import com.smi7i.sandevistan.ModItems;
import com.smi7i.sandevistan.OpenCyberwarePayload;
import com.smi7i.sandevistan.client.AbstractContainerScreenAccessor;
import com.smi7i.sandevistan.client.CyberpunkCreativeUi;
import com.smi7i.sandevistan.client.HoloUi;
import com.smi7i.sandevistan.client.SlotAccessor;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen.ItemPickerMenu;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTab.Row;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 1.21.1 port of the original creative-inventory skin and implant category tabs. */
@Mixin(value = CreativeModeInventoryScreen.class, priority = 1100)
public abstract class CreativeModeInventoryScreenMixin {
   @Shadow
   private float scrollOffs;

   @Shadow
   private static CreativeModeTab selectedTab;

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

   @Shadow
   private int getTabY(CreativeModeTab tab) {
      return 0;
   }

   @Unique
   private static java.lang.reflect.Method sandevistan$getCurrentPageMethod;
   @Unique
   private static java.lang.reflect.Method sandevistan$pageIsTopMethod;
   @Unique
   private static java.lang.reflect.Method sandevistan$pageVisibleTabsMethod;
   @Unique
   private static boolean sandevistan$pageApiChecked;

   /**
    * NeoForge 1.21.1 paginates creative tabs into 10-tab pages (top 5 / bottom 5) and ignores
    * the tab's static row for modded tabs. Probe the NeoForge page API via reflection so the
    * same mixin works both on Fabric (no pages) and on NeoForge/Connector.
    */
   @Unique
   private static void sandevistan$initPageApi() {
      if (sandevistan$pageApiChecked) {
         return;
      }

      sandevistan$pageApiChecked = true;
      try {
         sandevistan$getCurrentPageMethod = CreativeModeInventoryScreen.class.getMethod("getCurrentPage");
         Class<?> pageClass = sandevistan$getCurrentPageMethod.getReturnType();
         sandevistan$pageIsTopMethod = pageClass.getMethod("isTop", CreativeModeTab.class);
         sandevistan$pageVisibleTabsMethod = pageClass.getMethod("getVisibleTabs");
      } catch (Throwable ignored) {
         sandevistan$getCurrentPageMethod = null;
         sandevistan$pageIsTopMethod = null;
         sandevistan$pageVisibleTabsMethod = null;
      }
   }

   @Unique
   private Object sandevistan$currentPage() {
      sandevistan$initPageApi();
      if (sandevistan$getCurrentPageMethod == null) {
         return null;
      }

      try {
         return sandevistan$getCurrentPageMethod.invoke(this);
      } catch (Throwable ignored) {
         return null;
      }
   }

   @Unique
   private boolean sandevistan$isTabTop(CreativeModeTab tab) {
      Object page = this.sandevistan$currentPage();
      if (page != null && sandevistan$pageIsTopMethod != null) {
         try {
            return Boolean.TRUE.equals(sandevistan$pageIsTopMethod.invoke(page, tab));
         } catch (Throwable ignored) {
         }
      }

      return tab.row() == Row.TOP;
   }

   @Unique
   private boolean sandevistan$isTabOnCurrentPage(CreativeModeTab tab) {
      Object page = this.sandevistan$currentPage();
      if (page == null || sandevistan$pageVisibleTabsMethod == null) {
         return true;
      }

      try {
         Object tabs = sandevistan$pageVisibleTabsMethod.invoke(page);
         return !(tabs instanceof java.util.Collection<?> collection) || collection.contains(tab);
      } catch (Throwable ignored) {
         return true;
      }
   }

   @Unique
   private int sandevistan$tabScreenX(CreativeModeTab tab) {
      return ((AbstractContainerScreenAccessor)this).sandevistan$getLeftPos() + this.getTabX(tab);
   }

   @Unique
   private int sandevistan$tabScreenY(CreativeModeTab tab) {
      int top = ((AbstractContainerScreenAccessor)this).sandevistan$getTopPos();
      // Vanilla/NeoForge renderTabButton places the 26x32 tab sprite 4px inside the getTabY
      // click box (top: -32+4=-28, bottom: imageHeight-4=+162).
      return top + this.getTabY(tab) + (this.sandevistan$isTabTop(tab) ? 4 : -4);
   }

   @Unique
   private boolean sandevistan$isCyberwareTabOpen() {
      return CyberpunkCreativeUi.isCyberwareTab(selectedTab);
   }

   @Unique
   private boolean sandevistan$showCyberwareButton() {
      CreativeModeInventoryScreen self = (CreativeModeInventoryScreen)(Object)this;
      return self.isInventoryOpen() || this.sandevistan$isCyberwareTabOpen();
   }

   @Unique
   private int sandevistan$btnX() {
      AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor)this;
      // Sit to the left of the window above the implant sub-tabs. The old top-right position
      // overlapped NeoForge's creative page ">" button (leftPos + imageWidth - 20, topPos - 50).
      return Math.max(2, acc.sandevistan$getLeftPos() - 62);
   }

   @Unique
   private int sandevistan$btnY() {
      AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor)this;
      return Math.max(2, acc.sandevistan$getTopPos() - 16);
   }

   @Inject(method = "renderTabButton", at = @At("HEAD"), cancellable = true)
   private void sandevistan$drawCyberTabButton(GuiGraphics g, CreativeModeTab tab, CallbackInfo ci) {
      if (CyberpunkCreativeUi.isCyberwareTab(tab)) {
         boolean selected = selectedTab == tab;
         boolean isTop = this.sandevistan$isTabTop(tab);
         int x = this.sandevistan$tabScreenX(tab);
         int y = this.sandevistan$tabScreenY(tab);
         int mouseX = 0;
         int mouseY = 0;
         // The hover tint is cosmetic; vanilla supplies the pointer cursor for tab hit-testing.
         CyberpunkCreativeUi.drawCyberTabButton(g, tab, selected, x, y, isTop, mouseX, mouseY);
         ci.cancel();
      }
   }

   @Inject(method = "renderLabels", at = @At("HEAD"), cancellable = true)
   private void sandevistan$hideVanillaLabelOnCyberTab(GuiGraphics g, int xm, int ym, CallbackInfo ci) {
      if (this.sandevistan$isCyberwareTabOpen()) {
         ci.cancel();
      }
   }

   @Inject(method = "renderBg", at = @At("TAIL"))
   private void sandevistan$drawCyberpunkBackground(GuiGraphics g, float partialTick, int mouseX, int mouseY, CallbackInfo ci) {
      AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor)this;
      int left = acc.sandevistan$getLeftPos();
      int top = acc.sandevistan$getTopPos();
      if (this.sandevistan$isCyberwareTabOpen()) {
         CreativeModeInventoryScreen self = (CreativeModeInventoryScreen)(Object)this;
         CyberpunkCreativeUi.drawCreativeWindow(g, self, left, top, mouseX, mouseY, this.scrollOffs, this.canScroll());
         // Redraw the selected custom tab above the window so its connector overlaps the header.
         // On NeoForge the tab is only shown while the current creative page contains it.
         if (this.sandevistan$isTabOnCurrentPage(selectedTab)) {
            boolean isTop = this.sandevistan$isTabTop(selectedTab);
            CyberpunkCreativeUi.drawCyberTabButton(
               g, selectedTab, true, this.sandevistan$tabScreenX(selectedTab), this.sandevistan$tabScreenY(selectedTab),
               isTop, mouseX, mouseY
            );
         }
         CyberpunkCreativeUi.drawSubTabButtons(g, left, top, mouseX, mouseY);
      }

      if (this.sandevistan$showCyberwareButton()) {
         int bx = this.sandevistan$btnX();
         int by = this.sandevistan$btnY();
         boolean hovered = mouseX >= bx && mouseX < bx + BTN_W && mouseY >= by && mouseY < by + BTN_H;
         int accent = hovered ? 2943221 : 14166846;
         HoloUi.glow(g, bx, by, bx + BTN_W, by + BTN_H, accent, hovered ? 0.24F : 0.12F, 2);
         g.fill(bx, by, bx + BTN_W, by + BTN_H, hovered ? -401597404 : -602797809);
         g.fill(bx, by, bx + BTN_W, by + 1, HoloUi.argb(0.9F, accent));
         g.fill(bx, by + BTN_H - 1, bx + BTN_W - 3, by + BTN_H, HoloUi.argb(0.7F, accent));
         g.fill(bx, by, bx + 2, by + BTN_H, HoloUi.argb(0.95F, accent));
         g.fill(bx + BTN_W - 1, by, bx + BTN_W, by + BTN_H - 3, HoloUi.argb(0.7F, accent));
         Minecraft mc = Minecraft.getInstance();
         String label = "ИМПЛАНТЫ";
         float scale = 0.72F;
         int tw = Math.round(mc.font.width(label) * scale);
         g.pose().pushPose();
         g.pose().translate(bx + (BTN_W - tw) * 0.5F + 1.0F, by + 4.0F, 0.0F);
         g.pose().scale(scale, scale, 1.0F);
         HoloUi.text(g, mc.font, label, 0, 0, hovered ? 2943221 : 16770794, 0.95F);
         g.pose().popPose();
      }
   }

   @Inject(method = "selectTab", at = @At("TAIL"))
   private void sandevistan$filterItemsOnSelectTab(CreativeModeTab tab, CallbackInfo ci) {
      if (CyberpunkCreativeUi.isCyberwareTab(tab)) {
         this.sandevistan$applySubTabFilter();
      }
   }

   @Inject(method = "init", at = @At("TAIL"))
   private void sandevistan$prepareInitialCyberTab(CallbackInfo ci) {
      if (this.sandevistan$isCyberwareTabOpen()) {
         this.sandevistan$applySubTabFilter();
      }
   }

   @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
   private void sandevistan$clickCyberwareButton(double mx, double my, int button, CallbackInfoReturnable<Boolean> cir) {
      if (button == 0) {
         AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor)this;
         if (this.sandevistan$isCyberwareTabOpen()) {
            ModCreativeCategory hit = CyberpunkCreativeUi.hitTestSubTab(acc.sandevistan$getLeftPos(), acc.sandevistan$getTopPos(), mx, my);
            if (hit != null) {
               if (hit != CyberpunkCreativeUi.getActiveCategory()) {
                  CyberpunkCreativeUi.setActiveCategory(hit);
                  this.sandevistan$applySubTabFilter();
                  Minecraft mc = Minecraft.getInstance();
                  if (mc.player != null) {
                     mc.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.45F, 1.38F);
                  }
               }

               cir.setReturnValue(true);
               return;
            }
         }

         if (this.sandevistan$showCyberwareButton()) {
            int bx = this.sandevistan$btnX();
            int by = this.sandevistan$btnY();
            if (mx >= bx && mx < bx + BTN_W && my >= by && my < by + BTN_H) {
               Minecraft mc = Minecraft.getInstance();
               if (mc.player != null) {
                  mc.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.45F, 1.35F);
               }

               ClientPlayNetworking.send(new OpenCyberwarePayload());
               cir.setReturnValue(true);
            }
         }
      }
   }

   @Unique
   private void sandevistan$applySubTabFilter() {
      CreativeModeInventoryScreen self = (CreativeModeInventoryScreen)(Object)this;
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

   /** Aligns the real picker slots with the custom-skinned cells (and restores vanilla positions for other tabs). */
   @Unique
   private void sandevistan$positionSlots(boolean cyber) {
      CreativeModeInventoryScreen self = (CreativeModeInventoryScreen)(Object)this;
      List<Slot> slots = self.getMenu().slots;
      for (int i = 0; i < 45 && i < slots.size(); i++) {
         int col = i % 9;
         int row = i / 9;
         SlotAccessor accessor = (SlotAccessor)(Object)slots.get(i);
         accessor.sandevistan$setX(cyber ? 8 + col * 18 : 9 + col * 18);
         // Vanilla ItemPickerMenu places the picker rows at y = 18 + row * 18; 6 was a typo
         // that shoved the whole grid over the title and tabs of non-cyber tabs.
         accessor.sandevistan$setY(cyber ? 17 + row * 18 : 18 + row * 18);
      }

      for (int col = 0; col < 9 && 45 + col < slots.size(); col++) {
         SlotAccessor accessor = (SlotAccessor)(Object)slots.get(45 + col);
         accessor.sandevistan$setX(cyber ? 8 + col * 18 : 9 + col * 18);
         accessor.sandevistan$setY(cyber ? 111 : 112);
      }
   }
}
