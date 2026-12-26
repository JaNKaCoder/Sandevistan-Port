package com.smi7i.sandevistan.client;

import com.smi7i.sandevistan.ModSounds;
import com.smi7i.sandevistan.PerkActionPayload;
import com.smi7i.sandevistan.PerkBranch;
import com.smi7i.sandevistan.PerkData;
import com.smi7i.sandevistan.PerkManager;
import com.smi7i.sandevistan.PerkNode;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public final class PerkTreeView {
   private static final int GOLD = 16107576;
   private static final int GOLD_DARK = 8018450;
   private static final int CYAN = 2943221;
   private static final int CRIMSON = 14166846;
   private static final int LOCKED_RED = 8266286;
   private static final int LOCKED_BG = -870446320;
   private static final int AVAIL_BG = -670427102;
   private static final int OWNED_BG = -601613816;
   private static final int VIEW_TOP_OFFSET = 45;
   private static final int VIEW_BOTTOM_MARGIN = 13;
   private static final int CANVAS_HEIGHT = 240;
   private PerkBranch activeBranch = PerkBranch.TECH;
   private float scrollY = 72.0F;
   private boolean draggingCanvas = false;
   private boolean didDrag = false;
   private double lastDragY = 0.0;

   public PerkBranch getActiveBranch() {
      return this.activeBranch;
   }

   private static int viewportHeight(int screenH) {
      return Math.max(80, screenH - 45 - 13);
   }

   private static float maxScroll(int screenH) {
      return Math.max(0.0F, 240 - viewportHeight(screenH));
   }

   private void resetScrollForBranch(int screenH) {
      this.scrollY = maxScroll(screenH);
   }

   private boolean isInsideViewport(double mx, double my, int x0, int y0, int w, int h) {
      return mx >= x0 + 4 && mx <= x0 + w - 4 && my >= y0 + 45 && my <= y0 + h - 13;
   }

   public boolean keyPressed(KeyEvent event, int screenH) {
      int key = event.key();
      if (key == 65 || key == 263) {
         this.activeBranch = this.activeBranch.prev();
         this.resetScrollForBranch(screenH);
         playClick(1.2F);
         return true;
      }

      if (key == 68 || key == 262) {
         this.activeBranch = this.activeBranch.next();
         this.resetScrollForBranch(screenH);
         playClick(1.3F);
         return true;
      }

      if (key == 87 || key == 265) {
         this.scrollY = Mth.clamp(this.scrollY - 28.0F, 0.0F, maxScroll(screenH));
         return true;
      }

      if (key != 83 && key != 264) {
         return false;
      }

      this.scrollY = Mth.clamp(this.scrollY + 28.0F, 0.0F, maxScroll(screenH));
      return true;
   }

   public boolean mouseScrolled(double mx, double my, double scrollDeltaY, int x0, int y0, int w, int h) {
      if (!this.isInsideViewport(mx, my, x0, y0, w, h)) {
         return false;
      }

      float max = maxScroll(h);
      if (max <= 0.0F) {
         return false;
      }

      this.scrollY = Mth.clamp(this.scrollY - (float)(scrollDeltaY * 22.0), 0.0F, max);
      return true;
   }

   public boolean mouseClicked(MouseButtonEvent event, int x0, int y0, int imageWidth, int imageHeight) {
      if (event.button() != 0) {
         return false;
      }

      double mx = event.x();
      double my = event.y();
      int centerX = x0 + 164;
      int arrowY = y0 + 22;
      if (mx >= centerX - 56 && mx <= centerX - 41 && my >= arrowY && my <= arrowY + 11) {
         this.activeBranch = this.activeBranch.prev();
         this.resetScrollForBranch(imageHeight);
         playClick(1.2F);
         return true;
      }

      if (mx >= centerX + 41 && mx <= centerX + 56 && my >= arrowY && my <= arrowY + 11) {
         this.activeBranch = this.activeBranch.next();
         this.resetScrollForBranch(imageHeight);
         playClick(1.3F);
         return true;
      }

      int convX = x0 + imageWidth - 108;
      int convY = y0 + 21;
      if (mx >= convX && mx < convX + 64 && my >= convY && my < convY + 11) {
         ClientPlayNetworking.send(new PerkActionPayload(1, ""));
         playClick(1.4F);
         return true;
      }

      int respecX = x0 + imageWidth - 40;
      int respecY = y0 + 21;
      if (mx >= respecX && mx < respecX + 34 && my >= respecY && my < respecY + 11) {
         ClientPlayNetworking.send(new PerkActionPayload(2, ""));
         playClick(0.9F);
         return true;
      }

      if (this.isInsideViewport(mx, my, x0, y0, imageWidth, imageHeight)) {
         Minecraft mc = Minecraft.getInstance();
         PerkData data = PerkManager.get(mc.player);
         PerkNode hit = this.findHoveredNode(x0, y0, imageWidth, imageHeight, mx, my);
         if (hit != null) {
            if (data.canUpgrade(hit)) {
               ClientPlayNetworking.send(new PerkActionPayload(0, hit.id));
               playClick(1.5F);
            } else if (mc.player != null) {
               mc.player.playSound(ModSounds.QUICKHACK_FAIL, 0.55F, 0.85F);
            }

            return true;
         } else {
            this.draggingCanvas = true;
            this.didDrag = false;
            this.lastDragY = my;
            return true;
         }
      } else {
         return false;
      }
   }

   public boolean mouseDragged(MouseButtonEvent event, int imageHeight) {
      if (this.draggingCanvas && event.button() == 0) {
         double dy = event.y() - this.lastDragY;
         this.lastDragY = event.y();
         if (Math.abs(dy) > 0.25) {
            this.didDrag = true;
            this.scrollY = Mth.clamp(this.scrollY - (float)dy, 0.0F, maxScroll(imageHeight));
         }

         return true;
      } else {
         return false;
      }
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      if (this.draggingCanvas && event.button() == 0) {
         this.draggingCanvas = false;
         return this.didDrag;
      } else {
         return false;
      }
   }

   public void render(GuiGraphicsExtractor g, Font font, int x0, int y0, int w, int h, int mouseX, int mouseY, long now, float flick) {
      Minecraft mc = Minecraft.getInstance();
      PerkData data = PerkManager.get(mc.player);
      float maxScr = maxScroll(h);
      this.scrollY = Mth.clamp(this.scrollY, 0.0F, maxScr);
      int scrollPx = Math.round(this.scrollY);
      this.drawSubHeader(g, font, x0, y0, w, data, mouseX, mouseY, flick);
      int viewX0 = x0 + 4;
      int viewY0 = y0 + 45;
      int viewX1 = x0 + w - 4;
      int viewY1 = y0 + h - 13;
      int canvasTop = viewY0 - scrollPx;
      PerkNode hovered = this.findHoveredNode(x0, y0, w, h, mouseX, mouseY);
      List<PerkNode> nodes = PerkNode.forBranch(this.activeBranch);
      g.enableScissor(viewX0, viewY0, viewX1, viewY1);
      this.drawTierLabelsAndLockLine(g, font, x0, canvasTop, w, data, flick);

      for (PerkNode node : nodes) {
         PerkNode parent = node.parent();
         if (parent != null) {
            int rank = data.rankOf(node);
            boolean avail = data.meetsRequirements(node);
            int wireCol = rank > 0 ? 16107576 : (avail ? 2943221 : 8266286);
            float wireAlpha = rank > 0 ? 0.92F : (avail ? 0.72F : 0.42F);
            this.drawCircuitWire(g, x0 + parent.relX, canvasTop + parent.relY, x0 + node.relX, canvasTop + node.relY, wireCol, wireAlpha * flick);
         }
      }

      for (PerkNode node : nodes) {
         this.drawNode(g, font, x0 + node.relX, canvasTop + node.relY, node, data, node == hovered, now, flick);
      }

      g.disableScissor();
      if (maxScr > 0.5F) {
         int trackX = x0 + w - 6;
         int trackY0 = viewY0 + 3;
         int trackY1 = viewY1 - 3;
         int trackH = trackY1 - trackY0;
         g.fill(trackX, trackY0, trackX + 2, trackY1, 1429006581);
         int thumbH = Math.max(22, Math.round(trackH * (viewportHeight(h) / 240.0F)));
         int thumbY = trackY0 + Math.round((trackH - thumbH) * (this.scrollY / maxScr));
         g.fill(trackX - 1, thumbY, trackX + 3, thumbY + thumbH, HoloUi.argb(0.88F * flick, 2943221));
         if (this.scrollY > 4.0F) {
            drawSmall(g, font, "▲ ЛЕГЕНДА", x0 + 8, viewY0 + 2, 14166846, 0.85F * flick, 0.52F);
         }

         if (this.scrollY < maxScr - 4.0F) {
            drawSmall(g, font, "▼ НОВИЧОК", x0 + 8, viewY1 - 8, 2943221, 0.8F * flick, 0.52F);
         }
      }

      String footer = "[A/D] ВЕТКА  •  [КОЛЕСО/ЛКМ] ПРОКРУТКА И ПРОКАЧКА  •  ВЛОЖЕНО: " + data.pointsInBranch(this.activeBranch);
      int fw = Math.round(font.width(footer) * 0.54F);
      drawSmall(g, font, footer, x0 + (w - fw) / 2, y0 + h - 10, 9217202, 0.85F, 0.54F);
      if (hovered != null) {
         this.drawTooltipCard(g, font, x0, y0, w, h, hovered, data, mouseX, mouseY, flick);
      }
   }

   private void drawSubHeader(GuiGraphicsExtractor g, Font font, int x0, int y0, int w, PerkData data, int mouseX, int mouseY, float flick) {
      int hy0 = y0 + 19;
      int hy1 = y0 + 44;
      g.fill(x0 + 2, hy0, x0 + w - 2, hy1, -1877997810);
      g.fill(x0 + 2, hy1 - 1, x0 + w - 2, hy1, HoloUi.argb(0.42F, 14166846));
      int lvl = data.streetCredLevel();
      String lvlText = "УР." + lvl;
      float lvlScale = 0.62F;
      int lw = Math.round(font.width(lvlText) * lvlScale) + 5;
      g.fill(x0 + 6, hy0 + 4, x0 + 6 + lw, hy0 + 15, HoloUi.argb(0.9F, 2943221));
      drawSmall(g, font, lvlText, x0 + 8, hy0 + 6, 657424, 1.0F, lvlScale);
      int credX = x0 + 9 + lw;
      String credLabel = "РЕПУТАЦИЯ " + data.reputation() + "/100";
      drawSmall(g, font, credLabel, credX, hy0 + 3, 2943221, 0.92F, 0.5F);
      int barW = Math.min(58, Math.max(40, x0 + 93 - credX));
      int barY = hy0 + 12;
      g.fill(credX, barY, credX + barW, barY + 4, -1609951712);
      int fill = Math.round(barW * data.reputationProgress());
      if (fill > 0) {
         g.fill(credX, barY, credX + fill, barY + 4, HoloUi.argb(0.95F * flick, 2943221));
      }

      g.fill(credX, barY, credX + barW, barY + 1, HoloUi.argb(0.5F, 2943221));
      int centerX = x0 + 164;
      String branchName = Component.translatable(this.activeBranch.translationKey()).getString().toUpperCase(Locale.ROOT);
      int bPts = data.pointsInBranch(this.activeBranch);
      String centerLabel = branchName + " " + bPts;
      float bScale = branchName.length() > 10 ? 0.58F : 0.68F;
      int bw = Math.round(font.width(centerLabel) * bScale);
      int arrowY = hy0 + 3;
      int leftBtnX = centerX - 56;
      int rightBtnX = centerX + 41;
      boolean hoverL = mouseX >= leftBtnX && mouseX <= leftBtnX + 15 && mouseY >= arrowY && mouseY <= arrowY + 11;
      boolean hoverR = mouseX >= rightBtnX && mouseX <= rightBtnX + 15 && mouseY >= arrowY && mouseY <= arrowY + 11;
      this.drawArrowBadge(g, font, leftBtnX, arrowY, "◄ A", hoverL);
      this.drawArrowBadge(g, font, rightBtnX, arrowY, "D ►", hoverR);
      drawSmall(g, font, centerLabel, centerX - bw / 2, hy0 + 6, this.activeBranch.accentRgb, 0.98F * flick, bScale);
      PerkBranch[] allBranches = PerkBranch.values();
      int dotsW = allBranches.length * 10 - 4;
      int dotStartX = centerX - dotsW / 2;

      for (int i = 0; i < allBranches.length; i++) {
         PerkBranch b = allBranches[i];
         boolean cur = b == this.activeBranch;
         int dx = dotStartX + i * 10;
         g.fill(dx, hy0 + 18, dx + 6, hy0 + 20, HoloUi.argb(cur ? 0.98F : 0.35F, cur ? b.accentRgb : 7375000));
      }

      int convX = x0 + w - 108;
      int convY = hy0 + 2;
      boolean hConv = mouseX >= convX && mouseX < convX + 64 && mouseY >= convY && mouseY < convY + 11;
      Minecraft mc = Minecraft.getInstance();
      boolean canConv = mc.player != null && (mc.player.getAbilities().instabuild || mc.player.experienceLevel >= 5);
      int convCol = canConv ? (hConv ? 2943221 : 16107576) : 8266286;
      g.fill(convX, convY, convX + 64, convY + 11, hConv ? -669768658 : -1206645230);
      drawRectBorder(g, convX, convY, convX + 64, convY + 11, HoloUi.argb(0.85F, convCol));
      String convTxt = "+1 ОЧКО (5 LVL)";
      float convSc = 0.5F;
      int convTw = Math.round(font.width(convTxt) * convSc);
      drawSmall(g, font, convTxt, convX + (64 - convTw) / 2, convY + 3, convCol, 0.96F, convSc);
      int respecX = x0 + w - 40;
      int respecY = hy0 + 2;
      boolean hRespec = mouseX >= respecX && mouseX < respecX + 34 && mouseY >= respecY && mouseY < respecY + 11;
      int resCol = data.totalSpentPoints() > 0 ? (hRespec ? 2943221 : 14166846) : 8266286;
      g.fill(respecX, respecY, respecX + 34, respecY + 11, hRespec ? -668594152 : -1206646256);
      drawRectBorder(g, respecX, respecY, respecX + 34, respecY + 11, HoloUi.argb(0.85F, resCol));
      String resTxt = "СБРОС";
      float resSc = 0.54F;
      int resTw = Math.round(font.width(resTxt) * resSc);
      drawSmall(g, font, resTxt, respecX + (34 - resTw) / 2, respecY + 3, resCol, 0.96F, resSc);
      int bottomRowY = hy0 + 16;
      if (mc.player != null) {
         int rem = mc.player.experienceLevel % 5;
         String xpNext = "XP: " + rem + "/5 LVL";
         drawSmall(g, font, xpNext, convX, bottomRowY, 6988984, 0.88F, 0.52F);
      }

      String ptsStr = "ОЧКИ: " + data.perkPoints();
      float ptsSc = 0.56F;
      int pw = Math.round(font.width(ptsStr) * ptsSc);
      drawSmall(g, font, ptsStr, x0 + w - 6 - pw, bottomRowY, data.perkPoints() > 0 ? 16107576 : 9468000, 0.96F, ptsSc);
   }

   private void drawArrowBadge(GuiGraphicsExtractor g, Font font, int x, int y, String text, boolean hover) {
      int col = hover ? 2943221 : 7514296;
      g.fill(x, y, x + 15, y + 11, hover ? -804116428 : -1878257126);
      drawRectBorder(g, x, y, x + 15, y + 11, HoloUi.argb(hover ? 0.95F : 0.55F, col));
      float sc = 0.5F;
      int tw = Math.round(font.width(text) * sc);
      drawSmall(g, font, text, x + (15 - tw) / 2, y + 3, col, 0.96F, sc);
   }

   private void drawTierLabelsAndLockLine(GuiGraphicsExtractor g, Font font, int x0, int canvasTop, int w, PerkData data, float flick) {
      boolean anyUltOwned = false;
      boolean anyUltUnlocked = false;

      for (PerkNode n : PerkNode.forBranch(this.activeBranch)) {
         if (n.kind == PerkNode.Kind.ULTIMATE) {
            if (data.rankOf(n) > 0) {
               anyUltOwned = true;
            }

            if (data.rankOf(n) > 0 || data.meetsRequirements(n)) {
               anyUltUnlocked = true;
            }
         }
      }

      int lockY = canvasTop + 58;
      int lineCol = anyUltOwned ? 16107576 : (anyUltUnlocked ? 2943221 : 14166846);
      HoloUi.glow(g, x0 + 18, lockY, x0 + w - 62, lockY + 1, lineCol, (anyUltUnlocked ? 0.18F : 0.3F) * flick, 2);
      g.fill(x0 + 18, lockY, x0 + w - 62, lockY + 1, HoloUi.argb(anyUltUnlocked ? 0.55F : 0.88F, lineCol));
      if (!anyUltUnlocked) {
         int lx = x0 + 154;
         g.fill(lx - 4, lockY - 4, lx + 5, lockY + 5, -400816114);
         drawRectBorder(g, lx - 4, lockY - 4, lx + 5, lockY + 5, HoloUi.argb(0.95F, 14166846));
         g.fill(lx - 1, lockY - 2, lx + 2, lockY, HoloUi.argb(0.95F, 14166846));
         g.fill(lx - 2, lockY, lx + 3, lockY + 3, HoloUi.argb(0.95F, 16736368));
      }

      int labelRight = x0 + w - 12;
      this.drawRightTierLabel(g, font, PerkBranch.Tier.LEGEND, labelRight, canvasTop + 24, anyUltUnlocked ? 2943221 : 14166846);
      this.drawRightTierLabel(g, font, PerkBranch.Tier.PHENOM, labelRight, canvasTop + 88, 6455440);
      this.drawRightTierLabel(g, font, PerkBranch.Tier.PRO, labelRight, canvasTop + 144, 6455440);
      this.drawRightTierLabel(g, font, PerkBranch.Tier.ROOKIE, labelRight, canvasTop + 200, 6455440);
   }

   private void drawRightTierLabel(GuiGraphicsExtractor g, Font font, PerkBranch.Tier tier, int rightX, int y, int col) {
      String txt = Component.translatable(tier.translationKey()).getString().toUpperCase(Locale.ROOT);
      float sc = 0.54F;
      int tw = Math.round(font.width(txt) * sc);
      drawSmall(g, font, txt, rightX - tw, y, col, 0.82F, sc);
   }

   private void drawCircuitWire(GuiGraphicsExtractor g, int xA, int yA, int xB, int yB, int rgb, float alpha) {
      int outer = HoloUi.argb(alpha * 0.45F, rgb);
      int inner = HoloUi.argb(alpha, rgb);
      if (xA == xB) {
         int top = Math.min(yA, yB);
         int bot = Math.max(yA, yB);
         g.fill(xA - 2, top, xA + 3, bot, outer);
         g.fill(xA - 1, top, xA + 2, bot, inner);
      } else if (yA == yB) {
         int left = Math.min(xA, xB);
         int right = Math.max(xA, xB);
         g.fill(left, yA - 2, right, yA + 3, outer);
         g.fill(left, yA - 1, right, yA + 2, inner);
      } else {
         int midY = (yA + yB) / 2;
         this.drawCircuitWire(g, xA, yA, xA, midY, rgb, alpha);
         this.drawCircuitWire(g, xA, midY, xB, midY, rgb, alpha);
         this.drawCircuitWire(g, xB, midY, xB, yB, rgb, alpha);
      }
   }

   private void drawNode(GuiGraphicsExtractor g, Font font, int cx, int cy, PerkNode node, PerkData data, boolean hovered, long now, float flick) {
      int rank = data.rankOf(node);
      boolean owned = rank > 0;
      boolean avail = !owned && data.meetsRequirements(node);
      boolean canBuy = data.canUpgrade(node);
      int accent = owned ? 16107576 : (avail ? 2943221 : 8266286);
      int bg = owned ? -601613816 : (avail ? -670427102 : -870446320);
      if (hovered && canBuy) {
         accent = 16777215;
      }

      if (node.kind == PerkNode.Kind.ULTIMATE) {
         int r = 17;
         if (owned || hovered) {
            HoloUi.glow(g, cx - r + 3, cy - r + 3, cx + r - 3, cy + r - 3, owned ? 16107576 : accent, 0.28F * flick, 4);
         }

         this.drawDiamond(g, cx, cy, r, bg, HoloUi.argb((!owned && !hovered ? (avail ? 0.85F : 0.55F) : 0.98F) * flick, accent));
         g.item(node.icon(), cx - 8, cy - 8);
         this.drawRankPill(g, font, cx, cy + r - 2, rank + "/" + node.maxRank, owned ? 16107576 : (avail ? 2943221 : 14166846));
      } else {
         int half = node.kind == PerkNode.Kind.MAIN ? 13 : 10;
         int x0 = cx - half;
         int y0 = cy - half;
         int x1 = cx + half;
         int y1 = cy + half;
         if (owned || hovered) {
            HoloUi.glow(g, x0, y0, x1, y1, owned ? 16107576 : accent, (owned ? 0.22F : 0.16F) * flick, 3);
         }

         this.drawChamferedBox(g, x0, y0, x1, y1, bg, HoloUi.argb((!owned && !hovered ? (avail ? 0.82F : 0.52F) : 0.96F) * flick, accent), owned ? 8018450 : 0);
         g.item(node.icon(), cx - 8, cy - 8);
         this.drawRankPill(g, font, cx, y1 - 2, rank + "/" + node.maxRank, owned ? 16107576 : (avail ? 2943221 : 14166846));
      }
   }

   private void drawChamferedBox(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int fill, int border, int innerTrim) {
      g.fill(x0 + 3, y0, x1 - 3, y1, fill);
      g.fill(x0, y0 + 3, x1, y1 - 3, fill);
      g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, fill);
      g.fill(x0 + 3, y0, x1 - 3, y0 + 1, border);
      g.fill(x0 + 3, y1 - 1, x1 - 3, y1, border);
      g.fill(x0, y0 + 3, x0 + 1, y1 - 3, border);
      g.fill(x1 - 1, y0 + 3, x1, y1 - 3, border);

      for (int i = 0; i < 3; i++) {
         g.fill(x0 + i, y0 + 2 - i, x0 + i + 1, y0 + 3 - i, border);
         g.fill(x1 - 3 + i, y0 + i, x1 - 2 + i, y0 + i + 1, border);
         g.fill(x0 + i, y1 - 3 + i, x0 + i + 1, y1 - 2 + i, border);
         g.fill(x1 - 1 - i, y1 - 3 + i, x1 - i, y1 - 2 + i, border);
      }

      if (innerTrim != 0) {
         g.fill(x0 + 3, y0 + 2, x1 - 3, y0 + 3, HoloUi.argb(0.55F, innerTrim));
      }
   }

   private void drawDiamond(GuiGraphicsExtractor g, int cx, int cy, int r, int fill, int border) {
      for (int dy = -r; dy <= r; dy++) {
         int span = r - Math.abs(dy);
         g.fill(cx - span, cy + dy, cx + span + 1, cy + dy + 1, fill);
         g.fill(cx - span, cy + dy, cx - span + 2, cy + dy + 1, border);
         g.fill(cx + span - 1, cy + dy, cx + span + 1, cy + dy + 1, border);
      }
   }

   private void drawRankPill(GuiGraphicsExtractor g, Font font, int cx, int y, String txt, int col) {
      float sc = 0.56F;
      int tw = Math.round(font.width(txt) * sc);
      int pw = tw + 6;
      g.fill(cx - pw / 2, y, cx + pw / 2, y + 8, -401995760);
      drawRectBorder(g, cx - pw / 2, y, cx + pw / 2, y + 8, HoloUi.argb(0.85F, col));
      drawSmall(g, font, txt, cx - tw / 2, y + 2, col, 0.98F, sc);
   }

   private void drawTooltipCard(
      GuiGraphicsExtractor g, Font font, int x0, int y0, int w, int h, PerkNode node, PerkData data, int mouseX, int mouseY, float flick
   ) {
      int rank = data.rankOf(node);
      boolean owned = rank > 0;
      boolean avail = data.meetsRequirements(node);
      boolean canBuy = data.canUpgrade(node);
      int cardW = 160;
      String name = Component.translatable(node.nameKey()).getString().toUpperCase(Locale.ROOT);
      String tierStr = Component.translatable(node.tier.translationKey()).getString().toUpperCase(Locale.ROOT);
      String catTag = node.category.tag;
      String rankLine = tierStr + "  •  РАНГ " + rank + "/" + node.maxRank;
      List<FormattedCharSequence> descLines = font.split(Component.translatable(node.descKey()), 232);
      String reqLine;
      int reqCol;
      if (rank >= node.maxRank) {
         reqLine = "★ МАКСИМАЛЬНЫЙ РАНГ";
         reqCol = 16107576;
      } else if (canBuy) {
         reqLine = "[ЛКМ] ПРОКАЧАТЬ (-1 ОЧКО)";
         reqCol = 2943221;
      } else if (!avail) {
         PerkNode p = node.parent();
         if (node.minBranchPoints > data.pointsInBranch(node.branch)) {
            reqLine = "НУЖНО " + node.minBranchPoints + " ОЧК. В ВЕТКЕ";
         } else if (p != null) {
            reqLine = "НУЖЕН: " + Component.translatable(p.nameKey()).getString();
         } else {
            reqLine = "ЗАБЛОКИРОВАНО";
         }

         reqCol = 14166846;
      } else {
         reqLine = "НЕТ ОЧКОВ НАВЫКОВ";
         reqCol = 14166846;
      }

      int cardH = 38 + descLines.size() * 7;
      int cx = mouseX + 12 + cardW <= x0 + w - 4 ? mouseX + 12 : Math.max(x0 + 4, mouseX - cardW - 10);
      int cy = Math.max(y0 + 46, Math.min(y0 + h - cardH - 6, mouseY - cardH / 2));
      int accent = owned ? 16107576 : (avail ? 2943221 : 14166846);
      HoloUi.glow(g, cx, cy, cx + cardW, cy + cardH, accent, 0.22F * flick, 3);
      g.fill(cx, cy, cx + cardW, cy + cardH, -200603630);
      drawRectBorder(g, cx, cy, cx + cardW, cy + cardH, HoloUi.argb(0.92F, accent));
      g.fill(cx, cy, cx + 3, cy + cardH, HoloUi.argb(0.98F, accent));
      drawSmall(g, font, name, cx + 6, cy + 5, accent, 0.98F, 0.68F);
      drawSmall(g, font, rankLine, cx + 6, cy + 14, 10008260, 0.9F, 0.54F);
      int tagW = Math.round(font.width(catTag) * 0.54F);
      drawSmall(g, font, catTag, cx + cardW - tagW - 6, cy + 14, node.category.rgb, 0.95F, 0.54F);
      g.fill(cx + 6, cy + 21, cx + cardW - 6, cy + 22, HoloUi.argb(0.35F, accent));
      int dy = cy + 25;

      for (FormattedCharSequence line : descLines) {
         g.pose().pushMatrix();
         g.pose().translate(cx + 6, dy);
         g.pose().scale(0.62F, 0.62F);
         g.text(font, line, 0, 0, -1642252, false);
         g.pose().popMatrix();
         dy += 7;
      }

      drawSmall(g, font, reqLine, cx + 6, cy + cardH - 9, reqCol, 0.96F, 0.56F);
   }

   @Nullable
   private PerkNode findHoveredNode(int x0, int y0, int w, int h, double mx, double my) {
      if (!this.isInsideViewport(mx, my, x0, y0, w, h)) {
         return null;
      }

      int canvasTop = y0 + 45 - Math.round(this.scrollY);

      for (PerkNode node : PerkNode.forBranch(this.activeBranch)) {
         int cx = x0 + node.relX;
         int cy = canvasTop + node.relY;
         int hitR = node.kind == PerkNode.Kind.ULTIMATE ? 17 : (node.kind == PerkNode.Kind.MAIN ? 14 : 11);
         if (Math.abs(mx - cx) <= hitR && Math.abs(my - cy) <= hitR) {
            return node;
         }
      }

      return null;
   }

   private static void drawRectBorder(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int col) {
      g.fill(x0, y0, x1, y0 + 1, col);
      g.fill(x0, y1 - 1, x1, y1, col);
      g.fill(x0, y0, x0 + 1, y1, col);
      g.fill(x1 - 1, y0, x1, y1, col);
   }

   private static void drawSmall(GuiGraphicsExtractor g, Font font, String text, int x, int y, int rgb, float alpha, float scale) {
      g.pose().pushMatrix();
      g.pose().translate(x, y);
      g.pose().scale(scale, scale);
      HoloUi.text(g, font, text, 0, 0, rgb, alpha);
      g.pose().popMatrix();
   }

   private static void playClick(float pitch) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         mc.player.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 0.35F, pitch);
      }
   }
}
