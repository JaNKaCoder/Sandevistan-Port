package com.smi7i.sandevistan;

import net.minecraft.nbt.CompoundTag;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public class PlsProjectileEntity extends ThrowableProjectile {
   private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(PlsProjectileEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Boolean> DATA_CHARGED = SynchedEntityData.defineId(PlsProjectileEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Boolean> DATA_SANDEVISTAN_BYPASS = SynchedEntityData.defineId(
      PlsProjectileEntity.class, EntityDataSerializers.BOOLEAN
   );
   private static final EntityDataAccessor<Boolean> DATA_MOB_FIRED = SynchedEntityData.defineId(PlsProjectileEntity.class, EntityDataSerializers.BOOLEAN);
   private int lifeTicks = 0;
   private boolean detonated = false;

   public PlsProjectileEntity(EntityType<? extends PlsProjectileEntity> type, Level level) {
      super(type, level);
   }

   public PlsProjectileEntity(Level level, ServerPlayer owner, PlsVariant variant, boolean charged, boolean bypassSandevistan) {
      super(PlsServer.PLS_ROCKET, owner.getX(), owner.getEyeY() - 0.12, owner.getZ(), level);
      this.setOwner(owner);
      this.entityData.set(DATA_VARIANT, variant.ordinal());
      this.entityData.set(DATA_CHARGED, charged);
      this.entityData.set(DATA_SANDEVISTAN_BYPASS, bypassSandevistan);
      this.entityData.set(DATA_MOB_FIRED, false);
   }

   public PlsProjectileEntity(Level level, LivingEntity mobOwner, PlsVariant variant, boolean charged, boolean bypassSandevistan) {
      super(PlsServer.PLS_ROCKET, mobOwner.getX(), mobOwner.getEyeY() - 0.14, mobOwner.getZ(), level);
      this.setOwner(mobOwner);
      this.entityData.set(DATA_VARIANT, variant.ordinal());
      this.entityData.set(DATA_CHARGED, charged);
      this.entityData.set(DATA_SANDEVISTAN_BYPASS, bypassSandevistan);
      this.entityData.set(DATA_MOB_FIRED, true);
   }

   protected void defineSynchedData(Builder builder) {
      builder.define(DATA_VARIANT, PlsVariant.PHYSICAL.ordinal());
      builder.define(DATA_CHARGED, false);
      builder.define(DATA_SANDEVISTAN_BYPASS, false);
      builder.define(DATA_MOB_FIRED, false);
   }

   public boolean isMobFired() {
      return (Boolean)this.entityData.get(DATA_MOB_FIRED);
   }

   protected boolean canHitEntity(Entity target) {
      if (!super.canHitEntity(target)) {
         return false;
      }

      Entity owner = this.getOwner();
      if (owner != null && this.isMobFired()) {
         if (target == owner) {
            return false;
         }

         if (owner.getClass() == target.getClass()) {
            return false;
         }
      }

      return true;
   }

   public PlsVariant getVariant() {
      return PlsVariant.byOrdinal((Integer)this.entityData.get(DATA_VARIANT));
   }

   public boolean isCharged() {
      return (Boolean)this.entityData.get(DATA_CHARGED);
   }

   public boolean bypassesTimeDilation() {
      return (Boolean)this.entityData.get(DATA_SANDEVISTAN_BYPASS);
   }

   protected double getDefaultGravity() {
      return this.getVariant() == PlsVariant.MAINE ? 0.004 : 0.024;
   }

   protected float getAirDrag() {
      return this.getVariant() == PlsVariant.MAINE ? 0.998F : 0.992F;
   }

   public void tick() {
      super.tick();
      this.lifeTicks++;
      Vec3 vel = this.getDeltaMovement();
      if (vel.lengthSqr() > 1.0E-5) {
         double horiz = Math.sqrt(vel.x * vel.x + vel.z * vel.z);
         this.setYRot((float)(Mth.atan2(vel.x, vel.z) * (180.0 / Math.PI)));
         this.setXRot((float)(Mth.atan2(vel.y, horiz) * (180.0 / Math.PI)));
      }

      if (this.level().isClientSide()) {
         this.spawnTrailParticles();
      } else if (this.lifeTicks >= 95) {
         this.detonate(this.position(), null);
      }
   }

   private void spawnTrailParticles() {
      PlsVariant v = this.getVariant();
      boolean charged = this.isCharged();
      double px = this.getX();
      double py = this.getY();
      double pz = this.getZ();
      this.level().addParticle(ParticleTypes.SMOKE, px, py, pz, 0.0, 0.01, 0.0);
      switch (v) {
         case PHYSICAL:
            this.level().addParticle(ParticleTypes.FLAME, px, py, pz, 0.0, 0.0, 0.0);
            if (charged) {
               this.level().addParticle(ParticleTypes.CRIT, px, py, pz, 0.0, 0.0, 0.0);
            }
            break;
         case THERMAL:
            this.level().addParticle(ParticleTypes.FLAME, px, py, pz, 0.0, 0.01, 0.0);
            if (charged) {
               this.level().addParticle(ParticleTypes.LAVA, px, py, pz, 0.0, 0.0, 0.0);
            }
            break;
         case ELECTRIC:
            this.level().addParticle(ParticleTypes.ELECTRIC_SPARK, px, py, pz, 0.0, 0.0, 0.0);
            if (charged) {
               this.level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, px, py, pz, 0.0, 0.0, 0.0);
            }
            break;
         case MAINE:
            this.level().addParticle(ParticleTypes.FLAME, px, py, pz, 0.0, 0.01, 0.0);
            this.level().addParticle(ParticleTypes.ELECTRIC_SPARK, px, py, pz, 0.0, 0.0, 0.0);
            if (charged) {
               this.level().addParticle(ParticleTypes.LARGE_SMOKE, px, py, pz, 0.0, 0.02, 0.0);
            }
      }
   }

   protected void onHitEntity(EntityHitResult hit) {
      super.onHitEntity(hit);
      if (!this.level().isClientSide()) {
         this.detonate(hit.getLocation(), hit.getEntity());
      }
   }

   protected void onHitBlock(BlockHitResult hit) {
      super.onHitBlock(hit);
      if (!this.level().isClientSide()) {
         this.detonate(hit.getLocation(), null);
      }
   }

   private void detonate(Vec3 center, Entity directHit) {
      if (!this.detonated && this.level() instanceof ServerLevel level) {
         this.detonated = true;
         PlsVariant var28 = this.getVariant();
         boolean charged = this.isCharged();
         boolean mobFired = this.isMobFired();
         Entity owner = this.getOwner();
         ServerPlayer caster = owner instanceof ServerPlayer sp ? sp : null;
         float pyroMult = PerkManager.explosionPowerMult(caster);
         float tierMult = caster != null ? CyberwareUpgradeHelper.statMultiplier(PlsServer.getEquippedStack(caster)) : 1.0F;
         float explosionPower = mobFired
            ? (var28 == PlsVariant.MAINE ? (charged ? 2.4F : 1.9F) : (charged ? 1.8F : 1.4F))
            : var28.explosionPower(charged) * pyroMult * tierMult;
         boolean createFire = var28 == PlsVariant.THERMAL && !mobFired;
         level.explode(
            this,
            level.damageSources().explosion(this, owner),
            null,
            center.x,
            center.y,
            center.z,
            explosionPower,
            createFire,
            mobFired ? ExplosionInteraction.NONE : ExplosionInteraction.TNT
         );
         double effectRadius = mobFired ? Math.max(2.6, explosionPower * 1.55) : explosionPower * 1.45;
         AABB area = new AABB(
            center.x - effectRadius,
            center.y - effectRadius,
            center.z - effectRadius,
            center.x + effectRadius,
            center.y + effectRadius,
            center.z + effectRadius
         );
         List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, area, e -> e.isAlive() && !e.isSpectator());
         float statusChance = mobFired ? (var28 == PlsVariant.ELECTRIC ? 0.9F : 0.65F) : (charged ? 0.6F : 0.3F) + PerkManager.extraStatusChance(caster);
         float durMult = PerkManager.statusDurationMult(caster);
         boolean hardenedFrame = PerkManager.hasHardenedFrame(caster);

         for (LivingEntity target : targets) {
            double dist = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0).distanceTo(center);
            if (!(dist > effectRadius) || target == directHit) {
               float falloff = target == directHit ? 1.0F : Mth.clamp(1.0F - (float)(dist / (effectRadius * 1.15)), 0.35F, 1.0F);
               if (target == owner) {
                  if (caster != null && hardenedFrame && dist <= 3.5) {
                     Vec3 away = caster.position().add(0.0, 0.5, 0.0).subtract(center);
                     if (away.lengthSqr() < 0.02) {
                        away = caster.getLookAngle().scale(-1.0);
                     }

                     away = away.normalize();
                     double boost = var28 == PlsVariant.MAINE ? 1.55 : 1.3;
                     caster.setDeltaMovement(away.x * boost, Math.max(0.72, away.y * boost + 0.45), away.z * boost);
                     caster.hurtMarked = true;
                     caster.fallDistance = 0.0F;
                  }
               } else if ((!mobFired || owner == null || owner.getClass() != target.getClass()) && (caster == null || !caster.isAlliedTo(target))) {
                  float extraDmg = mobFired
                     ? (var28 == PlsVariant.MAINE ? (charged ? 9.5F : 7.0F) : (charged ? 7.5F : 5.5F)) * falloff
                     : var28.bonusDamage(charged) * 0.45F * pyroMult * falloff;
                  switch (var28) {
                     case PHYSICAL:
                        if (charged || mobFired) {
                           if (!mobFired) {
                              target.invulnerableTime = 0;
                           }

                           target.hurt(level.damageSources().mobProjectile(this, owner instanceof LivingEntity le ? le : null),
                              extraDmg * (mobFired ? 0.65F : 0.85F)
                           );
                           if (level.getRandom().nextFloat() < statusChance) {
                              PlsServer.applyBleeding(level, target, caster, Math.round((mobFired ? 60 : 80) * durMult));
                           }
                        }

                        applyKnockback(target, center, mobFired ? 0.65 : (charged ? 1.45 : 1.05), mobFired ? 0.28 : 0.42);
                        break;
                     case THERMAL:
                        target.igniteForSeconds((mobFired ? 3.5F : 5.0F) * durMult);
                        if (!mobFired) {
                           target.invulnerableTime = 0;
                        }

                        target.hurt(level.damageSources().inFire(), extraDmg * 0.55F);
                        applyKnockback(target, center, mobFired ? 0.5 : (charged ? 0.9 : 0.65), 0.28);
                        break;
                     case ELECTRIC:
                        float empDmg = isMechanicalOrCyborg(target) ? extraDmg * (mobFired ? 0.95F : 1.5F) : extraDmg * 0.6F;
                        if (!mobFired) {
                           target.invulnerableTime = 0;
                        }

                        target.hurt(level.damageSources().magic(), empDmg);
                        if (level.getRandom().nextFloat() < statusChance) {
                           int stunTicks = Math.round((mobFired ? 45 : 50) * durMult);
                           target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, stunTicks, mobFired ? 2 : 4, false, true));
                           target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, stunTicks, mobFired ? 0 : 1, false, true));
                           if (!mobFired) {
                              target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, stunTicks, 0, false, true));
                           }
                        }

                        applyKnockback(target, center, mobFired ? 0.45 : (charged ? 0.85 : 0.6), 0.24);
                        break;
                     case MAINE:
                        if (!mobFired) {
                           target.invulnerableTime = 0;
                        }

                        target.hurt(level.damageSources().magic(), extraDmg * (mobFired ? 0.7F : 1.0F));
                        if (charged && level.getRandom().nextFloat() < statusChance) {
                           PlsServer.applyBleeding(level, target, caster, Math.round((mobFired ? 60 : 80) * durMult));
                        }

                        applyKnockback(target, center, mobFired ? 0.95 : (charged ? 1.95 : 1.45), mobFired ? 0.4 : 0.56);
                  }
               }
            }
         }

         spawnExplosionVisuals(level, center, var28, (float)effectRadius, charged);
         this.discard();
      }
   }

   private static void applyKnockback(LivingEntity target, Vec3 center, double strength, double lift) {
      Vec3 push = target.position().subtract(center);
      Vec3 horiz = new Vec3(push.x, 0.0, push.z);
      horiz = horiz.lengthSqr() > 1.0E-4 ? horiz.normalize() : new Vec3(0.0, 0.0, 1.0);
      target.setDeltaMovement(target.getDeltaMovement().add(horiz.x * strength, lift, horiz.z * strength));
      target.hurtMarked = true;
   }

   private static boolean isMechanicalOrCyborg(LivingEntity target) {
      if (ModAttachments.hasMech(target)) {
         return true;
      } else if (target instanceof Player p && CyberwareCapacity.totalLoad(p) > 0) {
         return true;
      } else {
         String path = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).getPath();
         return path.contains("golem") || path.equals("guardian") || path.equals("elder_guardian") || path.equals("breeze") || target.getArmorValue() >= 8;
      }
   }

   private static void spawnExplosionVisuals(ServerLevel level, Vec3 c, PlsVariant variant, float radius, boolean charged) {
      switch (variant) {
         case PHYSICAL:
            level.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 26, radius * 0.35, 0.4, radius * 0.35, 0.16);
            break;
         case THERMAL:
            level.sendParticles(ParticleTypes.FLAME, c.x, c.y, c.z, 46, radius * 0.4, 0.45, radius * 0.4, 0.16);
            level.sendParticles(ParticleTypes.LAVA, c.x, c.y, c.z, 16, radius * 0.3, 0.35, radius * 0.3, 0.08);
            break;
         case ELECTRIC:
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y, c.z, 52, radius * 0.42, 0.45, radius * 0.42, 0.22);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, c.x, c.y, c.z, 18, radius * 0.3, 0.35, radius * 0.3, 0.08);
            break;
         case MAINE:
            level.sendParticles(ParticleTypes.FLAME, c.x, c.y, c.z, 52, radius * 0.45, 0.5, radius * 0.45, 0.22);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y, c.z, 46, radius * 0.45, 0.5, radius * 0.45, 0.25);
      }

      int fxKind = variant == PlsVariant.MAINE ? 4 : 2;
      CyberdeckServer.broadcastFx(level, new QuickhackFxPayload(fxKind, variant.primaryColor, c.x, c.y, c.z, c.x, c.y, c.z, radius));
      if (variant == PlsVariant.ELECTRIC || variant == PlsVariant.MAINE) {
         level.playSound(null, c.x, c.y, c.z, ModSounds.BOOM_ZAP, SoundSource.PLAYERS, 1.0F, variant == PlsVariant.MAINE ? 0.72F : 1.45F);
      }
   }

   protected void addAdditionalSaveData(CompoundTag output) {
      super.addAdditionalSaveData(output);
      output.putInt("pls_variant", this.getVariant().ordinal());
      output.putBoolean("pls_charged", this.isCharged());
      output.putBoolean("pls_bypass", this.bypassesTimeDilation());
      output.putBoolean("pls_mob_fired", this.isMobFired());
   }

   protected void readAdditionalSaveData(CompoundTag input) {
      super.readAdditionalSaveData(input);
      this.entityData.set(DATA_VARIANT, input.getInt("pls_variant"));
      this.entityData.set(DATA_CHARGED, input.getBoolean("pls_charged"));
      this.entityData.set(DATA_SANDEVISTAN_BYPASS, input.getBoolean("pls_bypass"));
      this.entityData.set(DATA_MOB_FIRED, input.getBoolean("pls_mob_fired"));
   }
}
