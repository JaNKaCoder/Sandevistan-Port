package com.smi7i.sandevistan.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.PerkManager;
import com.smi7i.sandevistan.PlsFirePayload;
import com.smi7i.sandevistan.PlsServer;
import com.smi7i.sandevistan.PlsSyncPayload;
import com.smi7i.sandevistan.PlsTogglePayload;
import com.smi7i.sandevistan.PlsVariant;
import com.smi7i.sandevistan.client.mech.MechShowdownClient;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import com.smi7i.sandevistan.shim.HudElementRegistry;
import com.smi7i.sandevistan.shim.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import com.smi7i.sandevistan.shim.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

public final class PlsClient {
   public static KeyMapping FIRE_KEY;
   private static final float DEPLOY_STEP = 0.14F;
   private static final float STOW_STEP = 0.16F;
   private static final Map<Integer, PlsClient.AnimState> ENTITY_ANIMS = new HashMap<>();
   private static int charges = 1;
   private static int maxCharges = 1;
   private static int cooldownTicks = 0;
   private static int maxCooldownTicks = 180;
   private static boolean prevToggleDown = false;
   private static float quickDraw = 0.0F;
   private static float prevQuickDraw = 0.0F;
   private static int quickDrawHoldAfterFire = 0;
   private static boolean holding = false;
   private static int holdTicks = 0;
   private static int prevHoldTicks = 0;
   private static int chargeRequiredTicks = 20;
   private static boolean playedFullChime = false;
   private static float recoil = 0.0F;
   private static float prevRecoil = 0.0F;

   private PlsClient() {
   }

   public static void init(String category) {
      // X is the mech magnet control; keep the projectile launcher on a separate default key.
      FIRE_KEY = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.sandevistan.pls_fire", Type.KEYSYM, 91, category));
      // The native PLS projectile renderer is registered centrally by ClientRenderers.
      ClientPlayNetworking.registerGlobalReceiver(PlsSyncPayload.TYPE, (payload, context) -> {
         charges = payload.charges();
         maxCharges = Math.max(1, payload.maxCharges());
         cooldownTicks = payload.cooldownTicks();
         maxCooldownTicks = Math.max(1, payload.maxCooldownTicks());
      });
      HudElementRegistry.attachElementBefore(
         VanillaHudElements.CHAT, ResourceLocation.fromNamespaceAndPath("sandevistan", "pls_charge_hud"), PlsClient::renderChargeHud
      );
      ClientTickEvents.END_CLIENT_TICK.register(PlsClient::tick);
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(h, c) -> reset());
   }

   public static void reset() {
      ENTITY_ANIMS.clear();
      charges = 1;
      maxCharges = 1;
      cooldownTicks = 0;
      maxCooldownTicks = 180;
      prevToggleDown = false;
      quickDraw = 0.0F;
      prevQuickDraw = 0.0F;
      quickDrawHoldAfterFire = 0;
      holding = false;
      holdTicks = 0;
      prevHoldTicks = 0;
      playedFullChime = false;
      recoil = 0.0F;
      prevRecoil = 0.0F;
   }

   public static int getCharges() {
      return charges;
   }

   public static int getMaxCharges() {
      return maxCharges;
   }

   public static int getCooldownTicks() {
      return cooldownTicks;
   }

   public static float getCooldownProgress() {
      return charges < maxCharges && cooldownTicks > 0 ? 1.0F - Mth.clamp((float)cooldownTicks / Math.max(1, maxCooldownTicks), 0.0F, 1.0F) : 1.0F;
   }

   public static boolean isCharging() {
      return holding && holdTicks > 0;
   }

   public static float getChargeProgress(float partial) {
      if (!holding && holdTicks <= 0) {
         return 0.0F;
      }

      float h = Mth.lerp(partial, prevHoldTicks, holdTicks);
      return Mth.clamp(h / Math.max(1, chargeRequiredTicks), 0.0F, 1.0F);
   }

   public static float getRecoil(float partial) {
      return Mth.clamp(Mth.lerp(partial, prevRecoil, recoil), 0.0F, 1.0F);
   }

   public static float getDeployProgress(Player entity, float partialTick) {
      if (entity == null) {
         return 0.0F;
      }

      PlsClient.AnimState st = ENTITY_ANIMS.get(entity.getId());
      float baseDeploy;
      if (st == null) {
         baseDeploy = entity instanceof Player p && PlsServer.isDeployed(p) ? 1.0F : 0.0F;
      } else {
         baseDeploy = Mth.lerp(partialTick, st.prevDeploy, st.deploy);
      }

      if (entity == Minecraft.getInstance().player) {
         float qd = Mth.lerp(partialTick, prevQuickDraw, quickDraw);
         return Math.max(baseDeploy, qd);
      } else {
         return baseDeploy;
      }
   }

   public static boolean shouldRenderFirstPerson(LocalPlayer player, float partial) {
      if (player == null || player.isInvisible() || ModAttachments.hasMech(player)) {
         return false;
      } else {
         return PlsServer.getVariant(player) == null ? false : getDeployProgress(player, partial) > 0.01F;
      }
   }

   public static boolean shouldRenderEmptyMainHand(LocalPlayer player) {
      return player != null && !ModAttachments.hasMech(player) ? PlsServer.getVariant(player) != null && player.getMainHandItem().isEmpty() : false;
   }

   private static void tick(Minecraft mc) {
      prevHoldTicks = holdTicks;
      prevRecoil = recoil;
      prevQuickDraw = quickDraw;
      if (recoil > 0.0F) {
         recoil = Math.max(0.0F, recoil - 0.14F);
      }

      if (quickDrawHoldAfterFire > 0) {
         quickDrawHoldAfterFire--;
      }

      LocalPlayer player = mc.player;
      if (player != null && mc.level != null) {
         for (Player p : mc.level.players()) {
            PlsClient.AnimState st = ENTITY_ANIMS.computeIfAbsent(p.getId(), k -> new PlsClient.AnimState());
            st.staleTicks = 0;
            st.prevDeploy = st.deploy;
            if (PlsServer.isDeployed(p)) {
               st.deploy = Math.min(1.0F, st.deploy + 0.14F);
            } else {
               st.deploy = Math.max(0.0F, st.deploy - 0.16F);
            }
         }

         Iterator<Entry<Integer, PlsClient.AnimState>> it = ENTITY_ANIMS.entrySet().iterator();

         while (it.hasNext()) {
            if (++it.next().getValue().staleTicks > 40) {
               it.remove();
            }
         }

         PlsVariant variant = PlsServer.getVariant(player);
         boolean lockedInput = mc.screen != null
            || ModAttachments.hasMech(player)
            || ClientSandevistanState.psychosis()
            || PsychosisDeathClient.dying(player)
            || PlayerFreeze.frozen()
            || player.isSpectator();
         if (variant != null && !lockedInput) {
            boolean toggleDown = MantisBladesClient.TOGGLE_KEY != null && MantisBladesClient.TOGGLE_KEY.isDown();
            if (toggleDown && !prevToggleDown) {
               ClientPlayNetworking.send(new PlsTogglePayload());
            }

            prevToggleDown = toggleDown;
            chargeRequiredTicks = PerkManager.hasFastCapacitor(player) ? 10 : 20;
            if (charges < maxCharges && cooldownTicks > 0 && !mc.isPaused()) {
               cooldownTicks--;
            }

            boolean deployed = PlsServer.isDeployed(player);
            boolean canFire = charges > 0 || player.getAbilities().instabuild;
            boolean fireKeyDown = FIRE_KEY != null && FIRE_KEY.isDown();
            boolean rmbDown = deployed && mc.options.keyUse.isDown();
            boolean down = fireKeyDown || rmbDown;
            if (down && canFire) {
               if (!holding) {
                  holding = true;
                  holdTicks = 0;
                  playedFullChime = false;
                  if (!deployed) {
                     player.playSound(SoundEvents.PISTON_EXTEND, 0.35F, 1.55F);
                  } else {
                     player.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 0.35F, 0.9F);
                  }
               } else {
                  holdTicks = Math.min(chargeRequiredTicks + 4, holdTicks + 1);
                  if (!playedFullChime && holdTicks >= chargeRequiredTicks) {
                     playedFullChime = true;
                     player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.5F, 1.55F);
                  }
               }
            } else if (holding) {
               boolean charged = holdTicks >= chargeRequiredTicks;
               holding = false;
               holdTicks = 0;
               playedFullChime = false;
               if (canFire) {
                  recoil = charged ? 1.0F : 0.72F;
                  if (!deployed) {
                     quickDrawHoldAfterFire = 10;
                  }

                  ClientPlayNetworking.send(new PlsFirePayload(charged));
               }
            } else {
               holdTicks = 0;
               playedFullChime = false;
            }

            boolean wantQuickDraw = !deployed && (holding || recoil > 0.04F || quickDrawHoldAfterFire > 0);
            if (wantQuickDraw) {
               quickDraw = Math.min(1.0F, quickDraw + 0.22F);
            } else {
               if (quickDraw > 0.0F && quickDraw <= 0.16F && !deployed) {
                  player.playSound(SoundEvents.IRON_TRAPDOOR_CLOSE, 0.28F, 1.45F);
               }

               quickDraw = Math.max(0.0F, quickDraw - 0.16F);
            }
         } else {
            holding = false;
            holdTicks = 0;
            playedFullChime = false;
            prevToggleDown = false;
            quickDraw = Math.max(0.0F, quickDraw - 0.16F);
         }
      } else {
         reset();
      }
   }

   private static void renderChargeHud(GuiGraphicsExtractor g, DeltaTracker deltaTracker) {
      if (!MechShowdownClient.hideHud()) {
         Minecraft mc = Minecraft.getInstance();
         LocalPlayer player = mc.player;
         if (player != null && mc.screen == null) {
            PlsVariant variant = PlsServer.getVariant(player);
            if (variant != null) {
               float partial = deltaTracker.getGameTimeDeltaPartialTick(true);
               float prog = getChargeProgress(partial);
               if (!(prog <= 0.01F)) {
                  int sw = mc.getWindow().getGuiScaledWidth();
                  int sh = mc.getWindow().getGuiScaledHeight();
                  int cx = sw / 2;
                  int y = sh / 2 + 16;
                  int w = 72;
                  int h = 5;
                  int x0 = cx - w / 2;
                  int x1 = cx + w / 2;
                  long now = System.currentTimeMillis();
                  float flick = HoloUi.flicker(now, 41);
                  boolean full = prog >= 0.99F;
                  int col = full ? (now / 110L % 2L == 0L ? variant.glowColor : variant.primaryColor) : variant.primaryColor;
                  HoloUi.glow(g, x0, y, x1, y + h, col, (full ? 0.3F : 0.14F) * flick, 3);
                  g.fill(x0, y, x1, y + h, -1207302642);
                  int fillW = Math.round((w - 2) * prog);
                  if (fillW > 0) {
                     g.fillGradient(
                        x0 + 1,
                        y + 1,
                        x0 + 1 + fillW,
                        y + h - 1,
                        HoloUi.argb(0.96F * flick, variant.glowColor),
                        HoloUi.argb(0.92F * flick, variant.primaryColor)
                     );
                  }

                  int border = HoloUi.argb(0.85F * flick, col);
                  g.fill(x0, y, x1, y + 1, border);
                  g.fill(x0, y + h - 1, x1, y + h, border);
                  g.fill(x0, y, x0 + 1, y + h, border);
                  g.fill(x1 - 1, y, x1, y + h, border);
                  String lbl = full
                     ? (variant == PlsVariant.MAINE ? "ПЕРЕГРУЗКА // ГОТОВ" : "УСИЛЕННЫЙ ЗАЛП")
                     : String.format(Locale.ROOT, "ЗАРЯДКА %d%%", Math.round(prog * 100.0F));
                  float scale = 0.56F;
                  int tw = Math.round(mc.font.width(lbl) * scale);
                  g.pose().pushMatrix();
                  g.pose().translate(cx - tw * 0.5F, y + 7);
                  g.pose().scale(scale, scale);
                  HoloUi.text(g, mc.font, lbl, 0, 0, col, 0.96F * flick);
                  g.pose().popMatrix();
               }
            }
         }
      }
   }

   private static final class AnimState {
      float prevDeploy;
      float deploy;
      int staleTicks;
   }
}
