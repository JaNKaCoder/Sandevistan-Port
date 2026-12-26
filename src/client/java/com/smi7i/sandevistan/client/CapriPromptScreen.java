package com.smi7i.sandevistan.client;

import com.smi7i.sandevistan.CapriEmotion;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiGraphics;

import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public final class CapriPromptScreen extends Screen {
   private static final int INPUT_TEXT_COLOR = -11141172;
   private static final int CYAN = 2943221;
   private static final int INPUT_H = 30;
   private static final int GAP_Y = 6;
   private static final int LINE_H = 8;
   private static final float MSG_SCALE = 0.68F;
   private EditBox input;
   @Nullable
   private CompletableFuture<String> screenshotFuture;
   private int termX0;
   private int histY0;
   private int termW;
   private int histH;
   private int inputY0;
   private int spriteSize;
   private int spriteX0;
   private int spriteY0;
   private int scrollFromBottom = 0;
   private int maxScrollPx = 0;
   private long lastSeenHistoryVersion = -1L;
   private boolean lastSeenThinking = false;

   public CapriPromptScreen() {
      this(null);
   }

   public CapriPromptScreen(@Nullable CompletableFuture<String> screenshotFuture) {
      super(Component.translatable("capri.sandevistan.prompt.title"));
      this.screenshotFuture = screenshotFuture;
   }

   public boolean isPauseScreen() {
      return false;
   }

   protected void init() {
      this.spriteSize = Mth.clamp(Math.min(112, this.width / 5), 76, 112);
      this.termW = Mth.clamp(this.width - this.spriteSize - 34, 240, 368);
      this.histH = Mth.clamp(this.height - 30 - 6 - 46, 118, 184);
      int totalW = this.termW + 8 + this.spriteSize;
      int totalH = this.histH + 6 + 30;
      this.termX0 = Math.max(10, (this.width - totalW) / 2);
      this.histY0 = Math.max(14, (this.height - totalH) / 2 + 8);
      this.inputY0 = this.histY0 + this.histH + 6;
      this.spriteX0 = this.termX0 + this.termW + 8;
      this.spriteY0 = this.histY0 + Math.max(0, (this.histH - this.spriteSize) / 2);
      String prevValue = this.input != null ? this.input.getValue() : "";
      this.input = new EditBox(this.font, this.termX0 + 8, this.inputY0 + 15, this.termW - 16, 12, Component.translatable("capri.sandevistan.prompt.title"));
      this.input.setMaxLength(260);
      this.input.setBordered(false);
      this.input.setTextColor(-11141172);
      this.input.setTextColorUneditable(-11141172);
      this.input.setEditable(true);
      this.input.setFocused(true);
      this.input.setValue(prevValue);
      this.input.setHint(Component.translatable("capri.sandevistan.prompt.hint"));
      this.addRenderableWidget(this.input);
      this.setInitialFocus(this.input);
      this.setFocused(this.input);
      this.lastSeenHistoryVersion = CapriAiBrain.getHistoryVersion();
      this.lastSeenThinking = CapriDialogueManager.isThinking();
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      int key = keyCode;
      if (key == 257 || key == 335) {
         this.submitMessage();
         return true;
      }

      if (key == 256) {
         this.onClose();
         return true;
      }

      if (key == 266) {
         this.scrollFromBottom = Mth.clamp(this.scrollFromBottom + 48, 0, this.maxScrollPx);
         return true;
      }

      if (key == 267) {
         this.scrollFromBottom = Mth.clamp(this.scrollFromBottom - 48, 0, this.maxScrollPx);
         return true;
      }

      if (this.input != null && !this.input.isFocused()) {
         this.setFocused(this.input);
         this.input.setFocused(true);
      }

      return super.keyPressed(keyCode, scanCode, modifiers);
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      if (mouseX >= this.termX0 && mouseX <= this.termX0 + this.termW && mouseY >= this.histY0 && mouseY <= this.histY0 + this.histH) {
         int delta = (int)Math.round(scrollY * 22.0);
         this.scrollFromBottom = Mth.clamp(this.scrollFromBottom + delta, 0, this.maxScrollPx);
         return true;
      } else {
         return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
      }
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      boolean handled = super.mouseClicked(mouseX, mouseY, button);
      double mx = mouseX;
      double my = mouseY;
      boolean insideTerminal = mx >= this.termX0 && mx <= this.termX0 + this.termW && my >= this.histY0 && my <= this.inputY0 + 30;
      boolean insideSprite = mx >= this.spriteX0 && mx <= this.spriteX0 + this.spriteSize && my >= this.spriteY0 && my <= this.spriteY0 + this.spriteSize + 14;
      if (!handled && !insideTerminal && !insideSprite) {
         this.onClose();
         return true;
      }

      if (this.input != null) {
         this.setFocused(this.input);
         this.input.setFocused(true);
      }

      return handled;
   }

   private void submitMessage() {
      String text = this.input != null ? this.input.getValue().trim() : "";
      if (!text.isEmpty()) {
         CompletableFuture<String> shot = this.screenshotFuture;
         this.screenshotFuture = null;
         this.input.setValue("");
         this.setFocused(this.input);
         this.input.setFocused(true);
         this.scrollFromBottom = 0;
         CapriDialogueManager.askCapri(text, shot);
      }
   }

   private void drawLegacyBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
   }

   @Override
   public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
      // The original 26.2 extractBackground override is empty. 1.21.1's Screen.renderBackground
      // runs the menu-blur post effect immediately, and because this screen draws its terminal
      // before super.render it blurred the whole Capri interface and HUD along with the world.
   }

   public void render(GuiGraphics nativeGraphics, int mouseX, int mouseY, float partialTick) {
      GuiGraphicsExtractor g = new GuiGraphicsExtractor(nativeGraphics);
      long now = System.currentTimeMillis();
      float flick = HoloUi.flicker(now, 83);
      long curVer = CapriAiBrain.getHistoryVersion();
      boolean curThinking = CapriDialogueManager.isThinking();
      if (curVer != this.lastSeenHistoryVersion || curThinking && !this.lastSeenThinking) {
         this.scrollFromBottom = 0;
         this.lastSeenHistoryVersion = curVer;
         this.lastSeenThinking = curThinking;
      }

      this.drawHistoryPanel(g, now, flick);
      this.drawInputFrame(g, flick);
      this.drawCapriPortrait(g, now, flick);
      super.render(nativeGraphics, mouseX, mouseY, partialTick);
   }

   private void drawHistoryPanel(GuiGraphicsExtractor g, long now, float flick) {
      int x0 = this.termX0;
      int y0 = this.histY0;
      int x1 = x0 + this.termW;
      int y1 = y0 + this.histH;
      HoloUi.glow(g, x0, y0, x1, y1, 16059976, 0.18F * flick, 4);
      g.fillGradient(x0, y0, x1, y1, -870840812, -670563316);
      int scanCol = HoloUi.argb(0.07F * flick, 16059976);

      for (int sy = y0 + 16; sy < y1 - 2; sy += 3) {
         g.fill(x0 + 1, sy, x1 - 1, sy + 1, scanCol);
      }

      int border = HoloUi.argb(0.86F * flick, 16059976);
      int green = HoloUi.argb(0.96F * flick, 1634912);
      g.fill(x0, y0, x1, y0 + 1, border);
      g.fill(x0, y1 - 1, x1, y1, border);
      g.fill(x0, y0, x0 + 1, y1, border);
      g.fill(x1 - 1, y0, x1, y1, border);
      g.fill(x0, y0, x0 + 3, y1, HoloUi.argb(0.92F * flick, 16059976));
      g.fill(x0, y0, x0 + 3, y0 + 16, green);
      g.fill(x1 - 12, y0, x1, y0 + 2, green);
      g.fill(x1 - 12, y1 - 2, x1, y1, green);
      boolean ru = this.minecraft == null || CapriAiBrain.isRussianLocale(this.minecraft);
      List<CapriAiBrain.ChatEntry> history = CapriAiBrain.getChatHistory();
      this.drawScaledText(g, "CAPRI // BLACKWALL LINK", x0 + 8, y0 + 4, 1634912, 0.96F * flick, 0.66F);
      String meta = String.format("MEM %d/30  |  %s", history.size(), ru ? "[ESC] В ИГРУ" : "[ESC] CLOSE");
      int metaW = Math.round(this.font.width(meta) * 0.56F);
      this.drawScaledText(g, meta, x1 - metaW - 7, y0 + 5, 13147826, 0.88F * flick, 0.56F);
      g.fill(x0 + 6, y0 + 14, x1 - 6, y0 + 15, HoloUi.argb(0.45F * flick, 16059976));
      g.fill(x0 + 6, y0 + 14, x0 + 46, y0 + 15, HoloUi.argb(0.92F * flick, 1634912));
      int viewX0 = x0 + 7;
      int viewY0 = y0 + 18;
      int viewX1 = x1 - 10;
      int viewY1 = y1 - 5;
      int viewW = Math.max(60, viewX1 - viewX0);
      int viewH = Math.max(24, viewY1 - viewY0);
      int wrapPx = Math.max(60, Math.round((viewW - 4) / 0.68F));
      List<CapriPromptScreen.RenderedLine> lines = this.buildWrappedHistory(history, wrapPx, ru, now);
      int contentH = 0;

      for (CapriPromptScreen.RenderedLine rl : lines) {
         contentH += 8 + rl.extraGapAfter;
      }

      this.maxScrollPx = Math.max(0, contentH - viewH);
      this.scrollFromBottom = Mth.clamp(this.scrollFromBottom, 0, this.maxScrollPx);
      int drawY = contentH <= viewH ? viewY0 : viewY1 - contentH + this.scrollFromBottom;
      g.enableScissor(viewX0, viewY0, viewX1, viewY1);

      try {
         int curY = drawY;

         for (CapriPromptScreen.RenderedLine rl : lines) {
            if (curY + 8 >= viewY0 && curY <= viewY1) {
               int argb = HoloUi.argb(0.98F * flick, rl.rgb);
               g.pose().pushMatrix();
               g.pose().translate(viewX0 + 1, curY);
               g.pose().scale(0.68F, 0.68F);
               g.text(this.font, rl.seq, 0, 0, argb, false);
               g.pose().popMatrix();
            }

            curY += 8 + rl.extraGapAfter;
         }
      } finally {
         g.disableScissor();
      }

      if (this.maxScrollPx > 0) {
         int barX0 = x1 - 6;
         int barX1 = x1 - 4;
         g.fill(barX0, viewY0, barX1, viewY1, 1427638808);
         int thumbH = Math.max(14, Math.round((float)viewH * viewH / Math.max(1, contentH)));
         float scrollRatio = 1.0F - (float)this.scrollFromBottom / this.maxScrollPx;
         int thumbY0 = viewY0 + Math.round((viewH - thumbH) * scrollRatio);
         g.fill(barX0, thumbY0, barX1, thumbY0 + thumbH, HoloUi.argb(0.9F * flick, 2943221));
      }
   }

   private List<CapriPromptScreen.RenderedLine> buildWrappedHistory(List<CapriAiBrain.ChatEntry> history, int wrapPx, boolean ru, long now) {
      List<CapriPromptScreen.RenderedLine> out = new ArrayList<>();
      if (history.isEmpty() && !CapriDialogueManager.isThinking()) {
         String hint = ru
            ? "Канал открыт, партнёр. Спроси о Найт-Сити, персонажах, экране или попроси найти структуру / биом. Команда /capri clear чистит память."
            : "Channel open, partner. Ask about Night City lore, what's on screen, or locate structures/biomes. Use /capri clear to wipe memory.";

         for (FormattedCharSequence s : this.font.split(Component.literal(hint), wrapPx)) {
            out.add(new CapriPromptScreen.RenderedLine(s, 10391460, 0));
         }

         return out;
      } else {
         for (CapriAiBrain.ChatEntry entry : history) {
            String speaker = entry.fromPlayer() ? (ru ? "ВЫ" : "YOU") : "CAPRI";
            int headerCol = entry.fromPlayer() ? 2943221 : 1634912;
            int bodyCol = entry.fromPlayer() ? 13828084 : 16773367;
            String full = speaker + " > " + entry.text();
            List<FormattedCharSequence> wrapped = this.font.split(Component.literal(full), wrapPx);

            for (int i = 0; i < wrapped.size(); i++) {
               int col = i == 0 && entry.fromPlayer() ? headerCol : bodyCol;
               if (i == 0 && !entry.fromPlayer()) {
                  col = entry.emotion() == CapriEmotion.GLITCH ? 16738964 : 16771828;
               }

               int gap = i == wrapped.size() - 1 ? 4 : 0;
               out.add(new CapriPromptScreen.RenderedLine(wrapped.get(i), col, gap));
            }
         }

         if (CapriDialogueManager.isThinking()) {
            int dots = (int)(now / 280L % 4L);
            String sync = "CAPRI > " + Component.translatable("capri.sandevistan.syncing").getString() + ".".repeat(dots);
            int pulseCol = now / 260L % 2L == 0L ? 1634912 : 16059976;

            for (FormattedCharSequence s : this.font.split(Component.literal(sync), wrapPx)) {
               out.add(new CapriPromptScreen.RenderedLine(s, pulseCol, 2));
            }
         }

         return out;
      }
   }

   private void drawInputFrame(GuiGraphicsExtractor g, float flick) {
      int x0 = this.termX0;
      int y0 = this.inputY0;
      int x1 = x0 + this.termW;
      int y1 = y0 + 30;
      HoloUi.glow(g, x0, y0, x1, y1, 16059976, 0.2F * flick, 3);
      g.fillGradient(x0, y0, x1, y1, -535165420, -368442098);
      int border = HoloUi.argb(0.9F * flick, 16059976);
      int green = HoloUi.argb(0.96F * flick, 1634912);
      g.fill(x0, y0, x1, y0 + 1, border);
      g.fill(x0, y1 - 1, x1, y1, border);
      g.fill(x0, y0, x0 + 1, y1, border);
      g.fill(x1 - 1, y0, x1, y1, border);
      g.fill(x0, y0, x0 + 3, y1, green);
      g.fill(x1 - 8, y0, x1, y0 + 2, green);
      g.fill(x1 - 8, y1 - 2, x1, y1, green);
      String hdr = Component.translatable("capri.sandevistan.prompt.header").getString();
      this.drawScaledText(g, hdr, x0 + 7, y0 + 3, 1634912, 0.96F * flick, 0.56F);
      boolean ru = this.minecraft == null || CapriAiBrain.isRussianLocale(this.minecraft);
      String enterHint = ru ? "[ENTER] ОТПРАВИТЬ" : "[ENTER] SEND";
      int hw = Math.round(this.font.width(enterHint) * 0.52F);
      this.drawScaledText(g, enterHint, x1 - hw - 6, y0 + 3, 2943221, 0.85F * flick, 0.52F);
      g.fill(x0 + 5, y0 + 10, x1 - 5, y0 + 11, HoloUi.argb(0.45F, 16059976));
      g.fill(x0 + 5, y0 + 12, x1 - 5, y1 - 3, -1207500022);
   }

   private void drawCapriPortrait(GuiGraphicsExtractor g, long now, float flick) {
      ResourceLocation tex = CapriDialogueManager.selectTerminalSprite(now);
      boolean thinking = CapriDialogueManager.isThinking();
      CapriEmotion emo = CapriDialogueManager.getCurrentEmotion();
      boolean glitch = !thinking && (emo == CapriEmotion.GLITCH || ClientSandevistanState.psychosis());
      int bob = Math.round(Mth.sin((float)now * 0.0028F) * 2.5F);
      int dx = this.spriteX0;
      int dy = this.spriteY0 + bob;
      if (glitch) {
         int shift = now / 55L % 2L == 0L ? 3 : -3;
         blitSprite(g, tex, dx + shift, dy, this.spriteSize, HoloUi.argb(0.42F * flick, 16059976));
         blitSprite(g, tex, dx - shift, dy, this.spriteSize, HoloUi.argb(0.36F * flick, 1634912));
      }

      blitSprite(g, tex, dx, dy, this.spriteSize, HoloUi.argb(0.97F * flick, 16777215));
      String tag = thinking ? "SYNCING // NET" : "LINK // " + emo.tag;
      int tagCol = thinking ? (now / 260L % 2L == 0L ? 1634912 : 16059976) : 1634912;
      int tw = Math.round(this.font.width(tag) * 0.54F) + 8;
      int tx = dx + (this.spriteSize - tw) / 2;
      int ty = this.spriteY0 + this.spriteSize + 2;
      g.fill(tx, ty, tx + tw, ty + 9, -938867442);
      g.fill(tx, ty, tx + tw, ty + 1, HoloUi.argb(0.85F * flick, 16059976));
      this.drawScaledText(g, tag, tx + 4, ty + 2, tagCol, 0.95F * flick, 0.54F);
   }

   private static void blitSprite(GuiGraphicsExtractor g, ResourceLocation tex, int x, int y, int size, int argb) {
      g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, 0.0F, 0.0F, size, size, 1254, 1254, 1254, 1254, argb);
   }

   private void drawScaledText(GuiGraphicsExtractor g, String text, int x, int y, int rgb, float alpha, float scale) {
      g.pose().pushMatrix();
      g.pose().translate(x, y);
      g.pose().scale(scale, scale);
      HoloUi.text(g, this.font, text, 0, 0, rgb, alpha);
      g.pose().popMatrix();
   }

   public void onClose() {
      this.screenshotFuture = null;
      if (this.minecraft != null) {
         this.minecraft.setScreen(null);
      }
   }

   private record RenderedLine(FormattedCharSequence seq, int rgb, int extraGapAfter) {
   }
}
