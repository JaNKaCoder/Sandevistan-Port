package com.smi7i.sandevistan;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.ChestLidController;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.entity.LidBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.HolderLookup;
import org.jetbrains.annotations.Nullable;

public class ArasakaCaseBlockEntity extends RandomizableContainerBlockEntity implements LidBlockEntity {
   public static final int SLOT_COUNT = 9;
   private static final int EVENT_SET_OPEN_COUNT = 1;
   private NonNullList<ItemStack> items = NonNullList.withSize(9, ItemStack.EMPTY);
   private int pendingLootTier = 0;
   private final ChestLidController lidController = new ChestLidController();
   private final ContainerOpenersCounter openersCounter = new ContainerOpenersCounter() {
      protected void onOpen(Level level, BlockPos pos, BlockState state) {
         level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.35, pos.getZ() + 0.5, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.55F, 1.35F);
         level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.35, pos.getZ() + 0.5, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.25F, 1.7F);
      }

      protected void onClose(Level level, BlockPos pos, BlockState state) {
         level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.35, pos.getZ() + 0.5, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.55F, 1.25F);
      }

      protected void openerCountChanged(Level level, BlockPos pos, BlockState state, int prevCount, int newCount) {
         level.blockEvent(pos, state.getBlock(), 1, newCount);
      }

      public boolean isOwnContainer(Player player) {
         if (player.containerMenu instanceof ChestMenu menu) {
            Container container = menu.getContainer();
            return container == ArasakaCaseBlockEntity.this;
         } else {
            return false;
         }
      }
   };

   public ArasakaCaseBlockEntity(BlockPos pos, BlockState state) {
      super(ModBlocks.ARASAKA_CASE_BE, pos, state);
   }

   public void setPendingLootTier(int tier) {
      this.pendingLootTier = tier;
      this.setChanged();
   }

   /** Serialises the case inventory into a block-item tag so loot survives breaking/replacing the case. */
   public CompoundTag saveForItem(HolderLookup.Provider registries) {
      CompoundTag tag = new CompoundTag();
      ContainerHelper.saveAllItems(tag, this.items, registries);
      if (this.pendingLootTier > 0) {
         tag.putInt("PendingLootTier", this.pendingLootTier);
      }

      return tag;
   }

   public void loadFromItem(CompoundTag tag, HolderLookup.Provider registries) {
      this.items = NonNullList.withSize(this.getContainerSize(), ItemStack.EMPTY);
      ContainerHelper.loadAllItems(tag, this.items, registries);
      this.pendingLootTier = tag.getInt("PendingLootTier");
      this.setChanged();
   }

   public boolean hasStoredContents() {
      if (this.pendingLootTier > 0) {
         return true;
      }

      for (ItemStack stack : this.items) {
         if (!stack.isEmpty()) {
            return true;
         }
      }

      return false;
   }

   public void generatePendingLootIfNeeded(ServerLevel level, @Nullable ServerPlayer opener) {
      if (this.pendingLootTier > 0) {
         int tier = this.pendingLootTier;
         this.pendingLootTier = 0;
         if (opener != null) {
            PerkManager.addReputation(opener, tier >= 3 ? 10 : (tier == 2 ? 6 : 4));
            PerkManager.addStreetCred(opener, tier >= 3 ? 25 : (tier == 2 ? 15 : 10));
         }

         RandomSource rand = level.getRandom();
         switch (tier) {
            case 1:
               this.setItem(1, new ItemStack(ModItems.ITEM_COMPONENT_TIER1, 3 + rand.nextInt(4)));
               this.setItem(4, new ItemStack(ModItems.ITEM_COMPONENT_TIER2, 1 + rand.nextInt(3)));
               if (rand.nextFloat() < 0.45F) {
                  this.setItem(7, new ItemStack(ModItems.IMMUNOBLOCKER, 1));
               }
               break;
            case 2:
               this.setItem(1, new ItemStack(ModItems.ITEM_COMPONENT_TIER3, 2 + rand.nextInt(3)));
               this.setItem(4, new ItemStack(ModItems.ITEM_COMPONENT_TIER4, 1 + rand.nextInt(2)));
               this.setItem(7, new ItemStack(ModItems.IMMUNOBLOCKER, 1 + rand.nextInt(2)));
               break;
            case 3:
               this.setItem(1, new ItemStack(ModItems.ITEM_COMPONENT_TIER5, 2 + rand.nextInt(3)));
               this.setItem(2, new ItemStack(ModItems.ITEM_COMPONENT_TIER4, 2 + rand.nextInt(3)));
               this.setItem(7, new ItemStack(ModItems.IMMUNOBLOCKER, 2));
               CyberwareWorldState state = CyberwareWorldState.get(level.getServer());
               if (rand.nextFloat() < 0.6F) {
                  ItemStack unique = state.claimNextUniqueEdgerunner(rand);
                  if (!unique.isEmpty()) {
                     this.setItem(4, unique);
                     level.playSound(
                        null,
                        this.worldPosition.getX() + 0.5,
                        this.worldPosition.getY() + 0.5,
                        this.worldPosition.getZ() + 0.5,
                        SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                        SoundSource.BLOCKS,
                        0.7F,
                        1.15F
                     );
                  } else {
                     this.setItem(4, new ItemStack(ModItems.ITEM_COMPONENT_TIER5, 3 + rand.nextInt(3)));
                  }
               } else {
                  this.setItem(4, new ItemStack(ModItems.ITEM_COMPONENT_TIER5, 2 + rand.nextInt(3)));
               }
         }

         this.setChanged();
      }
   }

   public int getContainerSize() {
      return 9;
   }

   protected Component getDefaultName() {
      return Component.translatable("container.sandevistan.arasaka_case");
   }

   protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
      super.loadAdditional(tag, registries);
      this.items = NonNullList.withSize(this.getContainerSize(), ItemStack.EMPTY);
      if (this.lootTable == null) {
         ContainerHelper.loadAllItems(tag, this.items, registries);
      } else {
         this.lootTableSeed = tag.getLong("LootTableSeed");
      }

      this.pendingLootTier = tag.getInt("PendingLootTier");
   }

   protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
      super.saveAdditional(tag, registries);
      if (this.lootTable == null) {
         ContainerHelper.saveAllItems(tag, this.items, registries);
      } else {
         tag.putLong("LootTableSeed", this.lootTableSeed);
      }

      if (this.pendingLootTier > 0) {
         tag.putInt("PendingLootTier", this.pendingLootTier);
      }
   }

   public static void lidAnimateTick(Level level, BlockPos pos, BlockState state, ArasakaCaseBlockEntity be) {
      be.lidController.tickLid();
   }

   public boolean triggerEvent(int id, int type) {
      if (id == 1) {
         this.lidController.shouldBeOpen(type > 0);
         return true;
      } else {
         return super.triggerEvent(id, type);
      }
   }

   public void startOpen(Player user) {
      if (!this.remove && !user.isSpectator()) {
         this.openersCounter.incrementOpeners(user, this.getLevel(), this.getBlockPos(), this.getBlockState());
      }
   }

   public void stopOpen(Player user) {
      if (!this.remove && !user.isSpectator()) {
         this.openersCounter.decrementOpeners(user, this.getLevel(), this.getBlockPos(), this.getBlockState());
      }
   }

   protected NonNullList<ItemStack> getItems() {
      return this.items;
   }

   protected void setItems(NonNullList<ItemStack> items) {
      this.items = items;
   }

   public float getOpenNess(float partialTick) {
      return this.lidController.getOpenness(partialTick);
   }

   protected AbstractContainerMenu createMenu(int syncId, Inventory playerInventory) {
      return new ChestMenu(MenuType.GENERIC_9x1, syncId, playerInventory, this, 1);
   }
}
