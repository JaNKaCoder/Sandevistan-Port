package com.smi7i.sandevistan.client;

import java.util.Locale;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class SandevistanConfigScreen extends Screen {
   private static final int TEAL = 2810048;
   private final Screen parent;

   public SandevistanConfigScreen(Screen parent) {
      super(Component.literal("Настройки Сандевистана"));
      this.parent = parent;
   }

   protected void init() {
      SandevistanConfig c = SandevistanConfig.get();
      int gap = 8;
      // At the default 854x480 auto GUI scale the screen is 427x240. Keep the palette switch
      // and the Done button on-screen instead of putting them below the bottom edge.
      boolean twoColumns = this.height < 310 && this.width >= 360;
      boolean compactSingle = !twoColumns && this.height < 302;
      int w = twoColumns ? Math.min(204, (this.width - gap - 24) / 2) : Math.min(220, this.width - 24);
      int h = compactSingle ? 18 : 20;
      int step = compactSingle ? 20 : 24;
      int x = twoColumns ? this.width / 2 - w - gap / 2 : this.width / 2 - w / 2;
      int y = compactSingle ? 30 : (twoColumns ? 44 : 46);
      this.addRenderableWidget(
         slider(
            x,
            y,
            w,
            h,
            c.filterStrength / 1.5,
            v -> c.filterStrength = (float)(v * 1.5),
            v -> String.format(Locale.ROOT, "Сила зелёного фильтра: %d%%", Math.round(v * 150.0))
         )
      );
      y += step;
      this.addRenderableWidget(
         slider(
            x,
            y,
            w,
            h,
            c.soundVolume / 1.5,
            v -> c.soundVolume = (float)(v * 1.5),
            v -> String.format(Locale.ROOT, "Громкость звуков мода: %d%%", Math.round(v * 150.0))
         )
      );
      y += step;
      this.addRenderableWidget(
         slider(
            x,
            y,
            w,
            h,
            (c.afterimageSeconds - 0.5) / 4.5,
            v -> c.afterimageSeconds = (float)(0.5 + v * 4.5),
            v -> String.format(Locale.ROOT, "Длина шлейфа: %.1f с", 0.5 + v * 4.5)
         )
      );
      y += step;
      this.addRenderableWidget(
         slider(
            x,
            y,
            w,
            h,
            (c.afterimageCount - 10) / 110.0,
            v -> c.afterimageCount = (int)Math.round(10.0 + v * 110.0),
            v -> "Послеобразов максимум: " + Math.round(10.0 + v * 110.0)
         )
      );
      y += step;
      this.addRenderableWidget(
         slider(
            x,
            y,
            w,
            h,
            (c.glowStrength - 0.25) / 1.75,
            v -> c.glowStrength = (float)(0.25 + v * 1.75),
            v -> String.format(Locale.ROOT, "Яркость импланта: %d%%", Math.round((0.25 + v * 1.75) * 100.0))
         )
      );
      y += step;
      int x2 = twoColumns ? this.width / 2 + gap / 2 : x;
      int y2 = twoColumns ? 44 : y;
      this.addRenderableWidget(CycleButton.onOffBuilder(c.soulMode).create(x2, y2, w, h, Component.literal("«Душа» при киберпсихозе"), (b, v) -> c.soulMode = v));
      y2 += step;
      this.addRenderableWidget(CycleButton.onOffBuilder(c.hitEffects).create(x2, y2, w, h, Component.literal("Искры от ударов"), (b, v) -> c.hitEffects = v));
      y2 += step;
      this.addRenderableWidget(
         CycleButton.onOffBuilder(c.slowWorldSounds).create(x2, y2, w, h, Component.literal("Низкий звук мира в слоумо"), (b, v) -> c.slowWorldSounds = v)
      );
      y2 += step;
      this.addRenderableWidget(
         Button.builder(Component.literal("Шлейф: " + c.effectiveAfterimagePalette().label()), b -> {
            c.afterimagePalette = c.effectiveAfterimagePalette().next();
            b.setMessage(Component.literal("Шлейф: " + c.afterimagePalette.label()));
         }).bounds(x2, y2, w, h).build()
      );
      y2 += step + (twoColumns || compactSingle ? 0 : 8);
      this.addRenderableWidget(Button.builder(Component.literal("Готово"), b -> this.onClose()).bounds(x2, y2, w, h).build());
   }

   private static AbstractSliderButton slider(int x, int y, int w, int h, double value, final DoubleConsumer apply, final DoubleFunction<String> label) {
      double start = Math.max(0.0, Math.min(1.0, value));
      return new AbstractSliderButton(x, y, w, h, Component.literal(label.apply(start)), start) {
         protected void updateMessage() {
            this.setMessage(Component.literal(label.apply(this.value)));
         }

         protected void applyValue() {
            apply.accept(this.value);
         }
      };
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
   }

   public void renderBackground(GuiGraphics nativeGraphics, int mouseX, int mouseY, float partialTick) {
      this.drawLegacyBackground(new GuiGraphicsExtractor(nativeGraphics), mouseX, mouseY, partialTick);
   }

   public void render(GuiGraphics nativeGraphics, int mouseX, int mouseY, float a) {
      super.render(nativeGraphics, mouseX, mouseY, a);
      HoloUi.centeredText(new GuiGraphicsExtractor(nativeGraphics), this.font, "НАСТРОЙКИ САНДЕВИСТАНА", this.width / 2, 18, 2810048, HoloUi.flicker(System.currentTimeMillis(), 5));
   }

   public void onClose() {
      SandevistanConfig.save();
      this.minecraft.setScreen(this.parent);
   }
}
