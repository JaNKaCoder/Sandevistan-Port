package com.smi7i.sandevistan;

import com.mojang.datafixers.util.Pair;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.jetbrains.annotations.Nullable;

public final class CapriLocateServer {
   private static final int STRUCTURE_SEARCH_RADIUS_CHUNKS = 100;
   private static final int BIOME_SEARCH_RADIUS_BLOCKS = 6400;
   private static final int BIOME_HORIZONTAL_STEP = 32;
   private static final int BIOME_VERTICAL_STEP = 64;
   private static final long COOLDOWN_MS = 1200L;
   private static final Map<UUID, Long> LAST_SEARCH_MS = new HashMap<>();
   private static final Map<String, String> STRUCTURE_DISPLAY_NAMES = Map.ofEntries(
      Map.entry("village", "Деревня"),
      Map.entry("pillager_outpost", "Аванпост разбойников"),
      Map.entry("ancient_city", "Древний город"),
      Map.entry("stronghold", "Крепость"),
      Map.entry("fortress", "Адская крепость"),
      Map.entry("bastion_remnant", "Бастион"),
      Map.entry("end_city", "Город Энда"),
      Map.entry("monument", "Подводная крепость"),
      Map.entry("mansion", "Лесной особняк"),
      Map.entry("trial_chambers", "Дворец испытаний"),
      Map.entry("ruined_portal", "Разрушенный портал"),
      Map.entry("shipwreck", "Затонувший корабль"),
      Map.entry("jungle_pyramid", "Храм в джунглях"),
      Map.entry("desert_pyramid", "Пирамида"),
      Map.entry("mineshaft", "Заброшенная шахта"),
      Map.entry("ocean_ruin", "Подводные руины"),
      Map.entry("igloo", "Иглу"),
      Map.entry("swamp_hut", "Хижина ведьмы"),
      Map.entry("buried_treasure", "Клад"),
      Map.entry("trail_ruins", "Руины троп"),
      Map.entry("nether_fossil", "Ископаемые Незера")
   );
   private static final Map<String, String> BIOME_DISPLAY_NAMES = Map.ofEntries(
      Map.entry("cherry_grove", "Вишнёвая роща"),
      Map.entry("pale_garden", "Бледный сад"),
      Map.entry("deep_dark", "Тёмные глубины"),
      Map.entry("mushroom_fields", "Грибные поля"),
      Map.entry("badlands", "Пустоши"),
      Map.entry("jungle", "Джунгли"),
      Map.entry("desert", "Пустыня"),
      Map.entry("snowy_plains", "Заснеженные равнины"),
      Map.entry("swamp", "Болото"),
      Map.entry("mangrove_swamp", "Мангровое болото"),
      Map.entry("lush_caves", "Пышные пещеры"),
      Map.entry("dripstone_caves", "Карстовые пещеры"),
      Map.entry("dark_forest", "Тёмный лес"),
      Map.entry("savanna", "Саванна"),
      Map.entry("taiga", "Тайга"),
      Map.entry("plains", "Равнины"),
      Map.entry("ice_spikes", "Ледяные пики"),
      Map.entry("bamboo_jungle", "Бамбуковые джунгли"),
      Map.entry("crimson_forest", "Багровый лес"),
      Map.entry("warped_forest", "Искажённый лес"),
      Map.entry("soul_sand_valley", "Долина песка душ"),
      Map.entry("basalt_deltas", "Базальтовые дельты")
   );

   private CapriLocateServer() {
   }

   public static void init() {
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> LAST_SEARCH_MS.remove(handler.player.getUUID()));
   }

   public static void handleRequest(ServerPlayer player, CapriLocateRequestPayload payload) {
      if (player != null && CyberdeckServer.hasCapri(player)) {
         long now = System.currentTimeMillis();
         long prev = LAST_SEARCH_MS.getOrDefault(player.getUUID(), 0L);
         if (now - prev >= 1200L) {
            LAST_SEARCH_MS.put(player.getUUID(), now);
            String category = payload.category() == null ? "" : payload.category().trim().toLowerCase(Locale.ROOT);
            String rawTarget = payload.target() == null ? "" : payload.target().trim().toLowerCase(Locale.ROOT);
            if (!rawTarget.isEmpty()) {
               ServerLevel level = (ServerLevel)player.level();
               BlockPos origin = player.blockPosition();
               if ("structure".equals(category)) {
                  locateStructure(player, level, origin, rawTarget);
               } else if ("biome".equals(category)) {
                  locateBiome(player, level, origin, rawTarget);
               }
            }
         }
      }
   }

   private static void locateStructure(ServerPlayer player, ServerLevel level, BlockPos origin, String rawTarget) {
      String normalized = normalizeStructureAlias(rawTarget);
      String displayName = STRUCTURE_DISPLAY_NAMES.getOrDefault(normalized, prettifyId(normalized));
      BlockPos found = null;

      try {
         TagKey<Structure> tag = resolveStructureTag(normalized);
         if (tag != null) {
            found = level.findNearestMapStructure(tag, origin, 100, false);
         }

         if (found == null) {
            ResourceLocation id = normalized.contains(":") ? ResourceLocation.tryParse(normalized) : ResourceLocation.withDefaultNamespace(normalized);
            if (id != null) {
               Registry<Structure> reg = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
               Optional<Structure> holderOpt = reg.getOptional(id);
               if (holderOpt.isPresent()) {
                  HolderSet<Structure> set = HolderSet.direct(reg.wrapAsHolder(holderOpt.get()));
                  Pair<BlockPos, Holder<Structure>> pair = level.getChunkSource().getGenerator().findNearestMapStructure(level, set, origin, 100, false);
                  if (pair != null) {
                     found = (BlockPos)pair.getFirst();
                  }
               }
            }
         }
      } catch (Exception e) {
         Sandevistan.LOGGER.warn("Capri structure locate failed for '{}': {}", rawTarget, e.toString());
      }

      if (found != null) {
         int y = found.getY() != 0 ? found.getY() : player.getBlockY();
         ServerPlayNetworking.send(player, new CapriWaypointPayload(true, displayName, found.getX(), y, found.getZ()));
      } else {
         ServerPlayNetworking.send(player, new CapriWaypointPayload(false, displayName, 0, 0, 0));
      }
   }

   private static void locateBiome(ServerPlayer player, ServerLevel level, BlockPos origin, String rawTarget) {
      String clean = rawTarget.startsWith("minecraft:") ? rawTarget.substring(10) : rawTarget;
      ResourceLocation id = rawTarget.contains(":") ? ResourceLocation.tryParse(rawTarget) : ResourceLocation.withDefaultNamespace(clean);
      String displayName = BIOME_DISPLAY_NAMES.getOrDefault(clean, id != null ? "biome." + id.getNamespace() + "." + id.getPath() : prettifyId(clean));
      if (id == null) {
         ServerPlayNetworking.send(player, new CapriWaypointPayload(false, displayName, 0, 0, 0));
      } else {
         BlockPos found = null;

         try {
            ResourceKey<Biome> biomeKey = ResourceKey.create(Registries.BIOME, id);
            Registry<Biome> biomeReg = level.registryAccess().registryOrThrow(Registries.BIOME);
            if (biomeReg.containsKey(biomeKey)) {
               Pair<BlockPos, Holder<Biome>> pair = level.findClosestBiome3d(holder -> holder.is(biomeKey), origin, 6400, 32, 64);
               if (pair != null) {
                  found = (BlockPos)pair.getFirst();
               }
            }
         } catch (Exception e) {
            Sandevistan.LOGGER.warn("Capri biome locate failed for '{}': {}", rawTarget, e.toString());
         }

         if (found != null) {
            ServerPlayNetworking.send(player, new CapriWaypointPayload(true, displayName, found.getX(), found.getY(), found.getZ()));
         } else {
            ServerPlayNetworking.send(player, new CapriWaypointPayload(false, displayName, 0, 0, 0));
         }
      }
   }

   @Nullable
   private static TagKey<Structure> resolveStructureTag(String key) {
      return switch (key) {
         case "village" -> StructureTags.VILLAGE;
         case "stronghold" -> StructureTags.EYE_OF_ENDER_LOCATED;
         case "monument" -> StructureTags.ON_OCEAN_EXPLORER_MAPS;
         case "mansion" -> StructureTags.ON_WOODLAND_EXPLORER_MAPS;
         case "trial_chambers" -> StructureTags.ON_TRIAL_CHAMBERS_MAPS;
         case "ruined_portal" -> StructureTags.RUINED_PORTAL;
         case "shipwreck" -> StructureTags.SHIPWRECK;
         case "mineshaft" -> StructureTags.MINESHAFT;
         case "ocean_ruin" -> StructureTags.OCEAN_RUIN;
         default -> null;
      };
   }

   private static String normalizeStructureAlias(String raw) {
      String s = raw.startsWith("minecraft:") ? raw.substring(10) : raw;

      return switch (s) {
         case "villages", "village_plains", "village_desert", "village_taiga", "village_savanna", "village_snowy" -> "village";
         case "outpost", "pillager" -> "pillager_outpost";
         case "bastion" -> "bastion_remnant";
         case "nether_fortress" -> "fortress";
         case "ocean_monument" -> "monument";
         case "woodland_mansion" -> "mansion";
         case "desert_temple", "pyramid" -> "desert_pyramid";
         case "jungle_temple" -> "jungle_pyramid";
         case "trial_chamber" -> "trial_chambers";
         default -> s;
      };
   }

   private static String prettifyId(String id) {
      String base = id.contains(":") ? id.substring(id.indexOf(58) + 1) : id;
      String clean = base.replace('_', ' ').trim();
      return clean.isEmpty() ? id : Character.toUpperCase(clean.charAt(0)) + clean.substring(1);
   }
}
