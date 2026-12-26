package com.smi7i.sandevistan.client;

import java.util.Random;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2f;

public class SandevistanHudDistortion {
   private static final float MAX_SHIFT = 9.0F;
   private static final float MAX_SHEAR = 0.3F;
   private static final float SWAY = 3.0F;
   private static final long FRAME_MS = 70L;
   private static final ResourceLocation[] DISTORTED = new ResourceLocation[]{
      VanillaHudElements.CROSSHAIR,
      VanillaHudElements.HOTBAR,
      VanillaHudElements.ARMOR_BAR,
      VanillaHudElements.HEALTH_BAR,
      VanillaHudElements.FOOD_BAR,
      VanillaHudElements.AIR_BAR,
      VanillaHudElements.MOUNT_HEALTH,
      VanillaHudElements.INFO_BAR,
      VanillaHudElements.EXPERIENCE_LEVEL,
      VanillaHudElements.HELD_ITEM_TOOLTIP,
      VanillaHudElements.MOB_EFFECTS,
      VanillaHudElements.OVERLAY_MESSAGE
   };

   public static void init() {
      for (ResourceLocation id : DISTORTED) {
         int salt = id.hashCode();
         HudElementRegistry.replaceElement(id, original -> (graphics, deltaTracker) -> {
            float strength = SandevistanGlitchHud.strength(deltaTracker.getGameTimeDeltaPartialTick(true));
            if (strength <= 0.02F) {
               original.extractRenderState(graphics, deltaTracker);
            } else {
               graphics.pose().pushMatrix();
               distort(graphics, strength, salt);

               try {
                  original.extractRenderState(graphics, deltaTracker);
               } finally {
                  graphics.pose().popMatrix();
               }
            }
         });
      }
   }

   static void distort(GuiGraphicsExtractor graphics, float strength, int salt) {
      Minecraft mc = Minecraft.getInstance();
      float w = mc.getWindow().getGuiScaledWidth();
      float h = mc.getWindow().getGuiScaledHeight();
      long now = System.currentTimeMillis();
      Random random = new Random(now / 70L * 1000003L + salt);
      float time = (float)(now % 1000000L) / 1000.0F;
      float dx = Mth.sin(time * 2.3F + salt) * 3.0F * strength;
      float dy = Mth.sin(time * 1.7F + salt * 0.5F) * 3.0F * 0.5F * strength;
      if (random.nextFloat() < 0.25F + 0.6F * strength) {
         dx += (random.nextFloat() * 2.0F - 1.0F) * 9.0F * strength;
         dy += (random.nextFloat() * 2.0F - 1.0F) * 9.0F * 0.4F * strength;
      }

      graphics.pose().translate(dx, dy);
      if (random.nextFloat() < 0.35F * strength) {
         float shear = (random.nextFloat() * 2.0F - 1.0F) * 0.3F * strength;
         graphics.pose().translate(w / 2.0F, h);
         graphics.pose().mul(new Matrix3x2f(1.0F, 0.0F, shear, 1.0F, 0.0F, 0.0F));
         graphics.pose().translate(-w / 2.0F, -h);
      }
   }
}
