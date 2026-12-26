package com.smi7i.sandevistan;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.block.BasePressurePlateBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DecoratedPotBlock;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class CapriRadarServer {
   private static final int MIN_RADIUS = 12;
   private static final int DEFAULT_RADIUS = 32;
   private static final int MAX_RADIUS = 44;
   private static final int MAX_BLOCKS = 64;
   private static final int MAX_ENTITIES = 32;
   private static final long COOLDOWN_MS = 1800L;
   private static final Map<UUID, Long> LAST_SCAN_MS = new HashMap<>();

   private CapriRadarServer() {
   }

   public static void init() {
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> LAST_SCAN_MS.remove(handler.player.getUUID()));
   }

   public static void handleRequest(ServerPlayer player, CapriRadarRequestPayload payload) {
      if (player != null && CyberdeckServer.hasCapri(player)) {
         long now = System.currentTimeMillis();
         long prev = LAST_SCAN_MS.getOrDefault(player.getUUID(), 0L);
         if (now - prev >= 1800L) {
            LAST_SCAN_MS.put(player.getUUID(), now);
            String raw = payload.query() == null ? "" : payload.query().trim().toLowerCase(Locale.ROOT);
            if (raw.isEmpty()) {
               raw = "ores";
            }

            int radius = payload.radius() <= 0 ? 32 : Mth.clamp(payload.radius(), 12, 44);
            ServerLevel level = (ServerLevel)player.level();
            BlockPos origin = player.blockPosition();
            CapriRadarServer.ScanSpec spec = resolveSpec(raw);
            List<BlockPos> foundBlocks = new ArrayList<>();
            List<Integer> foundEntities = new ArrayList<>();
            if (spec.entityFilter != null) {
               AABB box = player.getBoundingBox().inflate(radius);
               List<LivingEntity> list = level.getEntitiesOfClass(
                  LivingEntity.class, box, e -> e != player && e.isAlive() && !e.isSpectator() && spec.entityFilter.test(e)
               );
               list.sort(Comparator.comparingDouble(e -> e.distanceToSqr(player)));

               for (int i = 0; i < Math.min(32, list.size()); i++) {
                  foundEntities.add(list.get(i).getId());
               }
            }

            if (spec.blockFilter != null) {
               scanLoadedChunks(level, origin, radius, spec.blockFilter, foundBlocks);
               foundBlocks.sort(Comparator.comparingDouble(p -> p.distSqr(origin)));
               if (foundBlocks.size() > 64) {
                  foundBlocks = new ArrayList<>(foundBlocks.subList(0, 64));
               }
            }

            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.35F, 1.75F);
            ServerPlayNetworking.send(player, new CapriRadarResultPayload(spec.label, spec.colorRgb, radius, foundBlocks, foundEntities));
         }
      }
   }

   private static void scanLoadedChunks(ServerLevel level, BlockPos origin, int radius, CapriRadarServer.BlockMatch filter, List<BlockPos> out) {
      int ox = origin.getX();
      int oy = origin.getY();
      int oz = origin.getZ();
      int minY = Math.max(level.getMinBuildHeight(), oy - Math.min(radius, 28));
      int maxY = Math.min(level.getMaxBuildHeight() - 1, oy + Math.min(radius, 28));
      int rSq = radius * radius;
      int minChunkX = ox - radius >> 4;
      int maxChunkX = ox + radius >> 4;
      int minChunkZ = oz - radius >> 4;
      int maxChunkZ = oz + radius >> 4;
      MutableBlockPos cursor = new MutableBlockPos();

      for (int cx = minChunkX; cx <= maxChunkX; cx++) {
         for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
            if (level.hasChunk(cx, cz)) {
               int xStart = Math.max(ox - radius, cx << 4);
               int xEnd = Math.min(ox + radius, (cx << 4) + 15);
               int zStart = Math.max(oz - radius, cz << 4);
               int zEnd = Math.min(oz + radius, (cz << 4) + 15);

               for (int x = xStart; x <= xEnd; x++) {
                  int dx = x - ox;
                  int dxSq = dx * dx;

                  for (int z = zStart; z <= zEnd; z++) {
                     int dz = z - oz;
                     int horizSq = dxSq + dz * dz;
                     if (horizSq <= rSq) {
                        for (int y = minY; y <= maxY; y++) {
                           int dy = y - oy;
                           if (horizSq + dy * dy <= rSq) {
                              cursor.set(x, y, z);
                              BlockState state = level.getBlockState(cursor);
                              if (!state.isAir() && filter.matches(level, cursor, state)) {
                                 out.add(cursor.immutable());
                                 if (out.size() >= 256) {
                                    return;
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static CapriRadarServer.ScanSpec resolveSpec(String q) {
      if (containsAny(q, "алмаз", "diamond")) {
         return new CapriRadarServer.ScanSpec("Алмазная руда", 2943221, (l, p, s) -> s.is(Blocks.DIAMOND_ORE) || s.is(Blocks.DEEPSLATE_DIAMOND_ORE), null);
      }

      if (containsAny(q, "незер", "обломк", "debris", "netherite")) {
         return new CapriRadarServer.ScanSpec("Древние обломки", 16738856, (l, p, s) -> s.is(Blocks.ANCIENT_DEBRIS), null);
      }

      if (containsAny(q, "изумруд", "emerald")) {
         return new CapriRadarServer.ScanSpec("Изумрудная руда", 1634912, (l, p, s) -> s.is(Blocks.EMERALD_ORE) || s.is(Blocks.DEEPSLATE_EMERALD_ORE), null);
      }

      if (containsAny(q, "золот", "gold")) {
         return new CapriRadarServer.ScanSpec(
            "Золотая руда", 16107576, (l, p, s) -> s.is(Blocks.GOLD_ORE) || s.is(Blocks.DEEPSLATE_GOLD_ORE) || s.is(Blocks.NETHER_GOLD_ORE), null
         );
      }

      if (containsAny(q, "желез", "iron")) {
         return new CapriRadarServer.ScanSpec("Железная руда", 15258302, (l, p, s) -> s.is(Blocks.IRON_ORE) || s.is(Blocks.DEEPSLATE_IRON_ORE), null);
      }

      if (containsAny(q, "лазурит", "lapis")) {
         return new CapriRadarServer.ScanSpec("Лазуритовая руда", 3832831, (l, p, s) -> s.is(Blocks.LAPIS_ORE) || s.is(Blocks.DEEPSLATE_LAPIS_ORE), null);
      }

      if (containsAny(q, "медь", "медн", "copper")) {
         return new CapriRadarServer.ScanSpec("Медная руда", 15105605, (l, p, s) -> s.is(Blocks.COPPER_ORE) || s.is(Blocks.DEEPSLATE_COPPER_ORE), null);
      }

      if (containsAny(q, "угол", "coal")) {
         return new CapriRadarServer.ScanSpec("Угольная руда", 10133672, (l, p, s) -> s.is(Blocks.COAL_ORE) || s.is(Blocks.DEEPSLATE_COAL_ORE), null);
      }

      if (containsAny(q, "кварц", "quartz")) {
         return new CapriRadarServer.ScanSpec("Кварцевая руда", 15789284, (l, p, s) -> s.is(Blocks.NETHER_QUARTZ_ORE), null);
      }

      if (containsAny(q, "сундук", "лут", "контейнер", "бочк", "chest", "loot", "container")) {
         return new CapriRadarServer.ScanSpec("Контейнеры / Лут", 15775784, CapriRadarServer::isLootContainer, null);
      }

      if (containsAny(q, "спавнер", "спаун", "spawner")) {
         return new CapriRadarServer.ScanSpec("Спавнеры", 16059976, (l, p, s) -> s.is(Blocks.SPAWNER) || s.is(Blocks.TRIAL_SPAWNER), null);
      }

      if (containsAny(q, "редстоун", "динамит", "тнт", "механизм", "ловушк", "redstone", "tnt", "trap")) {
         return new CapriRadarServer.ScanSpec("Редстоун / Ловушки", 16724042, (l, p, s) -> isRedstoneOrTrap(s.getBlock()), null);
      }

      if (containsAny(q, "руд", "ore", "ores")) {
         return new CapriRadarServer.ScanSpec("Ценные руды", 2943221, (l, p, s) -> isValuableOre(s.getBlock()), null);
      }

      if (containsAny(q, "враг", "монстр", "моб", "угроз", "hostile", "enemy", "mob", "mobs")) {
         return new CapriRadarServer.ScanSpec("Враждебные цели", 16721990, null, e -> e instanceof Enemy);
      }

      if (containsAny(q, "сущност", "животн", "entity", "entities", "all_mobs")) {
         return new CapriRadarServer.ScanSpec("Живые сущности", 1634912, null, e -> true);
      }

      String token = mapRussianMobAlias(q);
      return new CapriRadarServer.ScanSpec("Цель: " + q, 16728680, null, e -> {
         String path = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath().toLowerCase(Locale.ROOT);
         String name = e.getDisplayName().getString().toLowerCase(Locale.ROOT);
         return path.contains(token) || name.contains(q);
      });
   }

   private static boolean isLootContainer(ServerLevel level, BlockPos pos, BlockState state) {
      Block b = state.getBlock();
      if (b instanceof EnderChestBlock
         || b instanceof DecoratedPotBlock
         || b == Blocks.CHEST
         || b == Blocks.TRAPPED_CHEST
         || b == Blocks.BARREL
         || b == Blocks.VAULT) {
         return true;
      } else if (state.hasBlockEntity()) {
         BlockEntity be = level.getBlockEntity(pos);
         return be instanceof Container;
      } else {
         return false;
      }
   }

   private static boolean isValuableOre(Block b) {
      return b == Blocks.DIAMOND_ORE
         || b == Blocks.DEEPSLATE_DIAMOND_ORE
         || b == Blocks.EMERALD_ORE
         || b == Blocks.DEEPSLATE_EMERALD_ORE
         || b == Blocks.ANCIENT_DEBRIS
         || b == Blocks.GOLD_ORE
         || b == Blocks.DEEPSLATE_GOLD_ORE
         || b == Blocks.NETHER_GOLD_ORE
         || b == Blocks.LAPIS_ORE
         || b == Blocks.DEEPSLATE_LAPIS_ORE
         || b == Blocks.REDSTONE_ORE
         || b == Blocks.DEEPSLATE_REDSTONE_ORE
         || b == Blocks.IRON_ORE
         || b == Blocks.DEEPSLATE_IRON_ORE;
   }

   private static boolean isRedstoneOrTrap(Block b) {
      return b == Blocks.TNT
         || b == Blocks.REDSTONE_ORE
         || b == Blocks.DEEPSLATE_REDSTONE_ORE
         || b == Blocks.REDSTONE_WIRE
         || b == Blocks.REDSTONE_TORCH
         || b == Blocks.REDSTONE_WALL_TORCH
         || b == Blocks.REPEATER
         || b == Blocks.COMPARATOR
         || b == Blocks.DISPENSER
         || b == Blocks.DROPPER
         || b == Blocks.PISTON
         || b == Blocks.STICKY_PISTON
         || b == Blocks.OBSERVER
         || b == Blocks.LEVER
         || b == Blocks.IRON_DOOR
         || b == Blocks.IRON_TRAPDOOR
         || b == Blocks.TRAPPED_CHEST
         || b == Blocks.TRIPWIRE_HOOK
         || b == Blocks.SCULK_SENSOR
         || b == Blocks.CALIBRATED_SCULK_SENSOR
         || b instanceof ButtonBlock
         || b instanceof BasePressurePlateBlock;
   }

   private static String mapRussianMobAlias(String q) {
      if (q.contains("крипер")) {
         return "creeper";
      } else if (q.contains("скелет")) {
         return "skeleton";
      } else if (q.contains("зомби")) {
         return "zombie";
      } else if (q.contains("эндермен") || q.contains("странник")) {
         return "enderman";
      } else if (q.contains("паук")) {
         return "spider";
      } else if (q.contains("варден") || q.contains("хранител")) {
         return "warden";
      } else if (q.contains("ифрит") || q.contains("блейз")) {
         return "blaze";
      } else if (q.contains("жител")) {
         return "villager";
      } else if (q.contains("голем")) {
         return "golem";
      } else if (q.contains("ведьм")) {
         return "witch";
      } else if (q.contains("разбойник") || q.contains("пилладжер")) {
         return "pillager";
      } else if (q.contains("пиглин")) {
         return "piglin";
      } else if (q.contains("гаст")) {
         return "ghast";
      } else {
         return q.contains("слиз") ? "slime" : q;
      }
   }

   private static boolean containsAny(String s, String... tokens) {
      for (String t : tokens) {
         if (s.contains(t)) {
            return true;
         }
      }

      return false;
   }

   @FunctionalInterface
   private interface BlockMatch {
      boolean matches(ServerLevel var1, BlockPos var2, BlockState var3);
   }

   private record ScanSpec(String label, int colorRgb, CapriRadarServer.BlockMatch blockFilter, Predicate<LivingEntity> entityFilter) {
   }
}
