package com.smi7i.sandevistan.mixin.client;

import com.smi7i.sandevistan.client.SlotAccessor;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Class-mixin replacement for the old {@code @Accessor} interface: Sinytra Connector does not
 * remap accessor field names from intermediary in the refmap, but remaps {@code @Shadow} fields
 * normally.
 */
@Mixin(Slot.class)
public abstract class SlotMixin implements SlotAccessor {
   @Shadow
   @Mutable
   public int x;

   @Shadow
   @Mutable
   public int y;

   @Override
   public void sandevistan$setX(int value) {
      this.x = value;
   }

   @Override
   public void sandevistan$setY(int value) {
      this.y = value;
   }
}
