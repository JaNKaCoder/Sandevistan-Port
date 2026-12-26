package com.smi7i.sandevistan.client.mech;

import com.mojang.blaze3d.platform.InputConstants.Type;
import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.SandevistanManager;
import com.smi7i.sandevistan.client.HoloUi;
import com.smi7i.sandevistan.client.PsychosisSoul;
import com.smi7i.sandevistan.mech.DashPayload;
import com.smi7i.sandevistan.mech.EjectMechPayload;
import com.smi7i.sandevistan.mech.InjectPayload;
import com.smi7i.sandevistan.mech.MechAttackPayload;
import com.smi7i.sandevistan.mech.MechManager;
import com.smi7i.sandevistan.mech.MechMeteor;
import com.smi7i.sandevistan.mech.MechShowdown;
import com.smi7i.sandevistan.mech.MechSingularity;
import com.smi7i.sandevistan.mech.MechSuitEntity;
import com.smi7i.sandevistan.mech.MechVortex;
import com.smi7i.sandevistan.mech.MeteorPayload;
import com.smi7i.sandevistan.mech.ShowdownPayload;
import com.smi7i.sandevistan.mech.SummonMechPayload;
import com.smi7i.sandevistan.mech.VortexPayload;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec2;

public final class MechClient {
   public static KeyMapping SUMMON;
   public static KeyMapping INJECT;
   public static KeyMapping ATTACK;
   public static KeyMapping EJECT;
   public static final int EJECT_HOLD = 30;
   static int ejectHeld;
   public static KeyMapping VORTEX;
   public static KeyMapping SHOWDOWN;
   private static double vortexGroundY = Double.NaN;
   public static KeyMapping METEOR;
   public static final double METEOR_FLY_SPEED = 0.42;
   private static boolean meteorHeld;
   private static double meteorVx;
   private static double meteorVz;
   private static double meteorGroundY = Double.NaN;
   public static KeyMapping DASH;
   private static final Map<Integer, Boolean> LAST = new HashMap<>();

   public static double vortexHeight(float age) {
      float up = smooth((age - 12.0F) / 16.0F);
      float down = smooth((age - 72.0F) / 26.0F);
      double hover = 3.0 + 0.18 * Math.sin(age * 2.0F * Math.PI / 24.0);
      return hover * up * (1.0F - down);
   }

   private static float smooth(float x) {
      x = Math.max(0.0F, Math.min(1.0F, x));
      return x * x * (3.0F - 2.0F * x);
   }

   private static void vortexTick(Minecraft mc) {
      LocalPlayer player = mc.player;
      if (player != null && mc.level != null) {
         long start = (Long)player.getAttachedOrElse(ModAttachments.MECH_SKILL_START, 0L);
         if (start > 0L && MechVortex.isActive(player)) {
            if (Double.isNaN(vortexGroundY)) {
               vortexGroundY = player.getY();
            }

            float age = (float)(mc.level.getGameTime() - start);
            double target = vortexGroundY + vortexHeight(age + 1.0F);
            player.setDeltaMovement(0.0, (target - player.getY()) * 0.5, 0.0);
            player.fallDistance = 0.0;
         } else {
            vortexGroundY = Double.NaN;
         }
      }
   }

   public static double groundUnder(Level level, double x, double z) {
      int bx = (int)Math.floor(x);
      int bz = (int)Math.floor(z);
      int top = Integer.MIN_VALUE;

      for (int dx = -1; dx <= 1; dx++) {
         for (int dz = -1; dz <= 1; dz++) {
            top = Math.max(top, level.getHeight(Types.MOTION_BLOCKING, bx + dx, bz + dz));
         }
      }

      return top;
   }

   private static void meteorTick(Minecraft mc) {
      LocalPlayer player = mc.player;
      if (player != null && mc.level != null) {
         boolean down = METEOR.isDown() && mc.gui.screen() == null;

         while (METEOR.consumeClick()) {
         }

         if (down
            && !meteorHeld
            && ModAttachments.hasMech(player)
            && MechLifeHud.meteorCd <= 0
            && !localAttacking()
            && !MechMeteor.isActive(player)
            && !MechVortex.isActive(player)) {
            ClientPlayNetworking.send(new MeteorPayload(0));
         }

         if (!down && meteorHeld && MechMeteor.isActive(player)) {
            ClientPlayNetworking.send(new MeteorPayload(1));
         }

         meteorHeld = down;
         long s = MechMeteor.startTime(player);
         if (s <= 0L) {
            if (!Double.isNaN(meteorGroundY)) {
               player.setNoGravity(false);
            }

            meteorVz = 0.0;
            meteorVx = 0.0;
            meteorGroundY = Double.NaN;
         } else {
            if (Double.isNaN(meteorGroundY)) {
               meteorGroundY = player.getY();
            }

            player.setNoGravity(true);
            player.fallDistance = 0.0;
            long now = mc.level.getGameTime();
            long age = now - s;
            long d = MechMeteor.dropTime(player);
            int launch = 14;
            double ground = groundUnder(mc.level, player.getX(), player.getZ());
            double hover = ground + 5.0;
            if (d <= 0L && age < launch) {
               double vy = age < launch - 5 ? 0.0 : (hover - player.getY()) * 0.45;
               player.setDeltaMovement(0.0, vy, 0.0);
            } else if (d <= 0L) {
               Vec2 in = player.input.getMoveVector();
               double vx = 0.0;
               double vz = 0.0;
               if (in.lengthSquared() > 0.01F) {
                  double yaw = Math.toRadians(player.getYRot());
                  double fx = -Math.sin(yaw);
                  double fz = Math.cos(yaw);
                  double rx = -Math.cos(yaw);
                  double rz = -Math.sin(yaw);
                  double len = Math.sqrt(in.lengthSquared());
                  vx = (fx * in.y - rx * in.x) / len * 0.42;
                  vz = (fz * in.y - rz * in.x) / len * 0.42;
               }

               meteorVx = meteorVx + (vx - meteorVx) * 0.18;
               meteorVz = meteorVz + (vz - meteorVz) * 0.18;
               player.setDeltaMovement(meteorVx, (hover - player.getY()) * 0.25, meteorVz);
            } else {
               long since = now - d;
               int aim = 22;
               if (since < aim - 3) {
                  player.setDeltaMovement(0.0, (hover - player.getY()) * 0.5, 0.0);
               } else if (since < aim + 2) {
                  double left = Math.max(1L, aim - since);
                  player.setDeltaMovement(0.0, Math.min(-0.5, (ground - player.getY()) / left), 0.0);
               } else {
                  player.setNoGravity(false);
                  player.setDeltaMovement(0.0, Math.min(0.0, player.getDeltaMovement().y), 0.0);
               }
            }
         }
      }
   }

   private static void dashTick(Minecraft mc) {
      LocalPlayer player = mc.player;
      if (player != null && mc.level != null) {
         boolean inMech = ModAttachments.hasMech(player);
         boolean pressed = false;

         while (DASH.consumeClick()) {
            pressed = true;
         }

         if (inMech) {
            boolean sameKey = mc.options.keyDrop.same(DASH);

            while (mc.options.keyDrop.consumeClick()) {
               if (sameKey) {
                  pressed = true;
               }
            }
         }

         if (pressed
            && inMech
            && mc.gui.screen() == null
            && MechLifeHud.dashCharges > 0
            && !MechVortex.isActive(player)
            && !MechMeteor.isActive(player)
            && !MechSingularity.isActive(player)
            && !localAttacking()
            && !MechManager.isEquipping(player)
            && player.isAlive()) {
            Vec2 in = player.input.getMoveVector();
            float yaw = player.getYRot();
            if (in.lengthSquared() > 0.01F) {
               yaw -= (float)Math.toDegrees(Math.atan2(in.x, in.y));
            }

            if (MechLifeHud.dashCharges >= 3) {
               MechLifeHud.dashCd = 60;
            }

            MechLifeHud.dashCharges--;
            ClientPlayNetworking.send(new DashPayload(yaw));
         }
      }
   }

   private MechClient() {
   }

   public static void init(Category category) {
      SUMMON = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.sandevistan.mech", Type.KEYSYM, 66, category));
      INJECT = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.sandevistan.mech_inject", Type.KEYSYM, 72, category));
      ATTACK = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.sandevistan.mech_attack", Type.KEYSYM, 82, category));
      EJECT = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.sandevistan.mech_eject", Type.KEYSYM, 74, category));
      SHOWDOWN = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.sandevistan.mech_showdown", Type.KEYSYM, 90, category));
      VORTEX = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.sandevistan.mech_vortex", Type.KEYSYM, 71, category));
      DASH = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.sandevistan.mech_dash", Type.KEYSYM, 81, category));
      METEOR = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.sandevistan.mech_meteor", Type.KEYSYM, 89, category));
      ClientTickEvents.START_CLIENT_TICK.register(MechClient::meteorTick);
      MechSingularityClient.init(category);
      SkyShatterClient.init();
      MechPushClient.init(category);
      HudElementRegistry.attachElementBefore(
         VanillaHudElements.HOTBAR, ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_cockpit"), (g, delta) -> MechCockpitHud.render(g)
      );
      HudElementRegistry.attachElementBefore(
         VanillaHudElements.CHAT, ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_push"), (g, delta) -> MechPushClient.renderHud(g)
      );
      HudElementRegistry.addLast(ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_singularity"), (g, delta) -> MechSingularityClient.renderHud(g));
      ClientTickEvents.START_CLIENT_TICK.register(MechClient::dashTick);
      ClientTickEvents.START_CLIENT_TICK.register(MechClient::vortexTick);
      HudElementRegistry.attachElementBefore(
         VanillaHudElements.CHAT, ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_inject_flash"), (g, delta) -> MechLifeHud.renderInjectFlash(g)
      );
      EntityRendererRegistry.register(MechManager.MECH_SUIT, MechSuitRenderer::new);
      HudElementRegistry.attachElementBefore(
         VanillaHudElements.CHAT, ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_abilities"), (g, delta) -> MechLifeHud.renderAbilities(g)
      );
      MechLifeHud.init();
      HudElementRegistry.attachElementBefore(
         VanillaHudElements.CHAT, ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_life"), (g, delta) -> MechLifeHud.render(g)
      );
      MechWornLayer.register();
      MechMotion.init();
      MechFx.init();
      MechWreck.init();
      MechCutscene.init();
      MechShowdownClient.init();

      for (ResourceLocation id : new ResourceLocation[]{
         VanillaHudElements.HOTBAR,
         VanillaHudElements.CROSSHAIR,
         VanillaHudElements.HEALTH_BAR,
         VanillaHudElements.ARMOR_BAR,
         VanillaHudElements.FOOD_BAR,
         VanillaHudElements.AIR_BAR,
         VanillaHudElements.MOUNT_HEALTH,
         VanillaHudElements.INFO_BAR,
         VanillaHudElements.EXPERIENCE_LEVEL,
         VanillaHudElements.HELD_ITEM_TOOLTIP,
         VanillaHudElements.MOB_EFFECTS,
         VanillaHudElements.OVERLAY_MESSAGE
      }) {
         boolean hearts = id.equals(VanillaHudElements.HEALTH_BAR);
         HudElementRegistry.replaceElement(id, original -> (g, delta) -> {
            if (!MechShowdownClient.hideHud()) {
               if (!hearts || !localInMech()) {
                  original.extractRenderState(g, delta);
               }
            }
         });
      }

      HudElementRegistry.attachElementBefore(
         VanillaHudElements.CHAT, ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_health"), (g, delta) -> MechLifeHud.renderHealth(g)
      );
      HudElementRegistry.attachElementBefore(
         VanillaHudElements.CHAT, ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_meteor_hud"), (g, delta) -> MechLifeHud.renderMeteorHud(g)
      );
      HudElementRegistry.addLast(
         ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_showdown"), (g, delta) -> MechShowdownClient.render(g, delta.getGameTimeDeltaPartialTick(true))
      );
      HudElementRegistry.addLast(
         ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_cutscene"), (g, delta) -> MechCutscene.render(g, delta.getGameTimeDeltaPartialTick(true))
      );
      HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, ResourceLocation.fromNamespaceAndPath("sandevistan", "mech_hint"), (g, delta) -> hint(g));
      ClientTickEvents.END_CLIENT_TICK.register(MechClient::tick);
   }

   private static void tick(Minecraft mc) {
      if (mc.player != null && mc.level != null) {
         while (SUMMON.consumeClick()) {
            if (!ModAttachments.hasMech(mc.player) && SandevistanManager.hasAnySandevistan(mc.player) && MechLifeHud.summonCd <= 0) {
               ClientPlayNetworking.send(new SummonMechPayload());
            }
         }

         while (ATTACK.consumeClick()) {
            if (ModAttachments.hasMech(mc.player) && !localAttacking() && MechLifeHud.attackCd <= 0) {
               ClientPlayNetworking.send(new MechAttackPayload());
            }
         }

         while (SHOWDOWN.consumeClick()) {
            if (MechShowdown.available(mc.player) && !localAttacking() && !MechShowdown.isActive(mc.player)) {
               ClientPlayNetworking.send(new ShowdownPayload());
            }
         }

         while (VORTEX.consumeClick()) {
            if (ModAttachments.hasMech(mc.player) && !localAttacking() && MechLifeHud.skillCd <= 0 && !MechVortex.isActive(mc.player)) {
               ClientPlayNetworking.send(new VortexPayload());
            }
         }

         while (INJECT.consumeClick()) {
            if (ModAttachments.hasMech(mc.player)) {
               ClientPlayNetworking.send(new InjectPayload());
            }
         }

         while (EJECT.consumeClick()) {
         }

         if (ModAttachments.hasMech(mc.player) && EJECT.isDown() && mc.gui.screen() == null && mc.player.isAlive()) {
            if (++ejectHeld == 30) {
               ClientPlayNetworking.send(new EjectMechPayload());
            }
         } else {
            ejectHeld = 0;
         }

         for (Player p : mc.level.players()) {
            boolean mech = ModAttachments.hasMech(p);
            Boolean was = LAST.put(p.getId(), mech);
            if (was == null || was != mech) {
               p.refreshDimensions();
            }
         }
      } else {
         LAST.clear();
      }
   }

   public static EntityRenderState firstPersonBody(Minecraft mc, float partial) {
      if (mc.player == null || !ModAttachments.hasMech(mc.player) || !mc.options.getCameraType().isFirstPerson()) {
         return null;
      }

      if (mc.player.isInvisible()) {
         return null;
      }

      if (mc.getCameraEntity() == mc.player && !PsychosisSoul.active()) {
         if (mc.getEntityRenderDispatcher().extractEntity(mc.player, partial) instanceof AvatarRenderState avatar) {
            avatar.setData(MechWornLayer.FIRST_PERSON, true);
            avatar.nameTag = null;
            avatar.shadowPieces.clear();
            avatar.shadowRadius = 0.0F;
            return avatar;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private static void hint(GuiGraphicsExtractor g) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.gui.screen() == null && !ModAttachments.hasMech(mc.player) && !MechCutscene.active()) {
         if (mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof MechSuitEntity) {
            int x = mc.getWindow().getGuiScaledWidth() / 2;
            int y = mc.getWindow().getGuiScaledHeight() / 2 + 14;
            HoloUi.centeredText(g, mc.font, "[" + HoloUi.key(mc.options.keyUse) + "] Влезть в костюм", x, y, 3800938, 1.0F);
         }
      }
   }

   public static boolean localAttacking() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null && MechManager.isAttacking(mc.player);
   }

   public static boolean localInMech() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null && ModAttachments.hasMech(mc.player);
   }
}
