package com.smi7i.sandevistan.mixin.client;

import com.smi7i.sandevistan.client.AbstractContainerScreenAccessor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Class-mixin replacement for the old {@code @Accessor} interface (Connector-safe refmap). */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin implements AbstractContainerScreenAccessor {
   @Shadow
   protected int leftPos;

   @Shadow
   protected int topPos;

   @Shadow
   protected int imageWidth;

   @Shadow
   protected int imageHeight;

   @Override
   public int sandevistan$getLeftPos() {
      return this.leftPos;
   }

   @Override
   public int sandevistan$getTopPos() {
      return this.topPos;
   }

   @Override
   public int sandevistan$getImageWidth() {
      return this.imageWidth;
   }

   @Override
   public int sandevistan$getImageHeight() {
      return this.imageHeight;
   }
}
