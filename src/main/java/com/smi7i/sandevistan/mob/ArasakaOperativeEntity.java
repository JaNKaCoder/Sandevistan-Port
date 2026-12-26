package com.smi7i.sandevistan.mob;

import net.minecraft.nbt.CompoundTag;
import com.smi7i.sandevistan.CyberdeckServer;
import com.smi7i.sandevistan.ModItems;
import com.smi7i.sandevistan.ModSounds;
import com.smi7i.sandevistan.PlsProjectileEntity;
import com.smi7i.sandevistan.PlsServer;
import com.smi7i.sandevistan.PlsVariant;
import com.smi7i.sandevistan.QuickhackFxPayload;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class ArasakaOperativeEntity extends Monster implements CyberLoadoutCarrier {
   public static final int VARIANT_COUNT = 3;
   private static final int CHARGE_MAX = 16;
   private static final int PULSE_MAX = 8;
   private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(ArasakaOperativeEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> DATA_ARM_IMPLANT = SynchedEntityData.defineId(ArasakaOperativeEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> DATA_ARM_ELEMENT = SynchedEntityData.defineId(ArasakaOperativeEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Boolean> DATA_ARM_DEPLOYED = SynchedEntityData.defineId(ArasakaOperativeEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Integer> DATA_ARM_CHARGE = SynchedEntityData.defineId(ArasakaOperativeEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> DATA_ARM_PULSE = SynchedEntityData.defineId(ArasakaOperativeEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> DATA_KERENZIKOV_TICKS = SynchedEntityData.defineId(ArasakaOperativeEntity.class, EntityDataSerializers.INT);
   private int dodgeCooldown = 0;
   private int quickhackCooldown = 70;

   public ArasakaOperativeEntity(EntityType<? extends ArasakaOperativeEntity> type, Level level) {
      super(type, level);
      this.xpReward = 14;
   }

   public static Builder createAttributes() {
      return Monster.createMonsterAttributes()
         .add(Attributes.MAX_HEALTH, 45.0)
         .add(Attributes.ARMOR, 10.0)
         .add(Attributes.MOVEMENT_SPEED, 0.3)
         .add(Attributes.ATTACK_DAMAGE, 7.5)
         .add(Attributes.KNOCKBACK_RESISTANCE, 0.25)
         .add(Attributes.FOLLOW_RANGE, 32.0);
   }

   public static boolean checkArasakaSpawnRules(
      EntityType<ArasakaOperativeEntity> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random
   ) {
      return Monster.checkMonsterSpawnRules(type, level, reason, pos, random) && random.nextFloat() < 0.45F;
   }

   protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
      super.defineSynchedData(builder);
      builder.define(DATA_VARIANT, 0);
      builder.define(DATA_ARM_IMPLANT, MobArmImplant.PLS.ordinal());
      builder.define(DATA_ARM_ELEMENT, 2);
      builder.define(DATA_ARM_DEPLOYED, false);
      builder.define(DATA_ARM_CHARGE, 0);
      builder.define(DATA_ARM_PULSE, 0);
      builder.define(DATA_KERENZIKOV_TICKS, 0);
   }

   public int getVariant() {
      return Math.floorMod((Integer)this.entityData.get(DATA_VARIANT), 3);
   }

   public void setVariant(int variant) {
      this.entityData.set(DATA_VARIANT, Math.floorMod(variant, 3));
   }

   @Override
   public MobArmImplant getArmImplant() {
      return MobArmImplant.byOrdinal((Integer)this.entityData.get(DATA_ARM_IMPLANT));
   }

   public void setArmImplant(MobArmImplant implant) {
      this.entityData.set(DATA_ARM_IMPLANT, implant.ordinal());
   }

   @Override
   public int getArmElement() {
      return Math.max(0, Math.min(2, (Integer)this.entityData.get(DATA_ARM_ELEMENT)));
   }

   public void setArmElement(int element) {
      this.entityData.set(DATA_ARM_ELEMENT, Math.max(0, Math.min(2, element)));
   }

   @Override
   public boolean isArmDeployed() {
      return (Boolean)this.entityData.get(DATA_ARM_DEPLOYED);
   }

   public void setArmDeployed(boolean deployed) {
      this.entityData.set(DATA_ARM_DEPLOYED, deployed);
   }

   @Override
   public float getArmChargeProgress() {
      return Mth.clamp(((Integer)this.entityData.get(DATA_ARM_CHARGE)).intValue() / 16.0F, 0.0F, 1.0F);
   }

   public int getArmChargeTicks() {
      return (Integer)this.entityData.get(DATA_ARM_CHARGE);
   }

   public void setArmChargeTicks(int ticks) {
      this.entityData.set(DATA_ARM_CHARGE, ticks);
   }

   @Override
   public float getArmActionPulse() {
      return Mth.clamp(((Integer)this.entityData.get(DATA_ARM_PULSE)).intValue() / 8.0F, 0.0F, 1.0F);
   }

   public void triggerArmPulse() {
      this.entityData.set(DATA_ARM_PULSE, 8);
   }

   public boolean isKerenzikovDodging() {
      return (Integer)this.entityData.get(DATA_KERENZIKOV_TICKS) > 0;
   }

   @Override
   public MobArmImplant.BackImplant getBackImplant() {
      return this.getVariant() == 2 ? MobArmImplant.BackImplant.SANDEVISTAN : MobArmImplant.BackImplant.NONE;
   }

   @Override
   public boolean isBackImplantActive() {
      return this.getVariant() == 2 && this.isKerenzikovDodging();
   }

   protected void registerGoals() {
      this.goalSelector.addGoal(0, new FloatGoal(this));
      this.goalSelector.addGoal(2, new ArasakaOperativeEntity.ArasakaCyberwareCombatGoal(this));
      this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.88));
      this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
      this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
      this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class[0]).setAlertOthers(new Class[]{ArasakaOperativeEntity.class}));
      this.targetSelector.addGoal(2, new NearestAttackableTargetGoal(this, Player.class, true));
   }

   @Nullable
   public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData spawnData) {
      SpawnGroupData data = super.finalizeSpawn(level, difficulty, reason, spawnData);
      RandomSource rand = level.getRandom();
      int v = rand.nextInt(3);
      this.setVariant(v);
      switch (v) {
         case 0:
            if (rand.nextFloat() < 0.6F) {
               this.setArmImplant(MobArmImplant.MONOWIRE);
               this.setArmElement(rand.nextFloat() < 0.65F ? 2 : 0);
            } else {
               this.setArmImplant(MobArmImplant.PLS);
               this.setArmElement(2);
            }
            break;
         case 1:
            if (rand.nextFloat() < 0.6F) {
               this.setArmImplant(MobArmImplant.PLS);
               this.setArmElement(2);
            } else {
               this.setArmImplant(MobArmImplant.GORILLA);
               this.setArmElement(rand.nextBoolean() ? 2 : 1);
            }
            break;
         default:
            if (rand.nextFloat() < 0.55F) {
               this.setArmImplant(MobArmImplant.MANTIS);
               this.setArmElement(rand.nextFloat() < 0.65F ? 2 : 0);
            } else {
               this.setArmImplant(MobArmImplant.PLS);
               this.setArmElement(2);
            }
      }

      return data;
   }

   public boolean doHurtTarget(Entity target) {
      ServerLevel level = (ServerLevel)this.level();
      boolean hit = super.doHurtTarget(target);
      if (hit && target instanceof LivingEntity living) {
         this.triggerArmPulse();
         int elem = this.getArmElement();
         if (elem == 2) {
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 35, 1, false, true));
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, living.getX(), living.getY() + 1.0, living.getZ(), 8, 0.25, 0.25, 0.25, 0.08);
         } else if (elem == 1) {
            living.igniteForSeconds(3.5F);
         } else {
            PlsServer.applyBleeding(level, living, null, 60);
         }

         switch (this.getArmImplant()) {
            case MANTIS:
               level.playSound(null, living.getX(), living.getY(), living.getZ(), ModSounds.MANTIS_HIT, SoundSource.HOSTILE, 0.72F, 1.1F);
               break;
            case GORILLA:
               level.playSound(null, living.getX(), living.getY(), living.getZ(), ModSounds.GORILLA_PUNCH, SoundSource.HOSTILE, 0.8F, 1.05F);
               break;
            case MONOWIRE:
               level.playSound(null, living.getX(), living.getY(), living.getZ(), ModSounds.MONOWIRE_WHIP, SoundSource.HOSTILE, 0.72F, 1.2F);
               break;
            case PLS:
               level.playSound(null, living.getX(), living.getY(), living.getZ(), ModSounds.BOOM_ZAP, SoundSource.HOSTILE, 0.45F, 1.65F);
         }
      }

      return hit;
   }

   protected void customServerAiStep() {
      ServerLevel level = (ServerLevel)this.level();
      super.customServerAiStep();
      if (this.dodgeCooldown > 0) {
         this.dodgeCooldown--;
      }

      if (this.quickhackCooldown > 0) {
         this.quickhackCooldown--;
      }

      int pulse = (Integer)this.entityData.get(DATA_ARM_PULSE);
      if (pulse > 0) {
         this.entityData.set(DATA_ARM_PULSE, pulse - 1);
      }

      int ker = (Integer)this.entityData.get(DATA_KERENZIKOV_TICKS);
      if (ker > 0) {
         this.entityData.set(DATA_KERENZIKOV_TICKS, ker - 1);
      }

      if (this.getVariant() == 0
         && this.quickhackCooldown <= 0
         && this.getTarget() instanceof LivingEntity target
         && target.isAlive()
         && this.hasLineOfSight(target)) {
         double distSqr = this.distanceToSqr(target);
         if (distSqr >= 30.0 && distSqr <= 324.0) {
            this.uploadNetrunnerQuickhack(level, target);
            this.quickhackCooldown = 140 + this.random.nextInt(40);
         }
      }

      if (this.dodgeCooldown <= 0
         && this.onGround()
         && this.getTarget() instanceof Player player
         && player.isAlive()
         && this.distanceToSqr(player) <= 256.0
         && this.hasLineOfSight(player)) {
         Vec3 playerLook = player.getLookAngle().normalize();
         Vec3 toSelf = this.position().add(0.0, 1.0, 0.0).subtract(player.getEyePosition()).normalize();
         if (playerLook.dot(toSelf) > 0.955 && this.random.nextFloat() < 0.14F) {
            this.triggerKerenzikovDodge(level, player);
         }
      }
   }

   private void uploadNetrunnerQuickhack(ServerLevel level, LivingEntity target) {
      boolean shortCircuit = this.random.nextBoolean();
      int color = shortCircuit ? 2943221 : 16734751;
      CyberdeckServer.broadcastFx(
         level,
         new QuickhackFxPayload(
            0, color, this.getX(), this.getEyeY() - 0.1, this.getZ(), target.getX(), target.getY() + target.getBbHeight() * 0.55, target.getZ(), 1.0F
         )
      );
      level.playSound(null, this.getX(), this.getY(), this.getZ(), ModSounds.QUICKHACK_UPLOAD, SoundSource.HOSTILE, 0.65F, 1.15F);
      level.playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.QUICKHACK_COMPLETE, SoundSource.HOSTILE, 0.7F, shortCircuit ? 1.3F : 0.95F);
      if (shortCircuit) {
         target.hurt(level.damageSources().magic(), 5.5F);
         target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1, false, true));
         level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + 1.0, target.getZ(), 14, 0.35, 0.45, 0.35, 0.12);
      } else {
         target.igniteForSeconds(4.5F);
         target.hurt(level.damageSources().inFire(), 4.0F);
         target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0, false, true));
         level.sendParticles(ParticleTypes.FLAME, target.getX(), target.getY() + 1.0, target.getZ(), 14, 0.35, 0.45, 0.35, 0.06);
      }
   }

   public boolean hurt(DamageSource source, float amount) {
      // ClientboundDamageEventPacket also invokes hurt() on the client, where the level is a
      // ClientLevel. Keep client-side handling vanilla and run the cyberware logic only on the server.
      if (!(this.level() instanceof ServerLevel level)) {
         return super.hurt(source, amount);
      }

      if (this.getVariant() != 0 && source.getDirectEntity() instanceof Projectile proj) {
         float deflectChance = this.isKerenzikovDodging() ? 0.85F : (this.getVariant() == 2 ? 0.22F : 0.18F);
         if (this.random.nextFloat() < deflectChance) {
            Vec3 vel = proj.getDeltaMovement();
            proj.setDeltaMovement(vel.scale(-0.65).add(0.0, 0.25, 0.0));
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.35F, 1.95F);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 1.1, this.getZ(), 12, 0.3, 0.4, 0.3, 0.14);
            return false;
         }
      }

      boolean hurt = super.hurt(source, amount);
      if (hurt && this.isAlive() && this.dodgeCooldown <= 0 && this.onGround()) {
         Entity attacker = source.getEntity();
         if (attacker != null && attacker != this) {
            this.triggerKerenzikovDodge(level, attacker);
         }
      }

      return hurt;
   }

   private void triggerKerenzikovDodge(ServerLevel level, Entity threat) {
      Vec3 toThreat = threat.position().subtract(this.position());
      Vec3 side = new Vec3(-toThreat.z, 0.0, toThreat.x);
      if (!(side.lengthSqr() < 1.0E-4)) {
         side = side.normalize().scale(this.random.nextBoolean() ? 0.9 : -0.9);
         this.setDeltaMovement(side.x, 0.24, side.z);
         this.hurtMarked = true;
         this.dodgeCooldown = 65;
         this.entityData.set(DATA_KERENZIKOV_TICKS, 10);
         level.playSound(null, this.getX(), this.getY(), this.getZ(), ModSounds.MECH_DASH, SoundSource.HOSTILE, 0.45F, 1.65F);
         level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 0.9, this.getZ(), 10, 0.25, 0.35, 0.25, 0.08);
      }
   }

   void fireEmpPls(ServerLevel level, LivingEntity target) {
      PlsProjectileEntity empRocket = new PlsProjectileEntity(level, this, PlsVariant.ELECTRIC, false, false);
      Vec3 origin = new Vec3(this.getX(), this.getEyeY() - 0.14, this.getZ());
      Vec3 dir = target.position().add(0.0, target.getBbHeight() * 0.48, 0.0).subtract(origin);
      Vec3 norm = dir.lengthSqr() > 1.0E-4 ? dir.normalize() : this.getLookAngle();
      Vec3 spawn = origin.add(norm.scale(0.68));
      empRocket.setPos(spawn.x, spawn.y, spawn.z);
      empRocket.shoot(dir.x, dir.y + Math.sqrt(dir.x * dir.x + dir.z * dir.z) * 0.05, dir.z, 1.95F, 1.8F);
      level.addFreshEntity(empRocket);
      this.triggerArmPulse();
      level.playSound(null, spawn.x, spawn.y, spawn.z, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.HOSTILE, 0.85F, 1.25F);
      level.playSound(null, spawn.x, spawn.y, spawn.z, ModSounds.BOOM_ZAP, SoundSource.HOSTILE, 0.55F, 1.55F);
      level.sendParticles(ParticleTypes.ELECTRIC_SPARK, spawn.x, spawn.y, spawn.z, 12, 0.15, 0.15, 0.15, 0.1);
      level.sendParticles(ParticleTypes.SMOKE, spawn.x, spawn.y, spawn.z, 6, 0.12, 0.12, 0.12, 0.03);
   }

   void performMantisLunge(ServerLevel level, LivingEntity target) {
      Vec3 toTarget = target.position().subtract(this.position());
      Vec3 horiz = new Vec3(toTarget.x, 0.0, toTarget.z);
      if (horiz.lengthSqr() > 1.0E-4) {
         horiz = horiz.normalize();
      }

      this.setDeltaMovement(horiz.x * 1.35, 0.26, horiz.z * 1.35);
      this.hurtMarked = true;
      this.entityData.set(DATA_KERENZIKOV_TICKS, 10);
      this.swing(InteractionHand.MAIN_HAND);
      this.triggerArmPulse();
      level.playSound(null, this.getX(), this.getY(), this.getZ(), ModSounds.MANTIS_SWING, SoundSource.HOSTILE, 0.85F, 1.25F);
      level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 1.0, this.getZ(), 14, 0.35, 0.4, 0.35, 0.12);
   }

   void performGorillaSlam(ServerLevel level) {
      this.swing(InteractionHand.MAIN_HAND);
      this.triggerArmPulse();
      double radius = 4.2;
      Vec3 c = this.position();
      AABB box = new AABB(c.x - radius, c.y - 1.5, c.z - radius, c.x + radius, c.y + 2.5, c.z + radius);

      for (LivingEntity e : level.getEntitiesOfClass(
         LivingEntity.class, box, ex -> ex != this && !(ex instanceof ArasakaOperativeEntity) && ex.isAlive() && !ex.isSpectator()
      )) {
         if (!(e.distanceToSqr(c) > radius * radius)) {
            e.hurt(this.damageSources().mobAttack(this), 9.0F);
            Vec3 away = e.position().subtract(c);
            Vec3 horiz = new Vec3(away.x, 0.0, away.z);
            if (horiz.lengthSqr() > 1.0E-4) {
               horiz = horiz.normalize();
            }

            e.setDeltaMovement(e.getDeltaMovement().add(horiz.x * 0.9, 0.5, horiz.z * 0.9));
            e.hurtMarked = true;
            if (this.getArmElement() == 2) {
               e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 2, false, true));
            } else if (this.getArmElement() == 1) {
               e.igniteForSeconds(4.5F);
            }
         }
      }

      level.playSound(null, c.x, c.y, c.z, ModSounds.GORILLA_SLAM, SoundSource.HOSTILE, 0.95F, 0.95F);
      level.sendParticles(this.getArmElement() == 2 ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.FLAME, c.x, c.y + 0.3, c.z, 22, 1.4, 0.3, 1.4, 0.12);
   }

   void performMonowireLash(ServerLevel level, LivingEntity target) {
      this.swing(InteractionHand.MAIN_HAND);
      this.triggerArmPulse();
      Vec3 from = this.getEyePosition().add(0.0, -0.22, 0.0);
      Vec3 to = target.position().add(0.0, target.getBbHeight() * 0.55, 0.0);

      for (int i = 1; i <= 10; i++) {
         double t = i / 10.0;
         level.sendParticles(
            ParticleTypes.ELECTRIC_SPARK, Mth.lerp(t, from.x, to.x), Mth.lerp(t, from.y, to.y), Mth.lerp(t, from.z, to.z), 1, 0.05, 0.05, 0.05, 0.02
         );
      }

      AABB box = new AABB(this.position(), this.position()).inflate(4.8, 2.0, 4.8);

      for (LivingEntity v : level.getEntitiesOfClass(
         LivingEntity.class, box, e -> e != this && !(e instanceof ArasakaOperativeEntity) && e.isAlive() && !e.isSpectator()
      )) {
         if (!(v.distanceToSqr(this) > 23.0)) {
            v.hurt(this.damageSources().mobAttack(this), 8.0F);
            if (this.getArmElement() == 2) {
               v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 1, false, true));
               v.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 45, 1, false, true));
            } else {
               PlsServer.applyBleeding(level, v, null, 60);
            }
         }
      }

      level.playSound(null, this.getX(), this.getY(), this.getZ(), ModSounds.MONOWIRE_WHIP, SoundSource.HOSTILE, 0.8F, 1.25F);
   }

   protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
      super.dropCustomDeathLoot(level, source, recentlyHit);
      int t3 = 1 + this.random.nextInt(2);
      this.spawnAtLocation(new ItemStack(ModItems.ITEM_COMPONENT_TIER3, t3));
      if (this.random.nextFloat() < 0.25F) {
         this.spawnAtLocation(new ItemStack(ModItems.ITEM_COMPONENT_TIER4, 1));
      }
   }

   protected SoundEvent getAmbientSound() {
      return SoundEvents.PILLAGER_AMBIENT;
   }

   protected SoundEvent getHurtSound(DamageSource source) {
      return SoundEvents.PILLAGER_HURT;
   }

   protected SoundEvent getDeathSound() {
      return SoundEvents.PILLAGER_DEATH;
   }

   public float getVoicePitch() {
      return 0.9F + this.random.nextFloat() * 0.1F;
   }

   public void addAdditionalSaveData(CompoundTag output) {
      super.addAdditionalSaveData(output);
      output.putInt("arasaka_variant", this.getVariant());
      output.putInt("arasaka_arm", this.getArmImplant().ordinal());
      output.putInt("arasaka_elem", this.getArmElement());
   }

   public void readAdditionalSaveData(CompoundTag input) {
      super.readAdditionalSaveData(input);
      this.setVariant(input.getInt("arasaka_variant"));
      this.setArmImplant(MobArmImplant.byOrdinal((input.contains("arasaka_arm") ? input.getInt("arasaka_arm") : MobArmImplant.PLS.ordinal())));
      this.setArmElement((input.contains("arasaka_elem") ? input.getInt("arasaka_elem") : 2));
   }

   private static final class ArasakaCyberwareCombatGoal extends Goal {
      private final ArasakaOperativeEntity mob;
      private int abilityCooldown = 28;
      private int meleeCooldown = 0;
      private int strafeTicks = 0;
      private boolean strafeRight = true;

      ArasakaCyberwareCombatGoal(ArasakaOperativeEntity mob) {
         this.mob = mob;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         LivingEntity t = this.mob.getTarget();
         return t != null && t.isAlive();
      }

      public void stop() {
         this.mob.setArmDeployed(false);
         this.mob.setArmChargeTicks(0);
         this.mob.getMoveControl().strafe(0.0F, 0.0F);
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void tick() {
         LivingEntity target = this.mob.getTarget();
         if (target != null && target.isAlive() && this.mob.level() instanceof ServerLevel sl) {
            double var8 = this.mob.distanceToSqr(target);
            boolean canSee = this.mob.getSensing().hasLineOfSight(target);
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (this.abilityCooldown > 0) {
               this.abilityCooldown--;
            }

            if (this.meleeCooldown > 0) {
               this.meleeCooldown--;
            }

            MobArmImplant arm = this.mob.getArmImplant();
            if (arm == MobArmImplant.PLS) {
               if (var8 < 20.25) {
                  this.mob.setArmChargeTicks(0);
                  this.mob.setArmDeployed(false);
                  this.mob.getNavigation().moveTo(target, 1.15);
                  if (var8 <= 6.25 && this.meleeCooldown <= 0) {
                     this.meleeCooldown = 18;
                     this.mob.swing(InteractionHand.MAIN_HAND);
                     this.mob.doHurtTarget(target);
                  }
               } else {
                  if (!this.mob.isArmDeployed()) {
                     this.mob.setArmDeployed(true);
                     sl.playSound(null, this.mob.getX(), this.mob.getY(), this.mob.getZ(), SoundEvents.PISTON_EXTEND, SoundSource.HOSTILE, 0.5F, 1.55F);
                  }

                  if (canSee && !(var8 > 256.0)) {
                     this.mob.getNavigation().stop();
                     if (++this.strafeTicks >= 24) {
                        this.strafeTicks = 0;
                        if (this.mob.getRandom().nextFloat() < 0.45F) {
                           this.strafeRight = !this.strafeRight;
                        }
                     }

                     float forward = var8 < 64.0 ? -0.45F : (var8 > 196.0 ? 0.45F : 0.0F);
                     this.mob.getMoveControl().strafe(forward, this.strafeRight ? 0.52F : -0.52F);
                  } else {
                     this.mob.getNavigation().moveTo(target, 1.06);
                  }

                  int charge = this.mob.getArmChargeTicks();
                  if (charge > 0) {
                     this.mob.setArmChargeTicks(++charge);
                     if (charge % 4 == 0) {
                        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.mob.getX(), this.mob.getY() + 1.25, this.mob.getZ(), 3, 0.2, 0.2, 0.2, 0.04);
                     }

                     if (charge >= 16) {
                        this.mob.setArmChargeTicks(0);
                        this.mob.fireEmpPls(sl, target);
                        this.abilityCooldown = 58 + this.mob.getRandom().nextInt(22);
                     }
                  } else if (canSee && var8 <= 576.0 && this.abilityCooldown <= 0) {
                     this.mob.setArmChargeTicks(1);
                     sl.playSound(null, this.mob.getX(), this.mob.getY(), this.mob.getZ(), ModSounds.BOOM_ZAP, SoundSource.HOSTILE, 0.35F, 1.8F);
                  }
               }
            } else {
               if ((arm == MobArmImplant.MANTIS || arm == MobArmImplant.MONOWIRE) && !this.mob.isArmDeployed()) {
                  this.mob.setArmDeployed(true);
                  sl.playSound(
                     null,
                     this.mob.getX(),
                     this.mob.getY(),
                     this.mob.getZ(),
                     arm == MobArmImplant.MANTIS ? ModSounds.MANTIS_DEPLOY : ModSounds.MONOWIRE_DEPLOY,
                     SoundSource.HOSTILE,
                     0.55F,
                     1.15F
                  );
               }

               this.mob.getNavigation().moveTo(target, arm == MobArmImplant.MANTIS ? 1.28 : 1.18);
               int charge = this.mob.getArmChargeTicks();
               if (charge > 0) {
                  this.mob.setArmChargeTicks(++charge);
                  if (charge >= 16) {
                     this.mob.setArmChargeTicks(0);
                     if (arm == MobArmImplant.MANTIS) {
                        this.mob.performMantisLunge(sl, target);
                        this.abilityCooldown = 75;
                     } else if (arm == MobArmImplant.GORILLA) {
                        this.mob.performGorillaSlam(sl);
                        this.abilityCooldown = 90;
                     }
                  }
               } else {
                  if (this.abilityCooldown <= 0 && canSee) {
                     if (arm == MobArmImplant.MANTIS && var8 >= 14.0 && var8 <= 100.0 && this.mob.onGround()) {
                        this.mob.setArmChargeTicks(1);
                        sl.playSound(null, this.mob.getX(), this.mob.getY(), this.mob.getZ(), ModSounds.MANTIS_SWING, SoundSource.HOSTILE, 0.6F, 0.9F);
                        return;
                     }

                     if (arm == MobArmImplant.GORILLA && var8 <= 18.0 && this.mob.onGround()) {
                        this.mob.setArmChargeTicks(1);
                        sl.playSound(null, this.mob.getX(), this.mob.getY(), this.mob.getZ(), ModSounds.GORILLA_CHARGE, SoundSource.HOSTILE, 0.7F, 1.1F);
                        return;
                     }

                     if (arm == MobArmImplant.MONOWIRE && var8 <= 23.0) {
                        this.mob.performMonowireLash(sl, target);
                        this.abilityCooldown = 44;
                        return;
                     }
                  }

                  if (var8 <= 6.5 && this.meleeCooldown <= 0) {
                     this.meleeCooldown = arm == MobArmImplant.MANTIS ? 13 : 17;
                     this.mob.swing(InteractionHand.MAIN_HAND);
                     this.mob.doHurtTarget(target);
                  }
               }
            }
         }
      }
   }
}
