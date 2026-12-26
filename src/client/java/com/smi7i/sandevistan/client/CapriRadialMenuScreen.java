package com.smi7i.sandevistan.client;

import com.smi7i.sandevistan.CapriEmotion;
import com.smi7i.sandevistan.CapriRedstoneHackPayload;
import com.smi7i.sandevistan.CapriRedstoneServer;
import com.smi7i.sandevistan.CyberdeckServer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import com.smi7i.sandevistan.shim.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiGraphics;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;

public final class CapriRadialMenuScreen extends Screen {
   private static final CapriRadialMenuScreen.Slice[] SLICES = new CapriRadialMenuScreen.Slice[]{
      new CapriRadialMenuScreen.Slice("АЛМАЗЫ", "DIAMONDS", "32 м", "diamond", 2943221, false),
      new CapriRadialMenuScreen.Slice("ОБЛОМКИ", "DEBRIS", "32 м", "debris", 16738856, false),
      new CapriRadialMenuScreen.Slice("ВСЕ РУДЫ", "ALL ORES", "28 м", "ores", 1634912, false),
      new CapriRadialMenuScreen.Slice("СУНДУКИ", "CHESTS", "36 м", "chest", 15775784, false),
      new CapriRadialMenuScreen.Slice("СПАВНЕРЫ", "SPAWNERS", "40 м", "spawner", 16059976, false),
      new CapriRadialMenuScreen.Slice("ВРАГИ", "HOSTILES", "40 м", "hostile", 16721990, false),
      new CapriRadialMenuScreen.Slice("РЕДСТОУН", "REDSTONE", "32 м", "redstone", 14170367, false),
      new CapriRadialMenuScreen.Slice("ВЗЛОМ БЛОКА", "HACK MECH", "ПРИЦЕЛ", "__redstone_hack__", 16718908, true)
   };
   private static final int RING_RADIUS = 72;
   private static final int CARD_W = 66;
   private static final int CARD_H = 22;
   private int hoveredIndex = -1;

   public CapriRadialMenuScreen() {
      super(Component.literal("CAPRI RADAR WHEEL"));
   }

   public boolean isPauseScreen() {
      return false;
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (keyCode == 256) {
         this.onClose();
         return true;
      } else {
         return super.keyPressed(keyCode, scanCode, modifiers);
      }
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      this.updateHover(mouseX, mouseY);
      if (this.hoveredIndex >= 0 && this.hoveredIndex < SLICES.length) {
         this.triggerSlice(SLICES[this.hoveredIndex]);
      }

      this.onClose();
      return true;
   }

   private void updateHover(double mx, double my) {
      double cx = this.width * 0.5;
      double cy = this.height * 0.5;
      double dx = mx - cx;
      double dy = my - cy;
      if (dx * dx + dy * dy < 256.0) {
         this.hoveredIndex = -1;
      } else {
         double angle = Math.atan2(dy, dx) + (Math.PI / 2);
         if (angle < 0.0) {
            angle += Math.PI * 2;
         }

         double step = (Math.PI * 2) / SLICES.length;
         this.hoveredIndex = (int)Math.floor((angle + step * 0.5) / step) % SLICES.length;
      }
   }

   private void triggerSlice(CapriRadialMenuScreen.Slice slice) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && CyberdeckServer.hasCapri(mc.player)) {
         if (slice.isRedstoneHack) {
            if (!tryHackAimedMechanism(mc, false)) {
               CapriRadarClient.clear();
               boolean ru = CapriAiBrain.isRussianLocale(mc);
               CapriDialogueManager.showConfigNotice(
                  ru
                     ? "Наведи прицел на механизм (дверь, рычаг, поршень, ТНТ) или жми [F] в сканере!"
                     : "Aim at a redstone mechanism (door, lever, piston, TNT) or press [F] in scanner!",
                  CapriEmotion.STEALTH
               );
            }
         } else {
            int rad = switch (slice.query) {
               case "ores" -> 28;
               case "chest" -> 36;
               case "spawner", "hostile" -> 40;
               default -> 32;
            };
            CapriRadarClient.requestScan(slice.query, rad);
         }
      }
   }

   public static boolean tryHackAimedMechanism(Minecraft mc, boolean overloadMode) {
      if (mc.player != null && mc.level != null && CyberdeckServer.hasCapri(mc.player)) {
         if (mc.player.pick(22.0, 1.0F, false) instanceof BlockHitResult bhr && bhr.getType() == Type.BLOCK) {
            BlockPos pos = bhr.getBlockPos();
            if (CapriRedstoneServer.isHackableMechanism(mc.level.getBlockState(pos).getBlock())) {
               int mode = overloadMode ? 1 : 0;
               ClientPlayNetworking.send(new CapriRedstoneHackPayload(pos, mode));
               CapriDesktopPet.triggerScanOrHack(50, overloadMode ? 16718908 : 2943221, overloadMode ? "OVERLOAD" : "REMOTE HACK");
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private void drawLegacyBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
      g.fill(0, 0, this.width, this.height, 940114958);
   }

   @Override
   public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
      // Keep the radar wheel crisp; 1.21.1's default background runs the blur post-effect after
      // the wheel was already drawn and smeared the interface/HUD.
   }

   public void render(GuiGraphics nativeGraphics, int mouseX, int mouseY, float partialTick) {
      GuiGraphicsExtractor g = new GuiGraphicsExtractor(nativeGraphics);
      this.updateHover(mouseX, mouseY);
      long now = System.currentTimeMillis();
      float flick = HoloUi.flicker(now, 53);
      int cx = this.width / 2;
      int cy = this.height / 2;
      boolean ru = this.minecraft == null || CapriAiBrain.isRussianLocale(this.minecraft);
      int hubR = 26;
      g.fill(cx - hubR, cy - hubR, cx + hubR, cy + hubR, -871561966);
      int hubCol = this.hoveredIndex >= 0 ? SLICES[this.hoveredIndex].colorRgb : 16059976;
      g.fill(cx - hubR, cy - hubR, cx + hubR, cy - hubR + 1, HoloUi.argb(0.9F * flick, hubCol));
      g.fill(cx - hubR, cy + hubR - 1, cx + hubR, cy + hubR, HoloUi.argb(0.9F * flick, hubCol));
      g.fill(cx - hubR, cy - hubR, cx - hubR + 1, cy + hubR, HoloUi.argb(0.9F * flick, hubCol));
      g.fill(cx + hubR - 1, cy - hubR, cx + hubR, cy + hubR, HoloUi.argb(0.9F * flick, hubCol));
      this.drawCenteredScaled(g, "CAPRI", cx, cy - 8, 1634912, 0.96F * flick, 0.72F);
      this.drawCenteredScaled(g, "RADAR", cx, cy + 1, hubCol, 0.92F * flick, 0.6F);

      for (int i = 0; i < SLICES.length; i++) {
         CapriRadialMenuScreen.Slice s = SLICES[i];
         double angle = (-Math.PI / 2) + (Math.PI * 2) * i / SLICES.length;
         int sx = cx + (int)Math.round(Math.cos(angle) * 72.0);
         int sy = cy + (int)Math.round(Math.sin(angle) * 72.0);
         boolean sel = i == this.hoveredIndex;
         int x0 = sx - 33;
         int y0 = sy - 11;
         int x1 = x0 + 66;
         int y1 = y0 + 22;
         if (sel) {
            HoloUi.glow(g, x0, y0, x1, y1, s.colorRgb, 0.3F * flick, 4);
         }

         g.fillGradient(x0, y0, x1, y1, sel ? -433976548 : -1005451500, sel ? -367917806 : -871758834);
         int border = HoloUi.argb((sel ? 0.98F : 0.62F) * flick, s.colorRgb);
         g.fill(x0, y0, x1, y0 + 1, border);
         g.fill(x0, y1 - 1, x1, y1, border);
         g.fill(x0, y0, x0 + (sel ? 3 : 1), y1, border);
         g.fill(x1 - 1, y0, x1, y1, border);
         String label = ru ? s.titleRu : s.titleEn;
         this.drawCenteredScaled(g, label, sx, y0 + 4, sel ? 16777215 : s.colorRgb, 0.96F * flick, 0.58F);
         this.drawCenteredScaled(g, s.sub, sx, y0 + 13, sel ? s.colorRgb : 10391206, 0.88F * flick, 0.5F);
      }

      String hint = ru
         ? "КЛИК — ЗАПУСТИТЬ СКАН  •  /capri scan <цель> [радиус]  •  [ESC] ЗАКРЫТЬ"
         : "CLICK TO SCAN  •  /capri scan <target> [radius]  •  [ESC] CLOSE";
      this.drawCenteredScaled(g, hint, cx, Mth.clamp(cy + 72 + 26, 20, this.height - 14), 13170926, 0.88F * flick, 0.56F);
      super.render(nativeGraphics, mouseX, mouseY, partialTick);
   }

   private void drawCenteredScaled(GuiGraphicsExtractor g, String text, int cx, int y, int rgb, float alpha, float scale) {
      int tw = Math.round(this.font.width(text) * scale);
      g.pose().pushMatrix();
      g.pose().translate(cx - tw * 0.5F, y);
      g.pose().scale(scale, scale);
      HoloUi.text(g, this.font, text, 0, 0, rgb, alpha);
      g.pose().popMatrix();
   }

   public void onClose() {
      if (this.minecraft != null) {
         this.minecraft.setScreen(null);
      }
   }

   private record Slice(String titleRu, String titleEn, String sub, String query, int colorRgb, boolean isRedstoneHack) {
   }
}
