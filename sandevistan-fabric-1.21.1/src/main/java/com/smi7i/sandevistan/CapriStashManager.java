package com.smi7i.sandevistan;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.smi7i.sandevistan.mob.ModEntities;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public final class CapriStashManager {
   private static final int MIN_DIST = 155;
   private static final int MAX_DIST = 345;
   private static int tickCounter = 0;

   private CapriStashManager() {
   }

   public static void init() {
      ServerTickEvents.END_SERVER_TICK.register(CapriStashManager::onServerTick);
      CommandRegistrationCallback.EVENT.register((CommandRegistrationCallback)(dispatcher, registryAccess, environment) -> {
         dispatcher.register(buildCommand("sandevistan"));
         dispatcher.register(buildCommand("cyberware"));
      });
   }

   private static LiteralArgumentBuilder<CommandSourceStack> buildCommand(String rootName) {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(rootName)
                  .requires(source -> source.hasPermission(2)))
               .then(Commands.literal("capri").executes(ctx -> executeCapriHint((CommandSourceStack)ctx.getSource()))))
            .then(Commands.literal("unique").executes(ctx -> executeUniqueStatus((CommandSourceStack)ctx.getSource()))))
         .then(
            Commands.literal("rep")
               .then(
                  Commands.argument("value", IntegerArgumentType.integer(0, 100))
                     .executes(ctx -> executeSetReputation((CommandSourceStack)ctx.getSource(), IntegerArgumentType.getInteger(ctx, "value")))
               )
         );
   }

   private static int executeSetReputation(CommandSourceStack source, int value) {
      ServerPlayer player = source.getPlayer();
      if (player == null) {
         source.sendFailure(Component.literal("Команда доступна только для игрока."));
         return 0;
      } else {
         PerkManager.setReputation(player, value);
         source.sendSuccess(() -> Component.literal("§b[РЕПУТАЦИЯ] §fУстановлено значение: §e" + value + "/100"), false);
         return 1;
      }
   }

   private static int executeCapriHint(CommandSourceStack source) {
      MinecraftServer server = source.getServer();
      ServerLevel overworld = server.overworld();
      CyberwareWorldState state = CyberwareWorldState.get(server);
      if (!state.isCapriSpawned()) {
         ensureCapriStashSpawned(overworld, state);
      }

      BlockPos pos = state.getCapriStashPos();
      if (pos == null) {
         source.sendFailure(Component.literal("[ARASAKA] Не удалось определить координаты тайника Капри."));
         return 0;
      }

      String status = state.isCapriFound() ? "§aУже найден игроком" : "§eОжидает в Кейсе Арасаки на поверхности";
      String extra = "";
      if (source.getEntity() instanceof ServerPlayer sp && sp.level() == overworld) {
         int dx = pos.getX() - sp.blockPosition().getX();
         int dz = pos.getZ() - sp.blockPosition().getZ();
         int dist = (int)Math.round(Math.hypot(dx, dz));
         extra = " §7(" + dist + " бл., " + directionRu(dx, dz) + ")";
      }

      String tpCmd = "/tp @s " + pos.getX() + " " + (pos.getY() + 1) + " " + pos.getZ();
      Component coordsComp = Component.literal("[" + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + "]")
         .setStyle(
            Style.EMPTY
               .withColor(ChatFormatting.AQUA)
               .withBold(true)
               .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, tpCmd))
               .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Нажмите, чтобы вставить: " + tpCmd)))
         );
      Component msg = Component.literal("§d[CAPRI // ТАЙНИК ARASAKA] §fВерхний мир: ")
         .append(coordsComp)
         .append(Component.literal(extra + "\n§7Статус: " + status));
      source.sendSuccess(() -> msg, false);
      return 1;
   }

   private static int executeUniqueStatus(CommandSourceStack source) {
      CyberwareWorldState state = CyberwareWorldState.get(source.getServer());
      String david = state.isUniqueClaimed("sandevistan_david") ? "§cЗанят / Найден" : "§aДоступен в эндгейм-кейсах";
      String maine = state.isUniqueClaimed("pls_maine") ? "§cЗанят / Найден" : "§aДоступен в эндгейм-кейсах";
      String capri = state.isCapriFound()
         ? "§aНайден игроком"
         : (state.isCapriSpawned() ? "§eВ кейсе Арасаки " + formatPos(state.getCapriStashPos()) : "§7Ожидает генерации");
      source.sendSuccess(
         () -> Component.literal(
            "§6=== УНИКАЛЬНЫЕ ИМПЛАНТЫ МИРА ===\n§f• Сандевистан Дэвида: " + david + "\n§f• Ручная пушка Мейна: " + maine + "\n§f• ИИ-чип Капри: " + capri
         ),
         false
      );
      return 1;
   }

   private static String formatPos(BlockPos pos) {
      return pos == null ? "" : "[" + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + "]";
   }

   private static String directionRu(int dx, int dz) {
      double angle = Math.toDegrees(Math.atan2(dz, dx));
      if (angle >= -22.5 && angle < 22.5) {
         return "на восток";
      } else if (angle >= 22.5 && angle < 67.5) {
         return "на юго-восток";
      } else if (angle >= 67.5 && angle < 112.5) {
         return "на юг";
      } else if (angle >= 112.5 && angle < 157.5) {
         return "на юго-запад";
      } else if (angle >= 157.5 || angle < -157.5) {
         return "на запад";
      } else if (angle >= -157.5 && angle < -112.5) {
         return "на северо-запад";
      } else {
         return angle >= -112.5 && angle < -67.5 ? "на север" : "на северо-восток";
      }
   }

   private static void onServerTick(MinecraftServer server) {
      tickCounter++;
      if (tickCounter % 40 == 0) {
         ServerLevel overworld = server.overworld();
         if (overworld != null) {
            CyberwareWorldState state = CyberwareWorldState.get(server);
            if (!state.isCapriSpawned()) {
               ensureCapriStashSpawned(overworld, state);
            }

            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
               scanPlayerForUniques(player, state);
            }
         }
      }
   }

   private static void scanPlayerForUniques(ServerPlayer player, CyberwareWorldState state) {
      for (ImplantSlot.Kind kind : ImplantSlot.Kind.values()) {
         markIfUnique(CyberwareCapacity.getSlotItem(player, kind), state);
      }

      Inventory inv = player.getInventory();

      for (int i = 0; i < inv.getContainerSize(); i++) {
         markIfUnique(inv.getItem(i), state);
      }
   }

   private static void markIfUnique(ItemStack stack, CyberwareWorldState state) {
      if (stack != null && !stack.isEmpty()) {
         if (stack.is(ModItems.CYBERDECK_CAPRI)) {
            state.markCapriFound();
         } else {
            String uid = CyberwareWorldState.uniqueIdOf(stack);
            if (uid != null) {
               state.markUniqueClaimed(uid);
            }
         }
      }
   }

   private static void ensureCapriStashSpawned(ServerLevel level, CyberwareWorldState state) {
      if (!state.isCapriSpawned()) {
         BlockPos spawn = level.getSharedSpawnPos();
         RandomSource rand = RandomSource.create(level.getSeed() ^ 6503695608337365433L);
         BlockPos bestPos = null;

         for (int attempt = 0; attempt < 28; attempt++) {
            double angle = rand.nextDouble() * Math.PI * 2.0;
            int dist = 155 + rand.nextInt(191);
            int tx = spawn.getX() + (int)Math.round(Math.cos(angle) * dist);
            int tz = spawn.getZ() + (int)Math.round(Math.sin(angle) * dist);
            level.getChunk(tx >> 4, tz >> 4);
            int surfaceY = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, tx, tz);
            if (surfaceY > level.getMinBuildHeight() + 8) {
               BlockPos groundPos = new BlockPos(tx, surfaceY - 1, tz);
               BlockState ground = level.getBlockState(groundPos);
               BlockState above = level.getBlockState(groundPos.above());
               boolean wet = !ground.getFluidState().isEmpty() || !above.getFluidState().isEmpty();
               if (!wet && ground.isSolidRender(level, groundPos)) {
                  bestPos = groundPos.above();
                  break;
               }
            }
         }

         if (bestPos == null) {
            int tx = spawn.getX() + 210;
            int tz = spawn.getZ() + 140;
            level.getChunk(tx >> 4, tz >> 4);
            int surfaceY = Math.max(level.getSeaLevel() + 1, level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, tx, tz));
            bestPos = new BlockPos(tx, surfaceY, tz);
         }

         buildArasakaDropSite(level, bestPos, rand);
         state.markCapriSpawned(bestPos);
         Sandevistan.LOGGER.info("[Sandevistan] Spawned unique Capri Arasaka Case stash at {}", bestPos);
      }
   }

   private static void buildArasakaDropSite(ServerLevel level, BlockPos center, RandomSource rand) {
      BlockPos floorY = center.below();

      for (int dx = -1; dx <= 1; dx++) {
         for (int dz = -1; dz <= 1; dz++) {
            BlockPos base = floorY.offset(dx, 0, dz);
            BlockState tile = dx == 0 && dz == 0
               ? Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState()
               : (
                  Math.abs(dx) == 1 && Math.abs(dz) == 1
                     ? Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
                     : Blocks.POLISHED_BLACKSTONE.defaultBlockState()
               );
            level.setBlock(base, tile, 3);
            if (!level.getBlockState(base.below()).isSolidRender(level, base.below())) {
               level.setBlock(base.below(), Blocks.BLACKSTONE.defaultBlockState(), 3);
            }

            for (int dy = 1; dy <= 3; dy++) {
               level.setBlock(floorY.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
            }
         }
      }

      level.setBlock(center.offset(-1, 0, -1), Blocks.IRON_BARS.defaultBlockState(), 3);
      level.setBlock(center.offset(1, 0, 1), Blocks.IRON_BARS.defaultBlockState(), 3);
      level.setBlock(center.offset(-1, 1, -1), Blocks.REDSTONE_TORCH.defaultBlockState(), 3);
      level.setBlock(center.offset(1, 0, -1), Blocks.BLACKSTONE_SLAB.defaultBlockState(), 3);
      Direction facing = Plane.HORIZONTAL.getRandomDirection(rand);
      level.setBlock(center, (BlockState)ModBlocks.ARASAKA_CASE.defaultBlockState().setValue(ArasakaCaseBlock.FACING, facing), 3);
      if (level.getBlockEntity(center) instanceof ArasakaCaseBlockEntity be) {
         be.setItem(1, new ItemStack(ModItems.ITEM_COMPONENT_TIER2, 4));
         be.setItem(4, new ItemStack(ModItems.CYBERDECK_CAPRI));
         be.setItem(6, new ItemStack(ModItems.ITEM_COMPONENT_TIER3, 2));
         be.setItem(7, new ItemStack(ModItems.IMMUNOBLOCKER, 1));
         be.setChanged();
      }

      ModEntities.spawnArasakaGuards(level, center, rand);
   }
}
