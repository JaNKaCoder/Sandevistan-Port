package com.smi7i.sandevistan.client;

import com.smi7i.sandevistan.CyberwareCapacity;
import com.smi7i.sandevistan.CyberwareTier;
import com.smi7i.sandevistan.CyberwareUpgradeData;
import com.smi7i.sandevistan.CyberwareUpgradeHelper;
import com.smi7i.sandevistan.CyberwareUpgradeManager;
import com.smi7i.sandevistan.ImplantSlot;
import com.smi7i.sandevistan.ModSounds;
import com.smi7i.sandevistan.PerkManager;
import com.smi7i.sandevistan.RipperdocCraftPayload;
import com.smi7i.sandevistan.RipperdocRecipes;
import com.smi7i.sandevistan.RipperdocUpgradePayload;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import com.smi7i.sandevistan.shim.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class RipperdocScreen extends Screen {
   private static final int WIN_W = 368;
   private static final int WIN_H = 232;
   private static final int CRIMSON = 14166846;
   private static final int CYAN = 2943221;
   private static final int GREEN = 2683512;
   private static final int AMBER = 16107576;
   private static final int RED_ALERT = 16725317;
   private int leftPos;
   private int topPos;
   private boolean craftTab = false;
   private int selectedIdx = 0;
   private int scrollOffset = 0;
   private int selectedRecipeIdx = 0;
   private int craftScrollOffset = 0;
   private long flashUntilMs = 0L;

   public RipperdocScreen() {
      super(Component.translatable("screen.sandevistan.ripperdoc"));
   }

   protected void init() {
      super.init();
      this.leftPos = (this.width - 368) / 2;
      this.topPos = (this.height - 232) / 2;
   }

   public boolean isPauseScreen() {
      return false;
   }

   @Override
   public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
      // The screen draws its own dim layer and is rendered before super.render; 1.21.1's default
      // Screen.renderBackground runs the menu-blur post effect immediately and would blur the
      // whole Ripperdoc interface along with the world.
   }

   private List<RipperdocScreen.Entry> collectImplants(Player player) {
      List<RipperdocScreen.Entry> list = new ArrayList<>();
      if (player == null) {
         return list;
      }

      for (ImplantSlot.Kind kind : ImplantSlot.Kind.values()) {
         ItemStack st = CyberwareCapacity.getSlotItem(player, kind);
         if (!st.isEmpty() && ImplantSlot.isAnyImplant(st)) {
            list.add(new RipperdocScreen.Entry(true, kind.ordinal(), slotShortName(kind), st));
         }
      }

      Inventory inv = player.getInventory();

      for (int i = 0; i < 36; i++) {
         ItemStack st = inv.getItem(i);
         if (!st.isEmpty() && ImplantSlot.isAnyImplant(st)) {
            list.add(new RipperdocScreen.Entry(false, i, "ИНВ", st));
         }
      }

      return list;
   }

   private static String slotShortName(ImplantSlot.Kind kind) {
      return switch (kind) {
         case BACK -> "ОС";
         case HEAD -> "ГЛАЗА";
         case ARMS -> "РУКИ";
         case LEGS -> "НОГИ";
         case SKIN -> "КОЖА";
      };
   }

   public void render(GuiGraphics nativeGraphics, int mouseX, int mouseY, float partialTick) {
      GuiGraphicsExtractor g = new GuiGraphicsExtractor(nativeGraphics);
      g.fill(0, 0, this.width, this.height, -1476066294);
      Minecraft mc = Minecraft.getInstance();
      Player player = mc.player;
      if (player != null) {
         long now = System.currentTimeMillis();
         float flick = HoloUi.flicker(now, 19);
         int x0 = this.leftPos;
         int y0 = this.topPos;
         int x1 = x0 + 368;
         int y1 = y0 + 232;
         HoloUi.glow(g, x0, y0, x1, y1, 14166846, 0.16F * flick, 4);
         g.fillGradient(x0, y0, x1, y1, -300414960, -234223857);
         drawBorder(g, x0, y0, x1, y1, HoloUi.argb(0.85F * flick, 14166846));

         for (int sy = y0 + 22; sy < y1 - 4; sy += 4) {
            g.fill(x0 + 2, sy, x1 - 2, sy + 1, 201326591);
         }

         g.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 20, -870446830);
         g.fill(x0 + 1, y0 + 20, x1 - 1, y0 + 21, HoloUi.argb(0.75F, 14166846));
         HoloUi.text(g, this.font, "РИПЕРДОК", x0 + 8, y0 + 6, 14166846, 0.98F);
         int tab1X = x0 + 74;
         int tab1W = 76;
         int tab2X = x0 + 154;
         int tab2W = 62;
         int tabY = y0 + 3;
         int tabH = 15;
         this.drawHeaderTab(
            g, tab1X, tabY, tab1W, tabH, "УЛУЧШЕНИЯ", !this.craftTab, mouseX >= tab1X && mouseX < tab1X + tab1W && mouseY >= tabY && mouseY < tabY + tabH
         );
         this.drawHeaderTab(
            g, tab2X, tabY, tab2W, tabH, "КРАФТЫ", this.craftTab, mouseX >= tab2X && mouseX < tab2X + tab2W && mouseY >= tabY && mouseY < tabY + tabH
         );
         int load = CyberwareCapacity.totalLoad(player);
         int maxCap = CyberwareCapacity.maxCapacity(player);
         int loadCol = load > maxCap ? 16725317 : (load >= 81 ? 16107576 : 2943221);
         String loadStr = String.format(Locale.ROOT, "НАГР: %d/%d", load, maxCap);
         float hdrSc = 0.72F;
         int lw = Math.round(this.font.width(loadStr) * hdrSc);
         g.pose().pushMatrix();
         g.pose().translate(x1 - lw - 22, y0 + 7);
         g.pose().scale(hdrSc, hdrSc);
         HoloUi.text(g, this.font, loadStr, 0, 0, loadCol, 0.96F);
         g.pose().popMatrix();
         int rep = PerkManager.reputation(player);
         String repStr = "РЕП: " + rep + "/100";
         int rw = Math.round(this.font.width(repStr) * hdrSc);
         g.pose().pushMatrix();
         g.pose().translate(x1 - lw - rw - 30, y0 + 7);
         g.pose().scale(hdrSc, hdrSc);
         HoloUi.text(g, this.font, repStr, 0, 0, rep >= 50 ? 2683512 : 2943221, 0.96F);
         g.pose().popMatrix();
         int closeX = x1 - 17;
         int closeY = y0 + 4;
         boolean closeHover = mouseX >= closeX && mouseX < closeX + 13 && mouseY >= closeY && mouseY < closeY + 13;
         g.fill(closeX, closeY, closeX + 13, closeY + 13, closeHover ? -1428673730 : 1713113616);
         drawBorder(g, closeX, closeY, closeX + 13, closeY + 13, HoloUi.argb(0.85F, 14166846));
         HoloUi.text(g, this.font, "X", closeX + 4, closeY + 3, 16777215, 0.95F);
         String deferredComponentTip = this.drawComponentsPanel(g, player, x0 + 8, y0 + 26, mouseX, mouseY);
         if (!this.craftTab) {
            List<RipperdocScreen.Entry> entries = this.collectImplants(player);
            if (this.selectedIdx >= entries.size()) {
               this.selectedIdx = Math.max(0, entries.size() - 1);
            }

            int maxVisible = 7;
            int maxScroll = Math.max(0, entries.size() - maxVisible);
            this.scrollOffset = Mth.clamp(this.scrollOffset, 0, maxScroll);
            this.drawImplantList(g, player, entries, x0 + 104, y0 + 26, mouseX, mouseY);
            RipperdocScreen.Entry selected = entries.isEmpty() ? null : entries.get(this.selectedIdx);
            this.drawUpgradePreview(g, player, selected, x0 + 230, y0 + 26, mouseX, mouseY, now);
         } else {
            List<RipperdocRecipes.Recipe> recipes = RipperdocRecipes.ALL;
            if (this.selectedRecipeIdx >= recipes.size()) {
               this.selectedRecipeIdx = Math.max(0, recipes.size() - 1);
            }

            int maxVisible = 7;
            int maxScroll = Math.max(0, recipes.size() - maxVisible);
            this.craftScrollOffset = Mth.clamp(this.craftScrollOffset, 0, maxScroll);
            this.drawCraftList(g, player, recipes, x0 + 104, y0 + 26, mouseX, mouseY);
            RipperdocRecipes.Recipe selected = recipes.isEmpty() ? null : recipes.get(this.selectedRecipeIdx);
            this.drawCraftPreview(g, player, selected, x0 + 230, y0 + 26, mouseX, mouseY, now);
         }

         super.render(nativeGraphics, mouseX, mouseY, partialTick);
         if (deferredComponentTip != null) {
            int tw = this.font.width(deferredComponentTip) + 12;
            int bx = Math.min(mouseX + 10, this.width - tw - 6);
            int by = Math.max(6, mouseY - 18);
            // 1.21.1 draws item icons at z=150; lift the tooltip above them so component tile
            // icons cannot render over the tooltip text (same fix as CyberwareTooltipCard).
            g.pose().raw().pushPose();
            g.pose().raw().translate(0.0F, 0.0F, 500.0F);
            try {
               g.fill(bx, by, bx + tw, by + 16, -133493996);
               drawBorder(g, bx, by, bx + tw, by + 16, HoloUi.argb(0.96F, 14166846));
               HoloUi.text(g, this.font, deferredComponentTip, bx + 6, by + 4, 16738904, 1.0F);
            } finally {
               g.pose().raw().popPose();
            }
         }
      }
   }

   private void drawHeaderTab(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, boolean active, boolean hover) {
      int accent = active ? 2943221 : (hover ? 16107576 : 14166846);
      int bg = active ? -669963724 : (hover ? -1205464550 : -2146301938);
      g.fill(x, y, x + w, y + h, bg);
      drawBorder(g, x, y, x + w, y + h, HoloUi.argb(active ? 0.96F : (hover ? 0.8F : 0.45F), accent));
      if (active) {
         g.fill(x + 1, y + h - 2, x + w - 1, y + h, HoloUi.argb(0.98F, 2943221));
      }

      float sc = 0.72F;
      int tw = Math.round(this.font.width(label) * sc);
      g.pose().pushMatrix();
      g.pose().translate(x + (w - tw) * 0.5F, y + 4.5F);
      g.pose().scale(sc, sc);
      HoloUi.text(g, this.font, label, 0, 0, active ? 2943221 : (hover ? 16777215 : 13146790), 0.98F);
      g.pose().popMatrix();
   }

   @Nullable
   private String drawComponentsPanel(GuiGraphicsExtractor g, Player player, int px, int py, int mouseX, int mouseY) {
      HoloUi.text(g, this.font, "КОМПОНЕНТЫ", px, py, 14166846, 0.95F);
      int gridY = py + 12;
      int tileW = 42;
      int tileH = 44;
      int gap = 4;
      String hoveredTip = null;

      for (int tier = 1; tier <= 5; tier++) {
         int col = (tier - 1) % 2;
         int row = (tier - 1) / 2;
         int tx = px + col * (tileW + gap);
         int ty = gridY + row * (tileH + gap);
         int count = CyberwareUpgradeHelper.countComponents(player, tier);
         Item item = CyberwareTier.componentItemForTier(tier);
         int tierCol = CyberwareTier.values()[tier - 1].rgbColor;
         boolean hov = mouseX >= tx && mouseX < tx + tileW && mouseY >= ty && mouseY < ty + tileH;
         g.fill(tx, ty, tx + tileW, ty + tileH, hov ? -870051814 : -1206843378);
         drawBorder(g, tx, ty, tx + tileW, ty + tileH, HoloUi.argb(hov ? 0.95F : 0.55F, hov ? 2943221 : 14166846));
         g.fill(tx + 1, ty + 1, tx + 10, ty + 3, HoloUi.argb(0.95F, tierCol));
         if (item != null) {
            g.item(new ItemStack(item), tx + (tileW - 16) / 2, ty + 8);
         }

         String cntStr = player.getAbilities().instabuild ? "∞" : String.valueOf(count);
         HoloUi.text(g, this.font, cntStr, tx + 4, ty + tileH - 11, count <= 0 && !player.getAbilities().instabuild ? 7232096 : 2683512, 0.98F);
         String tLbl = "У" + tier;
         g.pose().pushMatrix();
         g.pose().translate(tx + tileW - 12, ty + tileH - 9);
         g.pose().scale(0.68F, 0.68F);
         HoloUi.text(g, this.font, tLbl, 0, 0, tierCol, 0.9F);
         g.pose().popMatrix();
         if (hov) {
            hoveredTip = "Компоненты предметов: уровень " + tier;
         }
      }

      int discount = PerkManager.reputationUpgradeDiscount(player);
      g.pose().pushMatrix();
      g.pose().translate(px, py + 174);
      g.pose().scale(0.58F, 0.58F);
      HoloUi.text(g, this.font, "РЕПУТАЦИЯ: " + PerkManager.reputation(player) + "/100", 0, 0, 2943221, 0.88F);
      if (discount > 0) {
         HoloUi.text(g, this.font, "СКИДКА РИПЕРА: -" + discount + " КОМП.", 0, 10, 2683512, 0.92F);
      } else {
         HoloUi.text(g, this.font, "СКИДКА ОТ 50 РЕП. (-1/-2)", 0, 10, 9066596, 0.72F);
      }

      g.pose().popMatrix();
      return hoveredTip;
   }

   private void drawImplantList(GuiGraphicsExtractor g, Player player, List<RipperdocScreen.Entry> entries, int px, int py, int mouseX, int mouseY) {
      int panelW = 120;
      HoloUi.text(g, this.font, "ИМПЛАНТЫ (" + entries.size() + ")", px, py, 2943221, 0.95F);
      int listY = py + 12;
      int rowH = 26;
      int maxVisible = 7;
      g.fill(px, listY, px + panelW, listY + maxVisible * rowH + 2, -1878522356);
      drawBorder(g, px, listY, px + panelW, listY + maxVisible * rowH + 2, HoloUi.argb(0.55F, 14166846));
      if (entries.isEmpty()) {
         g.pose().pushMatrix();
         g.pose().translate(px + 8, listY + 76);
         g.pose().scale(0.76F, 0.76F);
         HoloUi.text(g, this.font, "Нет киберимплантов", 0, 0, 9074816, 0.9F);
         HoloUi.text(g, this.font, "Наденьте, возьмите или", 0, 12, 7233128, 0.85F);
         HoloUi.text(g, this.font, "соберите во вкладке КРАФТЫ", 0, 22, 7233128, 0.85F);
         g.pose().popMatrix();
      } else {
         for (int i = 0; i < maxVisible && i + this.scrollOffset < entries.size(); i++) {
            int idx = i + this.scrollOffset;
            RipperdocScreen.Entry e = entries.get(idx);
            int ry = listY + 1 + i * rowH;
            boolean sel = idx == this.selectedIdx;
            boolean hov = mouseX >= px + 1 && mouseX < px + panelW - 1 && mouseY >= ry && mouseY < ry + rowH - 1;
            boolean capri = CyberwareUpgradeHelper.isCapri(e.stack());
            boolean iconic = CyberwareUpgradeHelper.isIconic(e.stack());
            CyberwareTier tier = CyberwareUpgradeHelper.getTier(e.stack());
            int accent = capri ? 16722016 : (iconic ? 16107576 : tier.rgbColor);
            int bg = sel ? -669309646 : (hov ? -1206251496 : -1743975918);
            g.fill(px + 1, ry, px + panelW - 1, ry + rowH - 1, bg);
            g.fill(px + 1, ry, px + 3, ry + rowH - 1, HoloUi.argb(0.95F, accent));
            if (sel) {
               drawBorder(g, px + 1, ry, px + panelW - 1, ry + rowH - 1, HoloUi.argb(0.95F, 2943221));
            }

            g.item(e.stack(), px + 6, ry + 4);
            String name = e.stack().getHoverName().getString();
            if (name.length() > 16) {
               name = name.substring(0, 15) + "…";
            }

            g.pose().pushMatrix();
            g.pose().translate(px + 25, ry + 4);
            g.pose().scale(0.68F, 0.68F);
            HoloUi.text(g, this.font, name, 0, 0, sel ? 16777215 : 14212324, 0.96F);
            String sub = capri ? "КАПРИ // ФИКС." : (iconic ? "УР.5++ КУЛЬТ" : "УР." + tier.shortLabel) + " • " + (e.equipped() ? e.slotBadge() : "ИНВ");
            HoloUi.text(g, this.font, sub, 0, 12, accent, 0.92F);
            g.pose().popMatrix();
            if (CyberwareUpgradeHelper.hasEnoughComponents(player, e.stack())) {
               g.nextStratum();
               drawSmallChevron(g, px + 16, ry + 3);
            }

            if (hov) {
               CyberwareTooltipCard.schedule(g, e.stack(), e.equipped(), mouseX, mouseY);
            }
         }
      }
   }

   private void drawUpgradePreview(GuiGraphicsExtractor g, Player player, RipperdocScreen.Entry selected, int px, int py, int mouseX, int mouseY, long now) {
      int panelW = 130;
      int panelH = 196;
      g.fill(px, py, px + panelW, py + panelH, -1207301100);
      int borderCol = now < this.flashUntilMs ? 2683512 : 14166846;
      drawBorder(g, px, py, px + panelW, py + panelH, HoloUi.argb(0.85F, borderCol));
      if (selected == null) {
         HoloUi.text(g, this.font, "Выберите имплант", px + 18, py + 90, 8026758, 0.9F);
      } else {
         ItemStack stack = selected.stack();
         boolean capri = CyberwareUpgradeHelper.isCapri(stack);
         boolean iconic = CyberwareUpgradeHelper.isIconic(stack);
         CyberwareTier curTier = CyberwareUpgradeHelper.getTier(stack);
         CyberwareTier nextTier = curTier.next();
         CyberwareUpgradeData curData = CyberwareUpgradeHelper.getData(stack);
         g.fill(px + 1, py + 1, px + panelW - 1, py + 28, -871100388);
         g.item(stack, px + 5, py + 6);
         String title = stack.getHoverName().getString();
         if (title.length() > 18) {
            title = title.substring(0, 17) + "…";
         }

         g.pose().pushMatrix();
         g.pose().translate(px + 25, py + 6);
         g.pose().scale(0.72F, 0.72F);
         HoloUi.text(g, this.font, title, 0, 0, 2943221, 0.98F);
         String tagLine = capri ? "ИИ-ЧИП // ЧЁРНЫЙ ЗАСЛОН" : (iconic ? curTier.ruLabel + " / КУЛЬТОВОЕ" : curTier.ruLabel);
         HoloUi.text(g, this.font, tagLine, 0, 12, capri ? 16725344 : (iconic ? 16107576 : curTier.rgbColor), 0.98F);
         g.pose().popMatrix();
         int cy = py + 34;
         if (capri) {
            this.drawStatusBanner(g, px + 6, cy, panelW - 12, 46, 16722005, "НЕ ПРОКАЧИВАЕТСЯ", "Уникальный ИИ-чип Капри", "Нагрузка: 44 ед. (фикс.)");
            this.drawActionButton(g, px + 8, py + panelH - 26, panelW - 16, 20, "НЕДОСТУПНО", false, false);
         } else if (iconic) {
            int curCap = CyberwareCapacity.weightOf(player, stack);
            this.drawStatusBanner(g, px + 6, cy, panelW - 12, 50, 16107576, "МАКСИМАЛЬНЫЙ УРОВЕНЬ", "Культовый имплант не", "подлежит улучшению");
            cy += 56;
            this.drawStatLine(g, px + 8, cy, "Нагрузка:", curCap + " ед. (культ.)", 16107576);
            cy += 11;
            this.drawBonusLines(g, px + 8, cy, curData, null);
            this.drawActionButton(g, px + 8, py + panelH - 26, panelW - 16, 20, "КУЛЬТОВЫЙ МАКС.", false, false);
         } else if (nextTier != null && CyberwareUpgradeHelper.canUpgrade(stack)) {
            CyberwareUpgradeData nextData = CyberwareUpgradeHelper.buildData(stack, nextTier, false);
            g.fill(px + 6, cy, px + panelW - 6, cy + 14, -871229918);
            drawBorder(g, px + 6, cy, px + panelW - 6, cy + 14, HoloUi.argb(0.75F, nextTier.rgbColor));
            String trans = curTier.shortLabel + "  »  " + nextTier.ruLabel;
            g.pose().pushMatrix();
            g.pose().translate(px + 12, cy + 4);
            g.pose().scale(0.74F, 0.74F);
            HoloUi.text(g, this.font, trans, 0, 0, nextTier.rgbColor, 0.98F);
            g.pose().popMatrix();
            cy += 18;
            int p0 = Math.round(curTier.statMult * 100.0F);
            int p1 = Math.round(nextTier.statMult * 100.0F);
            this.drawStatLine(g, px + 8, cy, "Мощность:", p0 + "% -> " + p1 + "%", 2683512);
            cy += 10;
            int curEffCap = CyberwareCapacity.weightOf(player, stack);
            int nextRawCap = CyberwareUpgradeHelper.capacityAtTier(stack, nextTier);
            int nextEffCap = CyberwareCapacity.applyPerkWeightDiscount(player, stack, nextRawCap);
            this.drawStatLine(g, px + 8, cy, "Нагрузка:", curEffCap + " -> " + nextEffCap + " ед.", 16107576);
            cy += 10;
            cy = this.drawBonusLines(g, px + 8, cy, curData, nextData);
            boolean blockedByCap = false;
            boolean warnsOverload = false;
            int projectedTotal = CyberwareCapacity.totalLoad(player);
            int maxCap = CyberwareCapacity.maxCapacity(player);
            if (selected.equipped()) {
               ImplantSlot.Kind kind = ImplantSlot.Kind.values()[selected.slotIndex()];
               projectedTotal = CyberwareUpgradeManager.projectedTotalLoadAfterUpgrade(player, kind, stack, nextTier);
               if (projectedTotal > maxCap) {
                  blockedByCap = true;
               } else if (projectedTotal >= 81) {
                  warnsOverload = true;
               }
            }

            int reqRep = PerkManager.requiredReputationForTier(nextTier);
            int curRep = PerkManager.reputation(player);
            boolean repOk = player.getAbilities().instabuild || curRep >= reqRep;
            if (!repOk) {
               g.fill(px + 6, cy + 1, px + panelW - 6, cy + 25, -869005296);
               drawBorder(g, px + 6, cy + 1, px + panelW - 6, cy + 25, HoloUi.argb(0.95F, 16725317));
               g.pose().pushMatrix();
               g.pose().translate(px + 9, cy + 4);
               g.pose().scale(0.62F, 0.62F);
               HoloUi.text(g, this.font, "Требуется репутация: " + reqRep, 0, 0, 16725317, 0.98F);
               HoloUi.text(g, this.font, "Ваша репутация: " + curRep + " / " + reqRep, 0, 11, 16750752, 0.95F);
               g.pose().popMatrix();
            } else if (blockedByCap) {
               g.fill(px + 6, cy + 1, px + panelW - 6, cy + 25, -869005296);
               drawBorder(g, px + 6, cy + 1, px + panelW - 6, cy + 25, HoloUi.argb(0.95F, 16725317));
               g.pose().pushMatrix();
               g.pose().translate(px + 9, cy + 4);
               g.pose().scale(0.62F, 0.62F);
               HoloUi.text(g, this.font, "ПРЕВЫШЕН ЛИМИТ: " + projectedTotal + "/" + maxCap, 0, 0, 16725317, 0.98F);
               HoloUi.text(g, this.font, "Снимите хром или качайте Технику!", 0, 11, 16750752, 0.95F);
               g.pose().popMatrix();
            } else if (warnsOverload) {
               g.fill(px + 6, cy + 1, px + panelW - 6, cy + 25, -869526008);
               drawBorder(g, px + 6, cy + 1, px + panelW - 6, cy + 25, HoloUi.argb(0.92F, 16107576));
               g.pose().pushMatrix();
               g.pose().translate(px + 9, cy + 4);
               g.pose().scale(0.62F, 0.62F);
               HoloUi.text(g, this.font, "ВНИМАНИЕ: ПЕРЕГРУЗКА (" + projectedTotal + "/" + maxCap + ")", 0, 0, 16107576, 0.98F);
               HoloUi.text(g, this.font, "Риск приступов киберпсихоза!", 0, 11, 16742504, 0.95F);
               g.pose().popMatrix();
            }

            int reqTier = curTier.requiredComponentTier;
            int reqCost = CyberwareUpgradeHelper.effectiveUpgradeCost(player, curTier);
            int discount = PerkManager.reputationUpgradeDiscount(player);
            int have = CyberwareUpgradeHelper.countComponents(player, reqTier);
            boolean enough = player.getAbilities().instabuild || have >= reqCost;
            Item compItem = curTier.requiredComponentItem();
            int costY = py + panelH - 50;
            g.fill(px + 6, costY, px + panelW - 6, costY + 20, -938472940);
            drawBorder(g, px + 6, costY, px + panelW - 6, costY + 20, HoloUi.argb(0.75F, enough && repOk ? 2683512 : 16725317));
            if (compItem != null) {
               g.item(new ItemStack(compItem), px + 9, costY + 2);
            }

            g.pose().pushMatrix();
            g.pose().translate(px + 28, costY + 4);
            g.pose().scale(0.64F, 0.64F);
            String compTitle = "Компоненты Ур." + reqTier + (discount > 0 ? " (-" + discount + ")" : "");
            HoloUi.text(g, this.font, compTitle, 0, 0, CyberwareTier.values()[reqTier - 1].rgbColor, 0.95F);
            String costStr = player.getAbilities().instabuild ? "КРЕАТИВ (нужно " + reqCost + ")" : have + " / " + reqCost;
            HoloUi.text(g, this.font, costStr, 0, 11, enough ? 2683512 : 16725317, 0.98F);
            g.pose().popMatrix();
            int btnX = px + 8;
            int btnY = py + panelH - 26;
            int btnW = panelW - 16;
            int btnH = 20;
            boolean canClick = repOk && enough && !blockedByCap;
            boolean btnHover = mouseX >= btnX && mouseX < btnX + btnW && mouseY >= btnY && mouseY < btnY + btnH;
            String btnLabel = !repOk ? "НУЖНА РЕП. " + reqRep : (blockedByCap ? "ЛИМИТ НАГРУЗКИ" : (enough ? "УЛУЧШИТЬ" : "МАЛО КОМПОНЕНТОВ"));
            this.drawActionButton(g, btnX, btnY, btnW, btnH, btnLabel, canClick, btnHover);
         } else {
            int curCap = CyberwareCapacity.weightOf(player, stack);
            this.drawStatusBanner(
               g,
               px + 6,
               cy,
               panelW - 12,
               40,
               16107576,
               "МАКСИМАЛЬНЫЙ УРОВЕНЬ",
               "Достигнут предел 5++",
               "Мощность: " + Math.round(curTier.statMult * 100.0F) + "%"
            );
            cy += 46;
            this.drawStatLine(g, px + 8, cy, "Нагрузка:", curCap + " ед.", 16107576);
            cy += 11;
            this.drawBonusLines(g, px + 8, cy, curData, null);
            this.drawActionButton(g, px + 8, py + panelH - 26, panelW - 16, 20, "МАКСИМУМ (5++)", false, false);
         }
      }
   }

   private void drawCraftList(GuiGraphicsExtractor g, Player player, List<RipperdocRecipes.Recipe> recipes, int px, int py, int mouseX, int mouseY) {
      int panelW = 120;
      HoloUi.text(g, this.font, "ЧЕРТЕЖИ (" + recipes.size() + ")", px, py, 2943221, 0.95F);
      int listY = py + 12;
      int rowH = 26;
      int maxVisible = 7;
      g.fill(px, listY, px + panelW, listY + maxVisible * rowH + 2, -1878522356);
      drawBorder(g, px, listY, px + panelW, listY + maxVisible * rowH + 2, HoloUi.argb(0.55F, 14166846));

      for (int i = 0; i < maxVisible && i + this.craftScrollOffset < recipes.size(); i++) {
         int idx = i + this.craftScrollOffset;
         RipperdocRecipes.Recipe recipe = recipes.get(idx);
         ItemStack preview = recipe.createTier1Result();
         int ry = listY + 1 + i * rowH;
         boolean sel = idx == this.selectedRecipeIdx;
         boolean hov = mouseX >= px + 1 && mouseX < px + panelW - 1 && mouseY >= ry && mouseY < ry + rowH - 1;
         boolean canCraft = RipperdocRecipes.canCraft(player, recipe);
         int accent = canCraft ? 2683512 : 8029328;
         int bg = sel ? -669309646 : (hov ? -1206251496 : -1743975918);
         g.fill(px + 1, ry, px + panelW - 1, ry + rowH - 1, bg);
         g.fill(px + 1, ry, px + 3, ry + rowH - 1, HoloUi.argb(0.95F, accent));
         if (sel) {
            drawBorder(g, px + 1, ry, px + panelW - 1, ry + rowH - 1, HoloUi.argb(0.95F, 2943221));
         }

         g.item(preview, px + 6, ry + 4);
         String name = preview.getHoverName().getString();
         if (name.length() > 16) {
            name = name.substring(0, 15) + "…";
         }

         g.pose().pushMatrix();
         g.pose().translate(px + 25, ry + 4);
         g.pose().scale(0.68F, 0.68F);
         HoloUi.text(g, this.font, name, 0, 0, sel ? 16777215 : 14212324, 0.96F);
         String sub = "УР.1 • " + recipe.categoryBadge() + (canCraft ? " • ГОТОВ" : "");
         HoloUi.text(g, this.font, sub, 0, 12, canCraft ? 2683512 : 10135220, 0.92F);
         g.pose().popMatrix();
         if (hov) {
            CyberwareTooltipCard.schedule(g, preview, false, mouseX, mouseY);
         }
      }

      if (recipes.size() > maxVisible) {
         int trackX = px + panelW - 3;
         int trackY0 = listY + 2;
         int trackH = maxVisible * rowH - 2;
         int thumbH = Math.max(18, Math.round(trackH * ((float)maxVisible / recipes.size())));
         int maxScr = recipes.size() - maxVisible;
         int thumbY = trackY0 + Math.round((trackH - thumbH) * ((float)this.craftScrollOffset / maxScr));
         g.fill(trackX, trackY0, trackX + 2, trackY0 + trackH, 892135669);
         g.fill(trackX, thumbY, trackX + 2, thumbY + thumbH, HoloUi.argb(0.88F, 2943221));
      }
   }

   private void drawCraftPreview(
      GuiGraphicsExtractor g, Player player, @Nullable RipperdocRecipes.Recipe recipe, int px, int py, int mouseX, int mouseY, long now
   ) {
      int panelW = 130;
      int panelH = 196;
      g.fill(px, py, px + panelW, py + panelH, -1207301100);
      int borderCol = now < this.flashUntilMs ? 2683512 : 14166846;
      drawBorder(g, px, py, px + panelW, py + panelH, HoloUi.argb(0.85F, borderCol));
      if (recipe == null) {
         HoloUi.text(g, this.font, "Выберите чертёж", px + 18, py + 90, 8026758, 0.9F);
      } else {
         ItemStack preview = recipe.createTier1Result();
         boolean canCraft = RipperdocRecipes.canCraft(player, recipe);
         g.fill(px + 1, py + 1, px + panelW - 1, py + 28, -871100388);
         g.item(preview, px + 5, py + 6);
         String title = preview.getHoverName().getString();
         if (title.length() > 18) {
            title = title.substring(0, 17) + "…";
         }

         g.pose().pushMatrix();
         g.pose().translate(px + 25, py + 6);
         g.pose().scale(0.72F, 0.72F);
         HoloUi.text(g, this.font, title, 0, 0, 2943221, 0.98F);
         HoloUi.text(g, this.font, "УРОВЕНЬ 1 • " + recipe.categoryBadge(), 0, 12, CyberwareTier.TIER_1.rgbColor, 0.96F);
         g.pose().popMatrix();
         int cy = py + 33;
         int cap = CyberwareCapacity.weightOf(player, preview);
         this.drawStatLine(g, px + 8, cy, "Нагрузка:", cap + " ед. (Ур. 1)", 16107576);
         cy += 11;
         HoloUi.text(g, this.font, "РЕСУРСЫ ДЛЯ СБОРКИ:", px + 8, cy, 10008776, 0.92F);
         cy += 12;

         for (RipperdocRecipes.Ingredient ing : recipe.ingredients()) {
            ItemStack ingStack = new ItemStack(ing.item());
            int have = RipperdocRecipes.countItem(player, ing.item());
            boolean ok = player.getAbilities().instabuild || have >= ing.count();
            g.fill(px + 6, cy, px + panelW - 6, cy + 20, -1207039468);
            drawBorder(g, px + 6, cy, px + panelW - 6, cy + 20, HoloUi.argb(0.55F, ok ? 2683512 : 14166846));
            g.item(ingStack, px + 8, cy + 2);
            String iname = ingStack.getHoverName().getString();
            if (iname.length() > 19) {
               iname = iname.substring(0, 18) + "…";
            }

            g.pose().pushMatrix();
            g.pose().translate(px + 27, cy + 3);
            g.pose().scale(0.62F, 0.62F);
            HoloUi.text(g, this.font, iname, 0, 0, 14477038, 0.95F);
            String qty = player.getAbilities().instabuild ? "КРЕАТИВ (нужно " + ing.count() + ")" : have + " / " + ing.count();
            HoloUi.text(g, this.font, qty, 0, 12, ok ? 2683512 : 16725317, 0.98F);
            g.pose().popMatrix();
            cy += 23;
         }

         int reqRep = recipe.requiredReputation();
         boolean repOk = RipperdocRecipes.meetsReputation(player, recipe);
         g.pose().pushMatrix();
         g.pose().translate(px + 8, py + panelH - 39);
         g.pose().scale(0.58F, 0.58F);
         if (!repOk) {
            HoloUi.text(g, this.font, "Требуется репутация: " + reqRep, 0, 0, 16725317, 0.98F);
            HoloUi.text(g, this.font, "Ваша репутация: " + PerkManager.reputation(player) + "/" + reqRep, 0, 10, 16750752, 0.92F);
         } else {
            HoloUi.text(g, this.font, "Культовые Edgerunners и Капри", 0, 0, 9465976, 0.85F);
            HoloUi.text(g, this.font, "нельзя скрафтить — только найти!", 0, 10, 9465976, 0.85F);
         }

         g.pose().popMatrix();
         int btnX = px + 8;
         int btnY = py + panelH - 26;
         int btnW = panelW - 16;
         int btnH = 20;
         boolean btnHover = mouseX >= btnX && mouseX < btnX + btnW && mouseY >= btnY && mouseY < btnY + btnH;
         String craftBtnLabel = !repOk ? "НУЖНА РЕП. " + reqRep : (canCraft ? "СОБРАТЬ (УР. 1)" : "НЕ ХВАТАЕТ РЕСУРСОВ");
         this.drawActionButton(g, btnX, btnY, btnW, btnH, craftBtnLabel, canCraft, btnHover);
      }
   }

   private void drawStatusBanner(GuiGraphicsExtractor g, int x, int y, int w, int h, int col, String l1, String l2, String l3) {
      g.fill(x, y, x + w, y + h, -870839276);
      drawBorder(g, x, y, x + w, y + h, HoloUi.argb(0.9F, col));
      g.pose().pushMatrix();
      g.pose().translate(x + 5, y + 6);
      g.pose().scale(0.68F, 0.68F);
      HoloUi.text(g, this.font, l1, 0, 0, col, 0.98F);
      HoloUi.text(g, this.font, l2, 0, 14, 14211296, 0.92F);
      HoloUi.text(g, this.font, l3, 0, 25, 12107980, 0.9F);
      g.pose().popMatrix();
   }

   private void drawStatLine(GuiGraphicsExtractor g, int x, int y, String k, String v, int vCol) {
      g.pose().pushMatrix();
      g.pose().translate(x, y);
      g.pose().scale(0.68F, 0.68F);
      HoloUi.text(g, this.font, k, 0, 0, 12108492, 0.92F);
      int kw = this.font.width(k) + 4;
      HoloUi.text(g, this.font, v, kw, 0, vCol, 0.98F);
      g.pose().popMatrix();
   }

   private int drawBonusLines(GuiGraphicsExtractor g, int x, int y, CyberwareUpgradeData cur, CyberwareUpgradeData next) {
      if (cur == null) {
         return y;
      }

      if (cur.bonusHealth() > 0.05F || next != null && next.bonusHealth() > 0.05F) {
         String s = next != null
            ? String.format(Locale.ROOT, "+%.1f -> +%.1f HP", cur.bonusHealth(), next.bonusHealth())
            : String.format(Locale.ROOT, "+%.1f HP", cur.bonusHealth());
         this.drawStatLine(g, x, y, "Здоровье:", s, 2943221);
         y += 9;
      }

      if (cur.bonusBlastRes() > 0.05F || next != null && next.bonusBlastRes() > 0.05F) {
         String s = next != null
            ? String.format(Locale.ROOT, "+%.1f%% -> +%.1f%%", cur.bonusBlastRes(), next.bonusBlastRes())
            : String.format(Locale.ROOT, "+%.1f%%", cur.bonusBlastRes());
         this.drawStatLine(g, x, y, "Защ. взрыв:", s, 2943221);
         y += 9;
      }

      if (cur.bonusMeleeDmg() > 0.05F || next != null && next.bonusMeleeDmg() > 0.05F) {
         String s = next != null
            ? String.format(Locale.ROOT, "+%.1f%% -> +%.1f%%", cur.bonusMeleeDmg(), next.bonusMeleeDmg())
            : String.format(Locale.ROOT, "+%.1f%%", cur.bonusMeleeDmg());
         this.drawStatLine(g, x, y, "Ближ. урон:", s, 2943221);
         y += 9;
      }

      if (cur.bonusMeleeRes() > 0.05F || next != null && next.bonusMeleeRes() > 0.05F) {
         String s = next != null
            ? String.format(Locale.ROOT, "+%.1f%% -> +%.1f%%", cur.bonusMeleeRes(), next.bonusMeleeRes())
            : String.format(Locale.ROOT, "+%.1f%%", cur.bonusMeleeRes());
         this.drawStatLine(g, x, y, "Защ. ближ.:", s, 2943221);
         y += 9;
      }

      return y;
   }

   private void drawActionButton(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, boolean enabled, boolean hover) {
      int col = enabled ? (hover ? 2943221 : 16107576) : 5392468;
      int bg = enabled ? (hover ? -871223236 : -869523958) : -1441394150;
      if (enabled && hover) {
         HoloUi.glow(g, x, y, x + w, y + h, 2943221, 0.22F, 2);
      }

      g.fill(x, y, x + w, y + h, bg);
      drawBorder(g, x, y, x + w, y + h, HoloUi.argb(enabled ? 0.95F : 0.45F, col));
      float scale = label.length() > 16 ? 0.66F : 0.78F;
      int tw = Math.round(this.font.width(label) * scale);
      g.pose().pushMatrix();
      g.pose().translate(x + (w - tw) * 0.5F, y + (h - 7) * 0.5F);
      g.pose().scale(scale, scale);
      HoloUi.text(g, this.font, label, 0, 0, enabled ? (hover ? 16777215 : 16107576) : 8418436, 0.98F);
      g.pose().popMatrix();
   }

   public boolean mouseClicked(double mx, double my, int button) {
      if (button != 0) {
         return super.mouseClicked(mx, my, button);
      }

      
      
      int closeX = this.leftPos + 368 - 17;
      int closeY = this.topPos + 4;
      if (mx >= closeX && mx < closeX + 13 && my >= closeY && my < closeY + 13) {
         this.onClose();
         return true;
      }

      Minecraft mc = Minecraft.getInstance();
      Player player = mc.player;
      if (player == null) {
         return super.mouseClicked(mx, my, button);
      }

      int tabY = this.topPos + 3;
      if (my >= tabY && my < tabY + 15) {
         if (mx >= this.leftPos + 74 && mx < this.leftPos + 150) {
            if (this.craftTab) {
               this.craftTab = false;
               player.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 0.4F, 1.3F);
            }

            return true;
         }

         if (mx >= this.leftPos + 154 && mx < this.leftPos + 216) {
            if (!this.craftTab) {
               this.craftTab = true;
               player.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 0.4F, 1.42F);
            }

            return true;
         }
      }

      int lx = this.leftPos + 104;
      int ly = this.topPos + 38;
      int rowH = 26;
      int maxVisible = 7;
      int btnX = this.leftPos + 238;
      int btnY = this.topPos + 26 + 196 - 26;
      int btnW = 114;
      int btnH = 20;
      if (!this.craftTab) {
         List<RipperdocScreen.Entry> entries = this.collectImplants(player);
         if (mx >= lx && mx < lx + 120 && my >= ly && my < ly + maxVisible * rowH) {
            int row = (int)((my - ly) / rowH);
            int idx = row + this.scrollOffset;
            if (idx >= 0 && idx < entries.size()) {
               this.selectedIdx = idx;
               player.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 0.4F, 1.35F);
               return true;
            }
         }

         if (mx >= btnX && mx < btnX + btnW && my >= btnY && my < btnY + btnH && !entries.isEmpty()) {
            this.selectedIdx = Mth.clamp(this.selectedIdx, 0, entries.size() - 1);
            RipperdocScreen.Entry sel = entries.get(this.selectedIdx);
            ItemStack stack = sel.stack();
            if (!CyberwareUpgradeHelper.canUpgrade(stack)) {
               player.playSound(ModSounds.QUICKHACK_FAIL, 0.6F, 0.85F);
               return true;
            }

            CyberwareTier next = CyberwareUpgradeHelper.getTier(stack).next();
            boolean repBlocked = !player.getAbilities().instabuild
               && next != null
               && PerkManager.reputation(player) < PerkManager.requiredReputationForTier(next);
            boolean blockedByCap = false;
            if (sel.equipped() && next != null) {
               ImplantSlot.Kind kind = ImplantSlot.Kind.values()[sel.slotIndex()];
               int proj = CyberwareUpgradeManager.projectedTotalLoadAfterUpgrade(player, kind, stack, next);
               if (proj > CyberwareCapacity.maxCapacity(player)) {
                  blockedByCap = true;
               }
            }

            if (!repBlocked && !blockedByCap && CyberwareUpgradeHelper.hasEnoughComponents(player, stack)) {
               ClientPlayNetworking.send(new RipperdocUpgradePayload(sel.equipped(), sel.slotIndex()));
               this.flashUntilMs = System.currentTimeMillis() + 550L;
               return true;
            }

            player.playSound(ModSounds.QUICKHACK_FAIL, 0.6F, 0.85F);
            return true;
         }
      } else {
         List<RipperdocRecipes.Recipe> recipes = RipperdocRecipes.ALL;
         if (mx >= lx && mx < lx + 120 && my >= ly && my < ly + maxVisible * rowH) {
            int row = (int)((my - ly) / rowH);
            int idx = row + this.craftScrollOffset;
            if (idx >= 0 && idx < recipes.size()) {
               this.selectedRecipeIdx = idx;
               player.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 0.4F, 1.35F);
               return true;
            }
         }

         if (mx >= btnX && mx < btnX + btnW && my >= btnY && my < btnY + btnH && !recipes.isEmpty()) {
            this.selectedRecipeIdx = Mth.clamp(this.selectedRecipeIdx, 0, recipes.size() - 1);
            RipperdocRecipes.Recipe sel = recipes.get(this.selectedRecipeIdx);
            if (!RipperdocRecipes.canCraft(player, sel)) {
               player.playSound(ModSounds.QUICKHACK_FAIL, 0.6F, 0.85F);
               return true;
            }

            ClientPlayNetworking.send(new RipperdocCraftPayload(sel.id()));
            this.flashUntilMs = System.currentTimeMillis() + 550L;
            return true;
         }
      }

      return super.mouseClicked(mx, my, button);
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      Player player = Minecraft.getInstance().player;
      if (player != null) {
         if (!this.craftTab) {
            int maxScroll = Math.max(0, this.collectImplants(player).size() - 7);
            this.scrollOffset = Mth.clamp(this.scrollOffset - (int)Math.signum(scrollY), 0, maxScroll);
         } else {
            int maxScroll = Math.max(0, RipperdocRecipes.ALL.size() - 7);
            this.craftScrollOffset = Mth.clamp(this.craftScrollOffset - (int)Math.signum(scrollY), 0, maxScroll);
         }

         return true;
      } else {
         return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
      }
   }

   private static void drawSmallChevron(GuiGraphicsExtractor g, int x, int y) {
      g.fill(x, y, x + 6, y + 6, -401207032);
      g.fill(x, y, x + 6, y + 1, -10200);
      g.fill(x, y + 5, x + 6, y + 6, -10200);
      g.fill(x, y, x + 1, y + 6, -10200);
      g.fill(x + 5, y, x + 6, y + 6, -10200);
      g.fill(x + 2, y + 2, x + 4, y + 3, -4542);
      g.fill(x + 1, y + 3, x + 3, y + 4, -4542);
      g.fill(x + 3, y + 3, x + 5, y + 4, -4542);
   }

   private static void drawBorder(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int col) {
      g.fill(x0, y0, x1, y0 + 1, col);
      g.fill(x0, y1 - 1, x1, y1, col);
      g.fill(x0, y0, x0 + 1, y1, col);
      g.fill(x1 - 1, y0, x1, y1, col);
   }

   private record Entry(boolean equipped, int slotIndex, String slotBadge, ItemStack stack) {
   }
}
