package com.smi7i.sandevistan.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import com.smi7i.sandevistan.CyberdeckServer;
import com.smi7i.sandevistan.KiroshiServer;
import com.smi7i.sandevistan.KiroshiStatePayload;
import com.smi7i.sandevistan.KiroshiType;
import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.PerkManager;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.BasePressurePlateBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DecoratedPotBlock;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class KiroshiClient {
   public static KeyMapping SCAN_KEY;
   public static KeyMapping ZOOM_KEY;
   public static final double SCAN_RADIUS = 48.0;
   public static final double BLOCK_SCAN_RADIUS = 18.0;
   public static final int SCAN_PHASE_TICKS = 30;
   public static final int HIGHLIGHT_TICKS = 160;
   public static final int COOLDOWN_TICKS = 120;
   private static final int COOLDOWN_POPUP_TICKS = 32;
   private static final int MAX_HIGHLIGHTED_BLOCKS = 120;
   private static final float[] ZOOM_LEVELS = new float[]{1.0F, 2.0F, 4.0F, 8.0F};
   private static final int ZOOM_HOLD_THRESHOLD_TICKS = 7;
   private static final double RANGEFINDER_MAX_DIST = 128.0;
   public static final int COLOR_HOSTILE = 16722474;
   public static final int COLOR_POTENTIAL = 16755229;
   public static final int COLOR_FRIENDLY = 3080046;
   public static final int COLOR_RARE_ORE = 2683135;
   private static final int CYAN = 2810048;
   private static final int RED = 16726602;
   private static final int WIDTH = 196;
   private static final int HEIGHT = 52;
   public static final int ORACLE_PERSIST_TICKS = 300;
   private static final double SENTRY_REDSTONE_RADIUS = 20.0;
   private static final double ORACLE_SCAN_RADIUS = 20.0;
   private static final int COLOR_PRIORITY_TARGET = 16764968;
   private static int scanTicksLeft = 0;
   private static int highlightTicksLeft = 0;
   private static int cooldownTicksLeft = 0;
   private static boolean prevScanDown = false;
   private static Vec3 scanOrigin = null;
   private static final Map<UUID, KiroshiClient.Threat> SCANNED_TARGETS = new HashMap<>();
   private static final Set<BlockPos> CHECKED_BLOCKS = new HashSet<>();
   private static final Map<BlockPos, KiroshiClient.BlockCategory> SCANNED_BLOCKS = new HashMap<>();
   private static final Map<UUID, KiroshiClient.Threat> LIVE_SCANNER_TARGETS = new HashMap<>();
   private static final Map<BlockPos, KiroshiClient.BlockCategory> LIVE_SCANNER_BLOCKS = new HashMap<>();
   private static final Map<UUID, KiroshiClient.Threat> ORACLE_PERSIST_TARGETS = new HashMap<>();
   private static int oraclePersistTicksLeft = 0;
   private static UUID oraclePriorityUuid = null;
   private static int oraclePriorityEntityId = -1;
   private static int oraclePriorityTicksLeft = 0;
   private static int liveScanRefreshTick = 0;
   private static boolean lastSentScannerActive = false;
   private static int lastSentPriorityId = -1;
   private static int stateHeartbeatTicks = 0;
   private static int hostileCount = 0;
   private static int potentialCount = 0;
   private static int friendlyCount = 0;
   private static int containerCount = 0;
   private static int oreCount = 0;
   private static int zoomIndex = 0;
   private static float currentZoom = 1.0F;
   private static float prevZoom = 1.0F;
   private static boolean prevZoomDown = false;
   private static int zoomHoldTicks = 0;
   private static double measuredDistance = -1.0;
   private static BlockPos measuredBlockPos = null;
   private static LivingEntity hoveredTarget = null;
   private static double hoveredDistance = 0.0;
   private static float targetCardAlpha = 0.0F;
   private static Holo3D.Panel statusPanel;
   private static Holo3D.Panel cooldownPanel;

   private KiroshiClient() {
   }

   public static void init(String category) {
      // Original defaults (R/Z). 1.21.1's KeyMapping only maps one action per key, but the
      // KeyMappingConflictMixin dispatches key events to every mapping bound to the same key, and
      // tick() below ignores Kiroshi input while piloting the mech so R/Z stay mech controls there.
      SCAN_KEY = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.sandevistan.kiroshi_scan", Type.KEYSYM, 82, category));
      ZOOM_KEY = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.sandevistan.kiroshi_zoom", Type.KEYSYM, 90, category));
      KiroshiScanRenderer.init();
      HudElementRegistry.attachElementBefore(
         VanillaHudElements.CROSSHAIR, ResourceLocation.fromNamespaceAndPath("sandevistan", "kiroshi_visor"), KiroshiClient::renderVisorHud
      );
      ClientTickEvents.END_CLIENT_TICK.register(KiroshiClient::tick);
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> reset());
   }

   public static void reset() {
      scanTicksLeft = 0;
      highlightTicksLeft = 0;
      cooldownTicksLeft = 0;
      prevScanDown = false;
      scanOrigin = null;
      SCANNED_TARGETS.clear();
      CHECKED_BLOCKS.clear();
      SCANNED_BLOCKS.clear();
      LIVE_SCANNER_TARGETS.clear();
      LIVE_SCANNER_BLOCKS.clear();
      ORACLE_PERSIST_TARGETS.clear();
      oraclePersistTicksLeft = 0;
      oraclePriorityUuid = null;
      oraclePriorityEntityId = -1;
      oraclePriorityTicksLeft = 0;
      liveScanRefreshTick = 0;
      lastSentScannerActive = false;
      lastSentPriorityId = -1;
      stateHeartbeatTicks = 0;
      hostileCount = 0;
      potentialCount = 0;
      friendlyCount = 0;
      containerCount = 0;
      oreCount = 0;
      zoomIndex = 0;
      currentZoom = 1.0F;
      prevZoom = 1.0F;
      prevZoomDown = false;
      zoomHoldTicks = 0;
      measuredDistance = -1.0;
      measuredBlockPos = null;
      hoveredTarget = null;
      hoveredDistance = 0.0;
      targetCardAlpha = 0.0F;
      KiroshiScanRenderer.clear();
      removePanels();
   }

   private static void removePanels() {
      if (statusPanel != null) {
         statusPanel.remove();
         statusPanel = null;
      }

      if (cooldownPanel != null) {
         cooldownPanel.remove();
         cooldownPanel = null;
      }
   }

   @Nullable
   public static KiroshiType getEquippedType(@Nullable Player player) {
      return KiroshiServer.getType(player);
   }

   public static boolean hasKiroshiEquipped(Player player) {
      return getEquippedType(player) != null;
   }

   public static int getVisorAccentColor() {
      Player p = Minecraft.getInstance().player;
      KiroshiType type = getEquippedType(p);
      return type != null ? type.visorRgb : 2810048;
   }

   public static float[] getZoomLevels(@Nullable Player player) {
      KiroshiType type = getEquippedType(player);
      return type != null ? type.zoomLevels : ZOOM_LEVELS;
   }

   public static boolean isOraclePriorityTarget(@Nullable Entity entity) {
      return entity != null && oraclePriorityTicksLeft > 0 && entity.getUUID().equals(oraclePriorityUuid);
   }

   public static int getOraclePersistTicksLeft() {
      return oraclePersistTicksLeft;
   }

   public static boolean isScanning() {
      return scanTicksLeft > 0;
   }

   public static boolean isHighlighting() {
      return highlightTicksLeft > 0 || !LIVE_SCANNER_BLOCKS.isEmpty();
   }

   public static float getHighlightAlpha(float partial) {
      if (!LIVE_SCANNER_BLOCKS.isEmpty() || scanTicksLeft > 0) {
         return 0.85F;
      }

      if (highlightTicksLeft <= 0) {
         return 0.0F;
      }

      float remain = Mth.clamp((highlightTicksLeft - partial) / 160.0F, 0.0F, 1.0F);
      return remain > 0.2F ? 0.85F : remain / 0.2F * 0.85F;
   }

   public static Vec3 getScanOrigin() {
      return scanOrigin;
   }

   public static float getScanAgeTicks(float partial) {
      return scanTicksLeft <= 0 ? 0.0F : 30 - scanTicksLeft + partial;
   }

   public static boolean isEntityHighlighted(Entity entity) {
      UUID id = entity.getUUID();
      if (oraclePriorityTicksLeft > 0 && id.equals(oraclePriorityUuid)) {
         return true;
      } else if (oraclePersistTicksLeft > 0 && ORACLE_PERSIST_TARGETS.containsKey(id)) {
         return true;
      } else if (!LIVE_SCANNER_TARGETS.isEmpty() && LIVE_SCANNER_TARGETS.containsKey(id)) {
         return true;
      } else {
         return scanTicksLeft <= 0 && highlightTicksLeft <= 0 ? false : SCANNED_TARGETS.containsKey(id);
      }
   }

   public static int getHighlightColor(Entity entity) {
      UUID id = entity.getUUID();
      if (oraclePriorityTicksLeft > 0 && id.equals(oraclePriorityUuid)) {
         return 16764968;
      }

      KiroshiClient.Threat live = LIVE_SCANNER_TARGETS.get(id);
      if (live != null) {
         return live.color;
      }

      KiroshiClient.Threat oracle = ORACLE_PERSIST_TARGETS.get(id);
      if (oracle != null) {
         return oracle.color;
      }

      KiroshiClient.Threat cached = SCANNED_TARGETS.get(id);
      return cached != null ? cached.color : classify(entity, Minecraft.getInstance().player).color;
   }

   public static boolean isZooming() {
      return zoomIndex > 0 || currentZoom > 1.02F;
   }

   public static float getCurrentZoom() {
      return currentZoom;
   }

   public static float getZoomFactor(float partial) {
      return Mth.lerp(partial, prevZoom, currentZoom);
   }

   public static boolean isScannerActive() {
      return scanTicksLeft > 0 || highlightTicksLeft > 0;
   }

   public static boolean isScannerOnCooldown() {
      return cooldownTicksLeft > 0 && !isScannerActive();
   }

   public static float getScannerCooldownProgress() {
      return cooldownTicksLeft <= 0 ? 1.0F : 1.0F - Mth.clamp(cooldownTicksLeft / 120.0F, 0.0F, 1.0F);
   }

   public static float getScannerDurationProgress() {
      if (scanTicksLeft > 0) {
         return 1.0F;
      } else {
         return highlightTicksLeft > 0 ? Mth.clamp(highlightTicksLeft / 160.0F, 0.0F, 1.0F) : 0.0F;
      }
   }

   public static int getActiveZoomIndex() {
      return zoomIndex;
   }

   public static LivingEntity getQuickhackTarget() {
      boolean visorMode = scanTicksLeft > 0 || highlightTicksLeft > 0 || zoomIndex > 0 || currentZoom > 1.03F;
      if (visorMode && hoveredTarget != null && hoveredTarget.isAlive()) {
         return hoveredDistance <= 18.0 ? hoveredTarget : null;
      } else {
         return null;
      }
   }

   public static boolean isQuickhackMenuVisible(Player player) {
      return hasKiroshiEquipped(player) && CyberdeckServer.hasCyberdeck(player) && getQuickhackTarget() != null;
   }

   public static boolean onZoomScroll(double yOffset) {
      if (zoomIndex > 0 && !(Math.abs(yOffset) < 0.01)) {
         Minecraft mc = Minecraft.getInstance();
         if (!hasKiroshiEquipped(mc.player)) {
            return false;
         }

         float[] levels = getZoomLevels(mc.player);
         int next = zoomIndex + (yOffset > 0.0 ? 1 : -1);
         next = Mth.clamp(next, 1, levels.length - 1);
         if (next != zoomIndex) {
            zoomIndex = next;
            if (mc.player != null) {
               mc.player.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 0.35F, 1.35F + 0.15F * zoomIndex);
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public static KiroshiClient.Threat classify(Entity entity, Player viewer) {
      if (entity instanceof Enemy) {
         return KiroshiClient.Threat.HOSTILE;
      } else if (entity instanceof NeutralMob neutral && neutral.isAngry()) {
         return KiroshiClient.Threat.HOSTILE;
      } else if (entity instanceof Mob mob && mob.getTarget() != null) {
         return KiroshiClient.Threat.HOSTILE;
      } else if (entity instanceof NeutralMob) {
         return KiroshiClient.Threat.POTENTIAL;
      } else if (entity instanceof Player other) {
         return viewer != null && viewer.isAlliedTo(other) ? KiroshiClient.Threat.FRIENDLY : KiroshiClient.Threat.POTENTIAL;
      } else {
         return KiroshiClient.Threat.FRIENDLY;
      }
   }

   public static boolean isRedstoneOrTnt(Block block) {
      return block == Blocks.TNT
         || block == Blocks.REDSTONE_WIRE
         || block == Blocks.REDSTONE_TORCH
         || block == Blocks.REDSTONE_WALL_TORCH
         || block == Blocks.REDSTONE_BLOCK
         || block == Blocks.REDSTONE_LAMP
         || block == Blocks.REPEATER
         || block == Blocks.COMPARATOR
         || block == Blocks.DISPENSER
         || block == Blocks.DROPPER
         || block == Blocks.PISTON
         || block == Blocks.STICKY_PISTON
         || block == Blocks.OBSERVER
         || block == Blocks.LEVER
         || block == Blocks.TRIPWIRE_HOOK
         || block == Blocks.TRIPWIRE
         || block == Blocks.DAYLIGHT_DETECTOR
         || block == Blocks.TARGET
         || block == Blocks.TRAPPED_CHEST
         || block == Blocks.HOPPER
         || block == Blocks.SCULK_SENSOR
         || block == Blocks.CALIBRATED_SCULK_SENSOR
         || block instanceof ButtonBlock
         || block instanceof BasePressurePlateBlock;
   }

   public static KiroshiClient.BlockCategory classifyBlock(Level level, BlockPos pos, BlockState state, boolean includeRedstone) {
      if (state.isAir()) {
         return null;
      }

      Block block = state.getBlock();
      if (includeRedstone && isRedstoneOrTnt(block)) {
         return KiroshiClient.BlockCategory.REDSTONE_TRAP;
      }

      if (!(block instanceof EnderChestBlock) && !(block instanceof DecoratedPotBlock)) {
         if (state.hasBlockEntity()) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof Container) {
               return KiroshiClient.BlockCategory.CONTAINER;
            }
         }

         if (block == Blocks.DIAMOND_ORE
            || block == Blocks.DEEPSLATE_DIAMOND_ORE
            || block == Blocks.EMERALD_ORE
            || block == Blocks.DEEPSLATE_EMERALD_ORE
            || block == Blocks.ANCIENT_DEBRIS
            || block == Blocks.GOLD_ORE
            || block == Blocks.DEEPSLATE_GOLD_ORE
            || block == Blocks.NETHER_GOLD_ORE
            || block == Blocks.LAPIS_ORE
            || block == Blocks.DEEPSLATE_LAPIS_ORE
            || block == Blocks.REDSTONE_ORE
            || block == Blocks.DEEPSLATE_REDSTONE_ORE) {
            return KiroshiClient.BlockCategory.RARE_ORE;
         } else {
            return block != Blocks.IRON_ORE
                  && block != Blocks.DEEPSLATE_IRON_ORE
                  && block != Blocks.COPPER_ORE
                  && block != Blocks.DEEPSLATE_COPPER_ORE
                  && block != Blocks.COAL_ORE
                  && block != Blocks.DEEPSLATE_COAL_ORE
                  && block != Blocks.NETHER_QUARTZ_ORE
               ? null
               : KiroshiClient.BlockCategory.COMMON_ORE;
         }
      } else {
         return KiroshiClient.BlockCategory.CONTAINER;
      }
   }

   private static void tick(Minecraft mc) {
      KiroshiScanRenderer.tick();
      Player player = mc.player;
      if (player != null && mc.level != null) {
         KiroshiType equippedType = getEquippedType(player);
         boolean equipped = equippedType != null;
         if (!equipped) {
            if (scanTicksLeft > 0
               || highlightTicksLeft > 0
               || !LIVE_SCANNER_TARGETS.isEmpty()
               || !LIVE_SCANNER_BLOCKS.isEmpty()
               || oraclePersistTicksLeft > 0
               || oraclePriorityTicksLeft > 0) {
               scanTicksLeft = 0;
               highlightTicksLeft = 0;
               scanOrigin = null;
               SCANNED_TARGETS.clear();
               CHECKED_BLOCKS.clear();
               SCANNED_BLOCKS.clear();
               LIVE_SCANNER_TARGETS.clear();
               LIVE_SCANNER_BLOCKS.clear();
               ORACLE_PERSIST_TARGETS.clear();
               oraclePersistTicksLeft = 0;
               oraclePriorityUuid = null;
               oraclePriorityEntityId = -1;
               oraclePriorityTicksLeft = 0;
               KiroshiScanRenderer.clear();
               removePanels();
            }

            zoomIndex = 0;
            zoomHoldTicks = 0;
            prevZoomDown = false;
            hoveredTarget = null;
            syncStateToServer(false, -1);
         }

         // Inside the mech R/Z are the mech attack / showdown controls; keep the Kiroshi optics
         // idle there even though the conflict dispatcher also marks their mappings as down.
         boolean noScreen = mc.screen == null && !ModAttachments.hasMech(player);
         float[] levels = getZoomLevels(player);
         if (zoomIndex >= levels.length) {
            zoomIndex = levels.length - 1;
         }

         prevZoom = currentZoom;
         boolean zoomDown = equipped && ZOOM_KEY != null && ZOOM_KEY.isDown() && noScreen;
         if (zoomDown && !prevZoomDown) {
            zoomHoldTicks = 0;
            zoomIndex = (zoomIndex + 1) % levels.length;
            player.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 0.4F, zoomIndex == 0 ? 0.9F : 1.3F + 0.12F * zoomIndex);
         } else if (zoomDown) {
            zoomHoldTicks++;
         } else if (prevZoomDown && zoomHoldTicks >= 7 && zoomIndex > 0) {
            zoomIndex = 0;
            player.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 0.35F, 0.9F);
         }

         prevZoomDown = zoomDown;
         float targetZoom = equipped ? levels[zoomIndex] : 1.0F;
         currentZoom = currentZoom + (targetZoom - currentZoom) * 0.32F;
         if (Math.abs(currentZoom - 1.0F) < 0.005F && zoomIndex == 0) {
            currentZoom = 1.0F;
         }

         if (equipped && noScreen) {
            updateTelemetryRaycast(mc, player);
            updateSpecializedOptics(player, equippedType);
         } else {
            hoveredTarget = null;
            measuredDistance = -1.0;
            measuredBlockPos = null;
            if (equipped) {
               syncStateToServer(false, oraclePriorityTicksLeft > 0 ? oraclePriorityEntityId : -1);
            }
         }

         float cardTargetAlpha = hoveredTarget != null ? 1.0F : 0.0F;
         targetCardAlpha = targetCardAlpha + (cardTargetAlpha - targetCardAlpha) * 0.35F;
         if (targetCardAlpha < 0.02F) {
            targetCardAlpha = 0.0F;
         }

         boolean scanDown = SCAN_KEY != null && SCAN_KEY.isDown() && noScreen;
         if (scanDown && !prevScanDown && equipped) {
            onPressScan(player);
         }

         prevScanDown = scanDown;
         if (scanTicksLeft > 0) {
            float progress = 1.0F - scanTicksLeft / 30.0F;
            float eased = 1.0F - (1.0F - progress) * (1.0F - progress);
            double currentRadius = 48.0 * Mth.clamp(eased, 0.08F, 1.0F);
            collectTargets(player, currentRadius);
            collectBlocks(player, Math.min(currentRadius, 18.0));
            scanTicksLeft--;
            if (scanTicksLeft == 0) {
               collectTargets(player, 48.0);
               collectBlocks(player, 18.0);
               highlightTicksLeft = 160;
               if (hostileCount > 0) {
                  player.playSound((SoundEvent)SoundEvents.NOTE_BLOCK_BIT.value(), 0.65F, 0.75F);
               } else {
                  player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.45F, 1.45F);
               }
            }
         } else if (highlightTicksLeft > 0) {
            highlightTicksLeft--;
            if (highlightTicksLeft == 0) {
               SCANNED_TARGETS.clear();
               CHECKED_BLOCKS.clear();
               SCANNED_BLOCKS.clear();
               pushMergedBlocks();
               scanOrigin = null;
               cooldownTicksLeft = Math.max(20, Math.round(120.0F * PerkManager.implantCooldownMult(player)));
               if (statusPanel != null) {
                  statusPanel.remove();
                  statusPanel = null;
               }
            }
         } else {
            if (cooldownTicksLeft > 0) {
               cooldownTicksLeft--;
               if (cooldownTicksLeft == 0 && cooldownPanel != null) {
                  cooldownPanel.remove();
                  cooldownPanel = null;
               }
            }
         }
      } else {
         reset();
      }
   }

   private static void updateTelemetryRaycast(Minecraft mc, Player player) {
      Vec3 eyePos = player.getEyePosition(1.0F);
      Vec3 lookVec = player.getViewVector(1.0F);
      double maxDist = isZooming() ? 128.0 : 48.0;
      Vec3 farEnd = eyePos.add(lookVec.scale(maxDist));
      BlockHitResult blockHit = player.level().clip(new ClipContext(eyePos, farEnd, net.minecraft.world.level.ClipContext.Block.OUTLINE, Fluid.NONE, player));
      double blockDist = blockHit.getType() != net.minecraft.world.phys.HitResult.Type.MISS ? blockHit.getLocation().distanceTo(eyePos) : maxDist;
      double entityLimit = Math.min(48.0, maxDist);
      Vec3 entityEnd = eyePos.add(lookVec.scale(entityLimit));
      AABB searchBox = player.getBoundingBox().expandTowards(lookVec.scale(entityLimit)).inflate(1.2);
      EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
         player, eyePos, entityEnd, searchBox, e -> e instanceof LivingEntity le && le.isAlive() && e != player && !e.isSpectator(), entityLimit * entityLimit
      );
      LivingEntity resolvedTarget = null;
      double resolvedDist = 0.0;
      if (entityHit != null && entityHit.getEntity() instanceof LivingEntity living) {
         double d = entityHit.getLocation().distanceTo(eyePos);
         if (d <= blockDist + 0.35 || isEntityHighlighted(living)) {
            resolvedTarget = living;
            resolvedDist = d;
         }
      }

      hoveredTarget = resolvedTarget;
      hoveredDistance = resolvedDist;
      if (resolvedTarget != null) {
         measuredDistance = resolvedDist;
         measuredBlockPos = resolvedTarget.blockPosition();
      } else if (blockHit.getType() != net.minecraft.world.phys.HitResult.Type.MISS) {
         measuredDistance = blockDist;
         measuredBlockPos = blockHit.getBlockPos();
      } else {
         measuredDistance = -1.0;
         measuredBlockPos = null;
      }
   }

   private static void onPressScan(Player player) {
      if (scanTicksLeft > 0 || highlightTicksLeft > 0) {
         showStatusPanel();
      } else if (cooldownTicksLeft > 0) {
         player.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 0.5F, 0.65F);
         showCooldownPopup();
      } else {
         SCANNED_TARGETS.clear();
         CHECKED_BLOCKS.clear();
         SCANNED_BLOCKS.clear();
         pushMergedBlocks();
         hostileCount = 0;
         potentialCount = 0;
         friendlyCount = 0;
         containerCount = 0;
         oreCount = 0;
         scanOrigin = player.position();
         scanTicksLeft = Math.round(30.0F * PerkManager.kiroshiDurationMult(player));
         player.playSound(SoundEvents.BEACON_ACTIVATE, 0.45F, 1.85F);
         showStatusPanel();
      }
   }

   private static void collectTargets(Player player, double radius) {
      Vec3 center = scanOrigin != null ? scanOrigin : player.position();
      AABB box = new AABB(center, center).inflate(radius);

      for (LivingEntity living : player.level().getEntitiesOfClass(LivingEntity.class, box)) {
         if (living != player
            && living.isAlive()
            && living.position().distanceToSqr(center) <= radius * radius
            && !SCANNED_TARGETS.containsKey(living.getUUID())) {
            KiroshiClient.Threat threat = classify(living, player);
            SCANNED_TARGETS.put(living.getUUID(), threat);
            switch (threat) {
               case HOSTILE:
                  hostileCount++;
                  break;
               case POTENTIAL:
                  potentialCount++;
                  break;
               case FRIENDLY:
                  friendlyCount++;
            }

            KiroshiScanRenderer.spawnTargetPing(living.position(), living.getBbHeight(), threat.color);
         }
      }
   }

   private static void collectBlocks(Player player, double radius) {
      Level level = player.level();
      Vec3 center = scanOrigin != null ? scanOrigin : player.position();
      int cx = Mth.floor(center.x);
      int cy = Mth.floor(center.y + 1.0);
      int cz = Mth.floor(center.z);
      int r = Mth.ceil(radius);
      double rSq = radius * radius;
      MutableBlockPos cursor = new MutableBlockPos();

      for (int dx = -r; dx <= r; dx++) {
         for (int dy = -r; dy <= r; dy++) {
            int y = cy + dy;
            if (y >= level.getMinBuildHeight() && y < level.getMaxBuildHeight()) {
               for (int dz = -r; dz <= r; dz++) {
                  double distSq = dx * dx + dy * dy + dz * dz;
                  if (!(distSq > rSq)) {
                     cursor.set(cx + dx, y, cz + dz);
                     if (CHECKED_BLOCKS.add(cursor.immutable())) {
                        BlockState state = level.getBlockState(cursor);
                        boolean includeRedstone = getEquippedType(player) == KiroshiType.SENTRY;
                        KiroshiClient.BlockCategory cat = classifyBlock(level, cursor, state, includeRedstone);
                        if (cat != null) {
                           BlockPos imm = cursor.immutable();
                           SCANNED_BLOCKS.put(imm, cat);
                           if (cat != KiroshiClient.BlockCategory.CONTAINER && cat != KiroshiClient.BlockCategory.REDSTONE_TRAP) {
                              oreCount++;
                           } else {
                              containerCount++;
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      if (SCANNED_BLOCKS.size() > 120) {
         List<BlockPos> sorted = new ArrayList<>(SCANNED_BLOCKS.keySet());
         sorted.sort(
            Comparator.<BlockPos>comparingInt(p -> SCANNED_BLOCKS.get(p).priority)
               .reversed()
               .thenComparingDouble(p -> p.distToCenterSqr(center.x, center.y, center.z))
         );
         Map<BlockPos, KiroshiClient.BlockCategory> filtered = new HashMap<>();

         for (int i = 0; i < 120; i++) {
            BlockPos pos = sorted.get(i);
            filtered.put(pos, SCANNED_BLOCKS.get(pos));
         }

         SCANNED_BLOCKS.clear();
         SCANNED_BLOCKS.putAll(filtered);
      }

      pushMergedBlocks();
   }

   private static void pushMergedBlocks() {
      if (SCANNED_BLOCKS.isEmpty() && LIVE_SCANNER_BLOCKS.isEmpty()) {
         KiroshiScanRenderer.clearBlocks();
      } else {
         Map<BlockPos, KiroshiClient.BlockCategory> merged = new HashMap<>(SCANNED_BLOCKS);
         merged.putAll(LIVE_SCANNER_BLOCKS);
         KiroshiScanRenderer.setHighlightedBlocks(merged);
      }
   }

   private static void updateSpecializedOptics(Player player, KiroshiType type) {
      boolean scannerMode = CyberdeckClient.isScannerModeActive();
      boolean anyScanActive = scannerMode || scanTicksLeft > 0;
      if (type == KiroshiType.SENTRY && scannerMode) {
         liveScanRefreshTick++;
         if (liveScanRefreshTick >= 6 || LIVE_SCANNER_TARGETS.isEmpty()) {
            liveScanRefreshTick = 0;
            LIVE_SCANNER_TARGETS.clear();
            Vec3 center = player.position();
            AABB box = new AABB(center, center).inflate(type.dataScanRange);

            for (LivingEntity le : player.level().getEntitiesOfClass(LivingEntity.class, box)) {
               if (le != player && le.isAlive() && le.position().distanceToSqr(center) <= type.dataScanRange * type.dataScanRange) {
                  KiroshiClient.Threat threat = classify(le, player);
                  if (threat == KiroshiClient.Threat.HOSTILE || threat == KiroshiClient.Threat.POTENTIAL) {
                     LIVE_SCANNER_TARGETS.put(le.getUUID(), threat);
                  }
               }
            }

            scanSentryRedstoneBlocks(player);
         }
      } else if (!LIVE_SCANNER_TARGETS.isEmpty() || !LIVE_SCANNER_BLOCKS.isEmpty()) {
         LIVE_SCANNER_TARGETS.clear();
         LIVE_SCANNER_BLOCKS.clear();
         liveScanRefreshTick = 0;
         pushMergedBlocks();
      }

      if (type == KiroshiType.ORACLE) {
         if (anyScanActive) {
            oraclePersistTicksLeft = 300;
            Vec3 center = player.position();
            AABB box = new AABB(center, center).inflate(20.0);

            for (LivingEntity le : player.level().getEntitiesOfClass(LivingEntity.class, box)) {
               if (le != player && le.isAlive() && le.position().distanceToSqr(center) <= 400.0) {
                  ORACLE_PERSIST_TARGETS.put(le.getUUID(), classify(le, player));
               }
            }
         } else if (oraclePersistTicksLeft > 0) {
            oraclePersistTicksLeft--;
            if (oraclePersistTicksLeft == 0) {
               ORACLE_PERSIST_TARGETS.clear();
            }
         }

         LivingEntity aimed = CyberdeckClient.getScannedTarget();
         if (aimed == null) {
            aimed = hoveredTarget;
         }

         if (aimed != null && aimed.isAlive() && (anyScanActive || isZooming())) {
            KiroshiClient.Threat t = classify(aimed, player);
            if (t == KiroshiClient.Threat.HOSTILE || t == KiroshiClient.Threat.POTENTIAL || aimed instanceof Mob) {
               if (!aimed.getUUID().equals(oraclePriorityUuid)) {
                  KiroshiScanRenderer.spawnTargetPing(aimed.position(), aimed.getBbHeight(), 16764968);
               }

               oraclePriorityUuid = aimed.getUUID();
               oraclePriorityEntityId = aimed.getId();
               oraclePriorityTicksLeft = 300;
            }
         }

         if (oraclePriorityTicksLeft > 0) {
            oraclePriorityTicksLeft--;
            if (oraclePriorityTicksLeft == 0) {
               oraclePriorityUuid = null;
               oraclePriorityEntityId = -1;
            }
         }
      } else if (oraclePersistTicksLeft > 0 || oraclePriorityTicksLeft > 0) {
         oraclePersistTicksLeft = 0;
         ORACLE_PERSIST_TARGETS.clear();
         oraclePriorityTicksLeft = 0;
         oraclePriorityUuid = null;
         oraclePriorityEntityId = -1;
      }

      boolean sentryBoost = type == KiroshiType.SENTRY && anyScanActive;
      int priorityId = type == KiroshiType.ORACLE && oraclePriorityTicksLeft > 0 ? oraclePriorityEntityId : -1;
      syncStateToServer(sentryBoost, priorityId);
   }

   private static void scanSentryRedstoneBlocks(Player player) {
      LIVE_SCANNER_BLOCKS.clear();
      Level level = player.level();
      Vec3 center = player.position();
      int cx = Mth.floor(center.x);
      int cy = Mth.floor(center.y + 1.0);
      int cz = Mth.floor(center.z);
      int r = Mth.ceil(20.0);
      double rSq = 400.0;
      MutableBlockPos cursor = new MutableBlockPos();

      for (int dx = -r; dx <= r; dx++) {
         for (int dy = -r; dy <= r; dy++) {
            int y = cy + dy;
            if (y >= level.getMinBuildHeight() && y < level.getMaxBuildHeight()) {
               for (int dz = -r; dz <= r; dz++) {
                  if (!(dx * dx + dy * dy + dz * dz > rSq)) {
                     cursor.set(cx + dx, y, cz + dz);
                     BlockState st = level.getBlockState(cursor);
                     if (!st.isAir() && isRedstoneOrTnt(st.getBlock())) {
                        LIVE_SCANNER_BLOCKS.put(cursor.immutable(), KiroshiClient.BlockCategory.REDSTONE_TRAP);
                        if (LIVE_SCANNER_BLOCKS.size() >= 120) {
                           pushMergedBlocks();
                           return;
                        }
                     }
                  }
               }
            }
         }
      }

      pushMergedBlocks();
   }

   private static void syncStateToServer(boolean scannerActive, int priorityId) {
      stateHeartbeatTicks++;
      boolean changed = scannerActive != lastSentScannerActive || priorityId != lastSentPriorityId;
      boolean heartbeat = (scannerActive || priorityId >= 0) && stateHeartbeatTicks >= 20;
      if (changed || heartbeat) {
         lastSentScannerActive = scannerActive;
         lastSentPriorityId = priorityId;
         stateHeartbeatTicks = 0;
         ClientPlayNetworking.send(new KiroshiStatePayload(scannerActive, priorityId));
      }
   }

   private static void renderVisorHud(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.screen == null) {
         if (hasKiroshiEquipped(mc.player)) {
            int w = mc.getWindow().getGuiScaledWidth();
            int h = mc.getWindow().getGuiScaledHeight();
            float partial = deltaTracker.getGameTimeDeltaPartialTick(true);
            long now = System.currentTimeMillis();
            int visorRgb = getVisorAccentColor();
            if (scanTicksLeft > 0 || highlightTicksLeft > 0) {
               float alpha;
               if (scanTicksLeft > 0) {
                  float t = Mth.clamp(getScanAgeTicks(partial) / 30.0F, 0.0F, 1.0F);
                  alpha = 0.85F;
                  int scanY = Math.round(h * t);
                  int beamMain = HoloUi.argb(0.55F, visorRgb);
                  int beamGlow = HoloUi.argb(0.16F, visorRgb);
                  graphics.fill(0, Math.max(0, scanY - 6), w, Math.min(h, scanY + 6), beamGlow);
                  graphics.fill(0, Math.max(0, scanY - 1), w, Math.min(h, scanY + 1), beamMain);
               } else {
                  float remain = Mth.clamp((highlightTicksLeft - partial) / 160.0F, 0.0F, 1.0F);
                  alpha = remain > 0.15F ? 0.55F : remain / 0.15F * 0.55F;
               }

               int frameColor = HoloUi.argb(alpha, hostileCount > 0 && scanTicksLeft == 0 ? 16733508 : visorRgb);
               drawCornerFrames(graphics, w, h, 12, 18, frameColor);
            }

            float zoom = getZoomFactor(partial);
            if (zoom > 1.03F) {
               renderZoomOverlay(graphics, mc, w, h, zoom, now);
            }
         }
      }
   }

   private static void drawCornerFrames(GuiGraphicsExtractor g, int w, int h, int pad, int len, int color) {
      int thick = 1;
      g.fill(pad, pad, pad + len, pad + thick, color);
      g.fill(pad, pad, pad + thick, pad + len, color);
      g.fill(w - pad - len, pad, w - pad, pad + thick, color);
      g.fill(w - pad - thick, pad, w - pad, pad + len, color);
      g.fill(pad, h - pad - thick, pad + len, h - pad, color);
      g.fill(pad, h - pad - len, pad + thick, h - pad, color);
      g.fill(w - pad - len, h - pad - thick, w - pad, h - pad, color);
      g.fill(w - pad - thick, h - pad - len, w - pad, h - pad, color);
   }

   private static void renderZoomOverlay(GuiGraphicsExtractor g, Minecraft mc, int w, int h, float zoom, long now) {
      float fade = Mth.clamp((zoom - 1.0F) / 0.8F, 0.0F, 1.0F) * HoloUi.flicker(now, 17);
      int cx = w / 2;
      int cy = h / 2;
      KiroshiType type = getEquippedType(mc.player);
      int accent = type != null ? type.visorRgb : 2810048;
      int lineCol = HoloUi.argb(0.55F * fade, accent);
      int dimCol = HoloUi.argb(0.24F * fade, accent);
      int boxR = Math.round(54.0F + (zoom - 2.0F) * 4.0F);
      int bracket = 12;
      g.fill(cx - boxR, cy - boxR, cx - boxR + bracket, cy - boxR + 1, lineCol);
      g.fill(cx - boxR, cy - boxR, cx - boxR + 1, cy - boxR + bracket, lineCol);
      g.fill(cx + boxR - bracket, cy - boxR, cx + boxR, cy - boxR + 1, lineCol);
      g.fill(cx + boxR - 1, cy - boxR, cx + boxR, cy - boxR + bracket, lineCol);
      g.fill(cx - boxR, cy + boxR - 1, cx - boxR + bracket, cy + boxR, lineCol);
      g.fill(cx - boxR, cy + boxR - bracket, cx - boxR + 1, cy + boxR, lineCol);
      g.fill(cx + boxR - bracket, cy + boxR - 1, cx + boxR, cy + boxR, lineCol);
      g.fill(cx + boxR - 1, cy + boxR - bracket, cx + boxR, cy + boxR, lineCol);

      for (int step = -4; step <= 4; step++) {
         if (step != 0) {
            int tx = cx + step * 16;
            int tickH = step % 2 == 0 ? 5 : 3;
            g.fill(tx, cy - tickH, tx + 1, cy + tickH + 1, dimCol);
         }
      }

      int scaleX = cx - boxR - 34;
      float[] levels = getZoomLevels(mc.player);
      int count = levels.length - 1;

      for (int i = 0; i < count; i++) {
         int ly = cy - (count - 1) * 7 + i * 14;
         boolean active = zoomIndex == i + 1;
         int col = active ? 3800942 : accent;
         float a = (active ? 0.95F : 0.45F) * fade;
         if (active) {
            g.fill(scaleX - 4, ly + 2, scaleX - 2, ly + 6, HoloUi.argb(a, col));
         }

         String lbl = Math.round(levels[i + 1]) + "X";
         HoloUi.text(g, mc.font, lbl, scaleX, ly, col, a);
      }

      String zoomBadge = String.format(Locale.ROOT, "%s %.1fX", type != null ? type.hudTag : "OPTICS", zoom);
      HoloUi.centeredText(g, mc.font, zoomBadge, cx, cy - boxR - 12, accent, 0.85F * fade);
      String distText = measuredDistance >= 0.0 ? String.format(Locale.ROOT, "DIST: %.1fм", measuredDistance) : "DIST: >128м";
      HoloUi.centeredText(g, mc.font, distText, cx, cy + boxR + 5, 12124146, 0.9F * fade);
      if (measuredBlockPos != null) {
         String coords = String.format(Locale.ROOT, "XYZ: %d %d %d", measuredBlockPos.getX(), measuredBlockPos.getY(), measuredBlockPos.getZ());
         HoloUi.centeredText(g, mc.font, coords, cx, cy + boxR + 16, accent, 0.72F * fade);
      }
   }

   private static void renderTargetTelemetryCard(GuiGraphicsExtractor g, Minecraft mc, int w, int h, LivingEntity target, double dist, float alpha, long now) {
      Player viewer = mc.player;
      KiroshiClient.Threat threat = SCANNED_TARGETS.getOrDefault(target.getUUID(), classify(target, viewer));
      int accent = threat.color;
      float flick = alpha * HoloUi.flicker(now, 29);
      String name = target.getDisplayName().getString();
      if (name.length() > 22) {
         name = name.substring(0, 21) + "…";
      }

      String header = name + " [" + threat.label + "]";
      float hp = Math.max(0.0F, target.getHealth());
      float maxHp = Math.max(1.0F, target.getMaxHealth());
      float hpRatio = Mth.clamp(hp / maxHp, 0.0F, 1.0F);
      int armor = target.getArmorValue();
      String hpLine = String.format(Locale.ROOT, "HP: %.1f/%.1f  |  %.1fм", hp, maxHp, dist);
      String armorLine = "БРОНЯ: " + armor;
      ItemStack held = target.getMainHandItem();
      String weaponLine = !held.isEmpty() ? "ОРУЖИЕ: " + held.getHoverName().getString() : null;
      if (weaponLine != null && weaponLine.length() > 28) {
         weaponLine = weaponLine.substring(0, 27) + "…";
      }

      int cardW = Math.max(134, Math.max(mc.font.width(header), mc.font.width(hpLine)) + 14);
      if (weaponLine != null) {
         cardW = Math.max(cardW, mc.font.width(weaponLine) + 14);
      }

      int cardH = weaponLine != null ? 54 : 43;
      boolean showQuickhacks = CyberdeckServer.hasCyberdeck(viewer) && dist <= 18.0;
      int totalReserveW = showQuickhacks ? cardW + 6 + 144 : cardW;
      int x0 = Math.max(8, Math.min(w - totalReserveW - 10, w / 2 + 18));
      int y0 = Math.min(h - cardH - 10, h / 2 + 12);
      int x1 = x0 + cardW;
      int y1 = y0 + cardH;
      HoloUi.begin(g, x0, y0, -0.06F);

      try {
         HoloUi.panel(g, x0, y0, x1, y1, accent, flick * 0.9F);
         HoloUi.text(g, mc.font, header, x0 + 6, y0 + 5, accent, flick);
         int barX0 = x0 + 6;
         int barX1 = x1 - 6;
         int barY = y0 + 16;
         g.fill(barX0, barY, barX1, barY + 4, HoloUi.argb(0.45F * flick, 1710618));
         int hpColor = hpRatio > 0.5F ? 3800942 : (hpRatio > 0.25F ? 16755229 : 16722474);
         int fillX = barX0 + Math.round((barX1 - barX0) * hpRatio);
         g.fill(barX0, barY, fillX, barY + 4, HoloUi.argb(flick, hpColor));
         HoloUi.text(g, mc.font, hpLine, x0 + 6, y0 + 23, 15138808, 0.92F * flick);
         HoloUi.text(g, mc.font, armorLine, x0 + 6, y0 + 33, 8186111, 0.9F * flick);
         if (weaponLine != null) {
            HoloUi.text(g, mc.font, weaponLine, x0 + 6, y0 + 43, 16765565, 0.88F * flick);
         }
      } finally {
         g.pose().popMatrix();
      }
   }

   private static void showStatusPanel() {
      if (cooldownPanel != null) {
         cooldownPanel.remove();
         cooldownPanel = null;
      }

      if (statusPanel != null) {
         statusPanel.remove();
      }

      int totalLifetime = 195;
      statusPanel = Holo3D.add(0.0F, -0.32F, 1.3F, 0.0F, 12.0F, 0.0F, 196, 52, totalLifetime, KiroshiClient::drawStatusHud);
   }

   private static void showCooldownPopup() {
      if (cooldownPanel != null) {
         cooldownPanel.remove();
      }

      cooldownPanel = Holo3D.add(0.0F, -0.32F, 1.3F, 0.0F, 12.0F, 0.0F, 196, 52, 32, KiroshiClient::drawCooldownHud);
   }

   private static void drawStatusHud(Holo3D.Canvas c, float alpha, long timeMs) {
      boolean scanning = scanTicksLeft > 0;
      int accent = scanning ? 2810048 : (hostileCount > 0 ? 16722474 : 3080046);
      c.panel(196.0F, 52.0F, accent, alpha);
      float bx0 = 10.0F;
      float bx1 = 186.0F;
      float by = 44.0F;
      c.fill(bx0, by, bx1, by + 3.0F, HoloUi.argb(0.35F * alpha, 664608));
      if (scanning) {
         float progress = 1.0F - scanTicksLeft / 30.0F;
         float eased = 1.0F - (1.0F - progress) * (1.0F - progress);
         int meters = Mth.clamp((int)(48.0 * eased), 0, 48);
         c.centeredText("КИРОСИ // ИМПУЛЬС СКАНЕРА", 98.0F, 5.0F, 2810048, alpha, 1.0F);
         String sub = String.format(Locale.ROOT, "РАДИУС: %d/%dм | ЦЕЛЕЙ: %d", meters, 48, SCANNED_TARGETS.size());
         c.centeredText(sub, 98.0F, 17.0F, 12124146, 0.9F * alpha, 1.0F);
         String blocks = String.format(Locale.ROOT, "ЛУТ: %d | РУДЫ: %d", containerCount, oreCount);
         c.centeredText(blocks, 98.0F, 28.0F, 16769162, 0.85F * alpha, 1.0F);
         float fill = (bx1 - bx0) * Mth.clamp(eased, 0.0F, 1.0F);
         c.glow(bx0, by, bx0 + fill, by + 3.0F, 2810048, 0.3F * alpha, 3);
         c.fill(bx0, by, bx0 + fill, by + 3.0F, HoloUi.argb(alpha, 2810048));
      } else {
         float remain = Mth.clamp(highlightTicksLeft / 160.0F, 0.0F, 1.0F);
         float sec = highlightTicksLeft / 20.0F;
         c.centeredText(String.format(Locale.ROOT, "КИРОСИ // АКТИВНО (%.1f с)", sec), 98.0F, 5.0F, accent, alpha, 1.0F);
         String stats = String.format(Locale.ROOT, "§cВРАГИ:%d §6УГРОЗЫ:%d §aМИРНЫЕ:%d", hostileCount, potentialCount, friendlyCount);
         c.centeredText(stats, 98.0F, 17.0F, 16777215, 0.95F * alpha, 1.0F);
         String blocks = String.format(Locale.ROOT, "§6ЛУТ:%d §bРУДЫ:%d §7[%s-ЗУМ]", containerCount, oreCount, HoloUi.key(ZOOM_KEY));
         c.centeredText(blocks, 98.0F, 28.0F, 14221304, 0.9F * alpha, 1.0F);
         float fill = (bx1 - bx0) * remain;
         c.glow(bx0, by, bx0 + fill, by + 3.0F, accent, 0.25F * alpha, 3);
         c.fill(bx0, by, bx0 + fill, by + 3.0F, HoloUi.argb(alpha, accent));
      }
   }

   private static void drawCooldownHud(Holo3D.Canvas c, float alpha, long timeMs) {
      c.panel(196.0F, 52.0F, 16726602, alpha);
      c.centeredText("!! КИРОСИ ПЕРЕЗАРЯЖАЕТСЯ !!", 98.0F, 8.0F, 16726602, alpha, 1.0F);
      float sec = cooldownTicksLeft / 20.0F;
      String time = String.format(Locale.ROOT, "ГОТОВА ЧЕРЕЗ %.1f с", sec);
      c.centeredText(time, 98.0F, 22.0F, 16756912, 0.85F * alpha, 1.0F);
      float progress = 1.0F - Mth.clamp(cooldownTicksLeft / 120.0F, 0.0F, 1.0F);
      float bx0 = 10.0F;
      float bx1 = 186.0F;
      float by = 43.0F;
      c.fill(bx0, by, bx1, by + 3.0F, HoloUi.argb(0.4F * alpha, 4198416));
      float fill = (bx1 - bx0) * progress;
      c.glow(bx0, by, bx0 + fill, by + 3.0F, 16726602, 0.25F * alpha, 3);
      c.fill(bx0, by, bx0 + fill, by + 3.0F, HoloUi.argb(alpha, 16726602));
   }

   public enum BlockCategory {
      REDSTONE_TRAP(16725578, 4),
      CONTAINER(16755229, 3),
      RARE_ORE(2683135, 2),
      COMMON_ORE(3080046, 1);

      public final int color;
      public final int priority;

      BlockCategory(int color, int priority) {
         this.color = color;
         this.priority = priority;
      }
   }

   public enum Threat {
      HOSTILE(16722474, "ВРАГ"),
      POTENTIAL(16755229, "УГРОЗА"),
      FRIENDLY(3080046, "МИРНЫЙ");

      public final int color;
      public final String label;

      Threat(int color, String label) {
         this.color = color;
         this.label = label;
      }
   }
}
