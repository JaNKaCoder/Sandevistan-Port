package com.smi7i.sandevistan.client;

import com.smi7i.sandevistan.ModCreativeCategory;
import com.smi7i.sandevistan.ModItems;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen.ItemPickerMenu;
import net.minecraft.core.NonNullList;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class CyberpunkCreativeUi {
   private static final int CYAN = 2943221;
   private static final int CRIMSON = 14166846;
   private static final int AMBER = 15773728;
   private static final int WIN_W = 195;
   private static final int WIN_H = 136;
   public static final int SUBTAB_W = 26;
   public static final int SUBTAB_H = 24;
   public static final int SUBTAB_GAP = 4;
   public static final int SUBTAB_TOP_OFFSET = 18;
   private static ModCreativeCategory activeCategory = ModCreativeCategory.CYBERWARE;

   private CyberpunkCreativeUi() {
   }

   public static boolean isCyberwareTab(CreativeModeTab tab) {
      return tab == ModItems.CYBERWARE_TAB;
   }

   public static ModCreativeCategory getActiveCategory() {
      return activeCategory;
   }

   public static void setActiveCategory(ModCreativeCategory category) {
      if (category != null) {
         activeCategory = category;
      }
   }

   public static boolean matchesActiveCategory(ItemStack stack) {
      return ModCreativeCategory.categoryOf(stack) == activeCategory;
   }

   @Nullable
   public static ModCreativeCategory hitTestSubTab(int leftPos, int topPos, double mouseX, double mouseY) {
      ModCreativeCategory[] cats = ModCreativeCategory.values();
      int bx = leftPos - 26;

      for (int i = 0; i < cats.length; i++) {
         int by = topPos + 18 + i * 28;
         if (mouseX >= bx && mouseX < bx + 26 + 2 && mouseY >= by && mouseY < by + 24) {
            return cats[i];
         }
      }

      return null;
   }

   public static void drawSubTabButtons(GuiGraphics g, int leftPos, int topPos, int mouseX, int mouseY) {
      ModCreativeCategory[] cats = ModCreativeCategory.values();
      int bx = leftPos - 26;
      ModCreativeCategory hoveredCat = null;

      for (int i = 0; i < cats.length; i++) {
         ModCreativeCategory cat = cats[i];
         int by = topPos + 18 + i * 28;
         boolean selected = cat == activeCategory;
         boolean hovered = mouseX >= bx && mouseX < bx + 26 + 2 && mouseY >= by && mouseY < by + 24;
         if (hovered) {
            hoveredCat = cat;
            if (!selected) {
            }
         }

         int x0 = selected ? bx - 2 : bx;
         int x1 = selected ? leftPos + 1 : leftPos;
         int accent = selected ? cat.accentColor : (hovered ? 15773728 : 14166846);
         if (selected || hovered) {
            HoloUi.glow(g, x0, by, x1, by + 24, accent, selected ? 0.28F : 0.16F, 2);
         }

         int bg = selected ? -234223857 : (hovered ? -401207009 : -603125486);
         g.fill(x0, by, x1, by + 24, bg);
         int border = HoloUi.argb(selected ? 0.96F : (hovered ? 0.88F : 0.65F), accent);
         g.fill(x0, by, x1, by + 1, border);
         g.fill(x0, by + 24 - 1, x1, by + 24, border);
         g.fill(x0, by, x0 + (selected ? 2 : 1), by + 24, border);
         if (!selected) {
            g.fill(x1 - 1, by, x1, by + 24, HoloUi.argb(0.55F, 14166846));
         } else {
            g.fill(leftPos, by + 1, leftPos + 2, by + 24 - 1, -234223857);
         }

         int iconX = x0 + (x1 - x0 - 16) / 2 + (selected ? 1 : 0);
         int iconY = by + 4;
         g.renderItem(cat.icon(), iconX, iconY);
      }

      if (hoveredCat != null) {
         Font font = Minecraft.getInstance().font;
         String title = hoveredCat.displayName().getString();
         int count = countItemsInCategory(hoveredCat);
         String label = title + " (" + count + ")";
         int tw = font.width(label) + 10;
         // The sub-tabs sit against the left edge of the window; the original left-of-cursor
         // placement got clamped to the screen edge and covered the hovered tab itself. Prefer
         // the right side of the cursor and only flip when it would leave the screen.
         int guiW = Minecraft.getInstance().getWindow().getGuiScaledWidth();
         int guiH = Minecraft.getInstance().getWindow().getGuiScaledHeight();
         int tx = mouseX + 12;
         if (tx + tw > guiW - 4) {
            tx = mouseX - tw - 12;
         }
         tx = Mth.clamp(tx, 4, Math.max(4, guiW - tw - 4));
         int ty = Mth.clamp(mouseY - 10, 4, Math.max(4, guiH - 19));
         // Subtabe icons are item draws at z=150; draw the label in a lifted stratum above them.
         g.pose().pushPose();
         g.pose().translate(0.0F, 0.0F, 500.0F);
         try {
            HoloUi.glow(g, tx, ty, tx + tw, ty + 15, hoveredCat.accentColor, 0.22F, 2);
            g.fill(tx, ty, tx + tw, ty + 15, -234223600);
            int tb = HoloUi.argb(0.92F, hoveredCat.accentColor);
            g.fill(tx, ty, tx + tw, ty + 1, tb);
            g.fill(tx, ty + 14, tx + tw, ty + 15, tb);
            g.fill(tx, ty, tx + 2, ty + 15, tb);
            g.fill(tx + tw - 1, ty, tx + tw, ty + 15, tb);
            HoloUi.text(g, font, label, tx + 5, ty + 4, hoveredCat.accentColor, 0.98F);
         } finally {
            g.pose().popPose();
         }
      }
   }

   private static int countItemsInCategory(ModCreativeCategory cat) {
      int n = 0;

      for (ItemStack st : ModItems.CYBERWARE_TAB.getDisplayItems()) {
         if (ModCreativeCategory.categoryOf(st) == cat) {
            n++;
         }
      }

      return n;
   }

   public static void drawCreativeWindow(
      GuiGraphics g, CreativeModeInventoryScreen screen, int leftPos, int topPos, int mouseX, int mouseY, float scrollOffs, boolean canScroll
   ) {
      int x0 = leftPos;
      int y0 = topPos;
      int x1 = x0 + 195;
      int y1 = y0 + 136;
      long now = System.currentTimeMillis();
      float pulse = 0.88F + 0.12F * Mth.sin((float)now / 420.0F);
      HoloUi.glow(g, x0, y0, x1, y1, 14166846, 0.24F * pulse, 5);
      HoloUi.glow(g, x0 + 2, y0 + 2, x1 - 2, y1 - 2, 2943221, 0.08F, 2);
      g.fill(x0, y0, x1, y1, -234223857);
      g.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 17, -870840302);

      for (int gx = x0 + 8; gx < x1 - 2; gx += 18) {
         g.fill(gx, y0 + 17, gx + 1, y1 - 2, 383265598);
      }

      for (int gy = y0 + 17; gy < y1 - 2; gy += 18) {
         g.fill(x0 + 2, gy, x1 - 2, gy + 1, 383265598);
      }

      HoloUi.scanlines(g, x0 + 1, y0 + 1, x1 - 1, y1 - 1, 14166846, 0.45F);
      int frame = HoloUi.argb(0.88F, 14166846);
      g.fill(x0, y0, x1, y0 + 1, frame);
      g.fill(x0, y1 - 1, x1, y1, frame);
      g.fill(x0, y0, x0 + 1, y1, frame);
      g.fill(x1 - 1, y0, x1, y1, frame);
      int corner = HoloUi.argb(0.95F, 2943221);
      int c = 7;
      g.fill(x0, y0, x0 + c, y0 + 2, corner);
      g.fill(x0, y0, x0 + 2, y0 + c, corner);
      g.fill(x1 - c, y0, x1, y0 + 2, corner);
      g.fill(x1 - 2, y0, x1, y0 + c, corner);
      g.fill(x0, y1 - 2, x0 + c, y1, corner);
      g.fill(x0, y1 - c, x0 + 2, y1, corner);
      g.fill(x1 - c, y1 - 2, x1, y1, corner);
      g.fill(x1 - 2, y1 - c, x1, y1, corner);
      g.fill(x0 + 1, y0 + 16, x1 - 1, y0 + 17, HoloUi.argb(0.55F, 2943221));
      g.fill(x0 + 6, y0 + 15, x0 + 78, y0 + 16, HoloUi.argb(0.9F, 2943221));
      Font font = Minecraft.getInstance().font;
      String title = activeCategory.displayName().getString().toUpperCase(Locale.ROOT);
      int titleCol = activeCategory.accentColor;
      float titleScale = 0.8F;
      int maxTitleW = 108;
      if (Math.round(font.width(title) * titleScale) > maxTitleW) {
         titleScale = Math.max(0.62F, (float)maxTitleW / Math.max(1, font.width(title)));
      }

      g.pose().pushPose();
      g.pose().translate((float)(x0 + 8), (float)(y0 + 5), 0.0F);
      g.pose().scale(titleScale, titleScale, 1.0F);
      HoloUi.text(g, font, title, 0, 0, titleCol, 0.96F);
      g.pose().popPose();
      String tag = "ARASAKA // 2.6";
      float tagScale = 0.58F;
      int tagW = Math.round(font.width(tag) * tagScale);
      int tagX = x0 + 166 - tagW;
      if (tagX > x0 + 8 + Math.round(font.width(title) * titleScale) + 4) {
         g.pose().pushPose();
         g.pose().translate((float)tagX, (float)(y0 + 6), 0.0F);
         g.pose().scale(tagScale, tagScale, 1.0F);
         HoloUi.text(g, font, tag, 0, 0, 14166846, 0.82F);
         g.pose().popPose();
      }

      NonNullList<Slot> slots = ((ItemPickerMenu)screen.getMenu()).slots;

      for (int row = 0; row < 5; row++) {
         for (int col = 0; col < 9; col++) {
            int idx = row * 9 + col;
            int sx = x0 + 8 + col * 18;
            int sy = y0 + 17 + row * 18;
            boolean filled = idx < slots.size() && ((Slot)slots.get(idx)).hasItem();
            boolean hovered = mouseX >= sx && mouseX < sx + 18 && mouseY >= sy && mouseY < sy + 18;
            drawCyberSlot(g, sx, sy, filled, hovered, false);
         }
      }

      g.fill(x0 + 8, y0 + 109, x0 + 170, y0 + 110, HoloUi.argb(0.42F, 14166846));
      g.fill(x0 + 8, y0 + 109, x0 + 26, y0 + 110, HoloUi.argb(0.85F, 2943221));
      g.fill(x0 + 152, y0 + 109, x0 + 170, y0 + 110, HoloUi.argb(0.85F, 2943221));

      for (int col = 0; col < 9; col++) {
         int idx = 45 + col;
         int sx = x0 + 8 + col * 18;
         int sy = y0 + 111;
         boolean filled = idx < slots.size() && ((Slot)slots.get(idx)).hasItem();
         boolean hovered = mouseX >= sx && mouseX < sx + 18 && mouseY >= sy && mouseY < sy + 18;
         drawCyberSlot(g, sx, sy, filled, hovered, true);
      }

      drawCyberScrollbar(g, x0 + 175, y0 + 18, 12, 110, scrollOffs, canScroll);
   }

   private static void drawCyberSlot(GuiGraphics g, int sx, int sy, boolean filled, boolean hovered, boolean hotbar) {
      int bg = hovered ? -535616206 : (filled ? -670231008 : -1207366123);
      g.fill(sx, sy, sx + 18, sy + 18, bg);
      int borderRgb = hovered ? 15773728 : (filled ? (hotbar ? 14166846 : 2943221) : 2943221);
      float borderAlpha = hovered ? 0.95F : (filled ? 0.48F : 0.2F);
      int border = HoloUi.argb(borderAlpha, borderRgb);
      g.fill(sx, sy, sx + 18, sy + 1, border);
      g.fill(sx, sy + 17, sx + 18, sy + 18, border);
      g.fill(sx, sy, sx + 1, sy + 18, border);
      g.fill(sx + 17, sy, sx + 18, sy + 18, border);
      if (hovered) {
         int hi = HoloUi.argb(0.95F, 2943221);
         g.fill(sx, sy, sx + 4, sy + 1, hi);
         g.fill(sx, sy, sx + 1, sy + 4, hi);
         g.fill(sx + 14, sy + 17, sx + 18, sy + 18, hi);
         g.fill(sx + 17, sy + 14, sx + 18, sy + 18, hi);
      } else if (filled) {
         g.fill(sx + 1, sy + 1, sx + 3, sy + 2, HoloUi.argb(0.75F, hotbar ? 15773728 : 2943221));
      }
   }

   private static void drawCyberScrollbar(GuiGraphics g, int sx, int sy, int w, int h, float scrollOffs, boolean canScroll) {
      g.fill(sx, sy, sx + w, sy + h, -871757808);
      int trackBorder = HoloUi.argb(0.45F, 14166846);
      g.fill(sx, sy, sx + w, sy + 1, trackBorder);
      g.fill(sx, sy + h - 1, sx + w, sy + h, trackBorder);
      g.fill(sx, sy, sx + 1, sy + h, trackBorder);
      g.fill(sx + w - 1, sy, sx + w, sy + h, trackBorder);

      for (int ty = sy + 6; ty < sy + h - 4; ty += 8) {
         g.fill(sx + 3, ty, sx + w - 3, ty + 1, 685255486);
      }

      int thumbH = 15;
      int thumbY = sy + Math.round((h - thumbH - 2) * Mth.clamp(scrollOffs, 0.0F, 1.0F)) + 1;
      int accent = canScroll ? 2943221 : 14166846;
      if (canScroll) {
         HoloUi.glow(g, sx + 1, thumbY, sx + w - 1, thumbY + thumbH, 2943221, 0.25F, 2);
      }

      g.fill(sx + 1, thumbY, sx + w - 1, thumbY + thumbH, canScroll ? -401396936 : -1340273130);
      int tb = HoloUi.argb(canScroll ? 0.95F : 0.45F, accent);
      g.fill(sx + 1, thumbY, sx + w - 1, thumbY + 1, tb);
      g.fill(sx + 1, thumbY + thumbH - 1, sx + w - 1, thumbY + thumbH, tb);
      g.fill(sx + 1, thumbY, sx + 2, thumbY + thumbH, tb);
      g.fill(sx + w - 2, thumbY, sx + w - 1, thumbY + thumbH, tb);

      for (int i = -1; i <= 1; i++) {
         g.fill(sx + 3, thumbY + 7 + i * 2, sx + w - 3, thumbY + 8 + i * 2, HoloUi.argb(canScroll ? 0.85F : 0.35F, accent));
      }
   }

   public static void drawCyberTabButton(GuiGraphics g, CreativeModeTab tab, boolean selected, int x, int y, boolean isTop, int mouseX, int mouseY) {
      int w = 26;
      int h = 32;
      boolean hovered = mouseX > x && mouseY > y && mouseX < x + w && mouseY < y + h;
      if (!selected && hovered) {
      }

      int top = isTop ? y + (selected ? 0 : 2) : y + (selected ? 0 : 4);
      int bottom = isTop ? y + (selected ? 31 : 28) : y + (selected ? 32 : 30);
      int accent = selected ? 2943221 : (hovered ? 15773728 : 14166846);
      if (selected || hovered) {
         HoloUi.glow(g, x + 1, top + 1, x + w - 1, bottom - 1, accent, selected ? 0.24F : 0.16F, 2);
      }

      g.fill(x + 1, top + 1, x + w - 1, bottom - (selected && isTop ? 0 : 1), selected ? -234223857 : (hovered ? -401207009 : -603059949));
      int border = HoloUi.argb(selected ? 0.95F : (hovered ? 0.9F : 0.72F), accent);
      int side = HoloUi.argb(selected ? 0.9F : 0.65F, selected ? 14166846 : accent);
      g.fill(x, top + 1, x + 1, bottom - 1, side);
      g.fill(x + w - 1, top + 1, x + w, bottom - 1, side);
      if (isTop) {
         g.fill(x + 1, top, x + w - 1, top + 1, border);
         g.fill(x + 2, top + 1, x + w - 2, top + 2, HoloUi.argb(selected ? 0.75F : 0.35F, accent));
         if (selected) {
            g.fill(x + 1, bottom - 3, x + w - 1, bottom + 1, -234223857);
            g.fill(x, bottom - 3, x + 1, bottom, side);
            g.fill(x + w - 1, bottom - 3, x + w, bottom, side);
         }
      } else {
         g.fill(x + 1, bottom - 1, x + w - 1, bottom, border);
         g.fill(x + 2, bottom - 2, x + w - 2, bottom - 1, HoloUi.argb(selected ? 0.75F : 0.35F, accent));
         if (selected) {
            g.fill(x + 1, top, x + w - 1, top + 4, -234223857);
            g.fill(x, top, x + 1, top + 4, side);
            g.fill(x + w - 1, top, x + w, top + 4, side);
         }
      }

      int iconX = x + 13 - 8;
      int iconY = y + 16 - 8 + (isTop ? 1 : -1);
      g.renderItem(tab.getIconItem(), iconX, iconY);
   }
}

