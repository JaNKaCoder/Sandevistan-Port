package com.smi7i.sandevistan.client;

import com.smi7i.sandevistan.ActionPayload;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public class MemoryDefragScreen extends Screen {
   private static final String[] FOLDERS = new String[]{"ЛЮДИ", "МЕСТА", "ВЕЩИ"};
   private static final String[][] MEMORIES = new String[][]{
      {"Мамин голос", "Лучший друг", "Первый учитель", "Соседка снизу", "Старший брат", "Отец"},
      {"Родной дом", "Крыша на закате", "Школьный двор", "Ночной неон", "Старый вокзал", "Берег реки"},
      {"Старые часы", "Детская игрушка", "Куртка отца", "Первый имплант", "Разбитый телефон", "Фото в рамке"}
   };
   private static final int PER_FOLDER = 2;
   private static final int CARD_W = 104;
   private static final int CARD_H = 20;
   private static final int FOLDER_W = 118;
   private static final int FOLDER_H = 52;
   private static final int TEAL = 2810048;
   private static final int GREEN = 3800938;
   private static final int RED = 16726602;
   private final List<MemoryDefragScreen.Card> cards = new ArrayList<>();
   private final float[] folderFlash = new float[FOLDERS.length];
   private final int[] folderFlashColor = new int[FOLDERS.length];
   private final Random random = new Random();
   private MemoryDefragScreen.Card dragging;
   private float grabX;
   private float grabY;
   private int mistakes;
   private int successTicks = -1;
   private int ageTicks;

   public MemoryDefragScreen() {
      super(Component.literal("Дефрагментация памяти"));
   }

   protected void init() {
      if (!this.cards.isEmpty()) {
         this.layoutHomes();
      } else {
         for (int f = 0; f < FOLDERS.length; f++) {
            List<String> pool = new ArrayList<>(List.of(MEMORIES[f]));
            Collections.shuffle(pool, this.random);

            for (int i = 0; i < 2; i++) {
               MemoryDefragScreen.Card c = new MemoryDefragScreen.Card();
               c.text = pool.get(i);
               c.folder = f;
               this.cards.add(c);
            }
         }

         Collections.shuffle(this.cards, this.random);
         this.layoutHomes();

         for (MemoryDefragScreen.Card c : this.cards) {
            c.x = c.homeX;
            c.y = c.homeY;
         }
      }
   }

   private void layoutHomes() {
      int cols = 3;
      float areaTop = 48.0F;
      float areaH = Math.max(60.0F, this.height / 2.0F - 40.0F);

      for (int i = 0; i < this.cards.size(); i++) {
         MemoryDefragScreen.Card c = this.cards.get(i);
         int col = i % cols;
         int row = i / cols;
         float cellW = (float)this.width / cols;
         c.homeX = col * cellW + (cellW - 104.0F) / 2.0F + (i * 37 % 17 - 8);
         c.homeY = areaTop + row * (areaH / 2.0F) + (i * 53 % 13 - 6);
         if (c != this.dragging && !c.done) {
            c.x = c.homeX;
            c.y = c.homeY;
         }
      }
   }

   private float folderX(int f) {
      float gap = (this.width - FOLDERS.length * 118) / (FOLDERS.length + 1.0F);
      return gap + f * (118.0F + gap);
   }

   private float folderY() {
      return this.height - 52 - 26;
   }

   public void tick() {
      this.ageTicks++;

      for (int f = 0; f < this.folderFlash.length; f++) {
         this.folderFlash[f] = Math.max(0.0F, this.folderFlash[f] - 0.08F);
      }

      for (MemoryDefragScreen.Card c : this.cards) {
         if (c.shakeTicks > 0) {
            c.shakeTicks--;
         }

         if (c != this.dragging && !c.done) {
            c.x = c.x + (c.homeX - c.x) * 0.35F;
            c.y = c.y + (c.homeY - c.y) * 0.35F;
         }
      }

      if (this.successTicks >= 0 && ++this.successTicks > 30) {
         this.onClose();
      }
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (this.successTicks < 0 && button == 0) {
         for (int i = this.cards.size() - 1; i >= 0; i--) {
            MemoryDefragScreen.Card c = this.cards.get(i);
            if (!c.done && mouseX >= c.x && mouseX <= c.x + 104.0F && mouseY >= c.y && mouseY <= c.y + 20.0F) {
               this.dragging = c;
               this.grabX = (float)mouseX - c.x;
               this.grabY = (float)mouseY - c.y;
               this.cards.remove(i);
               this.cards.add(c);
               return true;
            }
         }

         return super.mouseClicked(mouseX, mouseY, button);
      } else {
         return super.mouseClicked(mouseX, mouseY, button);
      }
   }

   public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
      if (this.dragging != null) {
         this.dragging.x = (float)mouseX - this.grabX;
         this.dragging.y = (float)mouseY - this.grabY;
         return true;
      } else {
         return super.mouseDragged(mouseX, mouseY, button, dx, dy);
      }
   }

   public boolean mouseReleased(double mouseX, double mouseY, int button) {
      if (this.dragging == null) {
         return super.mouseReleased(mouseX, mouseY, button);
      }

      MemoryDefragScreen.Card c = this.dragging;
      this.dragging = null;
      float cx = c.x + 52.0F;
      float cy = c.y + 10.0F;

      for (int f = 0; f < FOLDERS.length; f++) {
         float fx = this.folderX(f);
         float fy = this.folderY();
         if (cx >= fx && cx <= fx + 118.0F && cy >= fy && cy <= fy + 52.0F) {
            if (f == c.folder) {
               c.done = true;
               this.folderFlash[f] = 1.0F;
               this.folderFlashColor[f] = 3800938;
               this.checkSuccess();
            } else {
               this.mistakes++;
               c.shakeTicks = 10;
               this.folderFlash[f] = 1.0F;
               this.folderFlashColor[f] = 16726602;
            }

            return true;
         }
      }

      return true;
   }

   @Override
   public void renderBackground(GuiGraphics nativeGraphics, int mouseX, int mouseY, float partialTick) {
      this.drawLegacyBackground(new GuiGraphicsExtractor(nativeGraphics), mouseX, mouseY, partialTick);
   }

   public boolean isPauseScreen() {
      return false;
   }

   private void checkSuccess() {
      for (MemoryDefragScreen.Card c : this.cards) {
         if (!c.done) {
            return;
         }
      }

      this.successTicks = 0;
      ClientPlayNetworking.send(new ActionPayload(2));
   }

   private void drawLegacyBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
      g.fill(0, 0, this.width, this.height, -804976118);
      int grid = HoloUi.argb(0.05F, 2810048);

      for (int x = 0; x < this.width; x += 16) {
         g.fill(x, 0, x + 1, this.height, grid);
      }

      for (int y = 0; y < this.height; y += 16) {
         g.fill(0, y, this.width, y + 1, grid);
      }

      int scan = (int)(System.currentTimeMillis() / 12L % Math.max(1, this.height));
      g.fill(RenderPipelines.GUI_TEXT_HIGHLIGHT, 0, scan, this.width, scan + 2, 0xFF000000 | HoloUi.scale(2810048, 0.12F));
   }

   public void render(GuiGraphics nativeGraphics, int mouseX, int mouseY, float a) {
      GuiGraphicsExtractor g = new GuiGraphicsExtractor(nativeGraphics);
      this.drawLegacyBackground(g, mouseX, mouseY, a);
      long now = System.currentTimeMillis();
      float alpha = HoloUi.flicker(now, 11);
      HoloUi.centeredText(g, this.font, "ДЕФРАГМЕНТАЦИЯ ПАМЯТИ", this.width / 2, 12, 2810048, alpha);
      String hint = this.successTicks >= 0
         ? "ПАМЯТЬ ВОССТАНОВЛЕНА — ОДНА ЯЧЕЙКА ОЧИЩЕНА"
         : "Разложи воспоминания по папкам" + (this.mistakes > 0 ? "   ОШИБОК: " + this.mistakes : "");
      HoloUi.centeredText(g, this.font, hint, this.width / 2, 26, this.successTicks >= 0 ? 3800938 : 11589840, alpha);

      for (int f = 0; f < FOLDERS.length; f++) {
         int fx = Math.round(this.folderX(f));
         int fy = Math.round(this.folderY());
         int color = this.folderFlash[f] > 0.0F ? this.folderFlashColor[f] : 2810048;
         HoloUi.panel(g, fx, fy, fx + 118, fy + 52, color, alpha * (0.8F + 0.2F * this.folderFlash[f]));
         g.fill(fx + 6, fy - 6, fx + 46, fy, HoloUi.argb(0.6F * alpha, color));
         HoloUi.centeredText(g, this.font, FOLDERS[f], fx + 59, fy + 10, color, alpha);
         int inside = 0;

         for (MemoryDefragScreen.Card c : this.cards) {
            if (c.done && c.folder == f) {
               inside++;
            }
         }

         HoloUi.centeredText(g, this.font, inside + " / 2", fx + 59, fy + 30, 11589840, alpha * 0.8F);
      }

      Random glitch = new Random(now / 90L);

      for (MemoryDefragScreen.Card c : this.cards) {
         if (!c.done) {
            float jx = c == this.dragging ? 0.0F : (glitch.nextFloat() < 0.04F ? glitch.nextInt(5) - 2 : 0);
            if (c.shakeTicks > 0) {
               jx += Mth.sin(c.shakeTicks * 2.5F) * 4.0F;
            }

            int x0 = Math.round(c.x + jx);
            int y0 = Math.round(c.y);
            int color = c.shakeTicks > 0 ? 16726602 : (c == this.dragging ? 3800938 : 2810048);
            HoloUi.panel(g, x0, y0, x0 + 104, y0 + 20, color, alpha);
            String text = glitch.nextFloat() < 0.05F ? corrupt(c.text, glitch) : c.text;
            HoloUi.centeredText(g, this.font, text, x0 + 52, y0 + 6, 14745592, alpha);
         }
      }
   }

   private static String corrupt(String s, Random r) {
      char[] chars = s.toCharArray();
      String junk = "#%@$&*01";

      for (int i = 0; i < chars.length; i++) {
         if (r.nextFloat() < 0.3F && chars[i] != ' ') {
            chars[i] = junk.charAt(r.nextInt(junk.length()));
         }
      }

      return new String(chars);
   }

   private static class Card {
      String text;
      int folder;
      float homeX;
      float homeY;
      float x;
      float y;
      boolean done;
      int shakeTicks;
   }
}
