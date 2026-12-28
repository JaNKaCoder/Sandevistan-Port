package com.smi7i.sandevistan;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class ArasakaCaseBlock extends BaseEntityBlock {
   public static final MapCodec<ArasakaCaseBlock> CODEC = simpleCodec(ArasakaCaseBlock::new);
   public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
   private static final VoxelShape SHAPE_NS = Block.box(1.0, 0.0, 2.5, 15.0, 7.0, 13.5);
   private static final VoxelShape SHAPE_EW = Block.box(2.5, 0.0, 1.0, 13.5, 7.0, 15.0);

   public ArasakaCaseBlock(Properties properties) {
      super(properties);
      this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH));
   }

   protected MapCodec<? extends BaseEntityBlock> codec() {
      return CODEC;
   }

   protected RenderShape getRenderShape(BlockState state) {
      return RenderShape.INVISIBLE;
   }

   protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      Direction dir = (Direction)state.getValue(FACING);
      return dir != Direction.EAST && dir != Direction.WEST ? SHAPE_NS : SHAPE_EW;
   }

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      return (BlockState)this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
   }

   protected BlockState rotate(BlockState state, Rotation rotation) {
      return (BlockState)state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
   }

   protected BlockState mirror(BlockState state, Mirror mirror) {
      return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING});
   }

   private static final String CONTENTS_TAG = "arasaka_case_contents";

   public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      super.setPlacedBy(level, pos, state, placer, stack);
      if (!level.isClientSide() && level.getBlockEntity(pos) instanceof ArasakaCaseBlockEntity be) {
         CustomData custom = stack.get(DataComponents.CUSTOM_DATA);
         if (custom != null) {
            CompoundTag tag = custom.copyTag();
            if (tag.contains(CONTENTS_TAG, 10)) {
               // The case was picked up after being opened: restore its exact contents and do not
               // re-roll the sealed loot tier.
               be.loadFromItem(tag.getCompound(CONTENTS_TAG), level.registryAccess());
               return;
            }

            int tier = tag.getInt("arasaka_loot_tier");
            if (tier > 0) {
               be.setPendingLootTier(tier);
            }
         }
      }
   }

   @Override
   protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
      BlockEntity blockEntity = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
      List<ItemStack> drops = super.getDrops(state, builder);
      if (blockEntity instanceof ArasakaCaseBlockEntity caseBe) {
         HolderLookup.Provider registries = builder.getLevel().registryAccess();
         for (ItemStack drop : drops) {
            if (drop.is(ModBlocks.ARASAKA_CASE_ITEM)) {
               CompoundTag contents = caseBe.saveForItem(registries);
               CustomData.update(DataComponents.CUSTOM_DATA, drop, tag -> tag.put(CONTENTS_TAG, contents));
               break;
            }
         }
      }

      return drops;
   }

   @Override
   public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
      // Vanilla shulker-box behaviour: creative breaking does not invoke loot drops, so drop the
      // case item with its stored contents explicitly to avoid deleting items.
      if (!level.isClientSide() && player.isCreative() && level.getBlockEntity(pos) instanceof ArasakaCaseBlockEntity be && be.hasStoredContents()) {
         ItemStack stack = new ItemStack(ModBlocks.ARASAKA_CASE_ITEM);
         CompoundTag contents = be.saveForItem(level.registryAccess());
         CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.put(CONTENTS_TAG, contents));
         ItemEntity item = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack);
         item.setDefaultPickUpDelay();
         level.addFreshEntity(item);
      }

      return super.playerWillDestroy(level, pos, state, player);
   }

   protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
      if (level.isClientSide()) {
         return InteractionResult.SUCCESS;
      }

      if (level.getBlockEntity(pos) instanceof ArasakaCaseBlockEntity be) {
         if (level instanceof ServerLevel serverLevel) {
            be.generatePendingLootIfNeeded(serverLevel, player instanceof ServerPlayer sp ? sp : null);
         }

         player.openMenu(be);
      }

      return InteractionResult.CONSUME;
   }

   @Override
   protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
      if (!state.is(newState.getBlock())) {
         level.updateNeighbourForOutputSignal(pos, state.getBlock());
      }

      super.onRemove(state, level, pos, newState, movedByPiston);
   }

   @Nullable
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new ArasakaCaseBlockEntity(pos, state);
   }

   @Nullable
   public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
      return level.isClientSide() ? createTickerHelper(type, ModBlocks.ARASAKA_CASE_BE, ArasakaCaseBlockEntity::lidAnimateTick) : null;
   }
}
