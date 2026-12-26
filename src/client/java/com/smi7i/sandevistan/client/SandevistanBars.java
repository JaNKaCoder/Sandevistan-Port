package com.smi7i.sandevistan.client;

import com.smi7i.sandevistan.CyberdeckServer;
import com.smi7i.sandevistan.CyberdeckTier;
import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.PerkManager;
import com.smi7i.sandevistan.QuickhackType;
import com.smi7i.sandevistan.SandevistanManager;
import com.smi7i.sandevistan.client.mech.MechShowdownClient;
import java.util.Locale;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

public class SandevistanBars {
   private static final int MARGIN_X = 8;
   private static final int MARGIN_BOTTOM = 10;
   private static final int BAR_WIDTH = 100;
   private static final int BAR_HEIGHT = 5;
   private static final int GREEN = 3800938;
   private static final int GREEN_DARK = 1411637;
   private static final int RED = 16724032;
   private static final int RED_DARK = 9048096;
   private static final int PANEL_COLOR = 2810048;

   public static void init() {
      HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, ResourceLocation.fromNamespaceAndPath("sandevistan", "bars"), SandevistanBars::render);
   }

   public static int getPanelRightEdgeX(Minecraft mc) {
      if (mc.player == null) {
         return 8;
      }

      ItemStack back = (ItemStack)mc.player.getAttachedOrCreate(ModAttachments.IMPLANT);
      boolean hasSandevistan = SandevistanManager.isAnySandevistan(back);
      CyberdeckTier deck = CyberdeckTier.fromStack(back);
      boolean psychosis = ClientSandevistanState.psychosis();
      if (!hasSandevistan && deck == null && !psychosis && !ClientSandevistanState.active) {
         return 8;
      }

      Font font = mc.font;
      String defrag = defragLine();
      int immuno = ModAttachments.immunoblockerTicks(mc.player);
      int contentW = Math.max(100, Math.max(font.width("SANDEVISTAN // COOLING"), font.width("!! КИБЕРПСИХОЗ !!")));
      if (deck != null) {
         contentW = Math.max(contentW, font.width(deck.hudName));
         contentW = Math.max(contentW, deck.maxRam * 9 + 6);
      }

      if (defrag != null) {
         contentW = Math.max(contentW, font.width(defrag));
      }

      if (immuno > 0) {
         contentW = Math.max(contentW, font.width("БЛОКАТОР: 60с (-50%)"));
      }

      return 8 + contentW + 12;
   }

   public static int[] getPanelBounds(Minecraft mc) {
      if (mc != null && mc.player != null) {
         ItemStack back = (ItemStack)mc.player.getAttachedOrCreate(ModAttachments.IMPLANT);
         boolean hasSandevistan = SandevistanManager.isAnySandevistan(back);
         CyberdeckTier deck = CyberdeckTier.fromStack(back);
         boolean psychosis = ClientSandevistanState.psychosis();
         if (!hasSandevistan && deck == null && !psychosis && !ClientSandevistanState.active) {
            return null;
         }

         Font font = mc.font;
         int h = mc.getWindow().getGuiScaledHeight();
         boolean showDeck = deck != null && !ClientSandevistanState.active;
         String defrag = defragLine();
         int immunoTicks = ModAttachments.immunoblockerTicks(mc.player);
         String immunoLine = immunoTicks > 0 ? "БЛОКАТОР: " + (immunoTicks + 19) / 20 + "с (-50%)" : null;
         int extra = (defrag != null ? 11 : 0) + (immunoLine != null ? 10 : 0);
         int psyY = h - 10 - 5 - extra;
         int topBlockY = showDeck ? psyY - 5 - 27 : psyY - 5 - 16;
         int contentW = Math.max(100, Math.max(font.width("SANDEVISTAN // COOLING"), font.width("!! КИБЕРПСИХОЗ !!")));
         if (showDeck) {
            contentW = Math.max(contentW, font.width(deck.hudName));
            contentW = Math.max(contentW, deck.maxRam * 9 + 6);
         }

         if (defrag != null) {
            contentW = Math.max(contentW, font.width(defrag));
         }

         if (immunoLine != null) {
            contentW = Math.max(contentW, font.width(immunoLine));
         }

         return new int[]{2, topBlockY - 15, 8 + contentW + 6, psyY + 5 + 6 + extra};
      } else {
         return null;
      }
   }

   private static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
      if (!MechShowdownClient.hideHud()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null) {
            ItemStack back = (ItemStack)mc.player.getAttachedOrCreate(ModAttachments.IMPLANT);
            boolean hasSandevistan = SandevistanManager.isAnySandevistan(back);
            boolean isDavid = SandevistanManager.isDavidSandevistan(back);
            CyberdeckTier deck = CyberdeckTier.fromStack(back);
            boolean psychosis = ClientSandevistanState.psychosis();
            if (hasSandevistan || deck != null || psychosis || ClientSandevistanState.active) {
               float partial = deltaTracker.getGameTimeDeltaPartialTick(true);
               float glitch = SandevistanGlitchHud.strength(partial);
               graphics.pose().pushMatrix();
               if (glitch > 0.02F) {
                  SandevistanHudDistortion.distort(graphics, glitch, 23117);
               }

               try {
                  Font font = mc.font;
                  int h = mc.getWindow().getGuiScaledHeight();
                  long time = System.currentTimeMillis();
                  boolean showDeck = deck != null && !ClientSandevistanState.active;
                  String defrag = defragLine();
                  int immunoTicks = ModAttachments.immunoblockerTicks(mc.player);
                  String immunoLine = immunoTicks > 0 ? "БЛОКАТОР: " + (immunoTicks + 19) / 20 + "с (-50%)" : null;
                  int extra = (defrag != null ? 11 : 0) + (immunoLine != null ? 10 : 0);
                  int psyY = h - 10 - 5 - extra;
                  int topBlockY = showDeck ? psyY - 5 - 27 : psyY - 5 - 16;
                  float alpha = HoloUi.flicker(time, 3);
                  int contentW = Math.max(100, Math.max(font.width("SANDEVISTAN // COOLING"), font.width("!! КИБЕРПСИХОЗ !!")));
                  if (showDeck) {
                     contentW = Math.max(contentW, font.width(deck.hudName));
                     contentW = Math.max(contentW, deck.maxRam * 9 + 6);
                  }

                  if (defrag != null) {
                     contentW = Math.max(contentW, font.width(defrag));
                  }

                  if (immunoLine != null) {
                     contentW = Math.max(contentW, font.width(immunoLine));
                  }

                  boolean davidOverload = ModAttachments.isDavidOverload(mc.player);
                  int panelCol = davidOverload ? 16724032 : (showDeck ? deck.primaryColor : (isDavid ? 16769072 : 2810048));
                  HoloUi.begin(graphics, 8.0F, psyY, -0.06F);

                  try {
                     HoloUi.panel(graphics, 2, topBlockY - 15, 8 + contentW + 6, psyY + 5 + 6 + extra, panelCol, alpha * 0.8F);
                     if (showDeck) {
                        drawCyberdeckRam(graphics, font, 8, topBlockY, contentW, deck, partial, time, alpha);
                     } else {
                        drawSandevistan(graphics, font, 8, topBlockY, isDavid, davidOverload, partial, time, alpha);
                     }

                     drawPsychosis(graphics, font, 8, psyY, time, alpha);
                     int subY = psyY + 5 + 3;
                     if (immunoLine != null) {
                        HoloUi.text(graphics, font, immunoLine, 8, subY, 2943221, alpha * 0.92F);
                        subY += 10;
                     }

                     if (defrag != null) {
                        boolean ready = ClientSandevistanState.defragReady();
                        float blink = ready && time / 400L % 2L == 0L ? 1.0F : 0.75F;
                        HoloUi.text(graphics, font, defrag, 8, subY, ready ? 3800938 : 10139824, alpha * blink);
                     }
                  } finally {
                     graphics.pose().popMatrix();
                  }
               } finally {
                  graphics.pose().popMatrix();
               }
            }
         }
      }
   }

   private static void drawCyberdeckRam(
      GuiGraphicsExtractor g, Font font, int x, int y, int contentW, CyberdeckTier deck, float partial, long time, float alpha
   ) {
      Minecraft mc = Minecraft.getInstance();
      int max = CyberdeckServer.maxRam(mc.player, deck);
      float ram = Mth.clamp(CyberdeckClient.getRam(partial), 0.0F, max);
      int fullCells = Mth.floor(ram + 0.001F);
      float frac = Mth.clamp(ram - fullCells, 0.0F, 1.0F);
      boolean flashRed = CyberdeckClient.isRamFlashing() && time / 75L % 2L == 0L;
      int col = flashRed ? 16724032 : deck.primaryColor;
      int acc = flashRed ? 16744584 : deck.accentColor;
      float regen = deck.ramRegenPerSec * PerkManager.ramRegenMultiplier(mc.player);
      String header = String.format(Locale.ROOT, "RAM %d/%d  +%.2f/с", fullCells, max, regen);
      HoloUi.text(g, font, header, x, y - 11, acc, alpha);
      int gap = 2;
      int cellW = Math.max(5, (contentW - gap * (max - 1)) / max);
      int cellH = 7;

      for (int i = 0; i < max; i++) {
         int cx = x + i * (cellW + gap);
         g.fill(cx, y, cx + cellW, y + cellH, HoloUi.argb(0.45F * alpha, 330254));
         int border = HoloUi.argb((i < fullCells ? 0.9F : 0.35F) * alpha, col);
         g.fill(cx, y, cx + cellW, y + 1, border);
         g.fill(cx, y + cellH - 1, cx + cellW, y + cellH, border);
         g.fill(cx, y, cx + 1, y + cellH, border);
         g.fill(cx + cellW - 1, y, cx + cellW, y + cellH, border);
         if (i < fullCells) {
            HoloUi.glow(g, cx + 1, y + 1, cx + cellW - 1, y + cellH - 1, col, 0.14F * alpha, 2);
            g.fillGradient(cx + 1, y + 1, cx + cellW - 1, y + cellH - 1, HoloUi.argb(0.92F * alpha, acc), HoloUi.argb(0.82F * alpha, col));
         } else if (i == fullCells && frac > 0.04F) {
            int fillH = Math.max(1, Math.round((cellH - 2) * frac));
            g.fill(cx + 1, y + cellH - 1 - fillH, cx + cellW - 1, y + cellH - 1, HoloUi.argb(0.6F * alpha, col));
         }
      }

      QuickhackType sel = CyberdeckClient.getSelectedQuickhack();
      String scriptLine = "▸ " + sel.ruName + " [" + sel.ramCost + " RAM]";
      g.pose().pushMatrix();
      g.pose().translate(x, y + cellH + 3);
      g.pose().scale(0.75F, 0.75F);
      HoloUi.text(g, font, scriptLine, 0, 0, sel.color, 0.92F * alpha);
      g.pose().popMatrix();
   }

   private static String defragLine() {
      if (ClientSandevistanState.streak <= 0 || ClientSandevistanState.psychosis()) {
         return null;
      }

      if (ClientSandevistanState.defragReady()) {
         return "[" + HoloUi.key(SandevistanInputClient.DEFRAG) + "] ОЧИСТИТЬ ПАМЯТЬ";
      }

      int s = (ClientSandevistanState.defragTicks + 19) / 20;
      return String.format("ОЧИСТКА ЧЕРЕЗ %d:%02d", s / 60, s % 60);
   }

   private static void drawSandevistan(
      GuiGraphicsExtractor g, Font font, int x, int y, boolean isDavid, boolean davidOverload, float partial, long time, float alpha
   ) {
      float energy = Mth.clamp(ClientSandevistanState.energyForFrame(partial), 0.0F, 1.0F);
      boolean active = ClientSandevistanState.active;
      boolean charging = ClientSandevistanState.holdTicks > 0;
      boolean recharging = ClientSandevistanState.recharging();
      String label;
      int labelCol;
      if (isDavid) {
         if (davidOverload) {
            label = "!! КРОВОТЕЧЕНИЕ / ПЕРЕГРУЗ !!";
            labelCol = time / 140L % 2L == 0L ? 16724032 : 16769072;
         } else if (active) {
            label = "EDGERUNNER // ON [∞]";
            labelCol = 3800968;
         } else {
            label = recharging ? "EDGERUNNER // SYNC" : "EDGERUNNER // READY";
            labelCol = recharging ? 1411637 : 16769072;
         }
      } else {
         label = active
            ? "SANDEVISTAN " + (int)Math.ceil(energy * 10.0F) + "s"
            : (charging ? "SANDEVISTAN ..." : (recharging ? "SANDEVISTAN // COOLING" : "SANDEVISTAN // READY"));
         labelCol = recharging ? 1411637 : 3800938;
      }

      HoloUi.text(g, font, label, x, y - 10, labelCol, alpha);
      int barMain = davidOverload ? 16724032 : (isDavid ? 3800968 : 3800938);
      int barDark = davidOverload ? 9048096 : (isDavid ? 15255584 : 1411637);
      frame(g, x, y, recharging ? 1411637 : barMain, alpha);
      int fillW = Math.round(98.0F * energy);
      if (fillW > 0) {
         float brightness = 1.0F;
         if (charging) {
            brightness = 0.6F + 0.4F * ClientSandevistanState.chargeProgress();
         }

         if (active && !isDavid && energy < 0.25F || davidOverload) {
            brightness = 0.55F + 0.45F * (0.5F + 0.5F * Mth.sin((float)time / 70.0F));
         }

         int top = scale(recharging ? 1411637 : barMain, brightness);
         int bottom = scale(barDark, brightness);
         HoloUi.glow(g, x + 1, y + 1, x + 1 + fillW, y + 5 - 1, top, 0.22F * alpha, 3);
         g.fillGradient(x + 1, y + 1, x + 1 + fillW, y + 5 - 1, HoloUi.argb(0.85F * alpha, top), HoloUi.argb(0.85F * alpha, bottom));
         g.fill(x + 1, y + 1, x + 1 + fillW, y + 2, 1358954495);
      }
   }

   private static void drawPsychosis(GuiGraphicsExtractor g, Font font, int x, int y, long time, float alpha) {
      boolean psychosis = ClientSandevistanState.psychosis();
      int streak = Math.min(ClientSandevistanState.streak, 3);
      String label = psychosis ? "!! КИБЕРПСИХОЗ !!" : "КИБЕРПСИХОЗ " + streak + "/3";
      int labelColor = psychosis && time / 150L % 2L == 0L ? 16777215 : 16724032;
      HoloUi.text(g, font, label, x, y - 10, labelColor, alpha);
      frame(g, x, y, 16724032, alpha);
      int inner = 98;
      if (psychosis) {
         float left = ClientSandevistanState.psychosisTicks / 300.0F;
         float pulse = 0.65F + 0.35F * (0.5F + 0.5F * Mth.sin((float)time / 90.0F));
         int fillW = Math.round(inner * Mth.clamp(left, 0.0F, 1.0F));
         HoloUi.glow(g, x + 1, y + 1, x + 1 + fillW, y + 5 - 1, 16724032, 0.22F * alpha * pulse, 3);
         g.fillGradient(
            x + 1, y + 1, x + 1 + fillW, y + 5 - 1, HoloUi.argb(0.85F * alpha, scale(16724032, pulse)), HoloUi.argb(0.85F * alpha, scale(9048096, pulse))
         );
      } else {
         int segments = 3;
         int gap = 2;
         int segW = (inner - gap * (segments - 1)) / segments;

         for (int i = 0; i < segments; i++) {
            int sx = x + 1 + i * (segW + gap);
            int color = i < streak ? 16724032 : 3149840;
            int dark = i < streak ? 9048096 : 2099208;
            if (i < streak) {
               HoloUi.glow(g, sx, y + 1, sx + segW, y + 5 - 1, 16724032, 0.22F * alpha, 3);
            }

            g.fillGradient(sx, y + 1, sx + segW, y + 5 - 1, HoloUi.argb(0.85F * alpha, color), HoloUi.argb(0.85F * alpha, dark));
         }
      }
   }

   private static void frame(GuiGraphicsExtractor g, int x, int y, int rgb, float alpha) {
      g.fill(x, y, x + 100, y + 5, HoloUi.argb(0.45F * alpha, 0));
      int border = HoloUi.argb(0.6F * alpha, rgb);
      g.fill(x - 1, y - 1, x + 100 + 1, y, border);
      g.fill(x - 1, y + 5, x + 100 + 1, y + 5 + 1, border);
      g.fill(x - 1, y, x, y + 5, border);
      g.fill(x + 100, y, x + 100 + 1, y + 5, border);
   }

   private static int scale(int rgb, float k) {
      int r = Math.min(255, Math.round((rgb >> 16 & 0xFF) * k));
      int gr = Math.min(255, Math.round((rgb >> 8 & 0xFF) * k));
      int b = Math.min(255, Math.round((rgb & 0xFF) * k));
      return r << 16 | gr << 8 | b;
   }
}
