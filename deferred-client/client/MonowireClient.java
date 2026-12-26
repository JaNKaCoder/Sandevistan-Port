package com.smi7i.sandevistan.client;

import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.ModSounds;
import com.smi7i.sandevistan.MonowireAttackPayload;
import com.smi7i.sandevistan.MonowireFxPayload;
import com.smi7i.sandevistan.MonowireServer;
import com.smi7i.sandevistan.MonowireTogglePayload;
import com.smi7i.sandevistan.MonowireVariant;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;

public final class MonowireClient {
   private static final float DEPLOY_STEP = 0.18F;
   private static final float STOW_STEP = 0.2F;
   private static final int HEAVY_CHARGE_TICKS = 8;
   private static final int MIN_HEAVY_TICKS = 4;
   private static final Map<Integer, MonowireClient.AnimState> ENTITY_ANIMS = new HashMap<>();
   private static boolean prevToggleDown = false;
   private static boolean prevUseDown = false;
   private static boolean prevPlayerSwinging = false;
   private static boolean nextSwingRight = true;
   private static float prevChargeRatio = 1.0F;
   private static float chargeRatio = 1.0F;
   private static int heavyChargeTicks = 0;
   private static int prevHeavyChargeTicks = 0;
   private static int localAttackCooldown = 0;
   private static float whipAnim = 0.0F;
   private static float prevWhipAnim = 0.0F;
   private static boolean whipSwingRight = true;
   private static float heavyAnim = 0.0F;
   private static float prevHeavyAnim = 0.0F;

   private MonowireClient() {
   }

   public static void init() {
      MonowireSounds.init();
      MonowireFx.init();
      ClientPlayNetworking.registerGlobalReceiver(
         MonowireFxPayload.TYPE,
         (payload, context) -> {
            MonowireVariant variant = MonowireVariant.byOrdinal(payload.variantOrdinal());
            MonowireFx.spawnWhipArc(
               variant, payload.heavy(), payload.swingRight(), payload.chargeRatio(), payload.x(), payload.y(), payload.z(), payload.yaw(), payload.pitch()
            );
         }
      );
      ClientTickEvents.END_CLIENT_TICK.register(MonowireClient::tick);
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> reset());
   }

   public static void reset() {
      ENTITY_ANIMS.clear();
      prevToggleDown = false;
      prevUseDown = false;
      prevPlayerSwinging = false;
      nextSwingRight = true;
      prevChargeRatio = 1.0F;
      chargeRatio = 1.0F;
      heavyChargeTicks = 0;
      prevHeavyChargeTicks = 0;
      localAttackCooldown = 0;
      whipAnim = 0.0F;
      prevWhipAnim = 0.0F;
      whipSwingRight = true;
      heavyAnim = 0.0F;
      prevHeavyAnim = 0.0F;
      MonowireSounds.reset();
      MonowireFx.clear();
   }

   public static void onLocalAttack() {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      if (player != null && MonowireServer.isDeployed(player)) {
         fireNormalWhip(player);
      }
   }

   private static void fireNormalWhip(LocalPlayer player) {
      if (localAttackCooldown <= 0) {
         boolean sandy = ClientSandevistanState.active;
         localAttackCooldown = sandy ? 4 : 7;
         whipSwingRight = nextSwingRight;
         nextSwingRight = !nextSwingRight;
         whipAnim = 0.01F;
         prevWhipAnim = 0.0F;
         ClientPlayNetworking.send(new MonowireAttackPayload(false, whipSwingRight));
      }
   }

   private static void fireHeavyWhip(LocalPlayer player) {
      if (localAttackCooldown <= 0) {
         boolean sandy = ClientSandevistanState.active;
         localAttackCooldown = sandy ? 9 : 18;
         heavyAnim = 0.01F;
         prevHeavyAnim = 0.0F;
         player.swing(InteractionHand.MAIN_HAND);
         ClientPlayNetworking.send(new MonowireAttackPayload(true, true));
      }
   }

   private static void tick(Minecraft mc) {
      LocalPlayer player = mc.player;
      if (player != null && mc.level != null) {
         for (Player p : mc.level.players()) {
            MonowireClient.AnimState st = ENTITY_ANIMS.computeIfAbsent(p.getId(), k -> new MonowireClient.AnimState());
            st.staleTicks = 0;
            st.prevDeploy = st.deploy;
            if (MonowireServer.isDeployed(p)) {
               st.deploy = Math.min(1.0F, st.deploy + 0.18F);
            } else {
               st.deploy = Math.max(0.0F, st.deploy - 0.2F);
            }
         }

         Iterator<Entry<Integer, MonowireClient.AnimState>> it = ENTITY_ANIMS.entrySet().iterator();

         while (it.hasNext()) {
            if (++it.next().getValue().staleTicks > 40) {
               it.remove();
            }
         }

         prevChargeRatio = chargeRatio;
         float targetCharge = Mth.clamp(ModAttachments.monowireCharge(player) / 100.0F, 0.0F, 1.0F);
         chargeRatio = Mth.lerp(0.35F, chargeRatio, targetCharge);
         if (localAttackCooldown > 0) {
            localAttackCooldown--;
         }

         prevWhipAnim = whipAnim;
         if (whipAnim > 0.0F) {
            whipAnim += 0.21F;
            if (whipAnim >= 1.0F) {
               whipAnim = 0.0F;
               prevWhipAnim = 0.0F;
            }
         }

         prevHeavyAnim = heavyAnim;
         if (heavyAnim > 0.0F) {
            heavyAnim += 0.14F;
            if (heavyAnim >= 1.0F) {
               heavyAnim = 0.0F;
               prevHeavyAnim = 0.0F;
            }
         }

         boolean hasImplant = MonowireServer.hasMonowire(player);
         boolean deployed = MonowireServer.isDeployed(player);
         boolean lockedInput = mc.gui.screen() != null || ModAttachments.hasMech(player) || ClientSandevistanState.psychosis() || PlayerFreeze.frozen();
         boolean toggleDown = MantisBladesClient.TOGGLE_KEY != null && MantisBladesClient.TOGGLE_KEY.isDown() && !lockedInput;
         if (toggleDown && !prevToggleDown && hasImplant && !player.isSpectator()) {
            ClientPlayNetworking.send(new MonowireTogglePayload());
         }

         prevToggleDown = toggleDown;
         boolean swinging = player.swinging;
         if (deployed && !lockedInput && swinging && !prevPlayerSwinging && heavyAnim <= 0.0F) {
            fireNormalWhip(player);
         }

         prevPlayerSwinging = swinging;
         prevHeavyChargeTicks = heavyChargeTicks;
         boolean canHeavy = deployed && !lockedInput && !player.isSpectator();
         boolean useDown = canHeavy && mc.options.keyUse.isDown();
         if (useDown && localAttackCooldown <= 0) {
            if (heavyChargeTicks == 0) {
               MonowireVariant v = MonowireServer.getVariant(player);
               if (v == MonowireVariant.ELECTRIC) {
                  player.playSound(ModSounds.BOOM_ZAP, 0.25F, 1.85F);
               } else {
                  player.playSound(ModSounds.MONOWIRE_DEPLOY, 0.3F, 1.55F);
               }
            }

            if (heavyChargeTicks < 8) {
               heavyChargeTicks++;
               if (heavyChargeTicks == 8) {
                  player.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 0.35F, 1.95F);
               }
            }
         } else {
            if (prevUseDown && canHeavy && heavyChargeTicks >= 4) {
               fireHeavyWhip(player);
            }

            heavyChargeTicks = 0;
         }

         prevUseDown = useDown;
         MonowireFx.tick(mc);
      } else {
         reset();
      }
   }

   public static float getDeployProgress(Avatar entity, float partialTick) {
      if (entity == null) {
         return 0.0F;
      } else {
         MonowireClient.AnimState st = ENTITY_ANIMS.get(entity.getId());
         if (st != null) {
            return Mth.lerp(partialTick, st.prevDeploy, st.deploy);
         } else {
            return entity instanceof Player p && MonowireServer.isDeployed(p) ? 1.0F : 0.0F;
         }
      }
   }

   public static boolean shouldRenderFirstPerson(LocalPlayer player, float partialTick) {
      if (player == null || player.isInvisible() || ModAttachments.hasMech(player)) {
         return false;
      } else {
         return !MonowireServer.hasMonowire(player) ? false : getDeployProgress(player, partialTick) > 0.01F;
      }
   }

   public static float getChargeRatio(float partialTick) {
      return Mth.clamp(Mth.lerp(partialTick, prevChargeRatio, chargeRatio), 0.0F, 1.0F);
   }

   public static int getChargePercent() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null ? ModAttachments.monowireCharge(mc.player) : 100;
   }

   public static float getHeavyCharge(float partialTick) {
      return Mth.clamp(Mth.lerp(partialTick, prevHeavyChargeTicks, heavyChargeTicks) / 8.0F, 0.0F, 1.0F);
   }

   public static boolean isHoldingHeavy() {
      return heavyChargeTicks > 0;
   }

   public static float getWhipAnim(float partialTick) {
      return whipAnim <= 0.0F ? 0.0F : Mth.clamp(Mth.lerp(partialTick, prevWhipAnim, whipAnim), 0.0F, 1.0F);
   }

   public static boolean isWhipSwingRight() {
      return whipSwingRight;
   }

   public static float getHeavyAnim(float partialTick) {
      return heavyAnim <= 0.0F ? 0.0F : Mth.clamp(Mth.lerp(partialTick, prevHeavyAnim, heavyAnim), 0.0F, 1.0F);
   }

   private static final class AnimState {
      float prevDeploy;
      float deploy;
      int staleTicks;
   }
}
