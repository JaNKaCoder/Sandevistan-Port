package com.smi7i.sandevistan.mixin.client;

import com.smi7i.sandevistan.ImplantSlot;
import com.smi7i.sandevistan.client.CyberwareTooltipCard;
import com.smi7i.sandevistan.client.CyberwareTooltipClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import com.smi7i.sandevistan.shim.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Container screens (inventory, creative tab, etc.) render hovered item tooltips through the
 * list/component overload; intercept implant slots and draw the holographic card instead.
 */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenCyberwareTooltipMixin {
    @Shadow
    protected Slot hoveredSlot;

    @Inject(method = "renderTooltip(Lnet/minecraft/client/gui/GuiGraphics;II)V", at = @At("HEAD"), cancellable = true)
    private void sandevistan$cyberwareCard(GuiGraphics graphics, int mouseX, int mouseY, CallbackInfo ci) {
        if (this.hoveredSlot == null || !this.hoveredSlot.hasItem()) {
            return;
        }
        ItemStack stack = this.hoveredSlot.getItem();
        if (!ImplantSlot.isAnyImplant(stack)) {
            return;
        }
        GuiGraphicsExtractor extractor = new GuiGraphicsExtractor(graphics);
        try {
            CyberwareTooltipCard.render(extractor, Minecraft.getInstance().font, stack.copy(),
                    CyberwareTooltipClient.isEquippedReference(stack), mouseX, mouseY);
        } finally {
            extractor.closeFrame();
        }
        ci.cancel();
    }
}
