package com.smi7i.sandevistan.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.SandevistanManager;
import com.smi7i.sandevistan.client.mech.MechShowdownClient;
import com.smi7i.sandevistan.client.mech.MechWornRenderer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Sandevistan afterimage trail, rebuilt for 1.21.1.
 *
 * <p>The 26.2 version injected sampled AvatarRenderStates into the vanilla extraction list. 1.21.1
 * has no extraction list, so the trail keeps lightweight pose snapshots and draws each ghost as a
 * tinted player model during {@link WorldRenderEvents#LAST}.</p>
 */
public class SandevistanAfterimages {
   public static final int INTERVAL_TICKS = 2;
   public static final float HOLD_PART = 0.6F;
   public static final double MIN_MOVE = 0.35;
   public static final float START_ALPHA = 0.8F;
   public static final float CURATED_ALPHA = 0.56F;
   public static final float HUE_STEP = 0.03F;
   public static final float START_HUE = 0.333F;
   public static final double HIDE_NEAR = 1.0;
   public static final double SHOW_FAR = 2.5;
   public static final float PSYCHOSIS_HUE_SWING = 0.035F;
   public static final int HALLUCINATION_RGB = 14684192;
   public static final float SATURATION = 1.0F;
   public static final float BRIGHTNESS = 1.0F;
   private static final int FULL_BRIGHT = 15728880;
   private static final Deque<AfterimageRenderState> AFTERIMAGES = new ArrayDeque<>();
   private static final Map<Integer, GhostPlayer> GHOSTS = new HashMap<>();
   private static long clientTicks;
   private static int nextIndex;
   private static final Map<Integer, Vec3> LAST_POS = new HashMap<>();
    /** Vertex tint for the ghost currently being drawn on the render thread. */
    public static int currentGhostTint = -1;

   public static int lifetimeTicks() {
      return Math.max(10, Math.round(SandevistanConfig.get().afterimageSeconds * 20.0F));
   }

   public static int maxAfterimages() {
      return Math.max(10, SandevistanConfig.get().afterimageCount);
   }

   public static void init() {
      ClientTickEvents.END_CLIENT_TICK.register(SandevistanAfterimages::tick);
      WorldRenderEvents.LAST.register(context -> {
         MultiBufferSource buffers = context.consumers();
         if (buffers != null && context.camera() != null) {
            renderAll(buffers, context.camera().getPosition(),
                    context.tickCounter().getGameTimeDeltaPartialTick(true));
         }
      });
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> clear());
   }

    public static void clear() {
      AFTERIMAGES.clear();
      LAST_POS.clear();
      GHOSTS.clear();
      PsychosisController.hallucination = null;
      nextIndex = 0;
   }

   public static boolean hasSandevistanOrShowdown(Player player) {
      return player == null ? false : SandevistanManager.hasAnySandevistan(player) || MechShowdownClient.running(player);
   }

   public static boolean canRenderAfterimage(AfterimageRenderState state) {
      if (state == null) {
         return false;
      } else if (state.allowWithoutSandevistan) {
         return true;
      } else {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) {
            return false;
         } else {
            return state.ownerEntityId < 0
               ? hasSandevistanOrShowdown(mc.player)
               : mc.level.getEntity(state.ownerEntityId) instanceof Player p && hasSandevistanOrShowdown(p);
         }
      }
   }

   private static void tick(Minecraft mc) {
      clientTicks++;
      LocalPlayer player = mc.player;
      if (player != null && mc.level != null) {
         while (!AFTERIMAGES.isEmpty() && clientTicks - AFTERIMAGES.peekFirst().bornTick >= lifetimeTicks()) {
            AFTERIMAGES.pollFirst();
         }

         AFTERIMAGES.removeIf(st -> !canRenderAfterimage(st));
         int interval = ModAttachments.hasMech(mc.player) ? 4 : 2;
         if (clientTicks % interval == 0L) {
            for (AbstractClientPlayer p : mc.level.players()) {
               if (!hasSandevistanOrShowdown(p)) {
                  LAST_POS.remove(p.getId());
               } else {
                  boolean self = p == player;
                  boolean on = self ? ClientSandevistanState.active || ClientSandevistanState.psychosis() : ClientZones.isActive(p.getId());
                  boolean psychosis = self ? ClientSandevistanState.psychosis() : ClientZones.isPsychosis(p.getId());
                  trySnapshot(mc, p, on, psychosis);
               }
            }

            LAST_POS.keySet().removeIf(id -> mc.level.getEntity(id) == null);
            GHOSTS.keySet().removeIf(id -> mc.level.getEntity(id) == null);

            while (AFTERIMAGES.size() > maxAfterimages()) {
               AFTERIMAGES.pollFirst();
            }
         }
      } else {
         clear();
      }
   }

   private static void trySnapshot(Minecraft mc, AbstractClientPlayer p, boolean on, boolean psychosis) {
      if (!on || !p.isAlive() || p.isSpectator()) {
         LAST_POS.remove(p.getId());
      } else {
         Vec3 pos = p.position();
         Vec3 last = LAST_POS.get(p.getId());
         if (last == null) {
            LAST_POS.put(p.getId(), pos);
         } else if (!(pos.distanceTo(last) < 0.35)) {
            LAST_POS.put(p.getId(), pos);
            AFTERIMAGES.addLast(snapshot(mc, p, psychosis));
         }
      }
   }

   public static void addExternal(AfterimageRenderState state) {
      state.allowWithoutSandevistan = true;
      AFTERIMAGES.addLast(state);
   }

   public static AfterimageRenderState snapshot(Minecraft mc, AbstractClientPlayer player) {
      return snapshot(mc, player, ClientSandevistanState.psychosis());
   }

   public static AfterimageRenderState snapshot(Minecraft mc, AbstractClientPlayer player, boolean psychosis) {
      AfterimageRenderState state = new AfterimageRenderState();
      state.x = player.getX();
      state.y = player.getY();
      state.z = player.getZ();
      state.yRot = player.getYRot();
      state.xRot = player.getXRot();
      state.headRot = player.getYHeadRot();
      state.bodyRot = player.yBodyRot;
      state.yRotO = player.yRotO;
      state.xRotO = player.xRotO;
      state.headRotO = player.yHeadRotO;
      state.bodyRotO = player.yBodyRotO;
      state.tickCount = player.tickCount;
      // Walk animation is the core of the original extraction: copy both current and previous
      // samples so the ghost's limb cycle freezes in the same running/walking phase.
      state.walkAnimationSpeed = player.walkAnimation.speed();
      state.walkAnimationSpeedOld = player.walkAnimation.speed(0.0F);
      state.walkAnimationPos = player.walkAnimation.position();
      state.sprinting = player.isSprinting();
      state.crouching = player.isCrouching();
      state.swimming = player.isSwimming();
      state.fallFlying = player.isFallFlying();
      state.autoSpinAttack = player.isAutoSpinAttack();
      state.usingItem = player.isUsingItem();
      state.useItemHand = player.getUsedItemHand();
      state.useItemRemaining = player.getUseItemRemainingTicks();
      state.swinging = player.swinging;
      state.swingTime = player.swingTime;
      state.attackAnim = player.attackAnim;
      state.oAttackAnim = player.oAttackAnim;
      state.hurtTime = player.hurtTime;
      state.deathTime = player.deathTime;
      state.mainArm = player.getMainArm();
      state.pose = player.getPose();
      state.mainHand = player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND).copy();
      state.offHand = player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND).copy();
      state.feet = player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET).copy();
      state.legs = player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.LEGS).copy();
      state.chest = player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).copy();
      state.head = player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).copy();
      state.boundingBoxHeight = player.getBbHeight();
      state.bornTick = clientTicks;
      state.index = nextIndex++;
      state.psychosis = psychosis;
      state.david = SandevistanManager.hasDavidSandevistan(player);
      state.ownerEntityId = player.getId();
      if (ModAttachments.hasMech(player)) {
         state.mechGhost = MechWornRenderer.captureGhost(player, 1.0F);
      }
      return state;
   }

   private static float nearCameraFade(AfterimageRenderState state, Vec3 cam) {
      double top = state.y + state.boundingBoxHeight;
      double nearestY = Mth.clamp(cam.y, state.y, top);
      double dx = cam.x - state.x;
      double dy = cam.y - nearestY;
      double dz = cam.z - state.z;
      double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
      float k = (float)Mth.clamp((dist - 1.0) / 1.5, 0.0, 1.0);
      return k * k * (3.0F - 2.0F * k);
   }

   private static void renderAll(MultiBufferSource buffers, Vec3 camPos, float partial) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null || mc.player == null) {
         return;
      }

      List<AfterimageRenderState> sorted = new ArrayList<>(AFTERIMAGES);
      sorted.sort(
         Comparator.<AfterimageRenderState>comparingDouble(
               s -> (s.x - camPos.x) * (s.x - camPos.x) + (s.y - camPos.y) * (s.y - camPos.y) + (s.z - camPos.z) * (s.z - camPos.z)
            )
            .reversed()
      );
      boolean drewGhost = false;
      AfterimagePalette palette = SandevistanConfig.get().effectiveAfterimagePalette();
      float startAlpha = palette == AfterimagePalette.ORIGINAL ? START_ALPHA : CURATED_ALPHA;

      for (AfterimageRenderState state : sorted) {
         if (canRenderAfterimage(state)) {
            float age = (float)(clientTicks - state.bornTick) + partial;
            float progress = Mth.clamp(age / lifetimeTicks(), 0.0F, 1.0F);
            float fade = progress <= 0.6F ? 1.0F : 1.0F - (progress - 0.6F) / 0.39999998F;
            float alpha = startAlpha * fade * fade * (3.0F - 2.0F * fade) * nearCameraFade(state, camPos);
            if (!(alpha <= 0.01F)) {
               int rgb = state.forcedRgb >= 0 ? state.forcedRgb : palette.rgbFor(state);
               state.afterimageColor = (Mth.clamp((int)(alpha * 255.0F), 0, 255) << 24) | rgb;
               renderGhost(mc, buffers, camPos, state, partial, state.afterimageColor);
               drewGhost = true;
            }
         }
      }

      AfterimageRenderState ghost = PsychosisController.hallucination;
      if (ghost != null && hasSandevistanOrShowdown(mc.player)) {
         long slice = System.currentTimeMillis() / 90L;
         float flicker = (float)(slice * 2654435761L >>> 16 & 255L) / 255.0F;
         if (flicker > 0.12F) {
            float alpha = (0.45F + 0.45F * flicker) * nearCameraFade(ghost, camPos);
            if (alpha > 0.01F) {
               int color = (Mth.clamp((int)(alpha * 255.0F), 0, 255) << 24) | HALLUCINATION_RGB;
               ghost.afterimageColor = color;
               renderGhost(mc, buffers, camPos, ghost, partial, color);
               drewGhost = true;
            }
         }
      }

      // Showdown session ghosts (running ghosts + hallucination copies of other players) are
      // generated per frame like the original LevelExtractionEvents.END_EXTRACTION hook.
      if (MechShowdownClient.renderGhosts(mc, buffers, camPos, partial)) {
         drewGhost = true;
      }

      // LAST runs after vanilla has submitted the world; nobody else will flush these translucent
      // buffers. Without this the trail only appeared when another renderer happened to flush them.
      if (drewGhost && buffers instanceof MultiBufferSource.BufferSource bufferSource) {
         bufferSource.endBatch();
      }
   }

   /** Public single-shot render hook for transient ghosts (showdown running ghosts, clones). */
   public static void renderGhostState(Minecraft mc, MultiBufferSource buffers, Vec3 camPos,
                                       AfterimageRenderState state, float partial, int argb) {
      state.afterimageColor = argb;
      renderGhost(mc, buffers, camPos, state, partial, argb);
   }

   private static final Map<Integer, GhostPlayer> FIRST_PERSON_BODIES = new HashMap<>();

   /**
    * First-person pilot body: draws the local player's model (torso only, head/arms/legs hidden)
    * inside the worn mech suit, reproducing the original {@code MechClient.firstPersonBody}.
    */
   public static void renderPilotBody(Minecraft mc, MultiBufferSource buffers, Vec3 camPos,
                                      AbstractClientPlayer player, float partial) {
      if (mc.level == null || mc.getCameraEntity() != player) {
         return;
      }
      AfterimageRenderState state = snapshot(mc, player, false);
      GhostPlayer dummy = FIRST_PERSON_BODIES.computeIfAbsent(player.getId(),
              id -> new GhostPlayer(mc.level, player.getGameProfile()));
      if (dummy.level() != mc.level) {
         FIRST_PERSON_BODIES.clear();
         return;
      }
      dummy.setId(player.getId());
      dummy.setCustomName(null);
      dummy.setCustomNameVisible(false);
      dummy.setSharedFlagOnFire(false);
      dummy.firstPersonBody = true;
      dummy.mechGhost = state.mechGhost;
      applyPose(dummy, state, partial);
      EntityRenderer<? super RemotePlayer> renderer = mc.getEntityRenderDispatcher().getRenderer(dummy);
      PoseStack pose = new PoseStack();
      double px = Mth.lerp(partial, player.xo, player.getX());
      double py = Mth.lerp(partial, player.yo, player.getY());
      double pz = Mth.lerp(partial, player.zo, player.getZ());
      pose.translate(px - camPos.x, py - camPos.y, pz - camPos.z);
      int light = mc.getEntityRenderDispatcher().getPackedLightCoords(player, partial);
      int previousTint = currentGhostTint;
      currentGhostTint = -1;
      try {
         renderer.render(dummy, state.yRot, partial, pose, buffers, light);
      } finally {
         currentGhostTint = previousTint;
         dummy.firstPersonBody = false;
         dummy.mechGhost = null;
         clearEquipment(dummy);
      }
   }

   private static void clearEquipment(GhostPlayer dummy) {
      for (net.minecraft.world.entity.EquipmentSlot slot : net.minecraft.world.entity.EquipmentSlot.values()) {
         dummy.setItemSlot(slot, net.minecraft.world.item.ItemStack.EMPTY);
      }
   }

   /** Native render type used by the ghost mixin: emissive and translucent, like the original. */
   public static RenderType ghostRenderType(GhostPlayer ghost) {
      EntityRenderer<? super RemotePlayer> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(ghost);
      if (renderer instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer playerRenderer) {
         ResourceLocation texture = playerRenderer.getTextureLocation(ghost);
         return RenderType.entityTranslucentEmissive(texture);
      }
      return RenderType.entityTranslucentEmissive(ghost.getSkin().texture());
   }

   private static void renderGhost(Minecraft mc, MultiBufferSource buffers, Vec3 camPos, AfterimageRenderState state,
                                    float partial, int argb) {
      if (mc.level == null || mc.player == null) {
         return;
      }
      GhostPlayer dummy = GHOSTS.computeIfAbsent(state.ownerEntityId >= 0 ? state.ownerEntityId : Integer.MIN_VALUE,
              id -> new GhostPlayer(mc.level, mc.player.getGameProfile()));
      if (dummy.level() != mc.level) {
         GHOSTS.clear();
         return;
      }
      dummy.setId(state.ownerEntityId >= 0 ? state.ownerEntityId : -23118);
      dummy.setCustomNameVisible(false);
      dummy.setPos(state.x, state.y, state.z);
      dummy.xo = state.x;
      dummy.yo = state.y;
      dummy.zo = state.z;
      applyPose(dummy, state, partial);
      // Clear every possible label source on the render-only clone. PlayerRenderer.render itself is
      // invoked directly (not through EntityRenderDispatcher), so no scoreboard/team tag is drawn.
      dummy.setCustomName(null);
      dummy.setCustomNameVisible(false);
      dummy.setSharedFlagOnFire(false);
      boolean solid = state.solid;
      int light = solid ? mc.getEntityRenderDispatcher().getPackedLightCoords(mc.player, partial) : FULL_BRIGHT;
      dummy.afterimageColor = solid ? -1 : argb;
      dummy.mechGhost = state.mechGhost;
      dummy.headOnly = state.headOnly;
      dummy.solid = solid;
      if (state.mechGhost != null) {
         PoseStack suitPose = new PoseStack();
         suitPose.translate(state.x - camPos.x, state.y - camPos.y, state.z - camPos.z);
         suitPose.scale(state.scale, state.scale, state.scale);
         suitPose.mulPose(Axis.YP.rotationDegrees(180.0F - state.mechGhost.bodyYaw()));
         suitPose.scale(-1.0F, -1.0F, 1.0F);
         suitPose.scale(MechWornRenderer.PLAYER_RENDER_SCALE, MechWornRenderer.PLAYER_RENDER_SCALE, MechWornRenderer.PLAYER_RENDER_SCALE);
         if (solid) {
            MechWornRenderer.submitSolid(suitPose, state.mechGhost, buffers, light);
         } else {
            MechWornRenderer.submitGhost(suitPose, state.mechGhost, buffers, argb);
         }
      }
      EntityRenderer<? super RemotePlayer> renderer = mc.getEntityRenderDispatcher().getRenderer(dummy);
      PoseStack pose = new PoseStack();
      pose.translate(state.x - camPos.x, state.y - camPos.y, state.z - camPos.z);
      pose.scale(state.scale, state.scale, state.scale);
      currentGhostTint = solid ? -1 : argb;
      try {
         renderer.render(dummy, state.yRot, partial, pose, buffers, light);
      } finally {
         currentGhostTint = -1;
         dummy.mechGhost = null;
         dummy.headOnly = false;
         dummy.solid = false;
         clearEquipment(dummy);
      }
   }

   /** Copies the sampled live-player pose into the render-only clone so limbs/equipment match. */
   private static void applyPose(GhostPlayer dummy, AfterimageRenderState state, float partial) {
      dummy.setYRot(state.yRot);
      dummy.setXRot(state.xRot);
      dummy.setYHeadRot(state.headRot);
      dummy.yBodyRot = state.bodyRot;
      // 1.21.1's LivingEntityRenderer interpolates O-values by the *current frame* partial tick.
      // Leaving the sampled previous-tick values here made every frozen ghost wobble back and
      // forth at 20 Hz as partialTick reset each tick. The render state is already a frozen
      // snapshot, so collapse all interpolation endpoints onto the sampled pose.
      dummy.yBodyRotO = state.bodyRot;
      dummy.yRotO = state.yRot;
      dummy.xRotO = state.xRot;
      dummy.yHeadRotO = state.headRot;
      dummy.tickCount = state.tickCount;
      dummy.setSprinting(state.sprinting);
      dummy.setShiftKeyDown(state.crouching);
      dummy.setSwimming(state.swimming);
      dummy.setPose(state.pose);
      dummy.swinging = state.swinging;
      dummy.swingTime = state.swingTime;
      dummy.attackAnim = state.attackAnim;
      dummy.oAttackAnim = state.attackAnim;
      dummy.hurtTime = state.hurtTime;
      dummy.deathTime = state.deathTime;
      dummy.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, state.mainHand);
      dummy.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, state.offHand);
      dummy.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, state.feet);
      dummy.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, state.legs);
      dummy.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, state.chest);
      dummy.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, state.head);
      dummy.applyUseState(state.usingItem, state.useItemHand, state.useItemRemaining);
      if (state.mechGhost != null) {
         float body = state.mechGhost.bodyYaw();
         dummy.yBodyRot = body;
         dummy.yBodyRotO = body;
         float headRel = Mth.clamp(Mth.wrapDegrees(state.headRot - state.bodyRot), -80.0F, 80.0F);
         dummy.setYHeadRot(body + headRel);
         dummy.yHeadRotO = body + headRel;
      }
      try {
         java.lang.reflect.Field speedOld = net.minecraft.world.entity.WalkAnimationState.class.getDeclaredField("speedOld");
         java.lang.reflect.Field speed = net.minecraft.world.entity.WalkAnimationState.class.getDeclaredField("speed");
         java.lang.reflect.Field position = net.minecraft.world.entity.WalkAnimationState.class.getDeclaredField("position");
         speedOld.setAccessible(true);
         speed.setAccessible(true);
         position.setAccessible(true);
         // WalkAnimationState.position(f) returns position - speed * (1 - f). The stored position
         // is the frozen snapshot phase, so offset the backing field by the current frame's
         // partial tick to keep position(f) constant (otherwise the limb cycle vibrates at 20 Hz
         // while running).
         float speedValue = state.walkAnimationSpeed;
         speedOld.setFloat(dummy.walkAnimation, speedValue);
         speed.setFloat(dummy.walkAnimation, speedValue);
         position.setFloat(dummy.walkAnimation, state.walkAnimationPos + speedValue * (1.0F - partial));
      } catch (ReflectiveOperationException ignored) {
      }
   }

   /** Render-only player clone that never draws a nameplate, scoreboard or team label above an afterimage. */
   public static final class GhostPlayer extends RemotePlayer {
      /** ARGB multiplied into the player model vertices by the native visor mixin. */
      public int afterimageColor = -1;
      /** Worn exoskeleton snapshot while this ghost renders a pilot inside the mech. */
      public MechWornRenderer.GhostPose mechGhost;
      /** Scream afterimage: render the screaming head model only, without torso or limbs. */
      public boolean headOnly;
      /** Solid copy: normal opaque player/exoskeleton render without ghost tint or translations. */
      public boolean solid;
      /** True while this clone renders the local first-person torso (normal opaque skin, head hidden). */
      public boolean firstPersonBody;

      public GhostPlayer(net.minecraft.client.multiplayer.ClientLevel level, com.mojang.authlib.GameProfile profile) {
         super(level, profile);
      }

      public void applyUseState(boolean using, net.minecraft.world.InteractionHand hand, int remainingTicks) {
         this.setLivingEntityFlag(1, using);
         this.setLivingEntityFlag(2, hand == net.minecraft.world.InteractionHand.OFF_HAND);
         this.useItemRemaining = using ? remainingTicks : 0;
      }

      @Override
      public boolean shouldShowName() {
         return false;
      }

      @Override
      public boolean isSpectator() {
         return false;
      }

      @Override
      public Component getDisplayName() {
         return Component.empty();
      }
   }
}
