package com.smi7i.sandevistan;

import java.util.Set;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents.Modify;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer.Builder;
import net.minecraft.world.level.storage.loot.functions.SetComponentsFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

/**
 * Controls cyberware component tiers and sealed Arasaka case drops in vanilla structure loot.
 *
 * <p>Tuned progression: tier 1-2 in early structures, tier 3-4 (tier 3 primary) in mid-game
 * structures, and only a modest tier 4/5 + rare case trickle in endgame structures. Trial chambers
 * and ancient cities have many chests, so their per-chest chances are lower than unique structures
 * and still include tier 3 components.</p>
 */
public final class CyberwareLootManager {
   private static final Set<ResourceKey<LootTable>> EARLY_TABLES = Set.of(
      BuiltInLootTables.ABANDONED_MINESHAFT,
      BuiltInLootTables.SIMPLE_DUNGEON,
      BuiltInLootTables.RUINED_PORTAL,
      BuiltInLootTables.DESERT_PYRAMID,
      BuiltInLootTables.JUNGLE_TEMPLE,
      BuiltInLootTables.SHIPWRECK_TREASURE,
      BuiltInLootTables.SHIPWRECK_SUPPLY,
      BuiltInLootTables.IGLOO_CHEST,
      BuiltInLootTables.VILLAGE_WEAPONSMITH,
      BuiltInLootTables.VILLAGE_TOOLSMITH,
      BuiltInLootTables.VILLAGE_ARMORER,
      BuiltInLootTables.VILLAGE_PLAINS_HOUSE,
      BuiltInLootTables.VILLAGE_DESERT_HOUSE,
      BuiltInLootTables.VILLAGE_SAVANNA_HOUSE,
      BuiltInLootTables.VILLAGE_SNOWY_HOUSE,
      BuiltInLootTables.VILLAGE_TAIGA_HOUSE
   );
   private static final Set<ResourceKey<LootTable>> MID_TABLES = Set.of(
      BuiltInLootTables.STRONGHOLD_CORRIDOR,
      BuiltInLootTables.STRONGHOLD_CROSSING,
      BuiltInLootTables.STRONGHOLD_LIBRARY,
      BuiltInLootTables.NETHER_BRIDGE,
      BuiltInLootTables.BASTION_TREASURE,
      BuiltInLootTables.BASTION_OTHER,
      BuiltInLootTables.BASTION_BRIDGE,
      BuiltInLootTables.BASTION_HOGLIN_STABLE,
      BuiltInLootTables.WOODLAND_MANSION,
      BuiltInLootTables.PILLAGER_OUTPOST,
      BuiltInLootTables.UNDERWATER_RUIN_BIG,
      BuiltInLootTables.UNDERWATER_RUIN_SMALL,
      BuiltInLootTables.BURIED_TREASURE
   );
   /** Many small chests per structure: keep per-chest drops small. */
   private static final Set<ResourceKey<LootTable>> TRIAL_COMMON_TABLES = Set.of(
      BuiltInLootTables.TRIAL_CHAMBERS_SUPPLY,
      BuiltInLootTables.TRIAL_CHAMBERS_CORRIDOR
   );
   private static final Set<ResourceKey<LootTable>> TRIAL_REWARD_TABLES = Set.of(
      BuiltInLootTables.TRIAL_CHAMBERS_REWARD,
      BuiltInLootTables.TRIAL_CHAMBERS_REWARD_RARE,
      BuiltInLootTables.TRIAL_CHAMBERS_REWARD_UNIQUE,
      BuiltInLootTables.TRIAL_CHAMBERS_REWARD_OMINOUS,
      BuiltInLootTables.TRIAL_CHAMBERS_REWARD_OMINOUS_RARE,
      BuiltInLootTables.TRIAL_CHAMBERS_REWARD_OMINOUS_UNIQUE
   );
   /** Ancient cities contain dozens of chests; keep the per-chest chance low. */
   private static final Set<ResourceKey<LootTable>> ANCIENT_CITY_TABLES = Set.of(
      BuiltInLootTables.ANCIENT_CITY,
      BuiltInLootTables.ANCIENT_CITY_ICE_BOX
   );
   private static final Set<ResourceKey<LootTable>> END_CITY_TABLES = Set.of(BuiltInLootTables.END_CITY_TREASURE);

   private CyberwareLootManager() {
   }

   public static void init() {
      LootTableEvents.MODIFY.register((Modify)(key, tableBuilder, source, registries) -> {
         if (!source.isBuiltin()) {
            return;
         }
         if (EARLY_TABLES.contains(key)) {
            tableBuilder.withPool(
               LootPool.lootPool()
                  .setRolls(ConstantValue.exactly(1.0F))
                  .when(LootItemRandomChanceCondition.randomChance(0.6F))
                  .add(component(ModItems.ITEM_COMPONENT_TIER1, 70, 2.0F, 5.0F))
                  .add(component(ModItems.ITEM_COMPONENT_TIER2, 30, 1.0F, 3.0F))
            );
         } else if (MID_TABLES.contains(key)) {
            // Main source of tier 3 components needed for the Sandevistan and advanced cyberware.
            tableBuilder.withPool(
               LootPool.lootPool()
                  .setRolls(ConstantValue.exactly(1.0F))
                  .when(LootItemRandomChanceCondition.randomChance(0.85F))
                  .add(component(ModItems.ITEM_COMPONENT_TIER3, 72, 3.0F, 6.0F))
                  .add(component(ModItems.ITEM_COMPONENT_TIER4, 28, 1.0F, 2.0F))
            );
            tableBuilder.withPool(
               LootPool.lootPool()
                  .setRolls(ConstantValue.exactly(1.0F))
                  .when(LootItemRandomChanceCondition.randomChance(0.05F))
                  .add(sealedArasakaCaseEntry(2))
            );
         } else if (TRIAL_COMMON_TABLES.contains(key)) {
            tableBuilder.withPool(
               LootPool.lootPool()
                  .setRolls(ConstantValue.exactly(1.0F))
                  .when(LootItemRandomChanceCondition.randomChance(0.28F))
                  .add(component(ModItems.ITEM_COMPONENT_TIER3, 78, 1.0F, 4.0F))
                  .add(component(ModItems.ITEM_COMPONENT_TIER4, 22, 1.0F, 2.0F))
            );
            tableBuilder.withPool(
               LootPool.lootPool()
                  .setRolls(ConstantValue.exactly(1.0F))
                  .when(LootItemRandomChanceCondition.randomChance(0.05F))
                  .add(component(ModItems.ITEM_COMPONENT_TIER5, 100, 1.0F, 1.0F))
            );
            tableBuilder.withPool(
               LootPool.lootPool()
                  .setRolls(ConstantValue.exactly(1.0F))
                  .when(LootItemRandomChanceCondition.randomChance(0.02F))
                  .add(sealedArasakaCaseEntry(2))
            );
         } else if (TRIAL_REWARD_TABLES.contains(key)) {
            tableBuilder.withPool(
               LootPool.lootPool()
                  .setRolls(ConstantValue.exactly(1.0F))
                  .when(LootItemRandomChanceCondition.randomChance(0.55F))
                  .add(component(ModItems.ITEM_COMPONENT_TIER3, 68, 2.0F, 5.0F))
                  .add(component(ModItems.ITEM_COMPONENT_TIER4, 32, 1.0F, 2.0F))
            );
            tableBuilder.withPool(
               LootPool.lootPool()
                  .setRolls(ConstantValue.exactly(1.0F))
                  .when(LootItemRandomChanceCondition.randomChance(0.22F))
                  .add(component(ModItems.ITEM_COMPONENT_TIER4, 72, 1.0F, 2.0F))
                  .add(component(ModItems.ITEM_COMPONENT_TIER5, 28, 1.0F, 2.0F))
            );
            tableBuilder.withPool(
               LootPool.lootPool()
                  .setRolls(ConstantValue.exactly(1.0F))
                  .when(LootItemRandomChanceCondition.randomChance(0.06F))
                  .add(sealedArasakaCaseEntry(2).setWeight(80))
                  .add(sealedArasakaCaseEntry(3).setWeight(20))
            );
         } else if (ANCIENT_CITY_TABLES.contains(key)) {
            tableBuilder.withPool(
               LootPool.lootPool()
                  .setRolls(ConstantValue.exactly(1.0F))
                  .when(LootItemRandomChanceCondition.randomChance(0.30F))
                  .add(component(ModItems.ITEM_COMPONENT_TIER3, 72, 2.0F, 4.0F))
                  .add(component(ModItems.ITEM_COMPONENT_TIER4, 28, 1.0F, 2.0F))
            );
            tableBuilder.withPool(
               LootPool.lootPool()
                  .setRolls(ConstantValue.exactly(1.0F))
                  .when(LootItemRandomChanceCondition.randomChance(0.16F))
                  .add(component(ModItems.ITEM_COMPONENT_TIER4, 75, 1.0F, 2.0F))
                  .add(component(ModItems.ITEM_COMPONENT_TIER5, 25, 1.0F, 2.0F))
            );
            tableBuilder.withPool(
               LootPool.lootPool()
                  .setRolls(ConstantValue.exactly(1.0F))
                  .when(LootItemRandomChanceCondition.randomChance(0.02F))
                  .add(sealedArasakaCaseEntry(2).setWeight(70))
                  .add(sealedArasakaCaseEntry(3).setWeight(30))
            );
         } else if (END_CITY_TABLES.contains(key)) {
            tableBuilder.withPool(
               LootPool.lootPool()
                  .setRolls(ConstantValue.exactly(1.0F))
                  .when(LootItemRandomChanceCondition.randomChance(0.45F))
                  .add(component(ModItems.ITEM_COMPONENT_TIER4, 65, 1.0F, 3.0F))
                  .add(component(ModItems.ITEM_COMPONENT_TIER5, 35, 1.0F, 2.0F))
            );
            tableBuilder.withPool(
               LootPool.lootPool()
                  .setRolls(ConstantValue.exactly(1.0F))
                  .when(LootItemRandomChanceCondition.randomChance(0.06F))
                  .add(sealedArasakaCaseEntry(3))
            );
         }
      });
   }

   private static Builder<?> component(net.minecraft.world.item.Item item, int weight, float min, float max) {
      return LootItem.lootTableItem(item)
         .setWeight(weight)
         .apply(SetItemCountFunction.setCount(UniformGenerator.between(min, max)));
   }

   private static Builder<?> sealedArasakaCaseEntry(int tier) {
      CompoundTag tag = new CompoundTag();
      tag.putInt("arasaka_loot_tier", tier);
      return LootItem.lootTableItem(ModBlocks.ARASAKA_CASE_ITEM)
         .apply(SetComponentsFunction.setComponent(DataComponents.CUSTOM_DATA, CustomData.of(tag)));
   }
}
