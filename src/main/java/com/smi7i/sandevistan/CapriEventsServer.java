package com.smi7i.sandevistan;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AfterDeath;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.After;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class CapriEventsServer {
   private static final Map<UUID, CapriEventsServer.Tracker> TRACKERS = new HashMap<>();

   private CapriEventsServer() {
   }

   public static void init() {
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> TRACKERS.remove(handler.player.getUUID()));
      PlayerBlockBreakEvents.AFTER.register((After)(world, player, pos, state, blockEntity) -> {
         if (player instanceof ServerPlayer sp && CyberdeckServer.hasCapri(sp)) {
            onBlockBroken(sp, state);
         }
      });
      ServerLivingEntityEvents.AFTER_DEATH.register((AfterDeath)(entity, source) -> {
         if (source.getEntity() instanceof ServerPlayer sp && CyberdeckServer.hasCapri(sp)) {
            if (entity != sp && entity instanceof Enemy) {
               onEnemyKilled(sp);
            }
         }
      });
      ServerTickEvents.END_SERVER_TICK.register(CapriEventsServer::tick);
   }

   private static void onBlockBroken(ServerPlayer sp, BlockState state) {
      long now = sp.level().getGameTime();
      CapriEventsServer.Tracker t = TRACKERS.computeIfAbsent(sp.getUUID(), id -> new CapriEventsServer.Tracker());
      Block block = state.getBlock();
      if (isRareOre(block)) {
         t.mundaneBlocks = 0;
         if (now >= t.rareOreCd) {
            t.rareOreCd = now + 500L;
            sendRandom(sp, "capri.sandevistan.react.rare_ore.", 4, CapriEmotion.EXCITED, false);
         }
      } else if (isTechOre(block)) {
         t.mundaneBlocks = 0;
         if (now >= t.techOreCd) {
            t.techOreCd = now + 600L;
            sendRandom(sp, "capri.sandevistan.react.tech_ore.", 4, CapriEmotion.SMIRK, false);
         }
      } else {
         if (isMundaneBlock(state, block)) {
            if (now - t.lastMundaneTick > 160L) {
               t.mundaneBlocks = 0;
            }

            t.lastMundaneTick = now;
            t.mundaneBlocks++;
            if (t.mundaneBlocks >= 18 && now >= t.boredCd) {
               t.mundaneBlocks = 0;
               t.boredCd = now + 1800L;
               sendRandom(sp, "capri.sandevistan.react.bored.", 4, CapriEmotion.SKEPTICAL, false);
            }
         }
      }
   }

   public static void onAdvancementEarned(ServerPlayer sp, AdvancementHolder advancement) {
      if (sp != null && CyberdeckServer.hasCapri(sp)) {
         long now = sp.level().getGameTime();
         CapriEventsServer.Tracker t = TRACKERS.computeIfAbsent(sp.getUUID(), id -> new CapriEventsServer.Tracker());
         if (now >= t.advCd) {
            t.advCd = now + 240L;
            sendRandom(sp, "capri.sandevistan.react.advancement.", 4, CapriEmotion.WINK, false);
         }
      }
   }

   public static void onFallDamage(ServerPlayer sp, float damage) {
      if (sp != null && !(damage < 4.0F) && CyberdeckServer.hasCapri(sp)) {
         long now = sp.level().getGameTime();
         CapriEventsServer.Tracker t = TRACKERS.computeIfAbsent(sp.getUUID(), id -> new CapriEventsServer.Tracker());
         if (now >= t.fallCd) {
            t.fallCd = now + 600L;
            sendRandom(sp, "capri.sandevistan.react.fall.", 3, CapriEmotion.SHOCK, false);
         }
      }
   }

   private static void onEnemyKilled(ServerPlayer sp) {
      long now = sp.level().getGameTime();
      CapriEventsServer.Tracker t = TRACKERS.computeIfAbsent(sp.getUUID(), id -> new CapriEventsServer.Tracker());
      if (now - t.lastKillTick <= 240L) {
         t.killStreak++;
      } else {
         t.killStreak = 1;
      }

      t.lastKillTick = now;
      if (t.killStreak >= 3 && now >= t.streakCd) {
         t.killStreak = 0;
         t.streakCd = now + 500L;
         sendRandom(sp, "capri.sandevistan.react.killstreak.", 4, CapriEmotion.EXCITED, false);
      }
   }

   private static void tick(MinecraftServer server) {
      if (server.getTickCount() % 20 == 0) {
         for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            CapriEventsServer.Tracker t = TRACKERS.computeIfAbsent(sp.getUUID(), id -> new CapriEventsServer.Tracker());
            ResourceKey<Level> dim = sp.level().dimension();
            if (!CyberdeckServer.hasCapri(sp)) {
               t.lastDimension = dim;
            } else {
               long now = sp.level().getGameTime();
               if (t.lastDimension != null && !t.lastDimension.equals(dim) && now >= t.dimCd) {
                  t.dimCd = now + 400L;
                  if (dim.equals(Level.NETHER)) {
                     sendRandom(sp, "capri.sandevistan.react.nether.", 3, CapriEmotion.EXCITED, true);
                  } else if (dim.equals(Level.END)) {
                     sendRandom(sp, "capri.sandevistan.react.end.", 3, CapriEmotion.GLITCH, true);
                  }
               }

               t.lastDimension = dim;
               if (!sp.getAbilities().instabuild && sp.getFoodData().getFoodLevel() <= 6 && now >= t.hungerCd) {
                  t.hungerCd = now + 1800L;
                  sendRandom(sp, "capri.sandevistan.react.hunger.", 3, CapriEmotion.SAD, false);
               }
            }
         }
      }
   }

   private static void sendRandom(ServerPlayer sp, String keyPrefix, int poolSize, CapriEmotion emo, boolean spawnHolo) {
      int idx = 1 + sp.getRandom().nextInt(poolSize);
      ServerPlayNetworking.send(sp, CapriVoicePayload.textReaction(keyPrefix + idx, emo, spawnHolo));
   }

   private static boolean isRareOre(Block b) {
      return b == Blocks.DIAMOND_ORE
         || b == Blocks.DEEPSLATE_DIAMOND_ORE
         || b == Blocks.ANCIENT_DEBRIS
         || b == Blocks.EMERALD_ORE
         || b == Blocks.DEEPSLATE_EMERALD_ORE;
   }

   private static boolean isTechOre(Block b) {
      return b == Blocks.REDSTONE_ORE
         || b == Blocks.DEEPSLATE_REDSTONE_ORE
         || b == Blocks.GOLD_ORE
         || b == Blocks.DEEPSLATE_GOLD_ORE
         || b == Blocks.NETHER_GOLD_ORE
         || b == Blocks.IRON_ORE
         || b == Blocks.DEEPSLATE_IRON_ORE
         || b == Blocks.COPPER_ORE
         || b == Blocks.DEEPSLATE_COPPER_ORE;
   }

   private static boolean isMundaneBlock(BlockState state, Block b) {
      if (!state.is(BlockTags.BASE_STONE_OVERWORLD) && !state.is(BlockTags.DIRT) && !state.is(BlockTags.LOGS)) {
         String path = BuiltInRegistries.BLOCK.getKey(b).getPath();
         return path.equals("cobblestone") || path.equals("gravel") || path.equals("sand") || path.equals("netherrack");
      } else {
         return true;
      }
   }

   private static final class Tracker {
      int mundaneBlocks = 0;
      long lastMundaneTick = 0L;
      int killStreak = 0;
      long lastKillTick = 0L;
      ResourceKey<Level> lastDimension = null;
      long rareOreCd = 0L;
      long techOreCd = 0L;
      long boredCd = 0L;
      long advCd = 0L;
      long dimCd = 0L;
      long hungerCd = 0L;
      long fallCd = 0L;
      long streakCd = 0L;
   }
}
