package com.smi7i.sandevistan;

import java.util.Set;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;

public final class ModBlocks {
   public static final ResourceKey<Block> SKY_SHARD_KEY = ResourceKey.create(Registries.BLOCK, Sandevistan.id("sky_shard"));
   public static final Block SKY_SHARD = (Block)Registry.register(
      BuiltInRegistries.BLOCK,
      SKY_SHARD_KEY,
      new Block(Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(1.2F, 3.0F).sound(SoundType.GLASS).lightLevel(state -> 7))
   );
   public static final ResourceKey<Block> SKY_SHARD_FLIP_KEY = ResourceKey.create(Registries.BLOCK, Sandevistan.id("sky_shard_flip"));
   public static final Block SKY_SHARD_FLIP = (Block)Registry.register(
      BuiltInRegistries.BLOCK,
      SKY_SHARD_FLIP_KEY,
      new Block(
         Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(1.2F, 3.0F).sound(SoundType.GLASS).lightLevel(state -> 7)
      )
   );
   public static final ResourceKey<Item> SKY_SHARD_ITEM_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("sky_shard"));
   public static final Item SKY_SHARD_ITEM = (Item)Registry.register(
      BuiltInRegistries.ITEM,
      SKY_SHARD_ITEM_KEY,
      new BlockItem(SKY_SHARD, new net.minecraft.world.item.Item.Properties())
   );
   public static final ResourceKey<Block> RIPPERDOC_TABLE_KEY = ResourceKey.create(Registries.BLOCK, Sandevistan.id("ripperdoc_table"));
   public static final Block RIPPERDOC_TABLE = (Block)Registry.register(
      BuiltInRegistries.BLOCK,
      RIPPERDOC_TABLE_KEY,
      new RipperdocTableBlock(
         Properties.of().mapColor(MapColor.METAL).strength(2.5F, 6.0F).sound(SoundType.METAL).lightLevel(state -> 6)
      )
   );
   public static final ResourceKey<Item> RIPPERDOC_TABLE_ITEM_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("ripperdoc_table"));
   public static final Item RIPPERDOC_TABLE_ITEM = (Item)Registry.register(
      BuiltInRegistries.ITEM,
      RIPPERDOC_TABLE_ITEM_KEY,
      new BlockItem(RIPPERDOC_TABLE, new net.minecraft.world.item.Item.Properties())
   );
   public static final ResourceKey<Block> ARASAKA_CASE_KEY = ResourceKey.create(Registries.BLOCK, Sandevistan.id("arasaka_case"));
   public static final Block ARASAKA_CASE = (Block)Registry.register(
      BuiltInRegistries.BLOCK,
      ARASAKA_CASE_KEY,
      new ArasakaCaseBlock(Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.5F, 8.0F).sound(SoundType.METAL).noOcclusion())
   );
   public static final ResourceKey<Item> ARASAKA_CASE_ITEM_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("arasaka_case"));
   public static final Item ARASAKA_CASE_ITEM = (Item)Registry.register(
      BuiltInRegistries.ITEM,
      ARASAKA_CASE_ITEM_KEY,
      new BlockItem(ARASAKA_CASE, new net.minecraft.world.item.Item.Properties().stacksTo(1))
   );
   public static final BlockEntityType<ArasakaCaseBlockEntity> ARASAKA_CASE_BE = (BlockEntityType<ArasakaCaseBlockEntity>)Registry.register(
      BuiltInRegistries.BLOCK_ENTITY_TYPE, Sandevistan.id("arasaka_case"), BlockEntityType.Builder.of(ArasakaCaseBlockEntity::new, ARASAKA_CASE).build(null)
   );

   private ModBlocks() {
   }

   public static void init() {
   }
}
