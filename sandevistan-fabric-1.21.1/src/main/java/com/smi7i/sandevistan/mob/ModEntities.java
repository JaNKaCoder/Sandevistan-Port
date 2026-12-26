package com.smi7i.sandevistan.mob;

import com.smi7i.sandevistan.Sandevistan;
import java.util.List;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.Load;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;

public final class ModEntities {
   public static final ResourceKey<EntityType<?>> MAELSTROM_GANGER_KEY = ResourceKey.create(Registries.ENTITY_TYPE, Sandevistan.id("maelstrom_ganger"));
   public static final EntityType<MaelstromGangerEntity> MAELSTROM_GANGER = (EntityType<MaelstromGangerEntity>)Registry.register(
      BuiltInRegistries.ENTITY_TYPE,
      MAELSTROM_GANGER_KEY,
      Builder.of(MaelstromGangerEntity::new, MobCategory.MONSTER).sized(0.6F, 1.95F).clientTrackingRange(48).build(null)
   );
   public static final ResourceKey<EntityType<?>> ARASAKA_OPERATIVE_KEY = ResourceKey.create(Registries.ENTITY_TYPE, Sandevistan.id("arasaka_operative"));
   public static final EntityType<ArasakaOperativeEntity> ARASAKA_OPERATIVE = (EntityType<ArasakaOperativeEntity>)Registry.register(
      BuiltInRegistries.ENTITY_TYPE,
      ARASAKA_OPERATIVE_KEY,
      Builder.of(ArasakaOperativeEntity::new, MobCategory.MONSTER).sized(0.6F, 1.95F).clientTrackingRange(56).build(null)
   );
   public static final ResourceKey<EntityType<?>> CYBERPSYCHO_KEY = ResourceKey.create(Registries.ENTITY_TYPE, Sandevistan.id("cyberpsycho"));
   public static final EntityType<CyberpsychoEntity> CYBERPSYCHO = (EntityType<CyberpsychoEntity>)Registry.register(
      BuiltInRegistries.ENTITY_TYPE,
      CYBERPSYCHO_KEY,
      Builder.of(CyberpsychoEntity::new, MobCategory.MONSTER).sized(0.65F, 2.02F).clientTrackingRange(64).build(null)
   );
   public static final ResourceKey<EntityType<?>> RIPPERDOC_NPC_KEY = ResourceKey.create(Registries.ENTITY_TYPE, Sandevistan.id("ripperdoc_npc"));
   public static final EntityType<RipperdocNpcEntity> RIPPERDOC_NPC = (EntityType<RipperdocNpcEntity>)Registry.register(
      BuiltInRegistries.ENTITY_TYPE,
      RIPPERDOC_NPC_KEY,
      Builder.of(RipperdocNpcEntity::new, MobCategory.CREATURE).sized(0.6F, 1.95F).clientTrackingRange(48).build(null)
   );
   public static final ResourceKey<EntityType<?>> ARASAKA_BOLT_KEY = ResourceKey.create(Registries.ENTITY_TYPE, Sandevistan.id("arasaka_bolt"));
   public static final EntityType<ArasakaBoltEntity> ARASAKA_BOLT = (EntityType<ArasakaBoltEntity>)Registry.register(
      BuiltInRegistries.ENTITY_TYPE,
      ARASAKA_BOLT_KEY,
      Builder.<ArasakaBoltEntity>of(ArasakaBoltEntity::new, MobCategory.MISC).sized(0.28F, 0.28F).clientTrackingRange(64).updateInterval(1).build(null)
   );

   private ModEntities() {
   }

   public static void init() {
      FabricDefaultAttributeRegistry.register(MAELSTROM_GANGER, MaelstromGangerEntity.createAttributes());
      FabricDefaultAttributeRegistry.register(ARASAKA_OPERATIVE, ArasakaOperativeEntity.createAttributes());
      FabricDefaultAttributeRegistry.register(CYBERPSYCHO, CyberpsychoEntity.createAttributes());
      FabricDefaultAttributeRegistry.register(RIPPERDOC_NPC, RipperdocNpcEntity.createAttributes());
      SpawnPlacements.register(MAELSTROM_GANGER, SpawnPlacementTypes.ON_GROUND, Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules);
      SpawnPlacements.register(
         ARASAKA_OPERATIVE, SpawnPlacementTypes.ON_GROUND, Types.MOTION_BLOCKING_NO_LEAVES, ArasakaOperativeEntity::checkArasakaSpawnRules
      );
      SpawnPlacements.register(CYBERPSYCHO, SpawnPlacementTypes.ON_GROUND, Types.MOTION_BLOCKING_NO_LEAVES, CyberpsychoEntity::checkCyberpsychoSpawnRules);
      BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), MobCategory.MONSTER, MAELSTROM_GANGER, 22, 1, 3);
      BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), MobCategory.MONSTER, ARASAKA_OPERATIVE, 4, 1, 2);
      BiomeModifications.addSpawn(
         BiomeSelectors.includeByKey(
            new ResourceKey[]{
               Biomes.DESERT,
               Biomes.SAVANNA,
               Biomes.SAVANNA_PLATEAU,
               Biomes.WINDSWEPT_SAVANNA,
               Biomes.BADLANDS,
               Biomes.ERODED_BADLANDS,
               Biomes.WOODED_BADLANDS,
               Biomes.DRIPSTONE_CAVES,
               Biomes.LUSH_CAVES
            }
         ),
         MobCategory.MONSTER,
         CYBERPSYCHO,
         2,
         1,
         1
      );
      ServerEntityEvents.ENTITY_LOAD.register((Load)(entity, world) -> {
         if (entity instanceof Villager villager) {
            if (world.dimension() == Level.OVERWORLD) {
               if (!villager.isBaby()) {
                  trySpawnVillageRipperdoc(world, villager);
               }
            }
         }
      });
   }

   private static void trySpawnVillageRipperdoc(ServerLevel level, Villager anchor) {
      BlockPos pos = anchor.blockPosition();
      AABB checkBox = new AABB(pos).inflate(56.0, 24.0, 56.0);
      if (level.getEntitiesOfClass(RipperdocNpcEntity.class, checkBox).isEmpty()) {
         List<Villager> villagers = level.getEntitiesOfClass(Villager.class, new AABB(pos).inflate(32.0, 16.0, 32.0));
         if (villagers.size() >= 3) {
            RandomSource rand = level.getRandom();

            for (int attempt = 0; attempt < 10; attempt++) {
               int ox = pos.getX() + rand.nextInt(11) - 5;
               int oz = pos.getZ() + rand.nextInt(11) - 5;
               int oy = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, ox, oz);
               BlockPos spawnPos = new BlockPos(ox, oy, oz);
               if (level.getBlockState(spawnPos.below()).isSolidRender(level, spawnPos.below())
                  && level.getBlockState(spawnPos).isAir()
                  && level.getBlockState(spawnPos.above()).isAir()) {
                  RipperdocNpcEntity ripper = (RipperdocNpcEntity)RIPPERDOC_NPC.create(level);
                  if (ripper == null) {
                     return;
                  }

                  ripper.setPos(ox + 0.5, oy, oz + 0.5);
                  ripper.setYRot(rand.nextFloat() * 360.0F);
                  ripper.setPersistenceRequired();
                  ripper.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos), MobSpawnType.STRUCTURE, null);
                  level.addFreshEntity(ripper);
                  return;
               }
            }
         }
      }
   }

   public static void spawnArasakaGuards(ServerLevel level, BlockPos center, RandomSource rand) {
      int count = 1 + rand.nextInt(2);

      for (int i = 0; i < count; i++) {
         double angle = i * Math.PI + rand.nextDouble() * 1.4;
         double dist = 2.4 + rand.nextDouble() * 2.2;
         int gx = center.getX() + (int)Math.round(Math.cos(angle) * dist);
         int gz = center.getZ() + (int)Math.round(Math.sin(angle) * dist);
         int gy = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, gx, gz);
         if (Math.abs(gy - center.getY()) > 6) {
            gy = center.getY();
         }

         ArasakaOperativeEntity guard = (ArasakaOperativeEntity)ARASAKA_OPERATIVE.create(level);
         if (guard != null) {
            guard.setPos(gx + 0.5, gy, gz + 0.5);
            guard.setYRot(rand.nextFloat() * 360.0F);
            guard.setPersistenceRequired();
            guard.finalizeSpawn(level, level.getCurrentDifficultyAt(new BlockPos(gx, gy, gz)), MobSpawnType.STRUCTURE, null);
            level.addFreshEntity(guard);
         }
      }
   }
}
