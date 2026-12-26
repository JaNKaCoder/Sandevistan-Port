package com.smi7i.sandevistan.client.mech;

import com.smi7i.sandevistan.client.HoloUi;
import com.smi7i.sandevistan.shim.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public class ShowdownDeathScreen extends Screen {
   private static final int RED = 16724040;
   private static final int GREEN = 3800938;
   private final long opened = System.currentTimeMillis();
   private int bx;
   private int by;
   private int bw = 180;
   private int bh = 26;
   private boolean respawning;

   public ShowdownDeathScreen() {
      super(Component.literal("Последний бой"));
   }

   protected void init() {
      this.bx = this.width / 2 - this.bw / 2;
      this.by = this.height / 2 + 34;
   }

   public void renderBackground(GuiGraphics nativeGraphics, int mouseX, int mouseY, float partialTick) {
      this.drawLegacyBackground(new GuiGraphicsExtractor(nativeGraphics), mouseX, mouseY, partialTick);
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }

   public boolean isPauseScreen() {
      return false;
   }

   private float buttonAlpha() {
      return Mth.clamp((float)(System.currentTimeMillis() - this.opened - 2600L) / 900.0F, 0.0F, 1.0F);
   }

   private void drawLegacyBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
      g.fill(0, 0, this.width, this.height, -16777216);
   }

   public void render(GuiGraphics nativeGraphics, int mouseX, int mouseY, float a) {
      GuiGraphicsExtractor g = new GuiGraphicsExtractor(nativeGraphics);
      super.render(nativeGraphics, mouseX, mouseY, a);
      long t = System.currentTimeMillis() - this.opened;
      int bar = Math.round(this.height * 0.09F);
      g.fill(0, 0, this.width, bar, -16777216);
      g.fill(0, this.height - bar, this.width, this.height, -16777216);
      float title = Mth.clamp((float)(t - 300L) / 1200.0F, 0.0F, 1.0F);
      float sub = Mth.clamp((float)(t - 1500L) / 1000.0F, 0.0F, 1.0F);
      float flick = HoloUi.flicker(System.currentTimeMillis(), 61);
      int cx = this.width / 2;
      int cy = this.height / 2;
      if (title > 0.0F) {
         g.fill(cx - 140, cy - 20, cx + 140, cy - 19, HoloUi.argb(0.5F * title, 16724040));
         g.pose().pushMatrix();
         g.pose().translate(cx, cy - 34);
         g.pose().scale(2.0F, 2.0F);
         HoloUi.centeredText(g, this.font, MechShowdownClient.lastDeathShowdown ? "ПОСЛЕДНИЙ БОЙ ОКОНЧЕН" : "КОСТЮМ УНИЧТОЖЕН", 0, 0, 16724040, title * flick);
         g.pose().popMatrix();
      }

      if (sub > 0.0F) {
         HoloUi.centeredText(g, this.font, "пилот не пережил синхронизацию", cx, cy - 8, 11581632, 0.8F * sub);
         HoloUi.centeredText(
            g, this.font, MechShowdownClient.lastDeathShowdown ? "но он дошёл до конца" : "связь с пилотом потеряна", cx, cy + 4, 8029584, 0.7F * sub
         );
      }

      float ba = this.buttonAlpha();
      if (ba > 0.0F) {
         boolean hover = mouseX >= this.bx && mouseX <= this.bx + this.bw && mouseY >= this.by && mouseY <= this.by + this.bh;
         float pulse = 0.75F + 0.25F * (float)Math.abs(Math.sin(t / 420.0));
         float k = ba * (hover ? 1.0F : pulse);
         HoloUi.glow(g, this.bx, this.by, this.bx + this.bw, this.by + this.bh, 3800938, (hover ? 0.55F : 0.3F) * k, 6);
         HoloUi.panel(g, this.bx, this.by, this.bx + this.bw, this.by + this.bh, 3800938, k);
         if (hover) {
            g.fill(this.bx + 1, this.by + 1, this.bx + this.bw - 1, this.by + this.bh - 1, HoloUi.argb(0.18F * ba, 3800938));
         }

         HoloUi.centeredText(g, this.font, "▶  ПЕРЕРОДИТЬСЯ  ◀", cx, this.by + this.bh / 2 - 4, hover ? 16777215 : 3800938, ba);
      }
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (button == 0
         && this.buttonAlpha() > 0.5F
         && mouseX >= this.bx
         && mouseX <= this.bx + this.bw
         && mouseY >= this.by
         && mouseY <= this.by + this.bh) {
         if (!this.respawning && this.minecraft.player != null) {
            this.minecraft.player.respawn();
         }

         this.respawning = true;
         return true;
      } else {
         return super.mouseClicked(mouseX, mouseY, button);
      }
   }
}
