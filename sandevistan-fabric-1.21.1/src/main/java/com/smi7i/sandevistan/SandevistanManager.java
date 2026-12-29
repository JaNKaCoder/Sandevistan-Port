package com.smi7i.sandevistan;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AfterDeath;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class SandevistanManager {
   public static final int DURATION = 200;
   public static final int DAVID_DURATION = 2400;
   public static final int DAVID_COOLDOWN = 10;
   public static final int OVERHEAT_TICKS = 200;
   public static final int MANUAL_COOLDOWN = 100;
   public static final int PSYCHOSIS_STREAK = 3;
   public static final int PSYCHOSIS_TICKS = 1200;
   public static final int IMMUNOBLOCKER_DURATION = 1200;
   private static final float DAVID_NEURAL_LOAD_PER_SEC = 0.065F;
   private static final int DAVID_BLEED_INTERVAL = 40;
   private static final float DAVID_BLEED_DAMAGE = 1.5F;
   private static final int CALM_STAGE_DECAY_TICKS = 900;
   public static final ResourceLocation SPEED_BOOST_ID = ResourceLocation.fromNamespaceAndPath("sandevistan", "speed_boost");
   public static final double SPEED_BOOST = 0.5;
   public static final double DAVID_SPEED_BOOST = 0.65;
   public static final ResourceLocation ATTACK_SPEED_BOOST_ID = ResourceLocation.fromNamespaceAndPath("sandevistan", "attack_speed_boost");
   public static final double ATTACK_SPEED_BOOST = 1.0;
   public static final double DAVID_ATTACK_SPEED_BOOST = 1.45;
   public static final ResourceLocation MINING_BOOST_ID = ResourceLocation.fromNamespaceAndPath("sandevistan", "mining_boost");
   public static final double MINING_BOOST = 1.0;
   public static final ResourceLocation OVERHEAT_SLOW_ID = ResourceLocation.fromNamespaceAndPath("sandevistan", "overheat_slow");
   public static final double OVERHEAT_SLOW = -0.35;
   public static final ResourceLocation OVERHEAT_WEAK_ID = ResourceLocation.fromNamespaceAndPath("sandevistan", "overheat_weak");
   public static final double OVERHEAT_WEAK = -0.5;
   private static final DustParticleOptions BLOOD_DUST = new DustParticleOptions(com.smi7i.sandevistan.Sandevistan.rgb(14160420), 1.15F);
   private static final DustParticleOptions IMMUNO_DUST = new DustParticleOptions(com.smi7i.sandevistan.Sandevistan.rgb(2943221), 1.0F);
   private static final Map<UUID, SandevistanManager.State> STATES = new HashMap<>();
   public static final int DEFRAG_WAIT = 1800;
   private static final int DEFRAG_SLACK = 100;
   public static final float DAMAGE_DIVISOR = 2.5F;

   public static boolean isAnySandevistan(@Nullable ItemStack stack) {
      return stack != null && (stack.is(ModItems.SANDEVISTAN) || stack.is(ModItems.SANDEVISTAN_DAVID));
   }

   public static boolean isDavidSandevistan(@Nullable ItemStack stack) {
      return stack != null && stack.is(ModItems.SANDEVISTAN_DAVID);
   }

   public static boolean hasAnySandevistan(@Nullable Player player) {
      return player != null && isAnySandevistan((ItemStack)player.getAttachedOrCreate(ModAttachments.IMPLANT));
   }

   public static boolean hasDavidSandevistan(@Nullable Player player) {
      return player != null && isDavidSandevistan((ItemStack)player.getAttachedOrCreate(ModAttachments.IMPLANT));
   }

   public static void addNeuralLoad(ServerPlayer player, float load) {
      if (!(load <= 0.0F)) {
         SandevistanManager.State s = STATES.computeIfAbsent(player.getUUID(), id -> new SandevistanManager.State());
         if (s.psychosisTicks <= 0) {
            float effective = s.immunoblockerTicks > 0 ? load * 0.5F : load;
            effective *= PerkManager.psychosisBuildupMult(player);
            s.neuralLoad += effective;
            boolean changed = false;
            boolean davidRunning = s.active && !s.forced && hasDavidSandevistan(player);

            while (s.neuralLoad >= 1.0F) {
               s.neuralLoad--;
               changed = true;
               if (davidRunning) {
                  if (s.streak < 3) {
                     s.streak++;
                     s.defragTicks = 1800;
                  }

                  if (s.streak >= 3) {
                     s.neuralLoad = 0.0F;
                     if (!s.davidOverload) {
                        s.davidOverload = true;
                        s.davidBleedTicks = 20;
                        player.setAttached(ModAttachments.DAVID_OVERLOAD, true);
                        player.level()
                           .playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.PSYCHOSIS_START, SoundSource.PLAYERS, 0.75F, 1.15F);
                     }
                     break;
                  }
               } else {
                  if (s.streak + 1 >= 3) {
                     startPsychosis(player, s);
                     return;
                  }

                  s.streak++;
                  s.defragTicks = 1800;
               }
            }

            if (changed) {
               sync(player, s);
            }
         }
      }
   }

   public static void applyImmunoblocker(ServerPlayer player) {
      SandevistanManager.State s = STATES.computeIfAbsent(player.getUUID(), id -> new SandevistanManager.State());
      boolean overdose = s.immunoblockerTicks > 0;
      if (s.psychosisTicks > 0) {
         s.psychosisTicks = 0;
         if (!s.inducedByHack && s.active && s.forced) {
            s.active = false;
            s.forced = false;
            s.ticksLeft = 0;
            setSpeedBoost(player, false);
         }
         s.inducedByHack = false;
         s.streak = Math.max(0, 1);
         s.neuralLoad = 0.0F;
         s.cooldown = 0;
         if (!s.active) {
            setSpeedBoost(player, false);
         }
      } else {
         float total = s.streak + s.neuralLoad;
         float reduced = Math.max(0.0F, total - 1.85F);
         s.streak = (int)Math.floor(reduced);
         s.neuralLoad = reduced - s.streak;
      }

      s.calmDecayTicks = 0;
      if (s.streak == 0) {
         s.defragTicks = 0;
      }

      s.overheatTicks = 0;
      setOverheatPenalty(player, false);
      if (s.davidOverload && s.streak < 3) {
         s.davidOverload = false;
         s.davidBleedTicks = 0;
         player.setAttached(ModAttachments.DAVID_OVERLOAD, false);
      }

      s.immunoblockerTicks = Math.round(1200.0F * PerkManager.immunoblockerDurationMult(player));
      player.setAttached(ModAttachments.IMMUNOBLOCKER_TICKS, s.immunoblockerTicks);
      float heal = PerkManager.immunoblockerHealAmount(player);
      if (heal > 0.0F) {
         player.heal(heal);
      }

      ServerLevel level = (ServerLevel)player.level();
      level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.MECH_INJECT, SoundSource.PLAYERS, 0.85F, 1.28F);
      level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 0.4F, 1.55F);
      level.sendParticles(IMMUNO_DUST, player.getX(), player.getY() + 1.15, player.getZ(), 18, 0.35, 0.45, 0.35, 0.04);
      if (overdose) {
         player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0, false, true));
      }

      sync(player, s);
   }

   public static void reduceCooldownPct(ServerPlayer player, float pct) {
      SandevistanManager.State s = STATES.get(player.getUUID());
      if (s != null && s.cooldown > 0 && !(pct <= 0.0F)) {
         s.cooldown = Math.max(0, Math.round(s.cooldown * (1.0F - pct)));
         sync(player, s);
      }
   }

   public static void forceActive(ServerPlayer player, int ticks) {
      SandevistanManager.State s = STATES.computeIfAbsent(player.getUUID(), id -> new SandevistanManager.State());
      s.active = true;
      s.forced = true;
      s.ticksLeft = ticks;
      setSpeedBoost(player, true);
      sync(player, s);
   }

   public static void inflictCyberpsychosis(ServerPlayer victim, int durationTicks) {
      if (victim != null && victim.isAlive() && !victim.isSpectator()) {
         SandevistanManager.State s = STATES.computeIfAbsent(victim.getUUID(), id -> new SandevistanManager.State());
         if (s.psychosisTicks > 0 && !s.inducedByHack && hasImplant(victim)) {
            // Do not downgrade a real (lethal) cyberpsychosis into a hack-induced episode.
            return;
         }
         s.active = false;
         s.forced = false;
         s.overheatTicks = 0;
         s.davidOverload = false;
         s.davidBleedTicks = 0;
         s.calmDecayTicks = 0;
         s.inducedByHack = true;
         s.psychosisTicks = Math.max(s.psychosisTicks, durationTicks);
         victim.setAttached(ModAttachments.DAVID_OVERLOAD, false);
         setSpeedBoost(victim, false);
         setOverheatPenalty(victim, false);
         if (CyberdeckServer.hasCyberdeck(victim)) {
            CyberdeckServer.drainAllRam(victim);
            CyberdeckServer.tickPsychosisGlitch(victim, s.psychosisTicks);
         } else {
            victim.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0, false, false));
         }

         sync(victim, s);
      }
   }

   public static void init() {
      PsychosisDeath.init();
      TimeDilation.init();
      ServerTickEvents.END_SERVER_TICK.register(SandevistanManager::tick);
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> STATES.remove(handler.getPlayer().getUUID()));
      ServerLivingEntityEvents.AFTER_DEATH.register((AfterDeath)(entity, source) -> {
         if (entity instanceof ServerPlayer player) {
            forceOff(player);
         }
      });
   }

   public static void onAction(ServerPlayer player, int action) {
      SandevistanManager.State s = STATES.computeIfAbsent(player.getUUID(), id -> new SandevistanManager.State());
      boolean david = hasDavidSandevistan(player);
      if (action == 0) {
         if (s.active) {
            return;
         }

         if (!hasImplant(player) || s.psychosisTicks > 0) {
            sync(player, s);
            return;
         }

         if (s.cooldown > 0) {
            sync(player, s);
            return;
         }

         s.active = true;
         float sandyTierMult = CyberwareUpgradeHelper.statMultiplier((ItemStack)player.getAttachedOrCreate(ModAttachments.IMPLANT));
         int scaledDuration = Math.max(80, Math.round(200.0F * sandyTierMult));
         s.ticksLeft = david ? 2400 : scaledDuration + PerkManager.extraSandevistanTicks(player);
         s.davidActiveTicks = 0;
         if (david && s.streak >= 3) {
            s.davidOverload = true;
            s.davidBleedTicks = 25;
            player.setAttached(ModAttachments.DAVID_OVERLOAD, true);
         }

         setSpeedBoost(player, true);
         if (!david) {
            CyberwareCapacity.onActiveAbilityUse(player, 0.25F);
         }

         sync(player, s);
      } else if (action == 1) {
         if (!s.active || s.psychosisTicks > 0 || s.forced) {
            return;
         }

         s.active = false;
         int baseCd = david ? 10 : 100;
         s.cooldown = Math.max(5, Math.round(baseCd * PerkManager.implantCooldownMult(player)));
         if (s.davidOverload) {
            s.davidOverload = false;
            s.davidBleedTicks = 0;
            player.setAttached(ModAttachments.DAVID_OVERLOAD, false);
         }

         setSpeedBoost(player, false);
         sync(player, s);
      } else if (action == 2) {
         if (s.streak <= 0 || s.defragTicks > 100 || s.active || s.psychosisTicks > 0) {
            sync(player, s);
            return;
         }

         s.streak--;
         s.defragTicks = s.streak > 0 ? 1800 : 0;
         sync(player, s);
      }
   }

   private static void setSpeedBoost(ServerPlayer player, boolean on) {
      boolean david = hasDavidSandevistan(player);
      setModifier(player.getAttribute(Attributes.MOVEMENT_SPEED), SPEED_BOOST_ID, david ? 0.65 : 0.5, on);
      setModifier(player.getAttribute(Attributes.ATTACK_SPEED), ATTACK_SPEED_BOOST_ID, david ? 1.45 : 1.0, on);
      setModifier(player.getAttribute(Attributes.BLOCK_BREAK_SPEED), MINING_BOOST_ID, 1.0, on);
   }

   private static void setOverheatPenalty(ServerPlayer player, boolean on) {
      setModifier(player.getAttribute(Attributes.MOVEMENT_SPEED), OVERHEAT_SLOW_ID, -0.35, on);
      setModifier(player.getAttribute(Attributes.ATTACK_DAMAGE), OVERHEAT_WEAK_ID, -0.5, on);
   }

   private static void setModifier(AttributeInstance attribute, ResourceLocation id, double amount, boolean on) {
      if (attribute != null) {
         attribute.removeModifier(id);
         if (on) {
            attribute.addTransientModifier(new AttributeModifier(id, amount, Operation.ADD_MULTIPLIED_TOTAL));
         }
      }
   }

   public static boolean isDamageReduced(ServerPlayer player) {
      SandevistanManager.State s = STATES.get(player.getUUID());
      return s != null && (s.active || s.psychosisTicks > 0 && !s.inducedByHack && hasImplant(player));
   }

   public static boolean isInPsychosis(ServerPlayer player) {
      SandevistanManager.State s = STATES.get(player.getUUID());
      return s != null && s.psychosisTicks > 0;
   }

   public static boolean isActive(ServerPlayer player) {
      SandevistanManager.State s = STATES.get(player.getUUID());
      return s != null && s.active;
   }

   private static boolean hasImplant(ServerPlayer player) {
      return hasAnySandevistan(player);
   }

   private static void forceOff(ServerPlayer player) {
      SandevistanManager.State s = STATES.get(player.getUUID());
      if (s != null) {
         s.active = false;
         s.forced = false;
         s.cooldown = 0;
         s.streak = 0;
         s.neuralLoad = 0.0F;
         s.defragTicks = 0;
         s.overheatTicks = 0;
         s.psychosisTicks = 0;
         s.immunoblockerTicks = 0;
         s.davidActiveTicks = 0;
         s.davidBleedTicks = 0;
         s.davidOverload = false;
         s.inducedByHack = false;
         s.calmDecayTicks = 0;
         player.setAttached(ModAttachments.IMMUNOBLOCKER_TICKS, 0);
         player.setAttached(ModAttachments.DAVID_OVERLOAD, false);
         setSpeedBoost(player, false);
         setOverheatPenalty(player, false);
         sync(player, s);
      }
   }

   private static void sync(ServerPlayer player, SandevistanManager.State s) {
      ServerPlayNetworking.send(player, new StatePayload(s.active, s.ticksLeft, s.streak, s.overheatTicks, s.psychosisTicks, s.defragTicks));
   }

   private static void tick(MinecraftServer server) {
      tickPlayers(server);
      List<ServerPlayer> active = new ArrayList<>();
      List<ServerPlayer> psychosis = new ArrayList<>();

      for (ServerPlayer player : server.getPlayerList().getPlayers()) {
         SandevistanManager.State s = STATES.get(player.getUUID());
         if (s != null) {
            boolean sandyPsychosis = s.psychosisTicks > 0 && !s.inducedByHack && hasImplant(player);
            if (s.active || sandyPsychosis) {
               // When Create: Chromeware owns the active time field, let its scheduler slow the
               // world and avoid stacking our own tick-rate dilation on top of it.
               if (!(s.active && ChromewareCompat.hasTimeField(player))) {
                  active.add(player);
               }
            }

            if (sandyPsychosis) {
               psychosis.add(player);
            }
         }
      }

      TimeDilation.tick(server, active, psychosis);
   }

   private static void tickPlayers(MinecraftServer server) {
      for (ServerPlayer player : server.getPlayerList().getPlayers()) {
         PsychosisDeath.tick(player);
         SandevistanManager.State s = STATES.get(player.getUUID());
         if (s == null && ChromewareCompat.isAvailable() && ChromewareCompat.isActive(player)) {
            s = new SandevistanManager.State();
            STATES.put(player.getUUID(), s);
         }

         if (s != null) {
            syncChromeware(player, s);
            if (s.immunoblockerTicks > 0) {
               s.immunoblockerTicks--;
               if (s.immunoblockerTicks == 0 || s.immunoblockerTicks % 10 == 0) {
                  player.setAttached(ModAttachments.IMMUNOBLOCKER_TICKS, s.immunoblockerTicks);
               }
            }

            if (s.psychosisTicks > 0) {
               tickPsychosis(player, s);
            } else if (s.active) {
               if (!s.forced && !hasImplant(player)) {
                  s.active = false;
                  s.cooldown = 100;
                  s.davidOverload = false;
                  player.setAttached(ModAttachments.DAVID_OVERLOAD, false);
                  setSpeedBoost(player, false);
                  sync(player, s);
               } else if (!s.forced && hasDavidSandevistan(player)) {
                  s.ticksLeft = 2400;
                  s.davidActiveTicks++;
                  if (s.davidActiveTicks % 20 == 0) {
                     addNeuralLoad(player, 0.065F);
                  }

                  if (s.streak >= 3) {
                     if (!s.davidOverload) {
                        s.davidOverload = true;
                        player.setAttached(ModAttachments.DAVID_OVERLOAD, true);
                     }

                     tickDavidOverloadBleed(player, s);
                  } else if (s.davidOverload) {
                     s.davidOverload = false;
                     player.setAttached(ModAttachments.DAVID_OVERLOAD, false);
                  }

                  if (s.davidActiveTicks % 40 == 0) {
                     sync(player, s);
                  }
               } else {
                  s.ticksLeft--;
                  if (s.ticksLeft <= 0 && s.forced) {
                     s.active = false;
                     s.forced = false;
                     setSpeedBoost(player, false);
                     sync(player, s);
                  } else if (s.ticksLeft <= 0) {
                     overheat(player, s);
                  } else if (s.ticksLeft % 20 == 0) {
                     sync(player, s);
                  }
               }
            } else {
               if (s.davidOverload) {
                  s.davidOverload = false;
                  s.davidBleedTicks = 0;
                  player.setAttached(ModAttachments.DAVID_OVERLOAD, false);
               }

               if (s.cooldown > 0) {
                  s.cooldown--;
               }

               boolean outOfCombat = PerkManager.isOutOfCombat(player);
               boolean fastCalm = PerkManager.has(player, PerkNode.TECH_NEURO_REGEN) || s.immunoblockerTicks > 0;
               if (outOfCombat && s.neuralLoad > 0.0F && player.tickCount % 20 == 0) {
                  s.neuralLoad = Math.max(0.0F, s.neuralLoad - (fastCalm ? 0.06F : 0.03F));
               }

               if (s.streak > 0 && s.defragTicks > 0) {
                  int step = fastCalm && outOfCombat ? 2 : 1;
                  s.defragTicks = Math.max(0, s.defragTicks - step);
                  s.calmDecayTicks = 0;
                  if (s.defragTicks == 0 || s.defragTicks % 200 == 0) {
                     sync(player, s);
                  }
               } else if (s.streak > 0 && s.defragTicks == 0 && outOfCombat) {
                  s.calmDecayTicks += fastCalm ? 2 : 1;
                  if (s.calmDecayTicks >= 900) {
                     s.calmDecayTicks = 0;
                     s.streak--;
                     s.defragTicks = s.streak > 0 ? 1800 : 0;
                     sync(player, s);
                  }
               } else {
                  s.calmDecayTicks = 0;
               }

               if (s.overheatTicks > 0) {
                  s.overheatTicks--;
                  if (s.overheatTicks == 0) {
                     setOverheatPenalty(player, false);
                     sync(player, s);
                  }
               }
            }
         }
      }
   }

   /**
    * Keeps our Sandevistan in lockstep with Create: Chromeware when it is installed. Either mod's
    * Sandevistan activates the other one, remaining time and cooldowns are mirrored, and while no
    * Chromeware Sandevistan is present this method is a no-op.
    */
   private static void syncChromeware(ServerPlayer player, SandevistanManager.State s) {
      if (!ChromewareCompat.isAvailable() || !player.isAlive()) {
         return;
      }

      boolean cwActive = ChromewareCompat.isActive(player);
      int cwRemaining = ChromewareCompat.activeTicks(player);
      int cwCooldown = ChromewareCompat.cooldown(player);

      // Our own Sandevistan ended (timer, overheat, manual stop or death): end the linked Chromeware one.
      if (s.chromewareLinked && !s.chromewareOwned && !s.active) {
         if (cwActive) {
            ChromewareCompat.stop(player);
         }

         s.chromewareLinked = false;
         if (cwCooldown > 0) {
            s.cooldown = Math.max(s.cooldown, cwCooldown);
         }

         return;
      }

      if (s.active && !s.forced) {
         if (!s.chromewareLinked) {
            s.chromewareLinked = ChromewareCompat.startIfPossible(player);
         } else if (!cwActive) {
            // Chromeware ended naturally or was toggled off: stop ours with a matching cooldown.
            s.active = false;
            s.chromewareLinked = false;
            s.davidOverload = false;
            s.davidBleedTicks = 0;
            player.setAttached(ModAttachments.DAVID_OVERLOAD, false);
            int baseCd = hasDavidSandevistan(player) ? 10 : 100;
            s.cooldown = Math.max(Math.max(5, Math.round(baseCd * PerkManager.implantCooldownMult(player))), cwCooldown);
            setSpeedBoost(player, false);
            sync(player, s);
         } else {
            s.ticksLeft = Math.max(1, cwRemaining);
         }

         return;
      }

      if (s.forced && !s.chromewareOwned) {
         return;
      }

      if (cwActive) {
         if (!s.chromewareOwned) {
            if (s.psychosisTicks <= 0 && hasImplant(player) && s.cooldown <= 0) {
               // We already have our Sandevistan equipped: start its real state without calling our cooldown logic.
               s.active = true;
               s.chromewareLinked = true;
               s.chromewareOwned = false;
               s.ticksLeft = Math.max(1, cwRemaining);
               s.davidActiveTicks = 0;
               setSpeedBoost(player, true);
               sync(player, s);
            } else if (s.psychosisTicks <= 0) {
               // Only Chromeware's Sandevistan is installed: mirror it as a forced boost so our HUD,
               // attributes and the rest of our cyberware react to it too.
               s.active = true;
               s.forced = true;
               s.chromewareLinked = true;
               s.chromewareOwned = true;
               s.ticksLeft = Math.max(1, cwRemaining);
               setSpeedBoost(player, true);
               sync(player, s);
            }
         } else {
            if (!s.active) {
               s.active = true;
               s.forced = true;
               setSpeedBoost(player, true);
               sync(player, s);
            }

            s.ticksLeft = Math.max(1, cwRemaining);
         }
      } else if (s.chromewareOwned) {
         s.active = false;
         s.forced = false;
         s.chromewareOwned = false;
         s.chromewareLinked = false;
         s.ticksLeft = 0;
         if (cwCooldown > 0) {
            s.cooldown = Math.max(s.cooldown, cwCooldown);
         }

         setSpeedBoost(player, false);
         sync(player, s);
      }
   }

   private static void tickDavidOverloadBleed(ServerPlayer player, SandevistanManager.State s) {
      ServerLevel level = (ServerLevel)player.level();
      if (s.davidActiveTicks % 5 == 0) {
         Vec3 face = player.getEyePosition().add(player.getLookAngle().scale(0.28)).add(0.0, -0.14, 0.0);
         level.sendParticles(BLOOD_DUST, face.x, face.y, face.z, 3, 0.12, 0.1, 0.12, 0.01);
      }

      if (--s.davidBleedTicks <= 0) {
         s.davidBleedTicks = 40;
         float dmg = 1.5F + (player.getRandom().nextBoolean() ? 0.5F : -0.5F);
         player.hurt(player.damageSources().wither(), dmg);
         Vec3 face = player.getEyePosition().add(player.getLookAngle().scale(0.25)).add(0.0, -0.12, 0.0);
         level.sendParticles(BLOOD_DUST, face.x, face.y, face.z, 12, 0.18, 0.15, 0.18, 0.03);
         level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, player.getX(), player.getY() + 1.4, player.getZ(), 2, 0.2, 0.1, 0.2, 0.05);
         level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.PSYCHOSIS_DISTORTION, SoundSource.PLAYERS, 0.35F, 1.15F);
      }
   }

   private static void startPsychosis(ServerPlayer player, SandevistanManager.State s) {
      s.streak = 0;
      s.neuralLoad = 0.0F;
      s.defragTicks = 0;
      s.psychosisTicks = hasImplant(player) ? PSYCHOSIS_TICKS : 300;
      s.cooldown = 0;
      s.overheatTicks = 0;
      s.davidOverload = false;
      s.inducedByHack = false;
      s.calmDecayTicks = 0;
      player.setAttached(ModAttachments.DAVID_OVERLOAD, false);
      setOverheatPenalty(player, false);
      if (hasImplant(player)) {
         // Real cyberpsychosis runs the Sandevistan overclocked for the whole episode.
         s.active = true;
         s.forced = true;
         s.ticksLeft = Math.max(s.ticksLeft, PSYCHOSIS_TICKS);
         setSpeedBoost(player, true);
      } else {
         s.active = false;
         s.forced = false;
         setSpeedBoost(player, false);
         if (CyberdeckServer.hasCyberdeck(player)) {
            CyberdeckServer.drainAllRam(player);
            CyberdeckServer.tickPsychosisGlitch(player, s.psychosisTicks);
            if (CyberdeckServer.hasCapri(player)) {
               CyberdeckServer.sendCapriVoice(player, CapriCue.GLITCH, true);
            }
         } else {
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0, false, false));
         }
      }

      sync(player, s);
   }

   private static void tickPsychosis(ServerPlayer player, SandevistanManager.State s) {
      boolean real = !s.inducedByHack && hasImplant(player);
      int total = real ? PSYCHOSIS_TICKS : (s.inducedByHack ? 240 : 300);
      int age = Math.max(0, total - s.psychosisTicks);
      boolean changed = false;

      if (real) {
         if (!s.active) {
            s.active = true;
            changed = true;
         }
         if (!s.forced) {
            s.forced = true;
            changed = true;
         }
         if (s.cooldown != 0) {
            s.cooldown = 0;
            changed = true;
         }
         if (s.overheatTicks != 0) {
            s.overheatTicks = 0;
            setOverheatPenalty(player, false);
            changed = true;
         }
         int wantTicks = Math.max(20, s.psychosisTicks + 20);
         if (s.ticksLeft < wantTicks) {
            s.ticksLeft = wantTicks;
            changed = true;
         }
      } else {
         boolean hasDeck = CyberdeckServer.hasCyberdeck(player);
         setSpeedBoost(player, false);
         if (hasDeck) {
            CyberdeckServer.tickPsychosisGlitch(player, s.psychosisTicks);
         } else {
            tickGeneralPsychosisSymptoms(player, age);
         }
      }

      s.psychosisTicks--;
      if (s.psychosisTicks <= 0) {
         if (real) {
            // Full cyberpsychosis ends with a collapse and death instead of surviving on overheat.
            s.active = false;
            s.forced = false;
            s.ticksLeft = 0;
            s.cooldown = 0;
            s.overheatTicks = 0;
            setSpeedBoost(player, false);
            setOverheatPenalty(player, false);
            PsychosisDeath.start(player);
            sync(player, s);
         } else {
            setSpeedBoost(player, false);
            s.inducedByHack = false;
            s.overheatTicks = 0;
            s.cooldown = Math.min(s.cooldown, 40);
            setOverheatPenalty(player, false);
            sync(player, s);
         }
      } else if (s.psychosisTicks % 20 == 0 || changed) {
         sync(player, s);
      }
   }

   private static void tickGeneralPsychosisSymptoms(ServerPlayer player, int age) {
      if (age % 35 == 0) {
         player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0, false, false));
      }

      if (age % 65 == 20) {
         player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 24, 0, false, false));
      }

      if (age % 40 == 15) {
         if (!((ItemStack)player.getAttachedOrCreate(ModAttachments.ARMS_IMPLANT)).isEmpty()) {
            player.swing(InteractionHand.MAIN_HAND, true);
         }

         if (!((ItemStack)player.getAttachedOrCreate(ModAttachments.LEGS_IMPLANT)).isEmpty() && player.onGround()) {
            Vec3 look = player.getLookAngle();
            player.setDeltaMovement(player.getDeltaMovement().add(look.x * 0.45, 0.18, look.z * 0.45));
            player.hurtMarked = true;
         }
      }
   }

   private static void overheat(ServerPlayer player, SandevistanManager.State s) {
      if (s.streak + 1 >= 3) {
         startPsychosis(player, s);
      } else {
         s.active = false;
         s.streak++;
         s.defragTicks = 1800;
         s.cooldown = 200;
         s.overheatTicks = 200;
         setSpeedBoost(player, false);
         setOverheatPenalty(player, true);
         sync(player, s);
      }
   }

   private static class State {
      boolean active;
      int ticksLeft;
      int cooldown;
      int streak;
      int overheatTicks;
      int psychosisTicks;
      int defragTicks;
      boolean forced;
      float neuralLoad;
      int immunoblockerTicks;
      int davidActiveTicks;
      int davidBleedTicks;
      boolean davidOverload;
      boolean inducedByHack;
      int calmDecayTicks;
      boolean chromewareLinked;
      boolean chromewareOwned;
   }
}
