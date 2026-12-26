package com.smi7i.sandevistan.client;

import com.smi7i.sandevistan.FortifiedAnklesServer;
import com.smi7i.sandevistan.GorillaVariant;
import com.smi7i.sandevistan.LeeroyLigamentServer;
import com.smi7i.sandevistan.MantisBladesServer;
import com.smi7i.sandevistan.MantisVariant;
import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.MonowireServer;
import com.smi7i.sandevistan.MonowireVariant;
import com.smi7i.sandevistan.PlsServer;
import com.smi7i.sandevistan.PlsVariant;
import com.smi7i.sandevistan.client.mech.MechShowdownClient;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

public final class ImplantSlotsHud {
   private static final int TILE_SIZE = 24;
   private static final int TILE_GAP = 6;
   private static final int MARGIN_BOTTOM = 18;

   private ImplantSlotsHud() {
   }

   public static void init() {
      HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, ResourceLocation.fromNamespaceAndPath("sandevistan", "implant_slots"), ImplantSlotsHud::render);
   }

   private static void render(GuiGraphicsExtractor g, DeltaTracker deltaTracker) {
      if (!MechShowdownClient.hideHud()) {
         Minecraft mc = Minecraft.getInstance();
         LocalPlayer player = mc.player;
         if (player != null && mc.gui.screen() == null && !ModAttachments.hasMech(player)) {
            float partial = deltaTracker.getGameTimeDeltaPartialTick(true);
            List<ImplantSlotsHud.SlotEntry> entries = collectEntries(player, partial);
            if (!entries.isEmpty()) {
               float glitch = SandevistanGlitchHud.strength(partial);
               long now = System.currentTimeMillis();
               float alpha = HoloUi.flicker(now, 11);
               int startX = SandevistanBars.getPanelRightEdgeX(mc) + 4;
               int baseY = mc.getWindow().getGuiScaledHeight() - 18 - 24;
               g.pose().pushMatrix();
               if (glitch > 0.02F) {
                  SandevistanHudDistortion.distort(g, glitch, 15393);
               }

               try {
                  HoloUi.begin(g, startX, baseY + 24, -0.06F);

                  try {
                     for (int i = 0; i < entries.size(); i++) {
                        int x = startX + i * 30;
                        drawCyberTile(g, mc.font, x, baseY, entries.get(i), alpha, now);
                     }
                  } finally {
                     g.pose().popMatrix();
                  }
               } finally {
                  g.pose().popMatrix();
               }
            }
         }
      }
   }

   private static List<ImplantSlotsHud.SlotEntry> collectEntries(LocalPlayer player, float partial) {
      List<ImplantSlotsHud.SlotEntry> list = new ArrayList<>(3);
      ItemStack armsStack = (ItemStack)player.getAttachedOrCreate(ModAttachments.ARMS_IMPLANT);
      MantisVariant variant = MantisVariant.fromStack(armsStack);
      GorillaVariant gorilla = GorillaVariant.fromStack(armsStack);
      MonowireVariant monowire = MonowireVariant.fromStack(armsStack);
      if (variant != null) {
         boolean deployed = MantisBladesServer.isDeployed(player);
         boolean cd = MantisBladesClient.isLungeOnCooldown();
         float charge = MantisBladesClient.getLungeCharge(partial);
         float progress = charge > 0.01F ? charge : (cd ? MantisBladesClient.getLungeCooldownProgress() : (deployed ? 1.0F : 0.0F));
         String badge = charge > 0.01F
            ? (MantisBladesClient.hasLockedTarget() ? "!" : "")
            : (cd ? String.valueOf((MantisBladesClient.getLungeCooldownTicks() + 19) / 20) : (deployed ? "ON" : ""));
         String key = charge > 0.01F ? "ПКМ" : HoloUi.key(MantisBladesClient.TOGGLE_KEY);
         int color = charge >= 0.99F ? variant.hudPeakColor : variant.hudColor;
         list.add(new ImplantSlotsHud.SlotEntry(armsStack, color, deployed || charge > 0.01F, cd, progress, badge, key));
      } else if (gorilla != null) {
         int pct = GorillaArmsClient.getChargePercent();
         float ratio = GorillaArmsClient.getChargeRatio(partial);
         boolean full = pct >= 100;
         boolean charging = GorillaArmsClient.isHoldingCharge();
         String badge = full ? "MAX" : (pct > 0 ? pct + "%" : "");
         int color = full ? gorilla.hudPeakColor : gorilla.hudColor;
         list.add(new ImplantSlotsHud.SlotEntry(armsStack, color, full || charging || pct > 0, false, ratio, badge, "ПКМ"));
      } else if (monowire != null) {
         boolean deployed = MonowireServer.isDeployed(player);
         int pct = MonowireClient.getChargePercent();
         float ratio = MonowireClient.getChargeRatio(partial);
         float heavy = MonowireClient.getHeavyCharge(partial);
         float progress = heavy > 0.01F ? heavy : ratio;
         String badge = heavy > 0.01F ? "360" : (pct >= 100 ? "MAX" : pct + "%");
         String key = heavy > 0.01F ? "ПКМ" : HoloUi.key(MantisBladesClient.TOGGLE_KEY);
         int color = pct < 70 && !(heavy >= 0.99F) ? monowire.hudColor : monowire.hudPeakColor;
         list.add(new ImplantSlotsHud.SlotEntry(armsStack, color, deployed || heavy > 0.01F, pct < 22, progress, badge, key));
      } else {
         PlsVariant pls = PlsVariant.fromStack(armsStack);
         if (pls != null) {
            boolean deployed = PlsServer.isDeployed(player);
            float chg = PlsClient.getChargeProgress(partial);
            int c = PlsClient.getCharges();
            int mc = PlsClient.getMaxCharges();
            int cd = PlsClient.getCooldownTicks();
            boolean onCd = c == 0 && cd > 0;
            float progress = chg > 0.01F ? chg : PlsClient.getCooldownProgress();
            String badge = chg > 0.01F
               ? (chg >= 0.99F ? "MAX" : Math.round(chg * 100.0F) + "%")
               : (onCd ? (cd + 19) / 20 + "с" : (mc > 1 ? String.valueOf(c) : (deployed ? "ON" : "")));
            String key = chg > 0.01F ? HoloUi.key(PlsClient.FIRE_KEY) : (deployed ? "ПКМ" : HoloUi.key(MantisBladesClient.TOGGLE_KEY));
            int color = chg >= 0.99F ? pls.glowColor : pls.primaryColor;
            list.add(new ImplantSlotsHud.SlotEntry(armsStack, color, deployed || chg > 0.01F, onCd, progress, badge, key));
         }
      }

      ItemStack legsStack = (ItemStack)player.getAttachedOrCreate(ModAttachments.LEGS_IMPLANT);
      if (LeeroyLigamentServer.hasLeeroyLigament(player)) {
         int charges = LeeroyLigamentClient.getCharges();
         int max = LeeroyLigamentClient.getMaxCharges();
         boolean cd = charges < max;
         float progress = cd ? LeeroyLigamentClient.getRechargeRatio() : 1.0F;
         int col = ClientSandevistanState.active ? 3800938 : 2810048;
         list.add(
            new ImplantSlotsHud.SlotEntry(
               legsStack, col, charges > 0, charges == 0, progress, String.valueOf(charges), HoloUi.key(LeeroyLigamentClient.DASH_KEY)
            )
         );
      } else if (FortifiedAnklesServer.hasFortifiedAnkles(player)) {
         boolean charging = FortifiedAnklesClient.isCharging();
         float progress = charging ? FortifiedAnklesClient.getChargeProgress(partial) : 1.0F;
         int col = charging && progress >= 0.99F ? 3800938 : 2810048;
         list.add(new ImplantSlotsHud.SlotEntry(legsStack, col, charging, false, progress, charging ? Math.round(progress * 100.0F) + "%" : "", "SPC"));
      }

      ItemStack headStack = (ItemStack)player.getAttachedOrCreate(ModAttachments.HEAD_IMPLANT);
      if (KiroshiClient.hasKiroshiEquipped(player)) {
         boolean active = KiroshiClient.isScannerActive();
         boolean cd = KiroshiClient.isScannerOnCooldown();
         int zoomIdx = KiroshiClient.getActiveZoomIndex();
         float progress = active ? KiroshiClient.getScannerDurationProgress() : (cd ? KiroshiClient.getScannerCooldownProgress() : 1.0F);
         String badge = zoomIdx > 0 ? (zoomIdx == 1 ? "2X" : (zoomIdx == 2 ? "4X" : "8X")) : (active ? "SC" : "");
         int col = active ? 3800942 : (cd ? 16729429 : 2810048);
         list.add(new ImplantSlotsHud.SlotEntry(headStack, col, active || zoomIdx > 0, cd, progress, badge, HoloUi.key(KiroshiClient.SCAN_KEY)));
      }

      return list;
   }

   private static void drawCyberTile(GuiGraphicsExtractor g, Font font, int x, int y, ImplantSlotsHud.SlotEntry e, float alpha, long now) {
      int s = 24;
      int x1 = x + s;
      int y1 = y + s;
      int cut = 4;
      int accent = e.accentColor();
      float pulse = e.active() ? 0.78F + 0.22F * Mth.sin((float)now / 220.0F) : 0.65F;
      HoloUi.glow(g, x, y, x1, y1, accent, (e.active() ? 0.16F : 0.08F) * alpha * pulse, 2);
      int tabX0 = x + 5;
      int tabX1 = x1 - 5;
      g.fill(tabX0, y - 2, tabX1, y, HoloUi.argb(0.85F * alpha * pulse, accent));
      int bgCol = HoloUi.argb(0.72F * alpha, e.onCooldown() ? 1706766 : 594456);
      g.fill(x + 1, y + 1, x1 - 1, y1 - cut, bgCol);

      for (int row = 0; row < cut; row++) {
         int rowY = y1 - cut + row;
         int rowX1 = x1 - 1 - row;
         if (rowX1 > x + 1) {
            g.fill(x + 1, rowY, rowX1, rowY + 1, bgCol);
         }
      }

      float prog = Mth.clamp(e.barProgress(), 0.0F, 1.0F);
      if (prog > 0.01F && (e.onCooldown() || e.active() && prog < 0.99F)) {
         int fillH = Math.round((s - 2) * prog);
         int fy0 = y1 - 1 - fillH;
         int fillCol = HoloUi.argb((e.onCooldown() ? 0.22F : 0.26F) * alpha, accent);
         g.fill(x + 1, Math.max(y + 1, fy0), x1 - 1, y1 - cut, fillCol);
      }

      int borderCol = HoloUi.argb((e.active() ? 0.95F : 0.68F) * alpha * pulse, accent);
      g.fill(x, y, x1, y + 1, borderCol);
      g.fill(x, y, x + 1, y1, borderCol);
      g.fill(x1 - 1, y, x1, y1 - cut, borderCol);
      g.fill(x, y1 - 1, x1 - cut, y1, borderCol);

      for (int i = 0; i <= cut; i++) {
         g.fill(x1 - 1 - i, y1 - cut - 1 + i, x1 - i, y1 - cut + i, borderCol);
      }

      g.item(e.icon(), x + (s - 16) / 2, y + (s - 16) / 2);
      int barW = s - cut - 3;
      if (barW > 2) {
         g.fill(x + 2, y1 - 3, x + 2 + barW, y1 - 2, HoloUi.argb(0.35F * alpha, 329738));
         int bw = Math.round(barW * prog);
         if (bw > 0) {
            g.fill(x + 2, y1 - 3, x + 2 + bw, y1 - 2, HoloUi.argb(0.95F * alpha, accent));
         }
      }

      if (e.badgeText() != null && !e.badgeText().isEmpty()) {
         g.pose().pushMatrix();
         g.pose().translate(x + 2.0F, y1 - 9.0F);
         g.pose().scale(0.68F, 0.68F);
         HoloUi.text(g, font, e.badgeText(), 0, 0, e.onCooldown() ? 16746640 : 16777215, 0.95F * alpha);
         g.pose().popMatrix();
      }

      if (e.keyLabel() != null && !e.keyLabel().isEmpty()) {
         String kl = e.keyLabel().length() > 4 ? e.keyLabel().substring(0, 4) : e.keyLabel();
         int kw = font.width(kl);
         float scale = 0.65F;
         float scaledW = kw * scale;
         int kx = Math.round(x + (s - scaledW) * 0.5F);
         int ky = y1 + 3;
         g.fill(kx - 2, ky - 1, Math.round(kx + scaledW + 2.0F), ky + 6, HoloUi.argb(0.55F * alpha, 462868));
         g.fill(kx - 2, ky - 1, Math.round(kx + scaledW + 2.0F), ky, HoloUi.argb(0.55F * alpha, accent));
         g.pose().pushMatrix();
         g.pose().translate(kx, ky);
         g.pose().scale(scale, scale);
         HoloUi.text(g, font, kl, 0, 0, accent, 0.9F * alpha);
         g.pose().popMatrix();
      }
   }

   private record SlotEntry(ItemStack icon, int accentColor, boolean active, boolean onCooldown, float barProgress, String badgeText, String keyLabel) {
   }
}
