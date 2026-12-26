package com.smi7i.sandevistan.mixin.client;

import com.smi7i.sandevistan.client.CyberwareTooltipCard;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Optional NeoForge hook (skipped on Fabric and when NeoForge is absent via {@link Pseudo}).
 *
 * <p>JEI builds item tooltips directly on NeoForge and bypasses the vanilla ItemStack overload of
 * GuiGraphics.renderTooltip. Those pipelines pass the hovered ItemStack through ClientHooks before
 * calling GuiGraphics.renderTooltipInternal, so remember that stack and let
 * GuiGraphicsCyberwareTooltipMixin draw the holographic cyberware card there.</p>
 */
@Pseudo
@Mixin(targets = "net.neoforged.neoforge.client.ClientHooks", remap = false)
public abstract class NeoForgeTooltipHookMixin {
   @Inject(
      method = "gatherTooltipComponents(Lnet/minecraft/world/item/ItemStack;Ljava/util/List;IIILnet/minecraft/client/gui/Font;)Ljava/util/List;",
      at = @At("HEAD"),
      require = 0
   )
   private static void sandevistan$captureTooltipStack(
      ItemStack stack, List<?> lines, int mouseX, int mouseY, int screenWidth, int screenHeight, Font font,
      CallbackInfoReturnable<List<?>> cir
   ) {
      CyberwareTooltipCard.captureExternalTooltipStack(stack);
   }

   @Inject(
      method = "gatherTooltipComponents(Lnet/minecraft/world/item/ItemStack;Ljava/util/List;Ljava/util/Optional;IIILnet/minecraft/client/gui/Font;)Ljava/util/List;",
      at = @At("HEAD"),
      require = 0
   )
   private static void sandevistan$captureTooltipStackWithComponent(
      ItemStack stack, List<?> lines, Optional<?> tooltipComponent, int mouseX, int mouseY, int screenWidth, int screenHeight, Font font,
      CallbackInfoReturnable<List<?>> cir
   ) {
      CyberwareTooltipCard.captureExternalTooltipStack(stack);
   }

   @Inject(
      method = "gatherTooltipComponentsFromElements(Lnet/minecraft/world/item/ItemStack;Ljava/util/List;IIILnet/minecraft/client/gui/Font;)Ljava/util/List;",
      at = @At("HEAD"),
      require = 0
   )
   private static void sandevistan$captureTooltipStackFromElements(
      ItemStack stack, List<?> elements, int mouseX, int mouseY, int screenWidth, int screenHeight, Font font,
      CallbackInfoReturnable<List<?>> cir
   ) {
      CyberwareTooltipCard.captureExternalTooltipStack(stack);
   }
}
