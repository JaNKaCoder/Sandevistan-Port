package com.smi7i.sandevistan.mech;

import net.minecraft.nbt.CompoundTag;
import com.smi7i.sandevistan.ModSounds;
import java.util.UUID;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;

public class MechSuitEntity extends Entity {
   private static final EntityDataAccessor<Long> DATA_SPAWN_TIME = SynchedEntityData.defineId(MechSuitEntity.class, EntityDataSerializers.LONG);
   private static final EntityDataAccessor<Long> DATA_BOARD_TIME = SynchedEntityData.defineId(MechSuitEntity.class, EntityDataSerializers.LONG);
   private UUID owner;
   public static final int LAND_TICK = 50;
   public static final int LAND_SOUND_LEAD = 12;

   public long getBoardTime() {
      return (Long)this.entityData.get(DATA_BOARD_TIME);
   }

   public void setBoardTime(long time) {
      this.entityData.set(DATA_BOARD_TIME, time);
   }

   public MechSuitEntity(EntityType<?> type, Level level) {
      super(type, level);
      this.noPhysics = true;
   }

   protected void defineSynchedData(Builder builder) {
      builder.define(DATA_SPAWN_TIME, 0L);
      builder.define(DATA_BOARD_TIME, 0L);
   }

   public UUID getOwner() {
      return this.owner;
   }

   public void setOwner(UUID owner) {
      this.owner = owner;
   }

   public long getSpawnTime() {
      return (Long)this.entityData.get(DATA_SPAWN_TIME);
   }

   public void setSpawnTime(long time) {
      this.entityData.set(DATA_SPAWN_TIME, time);
   }

   protected void readAdditionalSaveData(CompoundTag input) {
      this.setSpawnTime(input.getLong("spawn_time"));
      String o = input.getString("owner");
      this.owner = o.isEmpty() ? null : UUID.fromString(o);
   }

   protected void addAdditionalSaveData(CompoundTag output) {
      output.putLong("spawn_time", this.getSpawnTime());
      if (this.owner != null) {
         output.putString("owner", this.owner.toString());
      }
   }

   public boolean isPickable() {
      return true;
   }

   public boolean canBeHitByProjectile() {
      return false;
   }

   public PushReaction getPistonPushReaction() {
      return PushReaction.IGNORE;
   }

   public boolean skipAttackInteraction(Entity source) {
      return true;
   }

   public boolean hurt(DamageSource source, float damage) {
      return false;
   }

   public InteractionResult interact(Player player, InteractionHand hand) {
      if (this.level().isClientSide()) {
         return InteractionResult.SUCCESS;
      }

      if (player instanceof ServerPlayer serverPlayer) {
         MechManager.startBoarding(serverPlayer, this);
      }

      return InteractionResult.SUCCESS;
   }

   public void tick() {
      if (this.level() instanceof ServerLevel level && this.getSpawnTime() > 0L) {
         long age = level.getGameTime() - this.getSpawnTime();
         if (age == 38L) {
            MechManager.sound(level, this.position(), ModSounds.MECH_SLAM, 4.0F, 0.85F);
         }

         if (age == 45L) {
            MechManager.sound(level, this.position(), ModSounds.MECH_LAND, 4.0F, 0.9F);
            MechManager.sound(level, this.position(), ModSounds.BOOM_PUNCH, 3.5F, 0.7F);
            MechManager.sound(level, this.position(), ModSounds.BOOM_LAND, 3.5F, 0.85F);
            MechManager.sound(level, this.position(), ModSounds.BOOM_COLLISION, 3.0F, 0.75F);
         }

         if (age == 50L) {
            MechManager.land(level, this.position());
         }
      }
   }
}
