package com.smi7i.sandevistan.mixin.client;

import com.smi7i.sandevistan.ImplantSlot;
import com.smi7i.sandevistan.client.CyberwareTooltipCard;
import com.smi7i.sandevistan.client.CyberwareTooltipClient;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import com.smi7i.sandevistan.shim.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.21.1 hook for the original GuiGraphicsExtractorMixin: replaces the vanilla item tooltip with
 * the holographic cyberware card for every implant item.
 */
@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsCyberwareTooltipMixin {
    @Inject(method = "renderTooltip(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V",
            at = @At("HEAD"), cancellable = true)
    private void sandevistan$cyberwareCard(Font font, ItemStack stack, int mouseX, int mouseY, CallbackInfo ci) {
        if (stack == null || stack.isEmpty() || !ImplantSlot.isAnyImplant(stack)) {
            return;
        }
        GuiGraphicsExtractor extractor = new GuiGraphicsExtractor((GuiGraphics)(Object)this);
        try {
            CyberwareTooltipCard.render(extractor, font, stack.copy(),
                    CyberwareTooltipClient.isEquippedReference(stack), mouseX, mouseY);
        } finally {
            extractor.closeFrame();
        }
        ci.cancel();
    }

    /**
     * JEI and other NeoForge tooltip pipelines render through renderTooltipInternal with a
     * pre-built tooltip component list. The stack captured by NeoForgeTooltipHookMixin lets us
     * draw the same holographic card there instead of the legacy text tooltip.
     */
    @Inject(method = "renderTooltipInternal", at = @At("HEAD"), cancellable = true)
    private void sandevistan$externalCyberwareCard(
            Font font, List<?> tooltipComponents, int mouseX, int mouseY,
            ClientTooltipPositioner positioner, CallbackInfo ci) {
        ItemStack stack = CyberwareTooltipCard.takeExternalTooltipStack();
        if (stack == null || stack.isEmpty() || !ImplantSlot.isAnyImplant(stack)) {
            return;
        }
        GuiGraphicsExtractor extractor = new GuiGraphicsExtractor((GuiGraphics)(Object)this);
        try {
            CyberwareTooltipCard.render(extractor, font, stack.copy(),
                    CyberwareTooltipClient.isEquippedReference(stack), mouseX, mouseY);
        } finally {
            extractor.closeFrame();
        }
        ci.cancel();
    }
}
