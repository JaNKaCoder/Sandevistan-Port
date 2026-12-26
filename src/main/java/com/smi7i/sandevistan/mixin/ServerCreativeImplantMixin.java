package com.smi7i.sandevistan.mixin;

import com.smi7i.sandevistan.ImplantSlot;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerCreativeImplantMixin {
   @Shadow
   public ServerPlayer player;

   @Inject(
      method = "handleSetCreativeModeSlot",
      cancellable = true,
      at = @At(
         value = "INVOKE",
         shift = Shift.AFTER,
         target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V"
      )
   )
   private void sandevistan$creativeImplantSlot(ServerboundSetCreativeModeSlotPacket packet, CallbackInfo ci) {
      int slotNum = packet.slotNum();
      if (slotNum >= 46 && slotNum <= 50) {
         ci.cancel();
         if (this.player.hasInfiniteMaterials()) {
            ItemStack stack = packet.itemStack();
            if (stack.isEmpty() || ImplantSlot.isValidForMenuIndex(slotNum, stack) && stack.getCount() <= 1) {
               if (this.player.inventoryMenu.slots.size() > slotNum) {
                  this.player.inventoryMenu.getSlot(slotNum).setByPlayer(stack);
                  this.player.inventoryMenu.setRemoteSlot(slotNum, stack);
                  this.player.inventoryMenu.broadcastChanges();
               }
            }
         }
      }
   }
}
