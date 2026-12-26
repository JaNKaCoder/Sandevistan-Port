package com.smi7i.sandevistan.client;

import com.smi7i.sandevistan.CyberdeckTier;
import com.smi7i.sandevistan.CyberwareAttunement;
import com.smi7i.sandevistan.CyberwareCapacity;
import com.smi7i.sandevistan.CyberwareTier;
import com.smi7i.sandevistan.CyberwareUpgradeData;
import com.smi7i.sandevistan.CyberwareUpgradeHelper;
import com.smi7i.sandevistan.GorillaVariant;
import com.smi7i.sandevistan.ImplantSlot;
import com.smi7i.sandevistan.KiroshiType;
import com.smi7i.sandevistan.MantisVariant;
import com.smi7i.sandevistan.ModItems;
import com.smi7i.sandevistan.MonowireVariant;
import com.smi7i.sandevistan.PerkBranch;
import com.smi7i.sandevistan.PlsVariant;
import com.smi7i.sandevistan.SkinImplantType;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import com.smi7i.sandevistan.shim.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class CyberwareTooltipCard {
   private static final int CARD_W = 198;
   private static final int PAD_X = 9;
   private static final int INNER_W = 180;
   private static final int CUT = 10;
   private static final int EQUIPPED_BAR_H = 13;
   private static final int FOOTER_PCB_H = 15;
   private static final int CYAN_BORDER = 2943221;
   private static final int CYAN_TITLE = 5041151;
   private static final int CYAN_STAT = 4581109;
   private static final int CYAN_KEY = 3730687;
   private static final int AMBER_TIER = 15568420;
   private static final int AMBER_CAP = 16102440;
   private static final int AMBER_NUM = 15898926;
   private static final int RED_CATEGORY = 15747144;
   private static final int RED_RIPPER_BORDER = 14633016;
   private static final int ORANGE_RIPPER_TEXT = 15885892;
   private static final int WHITE_BODY = 15528694;
   private static final int RED_WARNING = 16735846;
   private static final int DIVIDER_ARGB = 877554298;
   private static final Pattern TOKEN_PATTERN = Pattern.compile(
      "(\\[[^\\]]+\\])|([+\\-×<≤≥]?\\d+(?:[.,–\\-/]\\d+)*(?:%|с|м|x|f|\\s*HP|\\s*RAM|\\s*ед\\.)?)", 66
   );

   private static final ThreadLocal<ItemStack> EXTERNAL_TOOLTIP_STACK = new ThreadLocal<>();

   private CyberwareTooltipCard() {
   }

   /**
    * Captures the stack while NeoForge/third-party tooltip hooks gather tooltip lines (for example
    * JEI), so {@code GuiGraphics.renderTooltipInternal} can draw the holographic card instead of
    * the legacy item tooltip list.
    */
   public static void captureExternalTooltipStack(ItemStack stack) {
      if (stack != null && !stack.isEmpty() && ImplantSlot.isAnyImplant(stack)) {
         EXTERNAL_TOOLTIP_STACK.set(stack);
      } else {
         EXTERNAL_TOOLTIP_STACK.remove();
      }
   }

   public static ItemStack takeExternalTooltipStack() {
      ItemStack stack = EXTERNAL_TOOLTIP_STACK.get();
      EXTERNAL_TOOLTIP_STACK.remove();
      return stack;
   }

   public static void schedule(GuiGraphicsExtractor g, ItemStack stack, boolean equipped, int mouseX, int mouseY) {
      if (g instanceof CyberwareDeferredTooltip holder) {
         holder.sandevistan$setCyberwareTooltip(stack, equipped, mouseX, mouseY);
      } else {
         render(g, Minecraft.getInstance().font, stack, equipped, mouseX, mouseY);
      }
   }

   public static void render(GuiGraphicsExtractor g, Font font, ItemStack stack, boolean equipped, int mouseX, int mouseY) {
      if (stack != null && !stack.isEmpty() && ImplantSlot.isAnyImplant(stack)) {
         // 1.21.1 container items are drawn at z=150 while raw fills sit at z=0; vanilla tooltips
         // push the pose to z=400. This card bypasses that path, so raise it above item icons or
         // the grid icons render over the card's text.
         g.pose().raw().pushPose();
         g.pose().raw().translate(0.0F, 0.0F, 500.0F);
         try {
         Player player = Minecraft.getInstance().player;
         boolean capri = CyberwareUpgradeHelper.isCapri(stack);
         boolean iconic = CyberwareUpgradeHelper.isIconic(stack);
         CyberwareTier tier = CyberwareUpgradeHelper.getTier(stack);
         CyberwareUpgradeData upgradeData = CyberwareUpgradeHelper.getData(stack);
         CyberwareAttunement attunement = CyberwareAttunement.of(stack);
         boolean showRipperNotice = CyberwareUpgradeHelper.canUpgrade(stack);
         float titleScale = 0.82F;
         String rawTitle = stack.getHoverName().getString().toUpperCase(Locale.ROOT);
         List<FormattedCharSequence> titleLines = font.split(
            Component.literal(rawTitle).setStyle(Style.EMPTY.withColor(5041151)), Math.round(180.0F / titleScale)
         );
         String tierLine = capri ? "УРОВЕНЬ 5++ / КУЛЬТОВОЕ" : (iconic ? tier.ruLabel + " / КУЛЬТОВОЕ" : tier.ruLabel);
         String categoryLine = slotCategoryLabel(stack);
         int rawCap = CyberwareCapacity.weightOf(stack);
         int effCap = player != null ? CyberwareCapacity.weightOf(player, stack) : rawCap;
         String capStr = String.valueOf(effCap);
         float descScale = 0.66F;
         int descWrapW = Math.round(180.0F / descScale);
         List<FormattedCharSequence> descWrapped = new ArrayList<>();

         for (CyberwareTooltipCard.DescParagraph p : collectDescriptionParagraphs(stack)) {
            MutableComponent highlighted = highlightCyberText(p.text(), p.warning() ? 16735846 : 15528694);
            descWrapped.addAll(font.split(highlighted, descWrapW));
         }

         float attDescScale = 0.64F;
         List<FormattedCharSequence> attDescLines = attunement != null
            ? font.split(highlightCyberText(attunement.descRu, 15528694), Math.round(180.0F / attDescScale))
            : List.of();
         float statScale = 0.68F;
         int statWrapW = Math.round(172.0F / statScale);
         List<CyberwareTooltipCard.StatBlock> bonusStats = collectBonusStats(font, upgradeData, statWrapW);
         int bodyH = 8;
         bodyH += titleLines.size() * 9 + 3;
         bodyH += 8;
         bodyH += 9;
         bodyH += 5;
         bodyH += 19;
         bodyH += 5;
         if (!descWrapped.isEmpty()) {
            bodyH += descWrapped.size() * 8 + 2;
            if (attunement != null || !bonusStats.isEmpty() || showRipperNotice) {
               bodyH += 5;
            }
         }

         if (attunement != null) {
            bodyH += 13;
            bodyH += attDescLines.size() * 8 + 1;
            bodyH += 9;
            if (!bonusStats.isEmpty() || showRipperNotice) {
               bodyH += 5;
            }
         }

         if (!bonusStats.isEmpty()) {
            for (CyberwareTooltipCard.StatBlock sb : bonusStats) {
               bodyH += sb.lines().size() * 8 + 2;
            }

            bodyH += 2;
         }

         if (showRipperNotice) {
            bodyH += 28;
         }

         bodyH += 15;
         int topBarH = equipped ? 13 : 0;
         int totalH = topBarH + bodyH;
         int guiW = g.guiWidth();
         int guiH = g.guiHeight();
         float fitScale = totalH > guiH - 8 ? Math.max(0.62F, (float)(guiH - 8) / totalH) : 1.0F;
         int scaledW = Math.round(198.0F * fitScale);
         int scaledH = Math.round(totalH * fitScale);
         int drawX = mouseX + 12;
         if (drawX + scaledW > guiW - 4) {
            drawX = mouseX - scaledW - 12;
         }

         drawX = Mth.clamp(drawX, 4, Math.max(4, guiW - scaledW - 4));
         int drawY = mouseY - 10;
         drawY = Mth.clamp(drawY, 4, Math.max(4, guiH - scaledH - 4));
         g.pose().pushMatrix();
         g.pose().translate(drawX, drawY);
         if (fitScale < 0.999F) {
            g.pose().scale(fitScale, fitScale);
         }

         int x0 = 0;
         int y0 = 0;
         int x1 = 198;
         int bodyY0 = y0 + topBarH;
         int bodyY1 = y0 + totalH;
         if (equipped) {
            drawEquippedHeader(g, font, x0, y0, x1, bodyY0);
         }

         drawCardFrameAndPcbFooter(g, x0, bodyY0, x1, bodyY1);
         int cy = bodyY0 + 8;
         int lx = x0 + 9;

         for (FormattedCharSequence line : titleLines) {
            drawScaledSeqBold(g, font, line, lx, cy, titleScale);
            cy += 9;
         }

         cy += 3;
         drawScaledText(g, font, tierLine, lx, cy, 15568420, 0.7F, true);
         cy += 8;
         drawScaledText(g, font, categoryLine, lx, cy, 15747144, 0.7F, false);
         cy += 9;
         drawDivider(g, lx, x1 - 9, cy + 2);
         cy += 5;
         float capScale = 1.44F;
         drawScaledText(g, font, capStr, lx, cy + 2, 16102440, capScale, true);
         int capTextW = Math.round(font.width(capStr) * capScale);
         drawHexBodyIcon(g, lx + capTextW + 5, cy + 1, -18392, 654293032);
         if (!capri) {
            int powerPct = Math.round(CyberwareUpgradeHelper.statMultiplier(stack) * 100.0F);
            String meta = effCap != rawCap
               ? String.format(Locale.ROOT, "Хром %d%% (баз. %d)", powerPct, rawCap)
               : String.format(Locale.ROOT, "Эффективность: %d%%", powerPct);
            int mw = Math.round(font.width(meta) * 0.56F);
            drawScaledText(g, font, meta, x1 - 9 - mw, cy + 6, 9218744, 0.56F, false);
         }

         cy += 19;
         drawDivider(g, lx, x1 - 9, cy + 2);
         cy += 5;
         if (!descWrapped.isEmpty()) {
            for (FormattedCharSequence line : descWrapped) {
               drawScaledSeq(g, font, line, lx, cy, descScale);
               cy += 8;
            }

            cy += 2;
            if (attunement != null || !bonusStats.isEmpty() || showRipperNotice) {
               drawDivider(g, lx, x1 - 9, cy + 2);
               cy += 5;
            }
         }

         if (attunement != null) {
            drawAttributeHexIcon(g, lx, cy, attunement.branch, 5041151);
            drawScaledText(g, font, attunement.titleRu, lx + 15, cy + 2, 5041151, 0.72F, false);
            cy += 13;

            for (FormattedCharSequence line : attDescLines) {
               drawScaledSeq(g, font, line, lx, cy, attDescScale);
               cy += 8;
            }

            cy++;
            String curPrefix = "Текущий показатель: ";
            drawScaledText(g, font, curPrefix, lx, cy, 15528694, 0.66F, false);
            int prefW = Math.round(font.width(curPrefix) * 0.66F);
            drawScaledText(g, font, attunement.formattedCurrentBonus(player), lx + prefW, cy, 15898926, 0.66F, true);
            cy += 9;
            if (!bonusStats.isEmpty() || showRipperNotice) {
               drawDivider(g, lx, x1 - 9, cy + 2);
               cy += 5;
            }
         }

         if (!bonusStats.isEmpty()) {
            for (CyberwareTooltipCard.StatBlock sb : bonusStats) {
               List<FormattedCharSequence> lines = sb.lines();

               for (int i = 0; i < lines.size(); i++) {
                  int indent = i == 0 ? 0 : 12;
                  drawScaledSeq(g, font, lines.get(i), lx + indent, cy, statScale);
                  cy += 8;
               }

               cy += 2;
            }

            cy += 2;
         }

         if (showRipperNotice) {
            cy += 3;
            drawRipperdocNoticeBox(g, font, lx, cy, 180, 24);
         }

         g.pose().popMatrix();
         } finally {
            g.pose().raw().popPose();
         }
      }
   }

   private static void drawEquippedHeader(GuiGraphicsExtractor g, Font font, int x0, int y0, int x1, int y1) {
      g.fillGradient(x0, y0, x1, y1, -266842022, -334415294);
      int border = -13833995;
      g.fill(x0, y0, x1, y0 + 1, border);
      g.fill(x0, y0, x0 + 1, y1, border);
      g.fill(x1 - 1, y0, x1, y1, border);
      g.fill(x0, y1 - 1, x1, y1, border);
      String label = "ИСПОЛЬЗУЕТСЯ";
      float sc = 0.68F;
      int tw = Math.round(font.width(label) * sc);
      drawScaledText(g, font, label, x0 + (x1 - x0 - tw) / 2, y0 + 3, 9238271, sc, false);
   }

   private static void drawCardFrameAndPcbFooter(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1) {
      HoloUi.glow(g, x0, y0, x1, y1 - 10, 2943221, 0.14F, 3);
      g.fillGradient(x0, y0, x1, y1 - 10, -184087790, -167178473);

      for (int i = 0; i < 10; i++) {
         int ry = y1 - 10 + i;
         int rx1 = x1 - i;
         g.fill(x0, ry, rx1, ry + 1, -150335463);
      }

      drawPcbFooter(g, x0 + 1, y1 - 15 - 2, x1 - 1, y1 - 1);

      for (int sy = y0 + 6; sy < y1 - 10; sy += 6) {
         g.fill(x0 + 2, sy, x1 - 2, sy + 1, 103606517);
      }

      int border = -13833995;
      g.fill(x0, y0, x1, y0 + 1, border);
      g.fill(x0, y0, x0 + 1, y1, border);
      g.fill(x1 - 1, y0, x1, y1 - 10, border);
      g.fill(x0, y1 - 1, x1 - 10, y1, border);
      int tabCyan = -12848897;

      for (int i = 0; i < 10; i++) {
         int px = x1 - 1 - i;
         int py = y1 - 10 + i;
         g.fill(px - 2, py, px + 1, py + 1, tabCyan);
      }
   }

   private static void drawPcbFooter(GuiGraphicsExtractor g, int x0, int fy0, int x1, int y1) {
      for (int dy = 0; dy < y1 - fy0; dy++) {
         int py = fy0 + dy;
         int maxRx = py >= y1 - 10 + 1 ? x1 - (py - (y1 - 10 + 1)) : x1;
         int glowStart = Math.max(x0, x1 - 54 + (y1 - py) * 2);
         if (glowStart < maxRx) {
            float t = (float)(dy + 1) / (y1 - fy0);
            int alpha = Math.round(42.0F * t);
            g.fill(glowStart, py, maxRx, py + 1, alpha << 24 | 12118564);
         }
      }

      int traceDim = 1153997342;
      int traceBright = 1994700842;
      int padGold = -1695166654;
      int[] xs = new int[]{10, 16, 24, 30, 42, 50, 58, 70, 78, 88, 96, 108, 116, 126, 134, 146, 154, 162, 170, 178, 184};

      for (int idx = 0; idx < xs.length; idx++) {
         int tx = x0 + xs[idx];
         int maxY = tx >= x1 - 10 ? y1 - 1 - (tx - (x1 - 10)) : y1;
         if (maxY > fy0 + 3) {
            int topY = fy0 + 2 + idx * 5 % 8;
            if (topY < maxY) {
               int col = idx % 3 == 0 ? traceBright : traceDim;
               g.fill(tx, topY, tx + 1, maxY, col);
               int jog = idx % 2 == 0 ? 4 : -4;
               int jx0 = Math.max(x0 + 2, Math.min(tx, tx + jog));
               int jx1 = Math.min(x1 - 10 - 2, Math.max(tx + 1, tx + jog + 1));
               if (jx1 > jx0 && topY < y1 - 3) {
                  g.fill(jx0, topY, jx1, topY + 1, col);
                  int padX = jog > 0 ? jx1 - 1 : jx0;
                  g.fill(padX, topY - 1, padX + 2, topY + 1, padGold);
               }
            }
         }
      }

      int chipX = x0 + 6;
      int chipY = y1 - 9;
      g.fill(chipX, chipY, chipX + 12, chipY + 1, traceBright);
      g.fill(chipX, chipY + 6, chipX + 12, chipY + 7, traceBright);
      g.fill(chipX, chipY, chipX + 1, chipY + 7, traceBright);
      g.fill(chipX + 11, chipY, chipX + 12, chipY + 7, traceBright);
      g.fill(chipX + 3, chipY + 2, chipX + 9, chipY + 5, traceDim);
   }

   private static void drawRipperdocNoticeBox(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h) {
      int cut = 4;
      int x1 = x + w;
      int y1 = y + h;
      g.fill(x, y, x1, y1 - cut, -1171781107);

      for (int i = 0; i < cut; i++) {
         g.fill(x, y1 - cut + i, x1 - i, y1 - cut + i + 1, -1171781107);
      }

      for (int sx = x + 4; sx < x1 - 6; sx += 8) {
         g.fill(sx, y + h - 3, sx + 3, y + h - 2, 520048696);
      }

      int border = -421574600;
      g.fill(x, y, x1, y + 1, border);
      g.fill(x, y, x + 1, y1, border);
      g.fill(x1 - 1, y, x1, y1 - cut, border);
      g.fill(x, y1 - 1, x1 - cut, y1, border);

      for (int i = 0; i < cut; i++) {
         g.fill(x1 - 1 - i, y1 - cut + i, x1 - i, y1 - cut + i + 1, border);
      }

      drawHexBodyIcon(g, x + 6, y + 5, -895934, 619861058);
      drawScaledText(g, font, "Посетите рипера, чтобы улучшить", x + 24, y + 5, 15885892, 0.65F, true);
      drawScaledText(g, font, "импланты.", x + 24, y + 14, 15885892, 0.65F, true);
   }

   private static void drawHexBodyIcon(GuiGraphicsExtractor g, int x, int y, int strokeArgb, int fillArgb) {
      g.fill(x + 5, y + 1, x + 8, y + 2, fillArgb);
      g.fill(x + 3, y + 2, x + 10, y + 3, fillArgb);
      g.fill(x + 1, y + 3, x + 12, y + 11, fillArgb);
      g.fill(x + 3, y + 11, x + 10, y + 12, fillArgb);
      g.fill(x + 5, y + 12, x + 8, y + 13, fillArgb);
      g.fill(x + 5, y, x + 8, y + 1, strokeArgb);
      g.fill(x + 3, y + 1, x + 5, y + 2, strokeArgb);
      g.fill(x + 8, y + 1, x + 10, y + 2, strokeArgb);
      g.fill(x + 1, y + 2, x + 3, y + 3, strokeArgb);
      g.fill(x + 10, y + 2, x + 12, y + 3, strokeArgb);
      g.fill(x, y + 3, x + 1, y + 11, strokeArgb);
      g.fill(x + 12, y + 3, x + 13, y + 11, strokeArgb);
      g.fill(x + 1, y + 11, x + 3, y + 12, strokeArgb);
      g.fill(x + 10, y + 11, x + 12, y + 12, strokeArgb);
      g.fill(x + 3, y + 12, x + 5, y + 13, strokeArgb);
      g.fill(x + 8, y + 12, x + 10, y + 13, strokeArgb);
      g.fill(x + 5, y + 13, x + 8, y + 14, strokeArgb);
      g.fill(x + 6, y + 2, x + 7, y + 4, strokeArgb);
      g.fill(x + 4, y + 5, x + 9, y + 6, strokeArgb);
      g.fill(x + 3, y + 6, x + 4, y + 9, strokeArgb);
      g.fill(x + 9, y + 6, x + 10, y + 9, strokeArgb);
      g.fill(x + 5, y + 6, x + 8, y + 9, strokeArgb);
      g.fill(x + 5, y + 9, x + 6, y + 12, strokeArgb);
      g.fill(x + 7, y + 9, x + 8, y + 12, strokeArgb);
   }

   private static void drawAttributeHexIcon(GuiGraphicsExtractor g, int x, int y, PerkBranch branch, int rgb) {
      int col = 0xFF000000 | rgb;
      int dim = 805306368 | rgb;
      g.fill(x + 2, y + 2, x + 9, y + 10, dim);
      g.fill(x + 4, y, x + 7, y + 1, col);
      g.fill(x + 2, y + 1, x + 4, y + 2, col);
      g.fill(x, y + 3, x + 1, y + 9, col);
      g.fill(x + 2, y + 10, x + 4, y + 11, col);
      g.fill(x + 4, y + 11, x + 7, y + 12, col);
      g.fill(x + 8, y + 1, x + 10, y + 3, col);
      g.fill(x + 10, y + 5, x + 11, y + 7, col);
      g.fill(x + 8, y + 9, x + 10, y + 11, col);
      switch (branch) {
         case BODY:
            g.fill(x + 3, y + 4, x + 8, y + 7, col);
            g.fill(x + 4, y + 7, x + 7, y + 9, col);
            break;
         case REFLEX:
            g.fill(x + 6, y + 2, x + 8, y + 4, col);
            g.fill(x + 4, y + 4, x + 8, y + 6, col);
            g.fill(x + 5, y + 6, x + 7, y + 8, col);
            g.fill(x + 4, y + 8, x + 6, y + 10, col);
            break;
         case TECH:
            g.fill(x + 4, y + 4, x + 7, y + 8, col);
            g.fill(x + 5, y + 2, x + 6, y + 10, col);
            g.fill(x + 2, y + 5, x + 9, y + 7, col);
            break;
         case INTELLIGENCE:
            g.fill(x + 5, y + 3, x + 7, y + 5, col);
            g.fill(x + 3, y + 7, x + 5, y + 9, col);
            g.fill(x + 7, y + 7, x + 9, y + 9, col);
            g.fill(x + 5, y + 5, x + 6, y + 8, col);
            break;
         case COOL:
            g.fill(x + 5, y + 2, x + 6, y + 10, col);
            g.fill(x + 2, y + 5, x + 9, y + 6, col);
            g.fill(x + 4, y + 4, x + 7, y + 7, col);
      }
   }

   private static void drawDivider(GuiGraphicsExtractor g, int x0, int x1, int y) {
      g.fill(x0, y, x1, y + 1, 877554298);
   }

   private static String slotCategoryLabel(ItemStack stack) {
      if (stack.is(ImplantSlot.IMPLANTS)) {
         return "Киберимпланты — Операционная система";
      } else if (stack.is(ImplantSlot.HEAD_IMPLANTS)) {
         return "Киберимпланты — Оптика";
      } else if (stack.is(ImplantSlot.ARMS_IMPLANTS)) {
         return "Киберимпланты — Руки";
      } else if (stack.is(ImplantSlot.SKIN_IMPLANTS)) {
         return "Киберимпланты — Кожа";
      } else {
         return stack.is(ImplantSlot.LEGS_IMPLANTS) ? "Киберимпланты — Ноги" : "Киберимпланты";
      }
   }

   private static List<CyberwareTooltipCard.DescParagraph> collectDescriptionParagraphs(ItemStack stack) {
      List<CyberwareTooltipCard.DescParagraph> out = new ArrayList<>();
      float mult = CyberwareUpgradeHelper.statMultiplier(stack);
      if (stack.is(ModItems.SANDEVISTAN_DAVID)) {
         out.add(new CyberwareTooltipCard.DescParagraph(Component.translatable("item.sandevistan.sandevistan_david.desc").getString(), false));
         out.add(new CyberwareTooltipCard.DescParagraph(Component.translatable("item.sandevistan.sandevistan_david.stats").getString(), false));
         out.add(new CyberwareTooltipCard.DescParagraph(Component.translatable("item.sandevistan.sandevistan_david.warning").getString(), true));
         return out;
      }

      if (stack.is(ModItems.SANDEVISTAN)) {
         int durSec = Math.max(4, Math.round(10.0F * mult));
         out.add(new CyberwareTooltipCard.DescParagraph(Component.translatable("item.sandevistan.sandevistan.desc").getString(), false));
         out.add(new CyberwareTooltipCard.DescParagraph("[Зажать V] " + durSec + "с слоумо, +50% бег, +100% скорость атаки • КД 5с", false));
         return out;
      }

      CyberdeckTier deck = CyberdeckTier.fromStack(stack);
      if (deck != null) {
         String prefix = "item.sandevistan." + deck.itemId;
         out.add(new CyberwareTooltipCard.DescParagraph(Component.translatable(prefix + ".desc").getString(), false));
         out.add(new CyberwareTooltipCard.DescParagraph(Component.translatable(prefix + ".stats").getString(), false));
         if (deck == CyberdeckTier.CAPRI) {
            out.add(new CyberwareTooltipCard.DescParagraph(Component.translatable("item.sandevistan.cyberdeck_capri.passive").getString(), false));
         }

         out.add(new CyberwareTooltipCard.DescParagraph(Component.translatable("item.sandevistan.cyberdeck.controls").getString(), false));
         return out;
      } else {
         KiroshiType kiroshi = KiroshiType.fromStack(stack);
         if (kiroshi != null) {
            String prefix = "item.sandevistan." + kiroshi.itemId;
            out.add(new CyberwareTooltipCard.DescParagraph(Component.translatable(prefix + ".desc").getString(), false));
            out.add(new CyberwareTooltipCard.DescParagraph(Component.translatable(prefix + ".stats").getString(), false));
            out.add(new CyberwareTooltipCard.DescParagraph(Component.translatable("item.sandevistan.kiroshi.controls").getString(), false));
            return out;
         }

         MantisVariant mantis = MantisVariant.fromStack(stack);
         if (mantis != null) {
            String prefix = "item.sandevistan." + mantis.itemId;
            out.add(new CyberwareTooltipCard.DescParagraph(Component.translatable(prefix + ".desc").getString(), false));
            out.add(new CyberwareTooltipCard.DescParagraph(Component.translatable(prefix + ".stats").getString(), false));
            out.add(new CyberwareTooltipCard.DescParagraph(Component.translatable("item.sandevistan.mantis_blades.controls").getString(), false));
            return out;
         }

         GorillaVariant gorilla = GorillaVariant.fromStack(stack);
         if (gorilla != null) {
            String prefix = "item.sandevistan." + gorilla.itemId;
            out.add(new CyberwareTooltipCard.DescParagraph(Component.translatable(prefix + ".desc").getString(), false));
            out.add(new CyberwareTooltipCard.DescParagraph(Component.translatable(prefix + ".stats").getString(), false));
            out.add(new CyberwareTooltipCard.DescParagraph(Component.translatable("item.sandevistan.gorilla_arms.controls").getString(), false));
            return out;
         }

         MonowireVariant wire = MonowireVariant.fromStack(stack);
         if (wire != null) {
            String prefix = "item.sandevistan." + wire.itemId;
            out.add(new CyberwareTooltipCard.DescParagraph(Component.translatable(prefix + ".desc").getString(), false));
            out.add(new CyberwareTooltipCard.DescParagraph(Component.translatable(prefix + ".stats").getString(), false));
            out.add(new CyberwareTooltipCard.DescParagraph(Component.translatable("item.sandevistan.monowire.controls").getString(), false));
            return out;
         }

         PlsVariant pls = PlsVariant.fromStack(stack);
         if (pls != null) {
            out.add(
               new CyberwareTooltipCard.DescParagraph(
                  String.format(
                     Locale.ROOT,
                     "Мощность взрыва: %.1f (усил. %.1f) • Перезарядка: %.1fс",
                     pls.baseExplosionPower * mult,
                     pls.chargedExplosionPower * mult,
                     pls.baseCooldownTicks / 20.0F
                  ),
                  false
               )
            );

            String effectLine = switch (pls) {
               case PHYSICAL -> "Разрушает блоки • Сильный нокбэк; усиленный: -40% брони и кровотечение.";
               case THERMAL -> "Разрушает и поджигает блоки • Поджог врагов на 5с.";
               case ELECTRIC -> "Разрушает блоки • ×1.5 урона по големам и мехам • ЭМИ-оглушение.";
               case MAINE -> "Культовый гранатомёт Мейна (мощнее TNT) • Накапливает киберпсихоз при усиленном залпе!";
            };
            out.add(new CyberwareTooltipCard.DescParagraph(effectLine, pls == PlsVariant.MAINE));
            out.add(new CyberwareTooltipCard.DescParagraph("[C] Открыть/закрыть • [ПКМ / X] Выстрел (удержать — усиленный)", false));
            return out;
         } else {
            SkinImplantType skin = SkinImplantType.fromStack(stack);
            if (skin != null) {
               String prefix = "item.sandevistan." + skin.itemId;
               out.add(new CyberwareTooltipCard.DescParagraph(Component.translatable(prefix + ".desc").getString(), false));
               out.add(new CyberwareTooltipCard.DescParagraph(Component.translatable(prefix + ".stats").getString(), false));
               return out;
            } else if (stack.is(ModItems.FORTIFIED_ANKLES)) {
               int armor = Math.max(1, Math.round(3.0F * mult));
               out.add(new CyberwareTooltipCard.DescParagraph("Усиленные сервоприводы голеностопа с гидравлической амортизацией.", false));
               out.add(new CyberwareTooltipCard.DescParagraph("Увеличивает показатель брони на +" + armor + " и снижает урон от падения на 50%.", false));
               out.add(new CyberwareTooltipCard.DescParagraph("[Зажать Пробел] Заряженный высокий прыжок", false));
               return out;
            } else if (stack.is(ModItems.LEEROY_LIGAMENT_SYSTEM)) {
               int spdPct = Math.max(10, Math.round(25.0F * mult));
               out.add(new CyberwareTooltipCard.DescParagraph("Синтетические сухожилия скоростного маневрирования и тактического рывка.", false));
               out.add(new CyberwareTooltipCard.DescParagraph("Увеличивает базовую скорость бега на +" + spdPct + "%.", false));
               out.add(new CyberwareTooltipCard.DescParagraph("[Двойное нажатие W / Бинды] Мгновенный рывок в сторону движения", false));
               return out;
            } else {
               return out;
            }
         }
      }
   }

   private static List<CyberwareTooltipCard.StatBlock> collectBonusStats(Font font, CyberwareUpgradeData data, int wrapW) {
      List<CyberwareTooltipCard.StatBlock> out = new ArrayList<>();
      if (data == null) {
         return out;
      }

      if (data.bonusHealth() > 0.05F) {
         out.add(makeStatBlock(font, String.format(Locale.ROOT, "+%.1f Здоровье", data.bonusHealth()), wrapW));
      }

      if (data.bonusBlastRes() > 0.05F) {
         out.add(makeStatBlock(font, String.format(Locale.ROOT, "+%.1f%% Сопротивление урону от взрывов", data.bonusBlastRes()), wrapW));
      }

      if (data.bonusMeleeDmg() > 0.05F) {
         out.add(makeStatBlock(font, String.format(Locale.ROOT, "+%.1f%% Урон в ближнем бою", data.bonusMeleeDmg()), wrapW));
      }

      if (data.bonusMeleeRes() > 0.05F) {
         out.add(makeStatBlock(font, String.format(Locale.ROOT, "+%.1f%% Сопротивление урону в ближнем бою", data.bonusMeleeRes()), wrapW));
      }

      return out;
   }

   private static CyberwareTooltipCard.StatBlock makeStatBlock(Font font, String text, int wrapW) {
      Component comp = Component.literal(text).setStyle(Style.EMPTY.withColor(4581109));
      return new CyberwareTooltipCard.StatBlock(font.split(comp, wrapW));
   }

   private static MutableComponent highlightCyberText(String raw, int baseRgb) {
      MutableComponent root = Component.empty();
      Style baseStyle = Style.EMPTY.withColor(baseRgb);
      Style keyStyle = Style.EMPTY.withColor(3730687);
      Style numStyle = Style.EMPTY.withColor(15898926);
      Matcher m = TOKEN_PATTERN.matcher(raw);

      int last;
      for (last = 0; m.find(); last = m.end()) {
         if (m.start() > last) {
            root.append(Component.literal(raw.substring(last, m.start())).setStyle(baseStyle));
         }

         if (m.group(1) != null) {
            root.append(Component.literal(m.group(1)).setStyle(keyStyle));
         } else {
            root.append(Component.literal(m.group(2)).setStyle(numStyle));
         }
      }

      if (last < raw.length()) {
         root.append(Component.literal(raw.substring(last)).setStyle(baseStyle));
      }

      return root;
   }

   private static void drawScaledText(GuiGraphicsExtractor g, Font font, String text, int x, int y, int rgb, float scale, boolean fauxBold) {
      int argb = 0xFF000000 | rgb;
      g.pose().pushMatrix();
      g.pose().translate(x, y);
      g.pose().scale(scale, scale);
      g.text(font, text, 0, 0, argb, false);
      if (fauxBold) {
         g.pose().translate(0.42F, 0.0F);
         g.text(font, text, 0, 0, argb, false);
      }

      g.pose().popMatrix();
   }

   private static void drawScaledSeq(GuiGraphicsExtractor g, Font font, FormattedCharSequence seq, int x, int y, float scale) {
      g.pose().pushMatrix();
      g.pose().translate(x, y);
      g.pose().scale(scale, scale);
      g.text(font, seq, 0, 0, -1, false);
      g.pose().popMatrix();
   }

   private static void drawScaledSeqBold(GuiGraphicsExtractor g, Font font, FormattedCharSequence seq, int x, int y, float scale) {
      g.pose().pushMatrix();
      g.pose().translate(x, y);
      g.pose().scale(scale, scale);
      g.text(font, seq, 0, 0, -1, false);
      g.pose().translate(0.48F, 0.0F);
      g.text(font, seq, 0, 0, -1, false);
      g.pose().popMatrix();
   }

   private record DescParagraph(String text, boolean warning) {
   }

   private record StatBlock(List<FormattedCharSequence> lines) {
   }
}
