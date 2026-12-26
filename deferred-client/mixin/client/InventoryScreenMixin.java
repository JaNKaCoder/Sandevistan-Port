package com.smi7i.sandevistan.mixin.client;

import com.smi7i.sandevistan.client.HoloUi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin {
   @Unique
   private static final int BTN_W = 60;
   @Unique
   private static final int BTN_H = 14;

   @Inject(method = "extractBackground", at = @At("TAIL"))
   private void sandevistan$drawCyberwareButton(GuiGraphicsExtractor g, int mouseX, int mouseY, float a, CallbackInfo ci) {
      AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor)this;
      int bx = acc.sandevistan$getLeftPos() + 176 - 60;
      int by = acc.sandevistan$getTopPos() - 14 - 3;
      boolean hovered = mouseX >= bx && mouseX < bx + 60 && mouseY >= by && mouseY < by + 14;
      int accent = hovered ? 2943221 : 14166846;
      HoloUi.glow(g, bx, by, bx + 60, by + 14, accent, hovered ? 0.24F : 0.12F, 2);
      g.fill(bx, by, bx + 60, by + 14, hovered ? -401597404 : -602797809);
      g.fill(bx, by, bx + 60, by + 1, HoloUi.argb(0.9F, accent));
      g.fill(bx, by + 14 - 1, bx + 60 - 3, by + 14, HoloUi.argb(0.7F, accent));
      g.fill(bx, by, bx + 2, by + 14, HoloUi.argb(0.95F, accent));
      g.fill(bx + 60 - 1, by, bx + 60, by + 14 - 3, HoloUi.argb(0.7F, accent));
      Minecraft mc = Minecraft.getInstance();
      String label = "ИМПЛАНТЫ";
      float scale = 0.72F;
      int tw = Math.round(mc.font.width(label) * scale);
      g.pose().pushMatrix();
      g.pose().translate(bx + (60 - tw) * 0.5F + 1.0F, by + 4.0F);
      g.pose().scale(scale, scale);
      HoloUi.text(g, mc.font, label, 0, 0, hovered ? 2943221 : 16770794, 0.95F);
      g.pose().popMatrix();
   }
}
