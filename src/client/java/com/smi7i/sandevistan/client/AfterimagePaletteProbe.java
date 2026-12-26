package com.smi7i.sandevistan.client;

import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.ModItems;
import com.smi7i.sandevistan.Sandevistan;
import com.smi7i.sandevistan.mech.MechManager;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Locale;
import java.util.Queue;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** TEMPORARY live-render probe for afterimage palette screenshots. Removed before release build. */
final class AfterimagePaletteProbe {
    private static final Queue<String> QUEUE = new ArrayDeque<>();
    private static long stamp = -1L;
    private static int wait;

    private AfterimagePaletteProbe() {
    }

    static void tick(Minecraft mc) {
        try {
            Path path = Path.of("sandevistan_palette_probe.txt");
            if (!Files.exists(path)) {
                path = Path.of("run", "sandevistan_palette_probe.txt");
            }
            if (Files.exists(path)) {
                long modified = Files.getLastModifiedTime(path).toMillis();
                if (modified != stamp) {
                    stamp = modified;
                    QUEUE.clear();
                    for (String line : Files.readAllLines(path)) {
                        if (!line.isBlank() && !line.startsWith("#")) {
                            QUEUE.add(line.trim());
                        }
                    }
                }
            }
        } catch (Exception e) {
            Sandevistan.LOGGER.error("PALETTE_PROBE read", e);
        }
        if (mc.player == null || mc.level == null || wait-- > 0) {
            return;
        }
        String command = QUEUE.poll();
        if (command == null) {
            return;
        }
        String[] parts = command.split("\\s+", 2);
        try {
            switch (parts[0]) {
                case "delay" -> wait = Integer.parseInt(parts[1]);
                case "revive" -> {
                    Sandevistan.LOGGER.info("PALETTE_PROBE revive dead={} screen={}", mc.player.isDeadOrDying(), mc.screen);
                    if (mc.player.isDeadOrDying()) {
                        mc.player.respawn();
                        mc.setScreen(null);
                    }
                }
                case "shot" -> {
                    Screenshot.grab(mc.gameDirectory, "shot_" + parts[1] + ".png", mc.getMainRenderTarget(), c -> { });
                    Sandevistan.LOGGER.info("PALETTE_PROBE shot {} palette={} screen={}", parts[1], SandevistanConfig.get().effectiveAfterimagePalette(), mc.screen);
                }
                case "pauseoff" -> {
                    mc.options.pauseOnLostFocus = false;
                    Sandevistan.LOGGER.info("PALETTE_PROBE pauseoff");
                }
                case "singcd" -> {
                    try {
                        java.lang.reflect.Field cdf = com.smi7i.sandevistan.mech.MechSingularity.class.getDeclaredField("CD");
                        cdf.setAccessible(true);
                        ((java.util.Map<?, ?>)cdf.get(null)).clear();
                        Sandevistan.LOGGER.info("PALETTE_PROBE singcd cleared");
                    } catch (Throwable t) {
                        Sandevistan.LOGGER.error("PALETTE_PROBE singcd", t);
                    }
                }
                case "keymc" -> {
                    String[] a = parts[1].split("\\s+");
                    boolean down = a.length > 1 && "down".equals(a[1]);
                    com.mojang.blaze3d.platform.InputConstants.Key k = com.mojang.blaze3d.platform.InputConstants.getKey(Integer.parseInt(a[0]), 0);
                    net.minecraft.client.KeyMapping.set(k, down);
                    if (down) {
                        net.minecraft.client.KeyMapping.click(k);
                    }
                    Sandevistan.LOGGER.info("PALETTE_PROBE keymc key={} name={} down={} scanDown={}", a[0], k.getName(), down,
                       CyberdeckClient.SCANNER_MODE_KEY != null && CyberdeckClient.SCANNER_MODE_KEY.isDown());
                }
                case "palette" -> {
                    SandevistanConfig.get().afterimagePalette = AfterimagePalette.valueOf(parts[1].toUpperCase(Locale.ROOT));
                    Sandevistan.LOGGER.info("PALETTE_PROBE set {}", SandevistanConfig.get().effectiveAfterimagePalette());
                }
                case "hud" -> mc.options.hideGui = !"0".equals(parts[1]);
                case "camera" -> mc.options.setCameraType(switch (parts.length > 1 ? parts[1] : "third") {
                   case "first" -> CameraType.FIRST_PERSON;
                   case "front" -> CameraType.THIRD_PERSON_FRONT;
                   default -> CameraType.THIRD_PERSON_BACK;
                });
                case "tp" -> {
                   ServerPlayer sp = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                   String[] a = parts.length > 1 ? parts[1].split("\\s+") : new String[]{"0", "12"};
                   double x = sp.getX() + Double.parseDouble(a[0]);
                   double z = sp.getZ() + (a.length > 1 ? Double.parseDouble(a[1]) : 12.0);
                   int top = sp.serverLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int)Math.floor(x), (int)Math.floor(z));
                   sp.teleportTo(sp.serverLevel(), x, top + 1, z, sp.getYRot(), sp.getXRot());
                   Sandevistan.LOGGER.info("PALETTE_PROBE tp {} {} {}", x, top + 1, z);
                }
                case "look" -> {
                   ServerPlayer sp = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                   String[] a = parts.length > 1 ? parts[1].split("\\s+") : new String[]{"0", "0"};
                   sp.teleportTo(sp.serverLevel(), sp.getX(), sp.getY(), sp.getZ(), Float.parseFloat(a[0]), a.length > 1 ? Float.parseFloat(a[1]) : 0.0F);
                   Sandevistan.LOGGER.info("PALETTE_PROBE look {}", parts.length > 1 ? parts[1] : "0");
                }
                case "activate" -> {
                   net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.smi7i.sandevistan.ActionPayload(0));
                   Sandevistan.LOGGER.info("PALETTE_PROBE activate sent");
                }
                case "deactivate" -> {
                   net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.smi7i.sandevistan.ActionPayload(1));
                   Sandevistan.LOGGER.info("PALETTE_PROBE deactivate sent");
                }
                case "water" -> {
                   ServerPlayer sp = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                   net.minecraft.server.level.ServerLevel lv = sp.serverLevel();
                   net.minecraft.core.BlockPos base = sp.blockPosition();
                   boolean found = false;
                   outer:
                   for (int r = 1; r <= 28 && !found; r++) {
                      for (int dx = -r; dx <= r && !found; dx++) {
                         for (int dz = -r; dz <= r && !found; dz++) {
                            if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                            net.minecraft.core.BlockPos p = base.offset(dx, 0, dz);
                            for (int dy = -6; dy <= 6; dy++) {
                               net.minecraft.core.BlockPos q = p.offset(0, dy, 0);
                               if (lv.getBlockState(q).is(net.minecraft.world.level.block.Blocks.WATER)) {
                                  sp.teleportTo(lv, q.getX() + 0.5, q.getY() + 0.2, q.getZ() + 0.5, sp.getYRot(), 10.0F);
                                  Sandevistan.LOGGER.info("PALETTE_PROBE water at {} {} {}", q.getX(), q.getY(), q.getZ());
                                  found = true;
                                  break;
                               }
                            }
                         }
                      }
                   }
                   if (!found) Sandevistan.LOGGER.info("PALETTE_PROBE water not found");
                }
                case "doses" -> {
                   ServerPlayer sp = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                   sp.setAttached(ModAttachments.MECH_DOSES, Integer.parseInt(parts.length > 1 ? parts[1] : "5"));
                   MechManager.sync(sp);
                   Sandevistan.LOGGER.info("PALETTE_PROBE doses {}", parts.length > 1 ? parts[1] : "5");
                }
                case "cardtest" -> {
                   ServerPlayer sp = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                   sp.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                   sp.getInventory().setItem(0, new ItemStack(com.smi7i.sandevistan.ModItems.CYBERDECK_PARALINE));
                   net.minecraft.client.gui.screens.inventory.InventoryScreen screen =
                      new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player);
                   mc.setScreen(screen);
                   int guiX = (screen.width - 176) / 2 + 8 + 8;
                   int guiY = (screen.height - 166) / 2 + 142 + 8;
                   double px = guiX * (double)mc.getWindow().getScreenWidth() / mc.getWindow().getGuiScaledWidth();
                   double py = guiY * (double)mc.getWindow().getScreenHeight() / mc.getWindow().getGuiScaledHeight();
                   try {
                      java.lang.reflect.Field fx = net.minecraft.client.MouseHandler.class.getDeclaredField("xpos");
                      java.lang.reflect.Field fy = net.minecraft.client.MouseHandler.class.getDeclaredField("ypos");
                      fx.setAccessible(true); fy.setAccessible(true);
                      fx.setDouble(mc.mouseHandler, px);
                      fy.setDouble(mc.mouseHandler, py);
                   } catch (ReflectiveOperationException e) {
                      Sandevistan.LOGGER.error("PALETTE_PROBE cardtest mouse", e);
                   }
                   Sandevistan.LOGGER.info("PALETTE_PROBE cardtest {} {} gui {} {}", px, py, guiX, guiY);
                }
                case "creative" -> {
                   ServerPlayer sp = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                   sp.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                   Sandevistan.LOGGER.info("PALETTE_PROBE creative");
                }
                case "day" -> {
                   ServerPlayer sp = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                   sp.serverLevel().setDayTime(6000L);
                   Sandevistan.LOGGER.info("PALETTE_PROBE day set");
                }
                case "equip" -> {
                   ServerPlayer sp = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                   String[] a = parts[1].split("\\s+");
                   String slot = a[0];
                   String itemKey = a.length > 1 ? a[1] : "";
                   ItemStack stack = switch (itemKey) {
                      case "sandevistan" -> new ItemStack(ModItems.SANDEVISTAN);
                      case "david" -> new ItemStack(ModItems.SANDEVISTAN_DAVID);
                      case "capri" -> new ItemStack(ModItems.CYBERDECK_CAPRI);
                      case "kiroshi" -> new ItemStack(ModItems.KIROSHI_OPTICS);
                      case "kiroshi_sentry" -> new ItemStack(ModItems.KIROSHI_SENTRY);
                      case "kiroshi_oracle" -> new ItemStack(ModItems.KIROSHI_ORACLE);
                      case "mantis" -> new ItemStack(ModItems.MANTIS_BLADES);
                      case "mantis_thermal" -> new ItemStack(ModItems.MANTIS_BLADES_THERMAL);
                      case "mantis_electric" -> new ItemStack(ModItems.MANTIS_BLADES_ELECTRIC);
                      case "gorilla" -> new ItemStack(ModItems.GORILLA_ARMS);
                      case "gorilla_thermal" -> new ItemStack(ModItems.GORILLA_ARMS_THERMAL);
                      case "gorilla_electric" -> new ItemStack(ModItems.GORILLA_ARMS_ELECTRIC);
                      case "monowire" -> new ItemStack(ModItems.MONOWIRE);
                      case "monowire_thermal" -> new ItemStack(ModItems.MONOWIRE_THERMAL);
                      case "monowire_electric" -> new ItemStack(ModItems.MONOWIRE_ELECTRIC);
                      case "pls" -> new ItemStack(ModItems.PLS_PHYSICAL);
                      case "pls_thermal" -> new ItemStack(ModItems.PLS_THERMAL);
                      case "pls_electric" -> new ItemStack(ModItems.PLS_ELECTRIC);
                      case "pls_maine" -> new ItemStack(ModItems.PLS_MAINE);
                      default -> ItemStack.EMPTY;
                   };
                   switch (slot) {
                      case "back" -> sp.setAttached(ModAttachments.IMPLANT, stack);
                      case "head" -> sp.setAttached(ModAttachments.HEAD_IMPLANT, stack);
                      case "arms" -> sp.setAttached(ModAttachments.ARMS_IMPLANT, stack);
                      case "legs" -> sp.setAttached(ModAttachments.LEGS_IMPLANT, stack);
                      default -> { }
                   }
                   Sandevistan.LOGGER.info("PALETTE_PROBE equip {} {}", slot, itemKey);
                }
                case "toggle" -> {
                   String kind = parts.length > 1 ? parts[1] : "mantis";
                   switch (kind) {
                      case "mantis" -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.smi7i.sandevistan.MantisTogglePayload());
                      case "monowire" -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.smi7i.sandevistan.MonowireTogglePayload());
                      case "pls" -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.smi7i.sandevistan.PlsTogglePayload());
                      default -> { }
                   }
                   Sandevistan.LOGGER.info("PALETTE_PROBE toggle {}", kind);
                }
                case "key" -> {
                   String[] a = parts[1].split("\\s+");
                   boolean down = a.length > 1 && "down".equals(a[1]);
                   switch (a[0]) {
                      case "kiro_scan" -> KiroshiClient.SCAN_KEY.setDown(down);
                      case "kiro_zoom" -> KiroshiClient.ZOOM_KEY.setDown(down);
                      case "cyber_scan" -> CyberdeckClient.SCANNER_MODE_KEY.setDown(down);
                      default -> { }
                   }
                   Sandevistan.LOGGER.info("PALETTE_PROBE key {} {}", a[0], down);
                }
                case "equipstart" -> {
                   ServerPlayer sp = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                   int delay = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
                   sp.setAttached(ModAttachments.MECH, true);
                   sp.setAttached(ModAttachments.MECH_TICKS, 1200);
                   sp.setAttached(ModAttachments.MECH_EQUIP_START, sp.level().getGameTime() - delay);
                   sp.refreshDimensions();
                   MechManager.sync(sp);
                   Sandevistan.LOGGER.info("PALETTE_PROBE equipstart delay={}", delay);
                }
                case "closescreen" -> mc.setScreen(null);
                case "capriholo" -> {
                   com.smi7i.sandevistan.client.CapriHoloRenderer.spawnPeripheral(false, false);
                   Sandevistan.LOGGER.info("PALETTE_PROBE capriholo");
                }
                case "singshot" -> {
                   net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.smi7i.sandevistan.mech.SingularityPayload(1));
                   Sandevistan.LOGGER.info("PALETTE_PROBE singshot");
                }
                case "capriprompt" -> {
                   mc.setScreen(new CapriPromptScreen());
                   Sandevistan.LOGGER.info("PALETTE_PROBE capriprompt");
                }
                case "capriradial" -> {
                   mc.setScreen(new CapriRadialMenuScreen());
                   Sandevistan.LOGGER.info("PALETTE_PROBE capriradial");
                }
                case "platform" -> {
                   ServerPlayer sp = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                   net.minecraft.server.level.ServerLevel lv = sp.serverLevel();
                   net.minecraft.core.BlockPos c = new net.minecraft.core.BlockPos(62, 99, -20);
                   for (int dx = -3; dx <= 3; dx++) {
                      for (int dz = -3; dz <= 3; dz++) {
                         for (int dy = -3; dy < 0; dy++) {
                            lv.setBlock(c.offset(dx, dy, dz), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 2);
                         }
                      }
                   }
                   sp.teleportTo(lv, 62.5, 100.0, -19.5, 0.0F, 0.0F);
                   Sandevistan.LOGGER.info("PALETTE_PROBE platform");
                }
                case "board" -> {
                   ServerPlayer sp = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                   net.minecraft.server.level.ServerLevel lv = sp.serverLevel();
                   com.smi7i.sandevistan.mech.MechSuitEntity suit =
                      new com.smi7i.sandevistan.mech.MechSuitEntity(MechManager.MECH_SUIT, lv);
                   suit.moveTo(sp.getX(), sp.getY(), sp.getZ(), sp.getYRot(), 0.0F);
                   suit.setSpawnTime(lv.getGameTime() - 100L);
                   lv.addFreshEntity(suit);
                   MechManager.startBoarding(sp, suit);
                   Sandevistan.LOGGER.info("PALETTE_PROBE board started suitId={}", suit.getId());
                }
                case "dry" -> {
                   ServerPlayer sp = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                   net.minecraft.server.level.ServerLevel lv = sp.serverLevel();
                   int bx = sp.blockPosition().getX();
                   int bz = sp.blockPosition().getZ();
                   boolean found = false;
                   for (int r = 0; r <= 160 && !found; r++) {
                      for (int dx = -r; dx <= r && !found; dx++) {
                         for (int dz = -r; dz <= r && !found; dz++) {
                            if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
                               continue;
                            }
                            int x = bx + dx;
                            int z = bz + dz;
                            net.minecraft.core.BlockPos top = lv.getHeightmapPos(
                               net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                               new net.minecraft.core.BlockPos(x, 0, z));
                            net.minecraft.world.level.block.state.BlockState st = lv.getBlockState(top.below());
                            if (top.getY() >= 64 && top.getY() <= 110
                                  && st.isSolidRender(lv, top.below())
                                  && !st.is(net.minecraft.world.level.block.Blocks.ICE)
                                  && !st.is(net.minecraft.world.level.block.Blocks.PACKED_ICE)
                                  && !st.is(net.minecraft.world.level.block.Blocks.BLUE_ICE)
                                  && !st.is(net.minecraft.world.level.block.Blocks.SNOW_BLOCK)) {
                               sp.teleportTo(lv, x + 0.5, top.getY(), z + 0.5, sp.getYRot(), 0.0F);
                               Sandevistan.LOGGER.info("PALETTE_PROBE dry at {} {} {} r={}", x, top.getY(), z, r);
                               found = true;
                            }
                         }
                      }
                   }
                   if (!found) {
                      Sandevistan.LOGGER.info("PALETTE_PROBE dry not found");
                   }
                }
                case "huddebug" -> {
                   net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(
                      net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("sandevistan", "probe_debug"),
                      (g, dt) -> {
                         g.delegate().fill(140, 218, 200, 238, 0xFFFF00FF);
                         g.delegate().flush();
                      });
                   Sandevistan.LOGGER.info("PALETTE_PROBE huddebug registered");
                }
                case "clearinv" -> {
                   ServerPlayer sp = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                   sp.getInventory().clearContent();
                   sp.inventoryMenu.broadcastChanges();
                   Sandevistan.LOGGER.info("PALETTE_PROBE clearinv");
                }
                case "logstate" -> {
                   ServerPlayer sp = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                   Sandevistan.LOGGER.info("PALETTE_PROBE screen={} scanActive={} scanDown={} pauseOpt={}", mc.screen,
                      CyberdeckClient.isScannerModeActive(),
                      CyberdeckClient.SCANNER_MODE_KEY != null && CyberdeckClient.SCANNER_MODE_KEY.isDown(),
                      mc.options.pauseOnLostFocus);
                   Sandevistan.LOGGER.info("PALETTE_PROBE state mech={} equipping={} boarding={} cut={} cutPulled={} equipStart={} gameTime={} spPos=({},{},{})",
                      ModAttachments.hasMech(mc.player),
                      MechManager.isEquipping(mc.player),
                      MechManager.isBoarding(mc.player),
                      com.smi7i.sandevistan.client.mech.MechCutscene.active(),
                      com.smi7i.sandevistan.client.mech.MechCutscene.pulled(),
                      mc.player.getAttachedOrElse(ModAttachments.MECH_EQUIP_START, 0L),
                      mc.level.getGameTime(),
                      sp.getX(), sp.getY(), sp.getZ());
                }
                case "spawnmob" -> {
                   ServerPlayer sp = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                   double yaw = Math.toRadians(sp.getYRot());
                   double fx = -Math.sin(yaw);
                   double fz = Math.cos(yaw);
                   net.minecraft.world.entity.monster.Zombie z = new net.minecraft.world.entity.monster.Zombie(
                      net.minecraft.world.entity.EntityType.ZOMBIE, sp.serverLevel());
                   z.moveTo(sp.getX() + fx * 2.0, sp.getY(), sp.getZ() + fz * 2.0, 180.0F, 0.0F);
                   sp.serverLevel().addFreshEntity(z);
                   sp.serverLevel().setBlockAndUpdate(sp.blockPosition().offset((int)Math.round(fx * 4.0), -1, (int)Math.round(fz * 4.0)),
                      net.minecraft.world.level.block.Blocks.DIAMOND_ORE.defaultBlockState());
                   Sandevistan.LOGGER.info("PALETTE_PROBE spawnmob");
                }
                case "creativeopen" -> {
                   ServerPlayer sp = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                   sp.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                   Sandevistan.LOGGER.info("PALETTE_PROBE creativeopen");
                }
                case "creativescreen" -> {
                   mc.setScreen(new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(
                      mc.player, mc.player.connection.enabledFeatures(), mc.player.canUseGameMasterBlocks()));
                   Sandevistan.LOGGER.info("PALETTE_PROBE creativescreen gui={}x{}", mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
                }
                case "creativetab" -> {
                   net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen scr = (net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen)mc.screen;
                   if (scr != null) {
                      net.minecraft.world.item.CreativeModeTab tab = "cyber".equals(parts[1]) ? ModItems.CYBERWARE_TAB : net.minecraft.world.item.CreativeModeTabs.getDefaultTab();
                      if ("inventory".equals(parts[1])) {
                         for (net.minecraft.world.item.CreativeModeTab t : net.minecraft.world.item.CreativeModeTabs.allTabs()) {
                            if (t.getType() == net.minecraft.world.item.CreativeModeTab.Type.INVENTORY) {
                               tab = t;
                               break;
                            }
                         }
                      }
                      if (scr instanceof net.fabricmc.fabric.api.client.itemgroup.v1.FabricCreativeInventoryScreen fab) {
                         int page = fab.getPage(tab);
                         if (page != fab.getCurrentPage()) {
                            fab.switchToPage(page);
                         }
                         fab.setSelectedItemGroup(tab);
                      } else {
                         try {
                            java.lang.reflect.Method m = net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen.class.getDeclaredMethod("selectTab", net.minecraft.world.item.CreativeModeTab.class);
                            m.setAccessible(true);
                            m.invoke(scr, tab);
                         } catch (ReflectiveOperationException e) {
                            Sandevistan.LOGGER.error("PALETTE_PROBE creativetab", e);
                         }
                      }
                      Sandevistan.LOGGER.info("PALETTE_PROBE creativetab {}", parts[1]);
                   }
                }
                case "modelbounds" -> {
                   net.minecraft.client.resources.model.BakedModel m = CyberwareModels.model(
                      net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("sandevistan", parts[1]));
                   net.minecraft.util.RandomSource rnd = net.minecraft.util.RandomSource.create(42L);
                   float mnX = 1e9F, mnY = 1e9F, mnZ = 1e9F, mxX = -1e9F, mxY = -1e9F, mxZ = -1e9F;
                   int count = 0;
                   for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.values()) {
                      rnd.setSeed(42L);
                      for (net.minecraft.client.renderer.block.model.BakedQuad q : m.getQuads(null, dir, rnd)) {
                         int[] v = q.getVertices();
                         for (int i = 0; i + 7 < v.length; i += 8) {
                            float x = Float.intBitsToFloat(v[i]);
                            float y = Float.intBitsToFloat(v[i + 1]);
                            float z = Float.intBitsToFloat(v[i + 2]);
                            mnX = Math.min(mnX, x); mnY = Math.min(mnY, y); mnZ = Math.min(mnZ, z);
                            mxX = Math.max(mxX, x); mxY = Math.max(mxY, y); mxZ = Math.max(mxZ, z);
                         }
                         count++;
                      }
                   }
                   Sandevistan.LOGGER.info("PALETTE_PROBE modelbounds {} quads={} min=({},{},{}) max=({},{},{}) missing={}",
                      parts[1], count, mnX, mnY, mnZ, mxX, mxY, mxZ,
                      m == mc.getModelManager().getMissingModel());
                }
                case "hover" -> {
                   String[] a = parts[1].split("\\s+");
                   double gx = Double.parseDouble(a[0]);
                   double gy = Double.parseDouble(a[1]);
                   double px = gx * mc.getWindow().getScreenWidth() / mc.getWindow().getGuiScaledWidth();
                   double py = gy * mc.getWindow().getScreenHeight() / mc.getWindow().getGuiScaledHeight();
                   try {
                      Field fx = net.minecraft.client.MouseHandler.class.getDeclaredField("xpos");
                      Field fy = net.minecraft.client.MouseHandler.class.getDeclaredField("ypos");
                      fx.setAccessible(true); fy.setAccessible(true);
                      fx.setDouble(mc.mouseHandler, px);
                      fy.setDouble(mc.mouseHandler, py);
                   } catch (ReflectiveOperationException e) {
                      Sandevistan.LOGGER.error("PALETTE_PROBE hover", e);
                   }
                   Sandevistan.LOGGER.info("PALETTE_PROBE hover {} {}", gx, gy);
                }
                case "category" -> {
                   CyberpunkCreativeUi.setActiveCategory(com.smi7i.sandevistan.ModCreativeCategory.valueOf(parts[1].toUpperCase(Locale.ROOT)));
                }
                case "drop" -> {
                   com.smi7i.sandevistan.client.mech.MechLifeHud.showDrop();
                   Sandevistan.LOGGER.info("PALETTE_PROBE drop panel shown");
                }
                case "push" -> {
                   net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.smi7i.sandevistan.mech.PushPayload());
                   Sandevistan.LOGGER.info("PALETTE_PROBE push sent");
                }
                case "singularity" -> {
                   net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.smi7i.sandevistan.mech.SingularityPayload("fire".equals(parts.length > 1 ? parts[1] : "") ? 1 : 0));
                   Sandevistan.LOGGER.info("PALETTE_PROBE singularity sent");
                }
                case "arm" -> {
                    ServerPlayer sp = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                    sp.setAttached(ModAttachments.IMPLANT, new ItemStack(ModItems.SANDEVISTAN));
                    sp.setAttached(ModAttachments.MECH, true);
                    sp.setAttached(ModAttachments.MECH_TICKS, 1200);
                    sp.setAttached(ModAttachments.MECH_DOSES, 0);
                    sp.setAttached(ModAttachments.MECH_LOST, 0);
                    sp.setAttached(ModAttachments.MECH_EQUIP_START, 0L);
                    sp.setAttached(ModAttachments.MECH_DEATH_START, 0L);
                    sp.setAttached(ModAttachments.MECH_SHOWDOWN_START, 0L);
                    sp.refreshDimensions();
                    MechManager.sync(sp);
                    Sandevistan.LOGGER.info("PALETTE_PROBE armed localMech={}", ModAttachments.hasMech(mc.player));
                }
                case "disarm" -> {
                    ServerPlayer sp = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                    sp.setAttached(ModAttachments.MECH, false);
                    sp.setAttached(ModAttachments.MECH_TICKS, 0);
                    sp.setAttached(ModAttachments.MECH_DOSES, 0);
                    sp.setAttached(ModAttachments.MECH_LOST, 0);
                    sp.setAttached(ModAttachments.MECH_EQUIP_START, 0L);
                    sp.refreshDimensions();
                    MechManager.sync(sp);
                    Sandevistan.LOGGER.info("PALETTE_PROBE disarmed localMech={}", ModAttachments.hasMech(mc.player));
                }
                case "gallery" -> {
                    String[] args = parts.length > 1 ? parts[1].split("\\s+") : new String[0];
                    int count = args.length > 0 ? Integer.parseInt(args[0]) : 12;
                    int age = args.length > 1 ? Integer.parseInt(args[1]) : 0;
                    stage(mc, count, age);
                }
                case "clear" -> SandevistanAfterimages.clear();
                case "showdown" -> {
                   ServerPlayer sp = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                   sp.setAttached(ModAttachments.MECH_TICKS, 1200);
                   sp.setAttached(ModAttachments.MECH_DOSES, 0);
                   sp.setAttached(ModAttachments.MECH_SHOWDOWN_DONE, false);
                   sp.setAttached(ModAttachments.MECH_SHOWDOWN_START, sp.level().getGameTime());
                   Sandevistan.LOGGER.info("PALETTE_PROBE showdown armed");
                }
                case "reset" -> {
                   ServerPlayer sp = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                   sp.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                   sp.serverLevel().setDayTime(6000L);
                   sp.setAttached(ModAttachments.IMPLANT, ItemStack.EMPTY);
                   sp.setAttached(ModAttachments.ARMS_IMPLANT, ItemStack.EMPTY);
                   sp.setAttached(ModAttachments.HEAD_IMPLANT, ItemStack.EMPTY);
                   sp.setAttached(ModAttachments.LEGS_IMPLANT, ItemStack.EMPTY);
                   sp.setAttached(ModAttachments.SKIN_IMPLANT, ItemStack.EMPTY);
                   sp.setAttached(ModAttachments.MECH, false);
                   sp.setAttached(ModAttachments.MECH_TICKS, 0);
                   sp.setAttached(ModAttachments.MECH_DOSES, 5);
                   sp.setAttached(ModAttachments.MECH_LOST, 0);
                   sp.setAttached(ModAttachments.MECH_ATTACK_START, 0L);
                   sp.setAttached(ModAttachments.MECH_EQUIP_START, 0L);
                   sp.setAttached(ModAttachments.MECH_BOARD_START, 0L);
                   sp.setAttached(ModAttachments.MECH_SKILL_START, 0L);
                   sp.setAttached(ModAttachments.MECH_METEOR_START, 0L);
                   sp.setAttached(ModAttachments.MECH_METEOR_DROP, 0L);
                   sp.setAttached(ModAttachments.MECH_DEATH_START, 0L);
                   sp.setAttached(ModAttachments.MECH_PUSH_START, 0L);
                   sp.setAttached(ModAttachments.MECH_SING_START, 0L);
                   sp.setAttached(ModAttachments.MECH_SING_FIRE, 0L);
                   sp.setAttached(ModAttachments.MECH_SHOWDOWN_START, 0L);
                   sp.setAttached(ModAttachments.MECH_SHOWDOWN_DONE, false);
                   sp.refreshDimensions();
                   sp.teleportTo(sp.serverLevel(), 62.7, 63.0, -19.8, 0.0F, 0.0F);
                   MechManager.sync(sp);
                   Sandevistan.LOGGER.info("PALETTE_PROBE reset");
                }
                case "stop" -> mc.stop();
                default -> Sandevistan.LOGGER.warn("PALETTE_PROBE unknown {}", command);
            }
        } catch (Throwable t) {
            Sandevistan.LOGGER.error("PALETTE_PROBE failed " + command, t);
        }
    }

    private static void stage(Minecraft mc, int count, int age) throws Exception {
        SandevistanAfterimages.clear();
        Field ticksField = SandevistanAfterimages.class.getDeclaredField("clientTicks");
        ticksField.setAccessible(true);
        long now = ticksField.getLong(null);
        double yaw = Math.toRadians(mc.player.getYRot());
        double rightX = -Math.cos(yaw);
        double rightZ = -Math.sin(yaw);
        for (int i = 0; i < count; i++) {
            AfterimageRenderState state = SandevistanAfterimages.snapshot(mc, mc.player, false);
            double offset = 0.9 + i * 0.52;
            state.x = mc.player.getX() + rightX * offset;
            state.z = mc.player.getZ() + rightZ * offset;
            state.bornTick = now - age;
            SandevistanAfterimages.addExternal(state);
            Sandevistan.LOGGER.info("PALETTE_PROBE staged i={} index={} rgb={}",
                    i, state.index, String.format("%06X", SandevistanConfig.get().effectiveAfterimagePalette().rgbFor(state)));
        }
        Sandevistan.LOGGER.info("PALETTE_PROBE gallery count={} age={} palette={} alpha={}",
                count, age, SandevistanConfig.get().effectiveAfterimagePalette(),
                SandevistanConfig.get().effectiveAfterimagePalette() == AfterimagePalette.ORIGINAL
                        ? SandevistanAfterimages.START_ALPHA : SandevistanAfterimages.CURATED_ALPHA);
    }
}
