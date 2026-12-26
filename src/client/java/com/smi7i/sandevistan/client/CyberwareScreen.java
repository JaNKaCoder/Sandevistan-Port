package com.smi7i.sandevistan.client;

import com.smi7i.sandevistan.CyberdeckServer;
import com.smi7i.sandevistan.CyberdeckTier;
import com.smi7i.sandevistan.CyberwareCapacity;
import com.smi7i.sandevistan.CyberwareMenu;
import com.smi7i.sandevistan.FortifiedAnklesServer;
import com.smi7i.sandevistan.GorillaArmsServer;
import com.smi7i.sandevistan.GorillaVariant;
import com.smi7i.sandevistan.ImplantSlot;
import com.smi7i.sandevistan.KiroshiServer;
import com.smi7i.sandevistan.KiroshiType;
import com.smi7i.sandevistan.LeeroyLigamentServer;
import com.smi7i.sandevistan.MantisBladesServer;
import com.smi7i.sandevistan.MantisVariant;
import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.ModItems;
import com.smi7i.sandevistan.ModSounds;
import com.smi7i.sandevistan.MonowireServer;
import com.smi7i.sandevistan.MonowireVariant;
import com.smi7i.sandevistan.PerkManager;
import com.smi7i.sandevistan.PlsServer;
import com.smi7i.sandevistan.PlsVariant;
import com.smi7i.sandevistan.SkinImplantServer;
import com.smi7i.sandevistan.SkinImplantType;
import com.smi7i.sandevistan.mixin.client.SlotAccessor;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class CyberwareScreen extends AbstractContainerScreen<CyberwareMenu> {
   private static final int CYAN = 2943221;
   private static final int CRIMSON = 14166846;
   private static final int AMBER = 15773728;
   private static final int RED_HOT = 16725304;
   private static final int BG_DARK = 657167;
   private static final int SLOT_BG = 791322;
   private static final int PREVIEW_X0 = 122;
   private static final int PREVIEW_Y0 = 24;
   private static final int PREVIEW_X1 = 222;
   private static final int PREVIEW_Y1 = 136;
   private float modelYawOffset = 0.0F;
   private boolean draggingModel = false;
   private double lastDragX = 0.0;
   private long lastPreviewClickMs = 0L;
   private double lastPreviewClickX = 0.0;
   private double lastPreviewClickY = 0.0;
   private long limitWarningUntilMs = 0L;
   private int limitWarningProjected = 0;
   private boolean skillsTab = false;
   private final PerkTreeView perkTreeView = new PerkTreeView();
   private int[] savedSlotX;
   private int[] savedSlotY;

   public CyberwareScreen(CyberwareMenu menu, Inventory playerInventory, Component title) {
      super(menu, playerInventory, title);
      this.imageWidth = 344;
      this.imageHeight = 228;
      this.inventoryLabelX = -9999;
      this.titleLabelX = -9999;
   }

   protected void init() {
      super.init();
      int count = ((CyberwareMenu)this.menu).slots.size();
      this.savedSlotX = new int[count];
      this.savedSlotY = new int[count];

      for (int i = 0; i < count; i++) {
         this.savedSlotX[i] = ((Slot)((CyberwareMenu)this.menu).slots.get(i)).x;
         this.savedSlotY[i] = ((Slot)((CyberwareMenu)this.menu).slots.get(i)).y;
      }

      this.applyTabSlotVisibility();
   }

   public void removed() {
      this.setSkillsTab(false);
      super.removed();
   }

   private void setSkillsTab(boolean openSkills) {
      if (this.skillsTab != openSkills) {
         this.skillsTab = openSkills;
         this.draggingModel = false;
         this.applyTabSlotVisibility();
      }
   }

   private void applyTabSlotVisibility() {
      if (this.savedSlotX != null) {
         for (int i = 0; i < ((CyberwareMenu)this.menu).slots.size() && i < this.savedSlotX.length; i++) {
            SlotAccessor acc = (SlotAccessor)((CyberwareMenu)this.menu).slots.get(i);
            if (this.skillsTab) {
               acc.sandevistan$setX(-9999);
               acc.sandevistan$setY(-9999);
            } else {
               acc.sandevistan$setX(this.savedSlotX[i]);
               acc.sandevistan$setY(this.savedSlotY[i]);
            }
         }
      }
   }

   protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (SandevistanClient.getOpenCyberwareKey() != null && SandevistanClient.getOpenCyberwareKey().matches(keyCode, scanCode)) {
         this.onClose();
         return true;
      } else {
         return this.skillsTab && this.perkTreeView.keyPressed(keyCode, this.imageHeight) ? true : super.keyPressed(keyCode, scanCode, modifiers);
      }
   }

   public boolean mouseClicked(double mx, double my, int button) {
      if (button == 0 && my >= this.topPos + 1 && my <= this.topPos + 17) {
         int hcx = this.leftPos + this.imageWidth / 2;
         if (mx >= hcx - 88 && mx <= hcx - 2) {
            this.setSkillsTab(false);
            this.playClick(1.25F);
            return true;
         }

         if (mx >= hcx + 4 && mx <= hcx + 76) {
            this.setSkillsTab(true);
            this.playClick(1.38F);
            return true;
         }
      }

      if (this.skillsTab) {
         this.perkTreeView.mouseClicked(mx, my, button, this.leftPos, this.topPos, this.imageWidth, this.imageHeight);
         return true;
      }

      if (this.isInsidePreview(mx, my)) {
         if (button == 0) {
            long now = System.currentTimeMillis();
            boolean doubleClick = now - this.lastPreviewClickMs <= 260L
               && Math.abs(mx - this.lastPreviewClickX) <= 4.0
               && Math.abs(my - this.lastPreviewClickY) <= 4.0;
            this.lastPreviewClickMs = now;
            this.lastPreviewClickX = mx;
            this.lastPreviewClickY = my;
            if (doubleClick) {
               this.modelYawOffset = 0.0F;
               this.draggingModel = false;
               this.playClick(1.4F);
            } else {
               this.draggingModel = true;
               this.lastDragX = mx;
            }

            return true;
         }

         if (button == 1) {
            this.modelYawOffset = 0.0F;
            this.playClick(1.2F);
            return true;
         }
      }

      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && button == 0) {
         ItemStack carried = ((CyberwareMenu)this.menu).getCarried();
         if (!carried.isEmpty() && ImplantSlot.isAnyImplant(carried)) {
            int maxCap = CyberwareCapacity.maxCapacity(mc.player);

            for (ImplantSlot.Kind kind : ImplantSlot.Kind.values()) {
               int sx = this.leftPos + CyberwareMenu.slotX(kind) - 1;
               int sy = this.topPos + CyberwareMenu.slotY(kind) - 1;
               if (mx >= sx && mx < sx + 18 && my >= sy && my < sy + 18 && carried.is(kind.tag)) {
                  int proj = CyberwareCapacity.projectedLoad(mc.player, kind, carried);
                  if (proj > maxCap) {
                     this.limitWarningUntilMs = System.currentTimeMillis() + 2600L;
                     this.limitWarningProjected = proj;
                     mc.player.playSound(ModSounds.QUICKHACK_FAIL, 0.7F, 0.8F);
                     return true;
                  }
               }
            }
         }
      }

      return super.mouseClicked(mx, my, button);
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      return this.skillsTab && this.perkTreeView.mouseScrolled(mouseX, mouseY, scrollY, this.leftPos, this.topPos, this.imageWidth, this.imageHeight)
         ? true
         : super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
   }

   public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
      if (this.skillsTab && this.perkTreeView.mouseDragged(mouseY, button, this.imageHeight)) {
         return true;
      } else if (this.draggingModel && button == 0) {
         double dx = mouseX - this.lastDragX;
         this.lastDragX = mouseX;
         this.modelYawOffset = (this.modelYawOffset + (float)(dx * 1.65)) % 360.0F;
         return true;
      } else {
         return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
      }
   }

   public boolean mouseReleased(double mouseX, double mouseY, int button) {
      if (this.skillsTab && this.perkTreeView.mouseReleased(button)) {
         return true;
      } else if (this.draggingModel && button == 0) {
         this.draggingModel = false;
         return true;
      } else {
         return super.mouseReleased(mouseX, mouseY, button);
      }
   }

   private boolean isInsidePreview(double mx, double my) {
      return mx >= this.leftPos + 122 && mx <= this.leftPos + 222 && my >= this.topPos + 24 && my <= this.topPos + 136;
   }

   private void playClick(float pitch) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         mc.player.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 0.35F, pitch);
      }
   }

   @Override
   public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.renderBg(g, partialTick, mouseX, mouseY);
   }

   @Override
   protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
      long now = System.currentTimeMillis();
      float flick = HoloUi.flicker(now, 19);
      g.fillGradient(0, 0, this.width, this.height, -870971378, -670694134);
      int x0 = this.leftPos;
      int y0 = this.topPos;
      int x1 = x0 + this.imageWidth;
      int y1 = y0 + this.imageHeight;
      HoloUi.glow(g, x0, y0, x1, y1, 14166846, 0.14F * flick, 4);
      g.fillGradient(x0, y0, x1, y1, -334099951, -267843824);
      int gridCol = HoloUi.argb(0.06F, 14166846);

      for (int gx = x0 + 16; gx < x1; gx += 16) {
         g.fill(gx, y0 + 18, gx + 1, y1 - 2, gridCol);
      }

      for (int gy = y0 + 24; gy < y1; gy += 16) {
         g.fill(x0 + 2, gy, x1 - 2, gy + 1, gridCol);
      }

      int borderCol = HoloUi.argb(0.55F * flick, 14166846);
      g.fill(x0, y0, x1, y0 + 1, borderCol);
      g.fill(x0, y1 - 1, x1, y1, borderCol);
      g.fill(x0, y0, x0 + 1, y1, borderCol);
      g.fill(x1 - 1, y0, x1, y1, borderCol);
      int corner = HoloUi.argb(0.95F * flick, 2943221);
      g.fill(x0, y0, x0 + 10, y0 + 2, corner);
      g.fill(x0, y0, x0 + 2, y0 + 10, corner);
      g.fill(x1 - 10, y1 - 2, x1, y1, corner);
      g.fill(x1 - 2, y1 - 10, x1, y1, corner);
      g.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 17, -804124916);
      g.fill(x0 + 1, y0 + 17, x1 - 1, y0 + 18, HoloUi.argb(0.65F, 14166846));
      int hcx = x0 + this.imageWidth / 2;
      String tabCyber = "КИБЕРИМПЛАНТЫ";
      String tabSkills = "НАВЫКИ";
      int cyberW = Math.round(this.font.width(tabCyber) * 0.78F);
      int skillsW = Math.round(this.font.width(tabSkills) * 0.78F);
      int cyberX = hcx - 45 - cyberW / 2;
      int skillsX = hcx + 40 - skillsW / 2;
      this.drawSmallText(g, tabCyber, cyberX, y0 + 5, !this.skillsTab ? 2943221 : 10241106, !this.skillsTab ? flick : 0.8F, 0.78F);
      this.drawSmallText(g, tabSkills, skillsX, y0 + 5, this.skillsTab ? 2943221 : 10241106, this.skillsTab ? flick : 0.8F, 0.78F);
      if (!this.skillsTab) {
         g.fill(hcx - 86, y0 + 16, hcx - 4, y0 + 18, HoloUi.argb(0.95F, 2943221));
      } else {
         g.fill(hcx + 6, y0 + 16, hcx + 74, y0 + 18, HoloUi.argb(0.95F, 2943221));
      }

      Minecraft mcTop = Minecraft.getInstance();
      int freePts = PerkManager.get(mcTop.player).perkPoints();
      if (freePts > 0) {
         String badge = "+" + freePts;
         this.drawSmallText(g, badge, skillsX + skillsW + 3, y0 + 5, 15773728, 0.96F * flick, 0.62F);
      }

      this.drawSmallText(g, "ARASAKA OS // v2.6", x0 + 8, y0 + 6, 14166846, 0.72F, 0.66F);
      String closeHint = "[" + HoloUi.key(SandevistanClient.getOpenCyberwareKey()) + " / ESC]";
      this.drawSmallText(g, closeHint, x1 - Math.round(this.font.width(closeHint) * 0.68F) - 8, y0 + 6, 2943221, 0.72F, 0.68F);
      if (this.skillsTab) {
         this.perkTreeView.render(g, this.font, x0, y0, this.imageWidth, this.imageHeight, mouseX, mouseY, now, flick);
      } else {
         this.drawCenterPreview(g, x0, y0, mouseX, mouseY, now, flick);
         this.drawImplantSlotCard(g, x0, y0, ImplantSlot.Kind.ARMS, "РУКИ", x0 + 150, y0 + 70, 12, true, now, flick);
         this.drawImplantSlotCard(g, x0, y0, ImplantSlot.Kind.BACK, "ОПЕРАЦИОННАЯ СИСТЕМА", x0 + 168, y0 + 52, 20, true, now, flick);
         this.drawImplantSlotCard(g, x0, y0, ImplantSlot.Kind.HEAD, "ОПТИКА / ГОЛОВА", x0 + 184, y0 + 44, 18, false, now, flick);
         this.drawImplantSlotCard(g, x0, y0, ImplantSlot.Kind.SKIN, "КОЖА", x0 + 178, y0 + 74, 24, false, now, flick);
         this.drawImplantSlotCard(g, x0, y0, ImplantSlot.Kind.LEGS, "НОГИ", x0 + 184, y0 + 112, 18, false, now, flick);
         if (CyberdeckServer.hasCapri(Minecraft.getInstance().player)) {
            this.drawCapriSittingOnOsSlot(g, x0, y0, now, flick);
         }

         this.drawLeftLoadBar(g, x0 + 10, y0 + 24, 110, now, flick);
         this.drawRightArmorBar(g, x1 - 36, y0 + 24, 110, flick);
         this.drawBottomInventory(g, x0, y0, flick);
         this.drawNeuralStatusBox(g, x0 + 8, y0 + 146, 78, 76, flick);
         this.drawBonusesBox(g, x0 + 258, y0 + 146, 78, 76, flick);
         this.drawCapacityLimitWarning(g, x0, y0, now, flick);
      }
   }

   private void drawCenterPreview(GuiGraphics g, int x0, int y0, int mouseX, int mouseY, long now, float flick) {
      int px0 = x0 + 122;
      int py0 = y0 + 24;
      int px1 = x0 + 222;
      int py1 = y0 + 136;
      int pcx = (px0 + px1) / 2;
      g.fillGradient(px0, py0, px1, py1, 1880754192, -1878586606);
      HoloUi.scanlines(g, px0, py0, px1, py1, 2943221, 0.65F * flick);
      g.fill(px0 + 14, py1 - 12, px1 - 14, py1 - 11, HoloUi.argb(0.55F * flick, 2943221));
      g.fill(px0 + 24, py1 - 9, px1 - 24, py1 - 8, HoloUi.argb(0.3F * flick, 14166846));
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         renderRotatablePlayer(g, px0, py0, px1, py1 - 12, 46, 0.06F, mouseX, mouseY, mc.player, this.modelYawOffset);
      }

      String rotHint = String.format("◄ 360° (%d°) ►", Math.round((this.modelYawOffset % 360.0F + 360.0F) % 360.0F));
      int rw = Math.round(this.font.width(rotHint) * 0.62F);
      this.drawSmallText(g, rotHint, pcx - rw / 2, py1 - 7, this.draggingModel ? 2943221 : 8038584, 0.85F, 0.62F);
   }

   private void drawCapriSittingOnOsSlot(GuiGraphics g, int x0, int y0, long now, float flick) {
      int slotCenterX = x0 + CyberwareMenu.slotX(ImplantSlot.Kind.BACK) + 8;
      int cardTopY = y0 + CyberwareMenu.slotY(ImplantSlot.Kind.BACK) - 3;
      int size = 46;
      int hx = slotCenterX - size / 2;
      int hy = cardTopY - Math.round(size * 0.63F);
      g.blit(CapriSprites.SIT_EDGE, hx, hy, 0.0F, 0.0F, size, size, 1254, 1254);
   }

   private static void renderRotatablePlayer(
      GuiGraphics g, int x0, int y0, int x1, int y1, int size, float yOffset, float mouseX, float mouseY, LivingEntity entity, float yawOffset
   ) {
      float cx = (x0 + x1) * 0.5F;
      float cy = (y0 + y1) * 0.5F;
      float xAngle = (float)Math.atan((cx - mouseX) / 40.0F);
      float yAngle = (float)Math.atan((cy - mouseY) / 40.0F);
      Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI);
      Quaternionf camRot = new Quaternionf().rotateX(yAngle * 18.0F * (float) (Math.PI / 180.0));
      pose.mul(camRot);
      float prevBodyRot = entity.yBodyRot;
      float prevBodyRotO = entity.yBodyRotO;
      float prevYRot = entity.getYRot();
      float prevXRot = entity.getXRot();
      float prevYRotO = entity.yRotO;
      float prevXRotO = entity.xRotO;
      float prevHeadRot = entity.yHeadRot;
      float prevHeadRotO = entity.yHeadRotO;
      try {
         float bodyRot = 180.0F + yawOffset + xAngle * 18.0F;
         entity.yBodyRot = bodyRot;
         entity.yBodyRotO = bodyRot;
         entity.setYRot(bodyRot + xAngle * 18.0F);
         entity.setXRot(-yAngle * 18.0F);
         entity.yRotO = entity.getYRot();
         entity.xRotO = entity.getXRot();
         entity.yHeadRot = entity.getYRot();
         entity.yHeadRotO = entity.getYRot();
         float entityScale = Math.max(0.01F, entity.getScale());
         Vector3f trans = new Vector3f(0.0F, entity.getBbHeight() / 2.0F + yOffset * entityScale, 0.0F);
         g.enableScissor(x0, y0, x1, y1);
         InventoryScreen.renderEntityInInventory(g, cx, cy, size / entityScale, trans, pose, camRot, entity);
      } finally {
         entity.yBodyRot = prevBodyRot;
         entity.yBodyRotO = prevBodyRotO;
         entity.setYRot(prevYRot);
         entity.setXRot(prevXRot);
         entity.yRotO = prevYRotO;
         entity.xRotO = prevXRotO;
         entity.yHeadRot = prevHeadRot;
         entity.yHeadRotO = prevHeadRotO;
         g.disableScissor();
      }
   }

   private void drawImplantSlotCard(
      GuiGraphics g,
      int x0,
      int y0,
      ImplantSlot.Kind kind,
      String title,
      int anchorX,
      int anchorY,
      int elbowOffset,
      boolean leftSide,
      long now,
      float flick
   ) {
      int sx = x0 + CyberwareMenu.slotX(kind) - 1;
      int sy = y0 + CyberwareMenu.slotY(kind) - 1;
      int sw = 18;
      int sh = 18;
      boolean filled = ((CyberwareMenu)this.menu).getSlot(kind.containerIndex).hasItem();
      int lineStartX = leftSide ? sx + sw + 2 : sx - 2;
      int lineStartY = sy + sh / 2;
      int elbowX = leftSide ? sx + sw + elbowOffset : sx - elbowOffset;
      int lineCol = HoloUi.argb((filled ? 0.65F : 0.3F) * flick, filled ? 15773728 : 2943221);
      drawHLine(g, lineStartX, elbowX, lineStartY, lineCol);
      drawVLine(g, elbowX, lineStartY, anchorY, lineCol);
      drawHLine(g, elbowX, anchorX, anchorY, lineCol);
      g.fill(anchorX - 2, anchorY - 2, anchorX + 2, anchorY + 2, HoloUi.argb(0.95F * flick, 2943221));
      g.fill(anchorX - 1, anchorY - 1, anchorX + 1, anchorY + 1, -1);
      float labelScale = title.length() > 14 ? 0.52F : 0.6F;
      int tw = Math.round(this.font.width(title) * labelScale);
      int lx = leftSide ? Math.max(x0 + 56, sx + sw + 8 - tw) : sx;
      int ly = sy - 9;
      if (filled) {
         g.fill(lx - 4, ly + 2, lx - 2, ly + 4, HoloUi.argb(flick, 2943221));
      }

      this.drawSmallText(g, title, lx, ly, 14166846, 0.95F * flick, labelScale);
      int cardX0 = sx - 3;
      int cardY0 = sy - 2;
      int cardX1 = sx + sw + 3;
      int cardY1 = sy + sh + 2;
      int accent = filled ? 15773728 : 2943221;
      HoloUi.glow(g, cardX0, cardY0, cardX1, cardY1, accent, (filled ? 0.16F : 0.08F) * flick, 2);
      g.fill(cardX0, cardY0, cardX1, cardY1, HoloUi.argb(0.82F, 791322));
      g.fill(cardX0, cardY0, cardX0 + 2, cardY1, HoloUi.argb(filled ? 0.95F : 0.45F, accent));
      int frame = HoloUi.argb(filled ? 0.72F : 0.42F, filled ? 15773728 : 2943221);
      g.fill(cardX0, cardY0, cardX1, cardY0 + 1, frame);
      g.fill(cardX0, cardY1 - 1, cardX1 - 4, cardY1, frame);
      g.fill(cardX1 - 1, cardY0, cardX1, cardY1 - 4, frame);
      int cutCol = HoloUi.argb(0.92F * flick, 2943221);

      for (int i = 0; i < 4; i++) {
         g.fill(cardX1 - 1 - i, cardY1 - 4 + i, cardX1 - i, cardY1 - 3 + i, cutCol);
      }

      if (!filled) {
         ImplantSlotUi.draw(g, sx, sy, kind, false, now);
      } else {
         g.fill(sx, sy, sx + sw, sy + sh, 1158814498);
      }
   }

   private void drawLeftLoadBar(GuiGraphics g, int x, int y, int height, long now, float flick) {
      Minecraft mc = Minecraft.getInstance();
      int load = CyberwareCapacity.totalLoad(mc.player);
      int maxCap = CyberwareCapacity.maxCapacity(mc.player);
      boolean overloaded = load >= 81;
      int previewProj = this.computeOverLimitPreview(mc.player);
      boolean overLimit = previewProj > maxCap || now < this.limitWarningUntilMs;
      int totalSegs = 25;
      int overloadSegs = Math.max(5, Math.round((float)(maxCap - 81 + 1) / maxCap * totalSegs));
      int loadSegs = Mth.clamp(Math.round((float)load / maxCap * totalSegs), 0, totalSegs);
      this.drawSmallText(g, "НАГРУЗКА", x, y - 2, overLimit ? 16725304 : 15773728, 0.9F, 0.56F);
      int barX = x + 6;
      int barW = 12;
      int segTop = y + 8;
      int segStep = 4;

      for (int i = 0; i < totalSegs; i++) {
         int sy = segTop + (totalSegs - 1 - i) * segStep;
         boolean inOverload = i >= totalSegs - overloadSegs;
         boolean active = i < loadSegs;
         int col = inOverload ? 16725304 : 15773728;
         int w = inOverload && active ? barW + 4 : barW;
         if (active) {
            g.fill(barX, sy, barX + w, sy + 2, HoloUi.argb(0.92F * flick, col));
         } else {
            g.fill(barX, sy, barX + barW, sy + 2, HoloUi.argb(0.22F, inOverload ? 14166846 : 15773728));
         }
      }

      int indicatorY = segTop + (totalSegs - Math.max(1, loadSegs)) * segStep;
      String badge = load + "%";
      int bx = barX + barW + 4;
      int bw = Math.round(this.font.width(badge) * 0.62F) + 4;
      int badgeCol = !overLimit && !overloaded ? 15773728 : 16725304;
      g.fill(bx, indicatorY - 2, bx + bw, indicatorY + 6, HoloUi.argb(0.92F, badgeCol));
      this.drawSmallText(g, badge, bx + 2, indicatorY, 657167, 1.0F, 0.62F);
   }

   private int computeOverLimitPreview(Player player) {
      if (player == null) {
         return 0;
      }

      ItemStack candidate = ((CyberwareMenu)this.menu).getCarried();
      if (candidate.isEmpty() && this.hoveredSlot != null && this.hoveredSlot.index >= 5) {
         candidate = this.hoveredSlot.getItem();
      }

      if (!candidate.isEmpty() && ImplantSlot.isAnyImplant(candidate)) {
         for (ImplantSlot.Kind kind : ImplantSlot.Kind.values()) {
            if (candidate.is(kind.tag)) {
               return CyberwareCapacity.projectedLoad(player, kind, candidate);
            }
         }

         return 0;
      } else {
         return 0;
      }
   }

   private void drawCapacityLimitWarning(GuiGraphics g, int x0, int y0, long now, float flick) {
      Minecraft mc = Minecraft.getInstance();
      int maxCap = CyberwareCapacity.maxCapacity(mc.player);
      int proj = this.computeOverLimitPreview(mc.player);
      boolean active = proj > maxCap;
      if (!active && now < this.limitWarningUntilMs) {
         proj = this.limitWarningProjected;
         active = true;
      }

      if (active) {
         float blink = now / 150L % 2L == 0L ? 1.0F : 0.72F;
         String msg = "!! ЛИМИТ НАГРУЗКИ: " + proj + "% / " + maxCap + "% !!";
         int cx = x0 + this.imageWidth / 2;
         int wy = y0 + 135;
         int mw = Math.round(this.font.width(msg) * 0.62F) + 10;
         g.fill(cx - mw / 2, wy, cx + mw / 2, wy + 10, HoloUi.argb(0.9F * blink, 7999514));
         g.fill(cx - mw / 2, wy, cx + mw / 2, wy + 1, HoloUi.argb(flick, 16725304));
         this.drawSmallText(g, msg, cx - Math.round(this.font.width(msg) * 0.62F) / 2, wy + 2, 16773874, blink, 0.62F);
      }
   }

   private void drawRightArmorBar(GuiGraphics g, int x, int y, int height, float flick) {
      Minecraft mc = Minecraft.getInstance();
      int armor = mc.player != null ? mc.player.getArmorValue() : 0;
      boolean shieldOn = mc.player != null && ModAttachments.isCognitiveShieldActive(mc.player);
      int totalSegs = 24;
      int filledSegs = Mth.clamp(armor, 0, totalSegs);
      int barCol = shieldOn ? 3800986 : 2943221;
      this.drawSmallText(g, "БРОНЯ", x + 2, y - 2, barCol, 0.92F, 0.58F);
      int barX = x + 12;
      int barW = 12;
      int segTop = y + 8;
      int segStep = 4;

      for (int i = 0; i < totalSegs; i++) {
         int sy = segTop + (totalSegs - 1 - i) * segStep;
         boolean active = i < filledSegs;
         if (active) {
            g.fill(barX, sy, barX + barW, sy + 2, HoloUi.argb(0.92F * flick, barCol));
         } else {
            g.fill(barX, sy, barX + barW, sy + 2, HoloUi.argb(0.2F, 2943221));
         }
      }

      int indicatorY = segTop + (totalSegs - Math.max(1, filledSegs)) * segStep;
      String val = String.valueOf(armor);
      int vw = Math.round(this.font.width(val) * 0.68F) + 6;
      int bx = barX - vw - 3;
      g.fill(bx, indicatorY - 2, bx + vw, indicatorY + 6, HoloUi.argb(0.92F, barCol));
      this.drawSmallText(g, val, bx + 3, indicatorY, 657167, 1.0F, 0.68F);
      if (shieldOn) {
         this.drawSmallText(g, "+ЩИТ", bx - 2, indicatorY + 8, 3800986, 0.95F, 0.54F);
      }
   }

   private void drawBottomInventory(GuiGraphics g, int x0, int y0, float flick) {
      int ix = x0 + 92 - 1;
      int iy = y0 + 148 - 1;
      int hy = y0 + 206 - 1;
      g.fill(ix - 3, iy - 3, ix + 162 + 3, hy + 18 + 3, -1341715696);
      g.fill(ix - 3, iy - 3, ix + 162 + 3, iy - 2, HoloUi.argb(0.45F * flick, 2943221));

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            drawInvCell(g, ix + col * 18, iy + row * 18, false);
         }
      }

      for (int col = 0; col < 9; col++) {
         drawInvCell(g, ix + col * 18, hy, true);
      }
   }

   private static void drawInvCell(GuiGraphics g, int x, int y, boolean hotbar) {
      g.fill(x, y, x + 17, y + 17, -938798568);
      int border = hotbar ? 1881991413 : 1160437952;
      g.fill(x, y, x + 17, y + 1, border);
      g.fill(x, y + 16, x + 17, y + 17, 890907188);
      g.fill(x, y, x + 1, y + 17, border);
      g.fill(x + 16, y, x + 17, y + 17, 890907188);
   }

   private void drawNeuralStatusBox(GuiGraphics g, int x, int y, int w, int h, float flick) {
      g.fill(x, y, x + w, y + h, -1475672048);
      g.fill(x, y, x + w, y + 1, HoloUi.argb(0.6F, 14166846));
      g.fill(x, y, x + 2, y + h, HoloUi.argb(0.8F, 14166846));
      this.drawSmallText(g, "НЕЙРОСЕТЬ", x + 5, y + 5, 14166846, 0.95F, 0.62F);
      int count = 0;

      for (int i = 0; i < 5; i++) {
         if (((CyberwareMenu)this.menu).getSlot(i).hasItem()) {
            count++;
         }
      }

      Minecraft mc = Minecraft.getInstance();
      int load = CyberwareCapacity.totalLoad(mc.player);
      int maxCap = CyberwareCapacity.maxCapacity(mc.player);
      boolean overloaded = CyberwareCapacity.isOverloaded(mc.player);
      this.drawSmallText(g, "СЛОТЫ: " + count + " / 5", x + 5, y + 17, 2943221, 0.9F, 0.58F);
      this.drawSmallText(g, "НАГР.: " + load + "% / " + maxCap + "%", x + 5, y + 27, overloaded ? 16725304 : 15773728, 0.9F, 0.54F);
      this.drawSmallText(
         g, "ПСИХОЗ: " + ClientSandevistanState.streak + " / 3", x + 5, y + 37, ClientSandevistanState.streak >= 2 ? 16725304 : 15773728, 0.9F, 0.58F
      );
      String status = ClientSandevistanState.psychosis()
         ? "СБОЙ ОС!"
         : (
            overloaded
               ? "ПЕРЕГРУЗ (+" + Math.round((float)(CyberwareCapacity.overloadBonusOf(mc.player) * 100.0)) + "%)"
               : (ClientSandevistanState.active ? "АКТИВЕН" : "НОРМА")
         );
      int osCol = ClientSandevistanState.psychosis() ? 16725304 : (overloaded ? 15773728 : (ClientSandevistanState.active ? 3800938 : 10148048));
      this.drawSmallText(g, "СТАТУС: " + status, x + 5, y + 47, osCol, 0.92F, 0.54F);
      this.drawSmallText(g, "SHIFT+ЛКМ: СТАВИТЬ", x + 5, y + 62, 8428200, 0.8F, 0.52F);
   }

   private void drawBonusesBox(GuiGraphics g, int x, int y, int w, int h, float flick) {
      g.fill(x, y, x + w, y + h, -1475932652);
      g.fill(x, y, x + w, y + 1, HoloUi.argb(0.65F, 2943221));
      g.fill(x + w - 2, y, x + w, y + h, HoloUi.argb(0.8F, 2943221));
      this.drawSmallText(g, "БОНУСЫ", x + 5, y + 5, 2943221, 0.95F, 0.62F);
      Minecraft mc = Minecraft.getInstance();
      Player player = mc.player;
      List<String> lines = new ArrayList<>();
      if (player != null) {
         ItemStack backStack = (ItemStack)player.getAttachedOrCreate(ModAttachments.IMPLANT);
         CyberdeckTier deck = CyberdeckTier.fromStack(backStack);
         if (backStack.is(ModItems.SANDEVISTAN_DAVID)) {
            lines.add("• EDGERUNNER [V] БЕЗ КД");
            lines.add("• МАКС. СЛОУМО / 75% НАГР.");
         } else if (backStack.is(ModItems.SANDEVISTAN)) {
            lines.add("• СЛОУМО 20x [V]");
         } else if (deck != null) {
            int maxRam = CyberdeckServer.maxRam(player, deck);
            lines.add("• " + maxRam + " RAM / СКАН [CAPS]");
            if (deck == CyberdeckTier.RIPPLER) {
               lines.add("• +30% RAM / +25% УРОН");
            } else if (deck == CyberdeckTier.CAPRI) {
               lines.add("• �§ЁРНЫЙ ЗАСЛОН / +35%");
               lines.add("• ПЕРЕХВАТ (<20% HP)");
            }
         }

         KiroshiType kiroshi = KiroshiServer.getType(player);
         if (kiroshi != null) {
            switch (kiroshi) {
               case BASIC:
                  lines.add("• СКАНЕР 48м / ЗУМ 4x");
                  break;
               case SENTRY:
                  lines.add("• СКАН/ВЗЛОМ 36м / РЕДСТ.");
                  lines.add("• +25% RAM В СКАНЕРЕ");
                  break;
               case ORACLE:
                  lines.add("• СКАН 20м (15с) СКВОЗЬ СТ.");
                  lines.add("• +10% УРОН ПРИОР. ЦЕЛИ");
                  break;
               case BASILISK:
                  lines.add("• ЗУМ 8x / +20% КРИТ");
                  lines.add("• -20% КД LUNGE КЛИНКОВ");
            }
         }

         MantisVariant mantis = MantisBladesServer.getVariant(player);
         GorillaVariant gorilla = GorillaArmsServer.getVariant(player);
         MonowireVariant monowire = MonowireServer.getVariant(player);
         if (mantis != null) {
            lines.add("• +" + (int)mantis.damageBonus + " КЛИНКИ [C]");
            if (mantis == MantisVariant.THERMAL) {
               lines.add("• ТЕРМО ПОДЖИГ");
            } else if (mantis == MantisVariant.ELECTRIC) {
               lines.add("• ШОК / ОГЛУШ.");
            } else {
               lines.add("• КРОВОТЕ�§ЕНИЕ");
            }
         } else if (gorilla != null) {
            lines.add("• +" + String.format("%.1f", gorilla.damageBonus) + " УРОН РУК");
            if (gorilla == GorillaVariant.THERMAL) {
               lines.add("• ТЕРМО SLAM");
            } else if (gorilla == GorillaVariant.ELECTRIC) {
               lines.add("• ЦЕПНОЙ РАЗРЯД");
            } else {
               lines.add("• ПРОБИТИЕ БРОНИ");
            }
         } else if (monowire != null) {
            lines.add("• ХЛЫСТ 5м [C]");
            if (monowire == MonowireVariant.THERMAL) {
               lines.add("• ОГНЕННАЯ ДУГА");
            } else if (monowire == MonowireVariant.ELECTRIC) {
               lines.add("• ЭЛЕКТРО ШОК");
            } else {
               lines.add("• ВЫСОКИЙ КРИТ");
            }
         } else {
            PlsVariant pls = PlsServer.getVariant(player);
            if (pls != null) {
               lines.add("• PLS [" + HoloUi.key(SandevistanClient.getPlsFireKey()) + "] " + pls.baseExplosionPower + "/" + pls.chargedExplosionPower + "f");
               lines.add("• " + pls.ruTag);
            }
         }

         if (FortifiedAnklesServer.hasFortifiedAnkles(player)) {
            lines.add("• +3 БРОНЯ / ПРЫЖОК");
         } else if (LeeroyLigamentServer.hasLeeroyLigament(player)) {
            lines.add("• +25% СКР / РЫВОК");
         }

         SkinImplantType skin = SkinImplantServer.getType(player);
         if (skin != null) {
            switch (skin) {
               case COGNITIVE_MESH:
                  lines.add(ModAttachments.isCognitiveShieldActive(player) ? "• +9 БР (ЭНЕРГОЩИТ!)" : "• +3 БР / ЩИТ <50%");
                  break;
               case CARAPACE:
                  lines.add("• +6 БР / +2 ТВ / КБ");
                  break;
               case NANO_PLATING:
                  lines.add("• +4 БР / РИКОШЕТ");
            }
         }

         if (CyberwareCapacity.isOverloaded(player)) {
            int pct = Math.round((float)(CyberwareCapacity.overloadBonusOf(player) * 100.0));
            lines.add("• +" + pct + "% УРОН И СКР.");
         }
      }

      if (lines.isEmpty()) {
         this.drawSmallText(g, "НЕТ АКТИВНЫХ", x + 5, y + 20, 6322308, 0.85F, 0.56F);
         this.drawSmallText(g, "ИМПЛАНТОВ", x + 5, y + 30, 6322308, 0.85F, 0.56F);
      } else {
         int maxLines = Math.min(7, lines.size());

         for (int i = 0; i < maxLines; i++) {
            this.drawSmallText(g, lines.get(i), x + 4, y + 16 + i * 8, 12381944, 0.9F, 0.52F);
         }
      }
   }

   @Override
   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      super.render(g, mouseX, mouseY, partialTick);
      this.renderTooltip(g, mouseX, mouseY);
      if (!this.skillsTab) {
         for (ImplantSlot.Kind kind : ImplantSlot.Kind.values()) {
            if (!((CyberwareMenu)this.menu).getSlot(kind.containerIndex).hasItem()) {
               int sx = this.leftPos + CyberwareMenu.slotX(kind) - 1;
               int sy = this.topPos + CyberwareMenu.slotY(kind) - 1;
               if (mouseX >= sx && mouseX < sx + 18 && mouseY >= sy && mouseY < sy + 18) {
                  g.renderTooltip(this.font, Component.literal("§b" + kind.label), mouseX, mouseY);
                  break;
               }
            }
         }
      }
   }

   private void drawSmallText(GuiGraphics g, String text, int x, int y, int rgb, float alpha, float scale) {
      g.pose().pushPose();
      g.pose().translate((float)x, (float)y, 0.0F);
      g.pose().scale(scale, scale, 1.0F);
      HoloUi.text(g, this.font, text, 0, 0, rgb, alpha);
      g.pose().popPose();
   }

   private static void drawHLine(GuiGraphics g, int xA, int xB, int y, int color) {
      g.fill(Math.min(xA, xB), y, Math.max(xA, xB) + 1, y + 1, color);
   }

   private static void drawVLine(GuiGraphics g, int x, int yA, int yB, int color) {
      g.fill(x, Math.min(yA, yB), x + 1, Math.max(yA, yB) + 1, color);
   }
}
