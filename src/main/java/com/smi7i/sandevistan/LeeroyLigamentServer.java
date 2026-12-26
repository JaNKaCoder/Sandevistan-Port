package com.smi7i.sandevistan;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class LeeroyLigamentServer {
   public static final ResourceLocation SPEED_ID = ResourceLocation.fromNamespaceAndPath("sandevistan", "leeroy_ligament_speed");
   public static final ResourceLocation STEP_HEIGHT_ID = ResourceLocation.fromNamespaceAndPath("sandevistan", "leeroy_ligament_step");
   public static final ResourceLocation SAFE_FALL_ID = ResourceLocation.fromNamespaceAndPath("sandevistan", "leeroy_ligament_safe_fall");
   public static final ResourceLocation FALL_DAMAGE_ID = ResourceLocation.fromNamespaceAndPath("sandevistan", "leeroy_ligament_fall_damage");
   private static final double SPEED_BONUS = 0.25;
   private static final double STEP_BONUS = 0.6;
   private static final double SAFE_FALL_BONUS = 1.5;
   private static final double FALL_DAMAGE_MULT = -0.25;

   private LeeroyLigamentServer() {
   }

   public static void init() {
      ServerTickEvents.END_SERVER_TICK.register(LeeroyLigamentServer::tick);
   }

   public static boolean hasLeeroyLigament(Player player) {
      return player == null ? false : ((ItemStack)player.getAttachedOrCreate(ModAttachments.LEGS_IMPLANT)).is(ModItems.LEEROY_LIGAMENT_SYSTEM);
   }

   private static void tick(MinecraftServer server) {
      for (ServerPlayer player : server.getPlayerList().getPlayers()) {
         boolean active = hasLeeroyLigament(player) && !ModAttachments.hasMech(player);
         setModifier(player.getAttribute(Attributes.MOVEMENT_SPEED), SPEED_ID, 0.25, Operation.ADD_MULTIPLIED_BASE, active);
         setModifier(player.getAttribute(Attributes.STEP_HEIGHT), STEP_HEIGHT_ID, 0.6, Operation.ADD_VALUE, active);
         setModifier(player.getAttribute(Attributes.SAFE_FALL_DISTANCE), SAFE_FALL_ID, 1.5, Operation.ADD_VALUE, active);
         setModifier(player.getAttribute(Attributes.FALL_DAMAGE_MULTIPLIER), FALL_DAMAGE_ID, -0.25, Operation.ADD_MULTIPLIED_BASE, active);
      }
   }

   private static void setModifier(AttributeInstance attr, ResourceLocation id, double amount, Operation op, boolean on) {
      if (attr != null) {
         boolean has = attr.hasModifier(id);
         if (on && !has) {
            attr.addTransientModifier(new AttributeModifier(id, amount, op));
         } else if (!on && has) {
            attr.removeModifier(id);
         }
      }
   }

   public static void onDash(ServerPlayer player, boolean sandevistanBoosted) {
      if (hasLeeroyLigament(player) && !ModAttachments.hasMech(player)) {
         if (!player.isSpectator() && !player.getAbilities().flying) {
            player.fallDistance = 0.0F;
            SkinImplantServer.grantNanoDeflectWindow(player, 30);
            CyberwareCapacity.onActiveAbilityUse(player, 0.14F);
            PerkManager.onDashTriggered(player);
            if (player.invulnerableTime < 8) {
               player.invulnerableTime = 8;
            }

            ServerLevel level = (ServerLevel)player.level();
            level.playSound(
               null, player.getX(), player.getY(), player.getZ(), SoundEvents.BREEZE_SLIDE, SoundSource.PLAYERS, 0.75F, sandevistanBoosted ? 1.45F : 1.25F
            );
            level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.35, player.getZ(), 12, 0.3, 0.15, 0.3, 0.08);
         }
      }
   }
}
