package com.smi7i.sandevistan;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.RepeaterBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ComparatorMode;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class CapriRedstoneServer {
   public static final double REMOTE_HACK_RANGE = 22.0;
   private static final int BLACKWALL_OVERLOAD_RADIUS = 9;
   private static final int MAX_CHAIN_BLOCKS = 28;
   private static final List<CapriRedstoneServer.OverloadedBlock> OVERLOADED = new ArrayList<>();

   private CapriRedstoneServer() {
   }

   public static void init() {
      ServerTickEvents.END_SERVER_TICK.register(CapriRedstoneServer::tick);
   }

   public static boolean isHackableMechanism(Block block) {
      return block instanceof LeverBlock
         || block instanceof ButtonBlock
         || block instanceof DoorBlock
         || block instanceof TrapDoorBlock
         || block instanceof FenceGateBlock
         || block instanceof DispenserBlock
         || block instanceof PistonBaseBlock
         || block instanceof RepeaterBlock
         || block instanceof ComparatorBlock
         || block instanceof RedstoneLampBlock
         || block == Blocks.TNT
         || block == Blocks.SPAWNER
         || block == Blocks.TRIAL_SPAWNER;
   }

   public static void handleRemoteHack(ServerPlayer player, CapriRedstoneHackPayload payload) {
      if (player != null && CyberdeckServer.hasCapri(player) && player.isAlive() && !player.isSpectator()) {
         ServerLevel level = (ServerLevel)player.level();
         BlockPos pos = payload.pos();
         if (level.isLoaded(pos)) {
            if (!(player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 484.0)) {
               BlockState state = level.getBlockState(pos);
               if (isHackableMechanism(state.getBlock())) {
                  boolean overload = payload.mode() == 1;
                  float ramCost = overload ? 2.0F : 1.0F;
                  if (!CyberdeckServer.tryConsumeRam(player, ramCost)) {
                     level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.QUICKHACK_FAIL, SoundSource.PLAYERS, 0.65F, 0.85F);
                  } else {
                     boolean acted = applyMechanismHack(player, level, pos, state, overload);
                     if (acted) {
                        if (PerkManager.hasProtocolHacker(player)) {
                           CyberdeckServer.restoreRam(player, 3.0F);
                        }

                        Vec3 eye = player.getEyePosition().add(0.0, -0.15, 0.0);
                        double tx = pos.getX() + 0.5;
                        double ty = pos.getY() + 0.5;
                        double tz = pos.getZ() + 0.5;
                        int fxColor = overload ? 16718908 : 2943221;
                        int fxKind = overload ? 4 : 0;
                        CyberdeckServer.broadcastFx(level, new QuickhackFxPayload(fxKind, fxColor, eye.x, eye.y, eye.z, tx, ty, tz, overload ? 1.15F : 0.8F));
                        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, tx, ty, tz, overload ? 22 : 12, 0.35, 0.35, 0.35, 0.14);
                        if (overload) {
                           level.sendParticles(ParticleTypes.SMOKE, tx, ty + 0.2, tz, 12, 0.3, 0.3, 0.3, 0.04);
                        }

                        level.playSound(
                           null, tx, ty, tz, overload ? ModSounds.BOOM_ZAP : ModSounds.QUICKHACK_COMPLETE, SoundSource.BLOCKS, 0.72F, overload ? 0.95F : 1.35F
                        );
                     }
                  }
               }
            }
         }
      }
   }

   public static int triggerBlackwallOverload(ServerPlayer caster, ServerLevel level, Vec3 center) {
      int cx = (int)Math.floor(center.x);
      int cy = (int)Math.floor(center.y);
      int cz = (int)Math.floor(center.z);
      int r = 9;
      int rSq = r * r;
      List<BlockPos> targets = new ArrayList<>();
      MutableBlockPos cursor = new MutableBlockPos();

      for (int dx = -r; dx <= r; dx++) {
         for (int dy = -4; dy <= 5; dy++) {
            int y = cy + dy;
            if (y >= level.getMinBuildHeight() && y < level.getMaxBuildHeight()) {
               for (int dz = -r; dz <= r; dz++) {
                  if (dx * dx + dy * dy + dz * dz <= rSq) {
                     cursor.set(cx + dx, y, cz + dz);
                     if (level.isLoaded(cursor)) {
                        Block b = level.getBlockState(cursor).getBlock();
                        if (isHackableMechanism(b)) {
                           targets.add(cursor.immutable());
                           if (targets.size() >= 28) {
                              break;
                           }
                        }
                     }
                  }
               }

               if (targets.size() >= 28) {
                  break;
               }
            }
         }

         if (targets.size() >= 28) {
            break;
         }
      }

      int overloadedCount = 0;

      for (BlockPos pos : targets) {
         BlockState st = level.getBlockState(pos);
         if (applyMechanismHack(caster, level, pos, st, true)) {
            overloadedCount++;
            double bx = pos.getX() + 0.5;
            double by = pos.getY() + 0.5;
            double bz = pos.getZ() + 0.5;
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, bx, by, bz, 12, 0.35, 0.35, 0.35, 0.14);
            level.sendParticles(ParticleTypes.SMOKE, bx, by + 0.15, bz, 8, 0.25, 0.25, 0.25, 0.03);
            if (overloadedCount <= 10) {
               CyberdeckServer.broadcastFx(level, new QuickhackFxPayload(4, 16718908, center.x, center.y, center.z, bx, by, bz, 0.95F));
            }
         }
      }

      AABB box = new AABB(center.x - r, center.y - 4.0, center.z - r, center.x + r, center.y + 5.0, center.z + r);

      for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, ex -> ex != caster && ex.isAlive() && !ex.isSpectator() && !caster.isAlliedTo(ex))) {
         if (!(e.distanceToSqr(center) > rSq)) {
            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0, false, true));
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 1, false, true));
            if (e instanceof Mob mob) {
               mob.setTarget(null);
               mob.getNavigation().stop();
            }

            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY() + e.getBbHeight() * 0.7, e.getZ(), 8, 0.3, 0.3, 0.3, 0.1);
         }
      }

      return overloadedCount;
   }

   private static boolean applyMechanismHack(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state, boolean overload) {
      Block block = state.getBlock();
      if (block == Blocks.TNT) {
         net.minecraft.world.entity.item.PrimedTnt tnt = new net.minecraft.world.entity.item.PrimedTnt(
            level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, null
         );
         level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
         level.addFreshEntity(tnt);
         return true;
      } else {
         if (block == Blocks.SPAWNER || block == Blocks.TRIAL_SPAWNER) {
            registerOverload(level, pos, true, 200);
            level.playSound(
               null,
               pos.getX() + 0.5,
               pos.getY() + 0.5,
               pos.getZ() + 0.5,
               (SoundEvent)SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(),
               SoundSource.BLOCKS,
               0.75F,
               0.65F
            );
            return true;
         }

         if (block instanceof LeverBlock lever) {
            lever.pull(state, level, pos, player);
            if (overload) {
               registerOverload(level, pos, false, 120);
            }

            return true;
         } else if (block instanceof ButtonBlock button) {
            button.press(state, level, pos, player);
            return true;
         } else if (block instanceof DoorBlock door) {
            door.setOpen(player, level, state, pos, !door.isOpen(state));
            if (overload) {
               registerOverload(level, pos, false, 120);
            }

            return true;
         } else if (block instanceof TrapDoorBlock) {
            boolean nextOpen = !(Boolean)state.getValue(TrapDoorBlock.OPEN);
            level.setBlock(pos, (BlockState)state.setValue(TrapDoorBlock.OPEN, nextOpen), 3);
            level.playSound(null, pos, nextOpen ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.7F, 1.1F);
            if (overload) {
               registerOverload(level, pos, false, 120);
            }

            return true;
         } else {
            if (block instanceof FenceGateBlock) {
               boolean nextOpen = !(Boolean)state.getValue(FenceGateBlock.OPEN);
               level.setBlock(pos, (BlockState)state.setValue(FenceGateBlock.OPEN, nextOpen), 3);
               level.playSound(null, pos, nextOpen ? SoundEvents.FENCE_GATE_OPEN : SoundEvents.FENCE_GATE_CLOSE, SoundSource.BLOCKS, 0.7F, 1.1F);
               return true;
            }

            if (block instanceof DispenserBlock) {
               state.tick(level, pos, level.getRandom());
               if (overload) {
                  registerOverload(level, pos, false, 80);
               }

               return true;
            } else if (block instanceof PistonBaseBlock) {
               Direction facing = (Direction)state.getValue(PistonBaseBlock.FACING);
               boolean extended = (Boolean)state.getValue(PistonBaseBlock.EXTENDED);
               level.blockEvent(pos, block, extended ? 1 : 0, facing.get3DDataValue());
               if (overload) {
                  registerOverload(level, pos, false, 100);
               }

               return true;
            } else if (block instanceof RepeaterBlock) {
               if (overload) {
                  int randomDelay = 1 + level.getRandom().nextInt(4);
                  BlockState glitched = (BlockState)((BlockState)((BlockState)state.setValue(RepeaterBlock.LOCKED, true))
                        .setValue(RepeaterBlock.DELAY, randomDelay))
                     .setValue(DiodeBlock.POWERED, !(Boolean)state.getValue(DiodeBlock.POWERED));
                  level.setBlock(pos, glitched, 3);
                  level.updateNeighborsAt(pos, block);
                  registerOverload(level, pos, false, 120);
               } else {
                  int nextDelay = (Integer)state.getValue(RepeaterBlock.DELAY) % 4 + 1;
                  level.setBlock(pos, (BlockState)state.setValue(RepeaterBlock.DELAY, nextDelay), 3);
                  level.updateNeighborsAt(pos, block);
               }

               return true;
            } else if (block instanceof ComparatorBlock) {
               ComparatorMode next = state.getValue(ComparatorBlock.MODE) == ComparatorMode.COMPARE ? ComparatorMode.SUBTRACT : ComparatorMode.COMPARE;
               level.setBlock(pos, (BlockState)state.setValue(ComparatorBlock.MODE, next), 3);
               level.updateNeighborsAt(pos, block);
               if (overload) {
                  registerOverload(level, pos, false, 100);
               }

               return true;
            } else if (block instanceof RedstoneLampBlock) {
               level.setBlock(pos, (BlockState)state.cycle(RedstoneLampBlock.LIT), 3);
               if (overload) {
                  registerOverload(level, pos, false, 100);
               }

               return true;
            } else {
               return false;
            }
         }
      }
   }

   private static void registerOverload(ServerLevel level, BlockPos pos, boolean isSpawner, int ticks) {
      OVERLOADED.removeIf(o -> o.level == level && o.pos.equals(pos));
      OVERLOADED.add(new CapriRedstoneServer.OverloadedBlock(level, pos, isSpawner, ticks));
   }

   private static void tick(MinecraftServer server) {
      if (!OVERLOADED.isEmpty()) {
         Iterator<CapriRedstoneServer.OverloadedBlock> it = OVERLOADED.iterator();

         while (it.hasNext()) {
            CapriRedstoneServer.OverloadedBlock ov = it.next();
            ov.ticksLeft--;
            if (!ov.level.isLoaded(ov.pos)) {
               it.remove();
            } else {
               BlockState st = ov.level.getBlockState(ov.pos);
               double bx = ov.pos.getX() + 0.5;
               double by = ov.pos.getY() + 0.5;
               double bz = ov.pos.getZ() + 0.5;
               if (ov.ticksLeft % 10 == 0) {
                  ov.level.sendParticles(ParticleTypes.ELECTRIC_SPARK, bx, by + 0.25, bz, 4, 0.28, 0.25, 0.28, 0.08);
                  if (ov.isSpawner) {
                     ov.level.sendParticles(ParticleTypes.SMOKE, bx, by + 0.45, bz, 5, 0.35, 0.3, 0.35, 0.02);
                     AABB zone = new AABB(ov.pos).inflate(4.5);

                     for (Mob mob : ov.level.getEntitiesOfClass(Mob.class, zone, LivingEntity::isAlive)) {
                        mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 35, 3, false, true));
                        mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 1, false, true));
                        mob.setTarget(null);
                     }
                  } else if (st.getBlock() instanceof RepeaterBlock && ov.ticksLeft % 20 == 0) {
                     ov.level.setBlock(ov.pos, (BlockState)st.cycle(DiodeBlock.POWERED), 3);
                     ov.level.updateNeighborsAt(ov.pos, st.getBlock());
                  } else if (st.getBlock() instanceof RedstoneLampBlock && ov.ticksLeft % 20 == 0) {
                     ov.level.setBlock(ov.pos, (BlockState)st.cycle(RedstoneLampBlock.LIT), 3);
                  }
               }

               if (ov.ticksLeft <= 0) {
                  if (st.getBlock() instanceof RepeaterBlock && (Boolean)st.getValue(RepeaterBlock.LOCKED)) {
                     ov.level.setBlock(ov.pos, (BlockState)st.setValue(RepeaterBlock.LOCKED, false), 3);
                     ov.level.updateNeighborsAt(ov.pos, st.getBlock());
                  }

                  it.remove();
               }
            }
         }
      }
   }

   private static final class OverloadedBlock {
      final ServerLevel level;
      final BlockPos pos;
      final boolean isSpawner;
      int ticksLeft;

      OverloadedBlock(ServerLevel level, BlockPos pos, boolean isSpawner, int ticksLeft) {
         this.level = level;
         this.pos = pos.immutable();
         this.isSpawner = isSpawner;
         this.ticksLeft = ticksLeft;
      }
   }
}
