package com.smi7i.sandevistan.client;

import com.smi7i.sandevistan.ActionPayload;
import com.smi7i.sandevistan.CyberdeckServer;
import com.smi7i.sandevistan.CyberdeckTier;
import com.smi7i.sandevistan.FortifiedAnklesServer;
import com.smi7i.sandevistan.GorillaArmsServer;
import com.smi7i.sandevistan.GorillaChargePayload;
import com.smi7i.sandevistan.GorillaSlamPayload;
import com.smi7i.sandevistan.KiroshiServer;
import com.smi7i.sandevistan.LeeroyLigamentServer;
import com.smi7i.sandevistan.LegDashPayload;
import com.smi7i.sandevistan.LegJumpPayload;
import com.smi7i.sandevistan.MantisBladesServer;
import com.smi7i.sandevistan.MantisLungePayload;
import com.smi7i.sandevistan.MantisTogglePayload;
import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.MonowireAttackPayload;
import com.smi7i.sandevistan.MonowireServer;
import com.smi7i.sandevistan.MonowireTogglePayload;
import com.smi7i.sandevistan.PlsFirePayload;
import com.smi7i.sandevistan.PlsServer;
import com.smi7i.sandevistan.PlsTogglePayload;
import com.smi7i.sandevistan.PlsVariant;
import com.smi7i.sandevistan.QuickhackType;
import com.smi7i.sandevistan.QuickhackUploadPayload;
import com.smi7i.sandevistan.SandevistanManager;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.client.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class PsychosisController {
   public static final double SEARCH_RANGE = 28.0;
   public static final double PLAYER_EXTRA_RANGE = 20.0;
   public static final int PLAYER_MEMORY_TICKS = 120;
   public static final double ATTACK_REACH = 2.8;
   public static final float TURN_RATE = 9.0F;
   public static final float MAX_TURN_SPEED = 720.0F;
   public static final double HALLUCINATION_MIN = 9.0;
   public static final double HALLUCINATION_MAX = 16.0;
   public static final float TWITCH_CHANCE = 0.03F;
   public static final float STUMBLE_CHANCE = 0.025F;
   public static final float RANDOM_JUMP_CHANCE = 0.03F;
   public static final float AIR_SWING_CHANCE = 0.04F;
   public static final double STUCK_MOVE = 0.04;
   public static final int STUCK_TICKS = 8;
   public static final int GIVE_UP_TICKS = 80;
   private static Vec3 lastPos;
   private static int stuckTicks;
   private static int detourTicks;
   private static int detourDir;
   private static float detourYaw;
   private static final Random R = new Random();
   private static boolean wasControlling;
   private static PsychosisController.Mode mode = PsychosisController.Mode.STARE;
   private static int modeTicks;
   private static LivingEntity target;
   private static int lostSightTicks;
   private static float desiredYaw;
   private static float desiredPitch;
   private static float noiseYaw;
   private static float noisePitch;
   private static float twitchYaw;
   private static float twitchPitch;
   private static int twitchTicks;
   private static int lookAroundTicks;
   private static boolean forward;
   private static boolean left;
   private static boolean right;
   private static boolean jump;
   private static boolean sprint;
   private static boolean shift;
   private static int stumbleTicks;
   private static int strafeDir;
   private static int strafeTicks;
   private static int crouchTicks;
   private static float attackThreshold = 0.9F;
   private static int toggleAttemptCd = 0;
   private static int mantisLungeCd = 0;
   private static int monowireAttackCd = 0;
   private static int monowireHeavyCd = 0;
   private static boolean monowireSwingRight = true;
   private static boolean gorillaChargingSent = false;
   private static int gorillaSlamCd = 0;
   private static int quickhackCd = 0;
   private static int legDashCd = 0;
   private static int legJumpCd = 0;
   private static int plsFireCd = 0;
   private static int plsToggleCd = 0;
   private static int sandevistanCd = 0;
   private static CameraType previousCamera;
   static AfterimageRenderState hallucination;
   private static Vec3 hallucinationPos;

   private PsychosisController() {
   }

   public static void init() {
      ClientTickEvents.END_CLIENT_TICK.register(PsychosisController::tick);
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> stop());
   }

   public static boolean isControlling() {
      LocalPlayer p = Minecraft.getInstance().player;
      return ClientSandevistanState.psychosis() && p != null && p.isAlive() && !PsychosisDeathClient.dying(p);
   }

   private static boolean hasSandevistan(Player p) {
      return SandevistanManager.hasAnySandevistan(p);
   }

   public static Input forcedInput() {
      if (PlayerFreeze.frozen()) {
         return new Input();
      }
      if (!isControlling()) {
         return null;
      }
      Input input = new Input();
      input.up = forward;
      input.down = false;
      input.left = left;
      input.right = right;
      input.forwardImpulse = forward ? 1.0F : 0.0F;
      input.leftImpulse = left ? 1.0F : (right ? -1.0F : 0.0F);
      input.jumping = jump;
      input.shiftKeyDown = shift;
      return input;
   }

   public static void swallowKeyPresses() {
      Minecraft mc = Minecraft.getInstance();
      for (KeyMapping key : mc.options.keyMappings) {
         while (key.consumeClick()) {
         }
      }
      while (mc.options.keyTogglePerspective.consumeClick()) {
      }
   }

   private static void stop() {
      if (gorillaChargingSent && Minecraft.getInstance().getConnection() != null) {
         ClientPlayNetworking.send(new GorillaChargePayload(false));
      }
      if (previousCamera != null) {
         Minecraft.getInstance().options.setCameraType(previousCamera);
         previousCamera = null;
      }

      wasControlling = false;
      target = null;
      hallucination = null;
      hallucinationPos = null;
      shift = false;
      sprint = false;
      jump = false;
      right = false;
      left = false;
      forward = false;
      mode = PsychosisController.Mode.STARE;
      lastPos = null;
      detourTicks = 0;
      stuckTicks = 0;
      detourYaw = 0.0F;
      monowireHeavyCd = 0;
      monowireAttackCd = 0;
      mantisLungeCd = 0;
      toggleAttemptCd = 0;
      legJumpCd = 0;
      legDashCd = 0;
      quickhackCd = 0;
      gorillaSlamCd = 0;
      gorillaChargingSent = false;
      plsFireCd = 0;
      plsToggleCd = 0;
      sandevistanCd = 0;
   }

   private static void tick(Minecraft mc) {
      LocalPlayer player = mc.player;
      if (isControlling() && mc.level != null && player != null) {
         if (!wasControlling) {
            wasControlling = true;
            previousCamera = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            desiredYaw = player.getYRot();
            desiredPitch = player.getXRot();
            mode = PsychosisController.Mode.STARE;
            modeTicks = 10;
            toggleAttemptCd = 5;
            mantisLungeCd = 16;
            monowireAttackCd = 4;
            monowireHeavyCd = 30;
            gorillaSlamCd = 20;
            quickhackCd = 18;
            legDashCd = 22;
            legJumpCd = 30;
            plsFireCd = 8;
            plsToggleCd = 2;
            sandevistanCd = 2;
         }
         if (mc.options.getCameraType() != CameraType.FIRST_PERSON) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
         }

         if (toggleAttemptCd > 0) {
            toggleAttemptCd--;
         }

         if (mantisLungeCd > 0) {
            mantisLungeCd--;
         }

         if (monowireAttackCd > 0) {
            monowireAttackCd--;
         }

         if (monowireHeavyCd > 0) {
            monowireHeavyCd--;
         }

         if (gorillaSlamCd > 0) {
            gorillaSlamCd--;
         }

         if (quickhackCd > 0) {
            quickhackCd--;
         }

         if (legDashCd > 0) {
            legDashCd--;
         }

         if (legJumpCd > 0) {
            legJumpCd--;
         }

         if (plsFireCd > 0) {
            plsFireCd--;
         }

         if (plsToggleCd > 0) {
            plsToggleCd--;
         }

         if (sandevistanCd > 0) {
            sandevistanCd--;
         }

         jump = false;
         right = false;
         left = false;
         updateTarget(player);
         if (target != null) {
            hunt(mc, player);
         } else {
            releaseGorillaChargeIfNeeded();
            idle(mc, player);
         }

         handleStuck(player);
         chaos(player);
      } else {
         if (wasControlling) {
            stop();
            KeyMapping.releaseAll();
         }
      }
   }

   private static void updateTarget(LocalPlayer player) {
      if (target != null) {
         boolean isPlayer = target instanceof Player;
         boolean valid = target.isAlive() && !target.isRemoved() && player.distanceTo(target) < 28.0 + (isPlayer ? 20.0 : 6.0);
         if (valid && player.hasLineOfSight(target)) {
            lostSightTicks = 0;
         } else {
            if (valid && lostSightTicks++ < (isPlayer ? 120 : 30)) {
               return;
            }

            target = null;
         }
      }

      boolean lookForPlayer = target != null && !(target instanceof Player) && player.tickCount % 5 == 0;
      if (target == null || lookForPlayer || R.nextFloat() < 0.01F) {
         Level level = player.level();
         AABB area = player.getBoundingBox().inflate(28.0);
         List<LivingEntity> seen = level.getEntitiesOfClass(LivingEntity.class, area, e -> isVictim(player, e));
         List<LivingEntity> players = seen.stream().filter(e -> e instanceof Player).toList();
         if (!players.isEmpty()) {
            seen = new ArrayList<>(players);
         } else if (lookForPlayer) {
            return;
         }

         if (!seen.isEmpty()) {
            seen.sort(Comparator.comparingDouble(player::distanceToSqr));
            LivingEntity next = seen.get(seen.size() > 1 && R.nextFloat() < 0.25F ? 1 : 0);
            if (next == target) {
               return;
            }

            target = next;
            lostSightTicks = 0;
            hallucination = null;
            hallucinationPos = null;
         }
      }
   }

   private static boolean isVictim(LocalPlayer player, LivingEntity e) {
      if (e != player && e.isAlive() && !(e instanceof ArmorStand) && !e.isSpectator()) {
         return e instanceof Player other && other.isCreative() ? false : player.hasLineOfSight(e);
      } else {
         return false;
      }
   }

   private static void hunt(Minecraft mc, LocalPlayer player) {
      mode = PsychosisController.Mode.HUNT;
      AABB box = target.getBoundingBox();
      Vec3 aim = new Vec3(box.getCenter().x, box.minY + box.getYsize() * 0.7, box.getCenter().z);
      lookAt(player, aim);
      Vec3 eye = player.getEyePosition();
      double dist = Math.sqrt(box.distanceToSqr(eye));
      boolean hasMonowire = MonowireServer.hasMonowire(player);
      forward = dist > (hasMonowire ? 2.4 : 1.4);
      sprint = dist > 3.0;
      if (dist < 4.5) {
         if (strafeTicks-- <= 0) {
            strafeDir = R.nextInt(3) - 1;
            strafeTicks = 8 + R.nextInt(18);
         }

         left = strafeDir < 0;
         right = strafeDir > 0;
      } else if (R.nextFloat() < 0.04F) {
         if (R.nextBoolean()) {
            left = true;
         } else {
            right = true;
         }
      }

      float facing = Math.abs(Mth.wrapDegrees(desiredYaw - player.getYRot()));
      useLegImplants(player, dist, facing);
      useCyberdeckImplant(player, dist, facing);
      useSandevistan(player);
      usePlsImplant(player, dist, facing);
      if (!useArmImplants(mc, player, dist, facing)) {
         if (dist <= 2.8 && facing < 40.0F && player.getAttackStrengthScale(0.5F) >= attackThreshold) {
            mc.gameMode.attack(player, target);
            player.swing(InteractionHand.MAIN_HAND);
            attackThreshold = 0.7F + R.nextFloat() * 0.3F;
         } else if (dist < 5.0 && R.nextFloat() < 0.04F) {
            player.swing(InteractionHand.MAIN_HAND);
         }
      }
   }

   private static void useLegImplants(LocalPlayer player, double dist, float facing) {
      if (!ModAttachments.hasMech(player) && !player.getAbilities().flying) {
         if (LeeroyLigamentServer.hasLeeroyLigament(player) && legDashCd <= 0 && dist >= 5.2 && dist <= 16.0 && facing < 28.0F) {
            boolean sandy = ClientSandevistanState.active && hasSandevistan(player);
            Vec3 look = Vec3.directionFromRotation(0.0F, player.getYRot()).normalize();
            double power = sandy ? 1.45 : 1.12;
            player.setDeltaMovement(look.x * power, Math.max(player.getDeltaMovement().y, 0.22), look.z * power);
            ClientPlayNetworking.send(new LegDashPayload(sandy));
            legDashCd = sandy ? 30 : 52;
         } else {
            if (FortifiedAnklesServer.hasFortifiedAnkles(player) && legJumpCd <= 0 && player.onGround()) {
               boolean needClimb = target.getY() > player.getY() + 1.4 || obstacleAhead(player) == 2;
               boolean pounce = dist >= 5.5 && dist <= 12.0 && facing < 30.0F && R.nextFloat() < 0.08F;
               if (needClimb || pounce) {
                  float charge = needClimb ? 0.92F : 0.72F;
                  Vec3 look = Vec3.directionFromRotation(0.0F, player.getYRot()).normalize();
                  double vy = 0.48 + 0.36 * charge;
                  double fwd = pounce ? 0.58 : 0.25;
                  player.setDeltaMovement(look.x * fwd, vy, look.z * fwd);
                  ClientPlayNetworking.send(new LegJumpPayload(charge));
                  legJumpCd = 75;
               }
            }
         }
      }
   }

   private static void useCyberdeckImplant(LocalPlayer player, double dist, float facing) {
      if (quickhackCd <= 0 && !ModAttachments.hasMech(player)) {
         CyberdeckTier deck = CyberdeckServer.getTier(player);
         if (deck != null) {
            double range = KiroshiServer.getQuickhackRange(player);
            if (!(dist > range) && !(facing > 45.0F)) {
               float ram = ModAttachments.cyberdeckRam(player);
               if (ram < 0.0F) {
                  ram = deck.maxRam;
               }

               if (!(ram < 2.0F)) {
                  List<QuickhackType> pool = QuickhackType.availableFor(deck);
                  if (!pool.isEmpty()) {
                     QuickhackType chosen = null;
                     int start = R.nextInt(pool.size());

                     for (int i = 0; i < pool.size(); i++) {
                        QuickhackType candidate = pool.get((start + i) % pool.size());
                        if (ram + 0.01F >= candidate.ramCost) {
                           chosen = candidate;
                           break;
                        }
                     }

                     if (chosen != null) {
                        ClientPlayNetworking.send(new QuickhackUploadPayload(target.getId(), chosen.ordinal()));
                        quickhackCd = 38 + R.nextInt(26);
                     }
                  }
               }
            }
         }
      }
   }

   private static void useSandevistan(LocalPlayer player) {
      if (sandevistanCd > 0 || ModAttachments.hasMech(player) || !hasSandevistan(player)) {
         return;
      }
      if (!ClientSandevistanState.active) {
         ClientPlayNetworking.send(new ActionPayload(0));
         sandevistanCd = 20;
      }
   }

   private static void usePlsImplant(LocalPlayer player, double dist, float facing) {
      if (ModAttachments.hasMech(player)) {
         return;
      }
      PlsVariant variant = PlsServer.getVariant(player);
      if (variant == null) {
         return;
      }
      if (!PlsServer.isDeployed(player)) {
         if (plsToggleCd <= 0) {
            ClientPlayNetworking.send(new PlsTogglePayload());
            plsToggleCd = 14;
         }
         return;
      }
      if (plsFireCd > 0 || facing > 38.0F || dist < 3.6 || dist > 30.0) {
         return;
      }
      boolean charged = dist > 9.0 || ClientSandevistanState.active && dist > 5.0;
      if (PlsClient.getCharges() > 0 || player.getAbilities().instabuild) {
         ClientPlayNetworking.send(new PlsFirePayload(charged));
         player.swing(InteractionHand.MAIN_HAND);
         plsFireCd = charged ? 26 : 18;
      }
   }

   private static boolean useArmImplants(Minecraft mc, LocalPlayer player, double dist, float facing) {
      if (ModAttachments.hasMech(player)) {
         return false;
      }

      if (MantisBladesServer.hasMantisBlades(player)) {
         if (!MantisBladesServer.isDeployed(player)) {
            if (toggleAttemptCd <= 0) {
               ClientPlayNetworking.send(new MantisTogglePayload());
               toggleAttemptCd = 16;
            }

            return false;
         } else if (mantisLungeCd <= 0 && dist >= 4.0 && dist <= 10.5 && facing < 32.0F) {
            ClientPlayNetworking.send(new MantisLungePayload(target.getId()));
            player.swing(InteractionHand.MAIN_HAND);
            int baseCd = hasSandevistan(player) && ClientSandevistanState.active ? 30 : 60;
            mantisLungeCd = KiroshiServer.getLungeCooldownTicks(player, baseCd) + 8;
            return true;
         } else if (dist <= 3.55 && facing < 45.0F && player.getAttackStrengthScale(0.5F) >= 0.72F) {
            mc.gameMode.attack(player, target);
            player.swing(InteractionHand.MAIN_HAND);
            MantisBladesClient.onLocalAttack();
            return true;
         } else {
            return true;
         }
      } else if (MonowireServer.hasMonowire(player)) {
         if (!MonowireServer.isDeployed(player)) {
            if (toggleAttemptCd <= 0) {
               ClientPlayNetworking.send(new MonowireTogglePayload());
               toggleAttemptCd = 16;
            }

            return false;
         } else {
            int wireCharge = ModAttachments.monowireCharge(player);
            if (monowireHeavyCd <= 0 && wireCharge >= 45 && dist <= 5.6 && facing < 60.0F) {
               ClientPlayNetworking.send(new MonowireAttackPayload(true, monowireSwingRight));
               player.swing(InteractionHand.MAIN_HAND);
               monowireSwingRight = !monowireSwingRight;
               monowireHeavyCd = 44 + R.nextInt(24);
               monowireAttackCd = 16;
               return true;
            } else if (monowireAttackCd <= 0 && dist <= 5.0 && facing < 50.0F) {
               ClientPlayNetworking.send(new MonowireAttackPayload(false, monowireSwingRight));
               player.swing(InteractionHand.MAIN_HAND);
               monowireSwingRight = !monowireSwingRight;
               monowireAttackCd = 11 + R.nextInt(5);
               return true;
            } else {
               return true;
            }
         }
      } else {
         if (!GorillaArmsServer.hasGorillaArms(player)) {
            return false;
         }

         selectEmptyHotbarSlot(player);
         if (!GorillaArmsServer.isCombatReady(player)) {
            releaseGorillaChargeIfNeeded();
            return false;
         }

         int charge = ModAttachments.gorillaCharge(player);
         if (charge >= 100 && gorillaSlamCd <= 0 && dist <= 4.2 && facing < 50.0F) {
            releaseGorillaChargeIfNeeded();
            ClientPlayNetworking.send(new GorillaSlamPayload(!player.onGround()));
            player.swing(InteractionHand.MAIN_HAND);
            gorillaSlamCd = 30;
            return true;
         }

         boolean wantCharge = charge < 100 && dist > 3.2 && dist < 12.0;
         if (wantCharge != gorillaChargingSent) {
            gorillaChargingSent = wantCharge;
            ClientPlayNetworking.send(new GorillaChargePayload(wantCharge));
         }

         if (dist <= 3.1 && facing < 42.0F && player.getAttackStrengthScale(0.5F) >= 0.78F) {
            releaseGorillaChargeIfNeeded();
            mc.gameMode.attack(player, target);
            player.swing(InteractionHand.MAIN_HAND);
            return true;
         } else {
            return true;
         }
      }
   }

   private static void releaseGorillaChargeIfNeeded() {
      if (gorillaChargingSent) {
         gorillaChargingSent = false;
         if (Minecraft.getInstance().getConnection() != null) {
            ClientPlayNetworking.send(new GorillaChargePayload(false));
         }
      }
   }

   private static void selectEmptyHotbarSlot(LocalPlayer player) {
      if (!player.getMainHandItem().isEmpty()) {
         for (int i = 0; i < 9; i++) {
            if (player.getInventory().getItem(i).isEmpty()) {
               player.getInventory().selected = i;
               return;
            }
         }
      }
   }

   private static void idle(Minecraft mc, LocalPlayer player) {
      if (mode == PsychosisController.Mode.HUNT) {
         mode = PsychosisController.Mode.STARE;
         modeTicks = 15 + R.nextInt(30);
      }

      modeTicks--;
      boolean hasSandy = hasSandevistan(player);
      switch (mode) {
         case STARE:
            forward = !hasSandy && modeTicks % 24 < 12;
            sprint = false;
            if (lookAroundTicks-- <= 0) {
               desiredYaw = player.getYRot() + (R.nextBoolean() ? 1 : -1) * (40.0F + R.nextFloat() * 110.0F);
               desiredPitch = -10.0F + R.nextFloat() * 25.0F;
               lookAroundTicks = 10 + R.nextInt(18);
            }

            if (hasSandy && modeTicks <= 0 && spawnHallucination(mc, player)) {
               mode = PsychosisController.Mode.WATCH;
               modeTicks = 12 + R.nextInt(18);
            } else if (!hasSandy && modeTicks <= 0) {
               modeTicks = 25 + R.nextInt(35);
            }
            break;
         case WATCH:
            forward = false;
            sprint = false;
            lookAtHallucination(player);
            if (modeTicks <= 0) {
               mode = PsychosisController.Mode.CHASE;
               modeTicks = 220;
            }
            break;
         case CHASE:
            lookAtHallucination(player);
            forward = true;
            sprint = true;
            double dist = hallucinationPos == null ? 0.0 : player.position().distanceTo(hallucinationPos);
            if (!hasSandy || hallucinationPos == null || dist < 2.2 || modeTicks <= 0) {
               hallucination = null;
               hallucinationPos = null;
               mode = PsychosisController.Mode.STARE;
               modeTicks = 15 + R.nextInt(35);
            }
            break;
         default:
            mode = PsychosisController.Mode.STARE;
      }

      if (hallucination != null && hallucinationPos != null) {
         Vec3 d = player.position().subtract(hallucinationPos);
         hallucination.bodyRot = (float)(Mth.atan2(d.z, d.x) * 180.0F / (float)Math.PI) - 90.0F;
      }
   }

   private static void lookAtHallucination(LocalPlayer player) {
      if (hallucinationPos != null) {
         lookAt(player, hallucinationPos.add(0.0, 1.5, 0.0));
      }
   }

   private static boolean spawnHallucination(Minecraft mc, LocalPlayer player) {
      if (!hasSandevistan(player)) {
         return false;
      }

      for (int attempt = 0; attempt < 10; attempt++) {
         double angle = R.nextDouble() * Math.PI * 2.0;
         double d = 9.0 + R.nextDouble() * 7.0;
         Vec3 ground = findGround(player.level(), player.getX() + Math.cos(angle) * d, player.getY(), player.getZ() + Math.sin(angle) * d);
         if (ground != null) {
            AfterimageRenderState state = SandevistanAfterimages.snapshot(mc, player);
            state.x = ground.x;
            state.y = ground.y;
            state.z = ground.z;
            state.yRot = 0.0F;
            state.xRot = 0.0F;
            state.walkAnimationSpeed = 0.0F;
            state.walkAnimationPos = 0.0F;
            state.psychosis = true;
            hallucination = state;
            hallucinationPos = ground;
            return true;
         }
      }

      return false;
   }

   private static Vec3 findGround(Level level, double x, double y, double z) {
      BlockPos start = BlockPos.containing(x, y + 4.0, z);

      for (int dy = 0; dy < 12; dy++) {
         BlockPos feet = start.below(dy);
         if (isFree(level, feet) && isFree(level, feet.above()) && !isFree(level, feet.below())) {
            return new Vec3(x, feet.getY(), z);
         }
      }

      return null;
   }

   private static boolean isFree(Level level, BlockPos pos) {
      return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
   }

   private static void chaos(LocalPlayer player) {
      noiseYaw = Mth.clamp((noiseYaw + (float)R.nextGaussian() * 3.0F) * 0.85F, -12.0F, 12.0F);
      noisePitch = Mth.clamp((noisePitch + (float)R.nextGaussian() * 1.5F) * 0.85F, -6.0F, 6.0F);
      if (twitchTicks > 0) {
         if (--twitchTicks == 0) {
            twitchYaw = 0.0F;
            twitchPitch = 0.0F;
         }
      } else if (R.nextFloat() < 0.03F) {
         twitchYaw = (R.nextBoolean() ? 1 : -1) * (20.0F + R.nextFloat() * 25.0F);
         twitchPitch = (R.nextFloat() * 2.0F - 1.0F) * 12.0F;
         twitchTicks = 3 + R.nextInt(4);
      }

      boolean moving = forward || left || right;
      if (stumbleTicks > 0) {
         stumbleTicks--;
         forward = false;
         sprint = false;
      } else if (moving && R.nextFloat() < 0.025F) {
         stumbleTicks = 3 + R.nextInt(6);
      }

      if (moving && player.onGround()) {
         int obstacle = obstacleAhead(player);
         if (obstacle == 1 || obstacle == 0 && R.nextFloat() < 0.03F) {
            jump = true;
         }
      }

      if (crouchTicks > 0) {
         crouchTicks--;
         shift = true;
      } else {
         shift = false;
         if (R.nextFloat() < 0.008F) {
            crouchTicks = 2 + R.nextInt(4);
         }
      }
   }

   private static int obstacleAhead(LocalPlayer player) {
      Level level = player.level();
      Vec3 dir = Vec3.directionFromRotation(0.0F, player.getYRot());
      BlockPos feet = BlockPos.containing(player.getX() + dir.x * 0.7, player.getY() + 0.01, player.getZ() + dir.z * 0.7);
      if (isFree(level, feet)) {
         return 0;
      }

      boolean canClimb = isFree(level, feet.above()) && isFree(level, feet.above(2)) && isFree(level, player.blockPosition().above(2));
      return canClimb ? 1 : 2;
   }

   private static void handleStuck(LocalPlayer player) {
      Vec3 pos = player.position();
      double moved = lastPos == null ? 1.0 : Math.sqrt(Math.pow(pos.x - lastPos.x, 2.0) + Math.pow(pos.z - lastPos.z, 2.0));
      lastPos = pos;
      if (forward && moved < 0.04) {
         stuckTicks++;
      } else {
         stuckTicks = Math.max(0, stuckTicks - 2);
      }

      if (stuckTicks > 8 && detourTicks == 0) {
         detourTicks = 15 + R.nextInt(20);
         detourDir = R.nextBoolean() ? 1 : -1;
      }

      if (detourTicks > 0) {
         detourTicks--;
         detourYaw = detourDir * 55.0F;
         forward = true;
         left = detourDir < 0;
         right = detourDir > 0;
      } else {
         detourYaw = 0.0F;
      }

      if (stuckTicks > 80) {
         target = null;
         hallucination = null;
         hallucinationPos = null;
         mode = PsychosisController.Mode.STARE;
         modeTicks = 10;
         stuckTicks = 0;
         detourTicks = 0;
         detourYaw = 0.0F;
      }
   }

   private static void lookAt(LocalPlayer player, Vec3 point) {
      Vec3 d = point.subtract(player.getEyePosition());
      double horizontal = Math.sqrt(d.x * d.x + d.z * d.z);
      desiredYaw = (float)(Mth.atan2(d.z, d.x) * 180.0F / (float)Math.PI) - 90.0F;
      desiredPitch = (float)(-(Mth.atan2(d.y, horizontal) * 180.0F / (float)Math.PI));
   }

   public static void turnFrame(double frameSeconds) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null) {
         float dt = (float)Math.min(frameSeconds, 0.1);
         float yawDiff = Mth.wrapDegrees(desiredYaw + noiseYaw + twitchYaw + detourYaw - player.getYRot());
         float pitchTarget = Mth.clamp(desiredPitch + noisePitch + twitchPitch, -85.0F, 85.0F);
         float pitchDiff = pitchTarget - player.getXRot();
         float k = Math.min(1.0F, dt * 9.0F);
         float maxStep = 720.0F * dt;
         float yawStep = Mth.clamp(yawDiff * k, -maxStep, maxStep);
         float pitchStep = Mth.clamp(pitchDiff * k, -maxStep, maxStep);
         player.turn(yawStep / 0.15, pitchStep / 0.15);
      }
   }

   private enum Mode {
      HUNT,
      STARE,
      WATCH,
      CHASE;
   }
}
