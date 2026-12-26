package com.smi7i.sandevistan.mixin.client;

import com.smi7i.sandevistan.OpenCyberwarePayload;
import com.smi7i.sandevistan.client.AbstractContainerScreenAccessor;
import com.smi7i.sandevistan.client.HoloUi;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.sounds.SoundEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Port of the original survival-inventory "IMPLANTS" button above the inventory window. */
@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin {
   @Unique
   private static final int BTN_W = 60;
   @Unique
   private static final int BTN_H = 14;

   @Inject(method = "renderBg", at = @At("TAIL"))
   private void sandevistan$drawCyberwareButton(GuiGraphics g, float partialTick, int mouseX, int mouseY, CallbackInfo ci) {
      AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor)this;
      int bx = acc.sandevistan$getLeftPos() + 176 - BTN_W;
      int by = acc.sandevistan$getTopPos() - BTN_H - 3;
      boolean hovered = mouseX >= bx && mouseX < bx + BTN_W && mouseY >= by && mouseY < by + BTN_H;
      int accent = hovered ? 2943221 : 14166846;
      HoloUi.glow(g, bx, by, bx + BTN_W, by + BTN_H, accent, hovered ? 0.24F : 0.12F, 2);
      g.fill(bx, by, bx + BTN_W, by + BTN_H, hovered ? -401597404 : -602797809);
      g.fill(bx, by, bx + BTN_W, by + 1, HoloUi.argb(0.9F, accent));
      g.fill(bx, by + BTN_H - 1, bx + BTN_W - 3, by + BTN_H, HoloUi.argb(0.7F, accent));
      g.fill(bx, by, bx + 2, by + BTN_H, HoloUi.argb(0.95F, accent));
      g.fill(bx + BTN_W - 1, by, bx + BTN_W, by + BTN_H - 3, HoloUi.argb(0.7F, accent));
      Minecraft mc = Minecraft.getInstance();
      String label = "ИМПЛАНТЫ";
      float scale = 0.72F;
      int tw = Math.round(mc.font.width(label) * scale);
      g.pose().pushPose();
      g.pose().translate(bx + (BTN_W - tw) * 0.5F + 1.0F, by + 4.0F, 0.0F);
      g.pose().scale(scale, scale, 1.0F);
      HoloUi.text(g, mc.font, label, 0, 0, hovered ? 2943221 : 16770794, 0.95F);
      g.pose().popPose();
   }

   @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
   private void sandevistan$clickCyberwareButton(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
      if (button != 0) {
         return;
      }

      AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor)this;
      int bx = acc.sandevistan$getLeftPos() + 176 - BTN_W;
      int by = acc.sandevistan$getTopPos() - BTN_H - 3;
      if (mouseX >= bx && mouseX < bx + BTN_W && mouseY >= by && mouseY < by + BTN_H) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null) {
            mc.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.45F, 1.35F);
            ClientPlayNetworking.send(new OpenCyberwarePayload());
            cir.setReturnValue(true);
         }
      }
   }
}
