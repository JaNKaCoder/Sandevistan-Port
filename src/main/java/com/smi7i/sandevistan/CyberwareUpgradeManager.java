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
import org.jetbrains.annotations.Nullable;

public final class CyberwareUpgradeManager {
   private static final ResourceLocation BONUS_HP_ID = Sandevistan.id("cyberware_tier_bonus_hp");
   private static final ResourceLocation BONUS_MELEE_DMG_ID = Sandevistan.id("cyberware_tier_bonus_melee_dmg");
   private static final ResourceLocation BONUS_ATK_SPEED_ID = Sandevistan.id("cyberware_attunement_atk_speed");

   private CyberwareUpgradeManager() {
   }

   public static void init() {
      ServerTickEvents.END_SERVER_TICK.register(CyberwareUpgradeManager::tick);
   }

   public static void onUpgradeRequest(ServerPlayer player, boolean equipped, int slotIndex) {
      if (player != null && player.isAlive() && !player.isSpectator()) {
         ImplantSlot.Kind equippedKind = null;
         ItemStack stack;
         if (equipped) {
            ImplantSlot.Kind[] kinds = ImplantSlot.Kind.values();
            if (slotIndex < 0 || slotIndex >= kinds.length) {
               return;
            }

            equippedKind = kinds[slotIndex];
            stack = CyberwareCapacity.getSlotItem(player, equippedKind);
         } else {
            if (slotIndex < 0 || slotIndex >= player.getInventory().getContainerSize()) {
               return;
            }

            stack = player.getInventory().getItem(slotIndex);
         }

         if (!stack.isEmpty() && CyberwareUpgradeHelper.canUpgrade(stack)) {
            CyberwareTier current = CyberwareUpgradeHelper.getTier(stack);
            CyberwareTier next = current.next();
            if (next == null) {
               failSound(player);
            } else {
               int reqRep = PerkManager.requiredReputationForTier(next);
               if (!player.getAbilities().instabuild && PerkManager.reputation(player) < reqRep) {
                  failSound(player);
               } else {
                  if (equipped && equippedKind != null) {
                     int projectedTotal = projectedTotalLoadAfterUpgrade(player, equippedKind, stack, next);
                     if (projectedTotal > CyberwareCapacity.maxCapacity(player)) {
                        failSound(player);
                        return;
                     }
                  }

                  int cost = CyberwareUpgradeHelper.effectiveUpgradeCost(player, current);
                  if (!CyberwareUpgradeHelper.consumeComponents(player, current.requiredComponentTier, cost)) {
                     failSound(player);
                  } else {
                     CyberwareUpgradeData nextData = CyberwareUpgradeHelper.buildData(stack, next, false);
                     stack.set(ModDataComponents.CYBERWARE_UPGRADE, nextData);
                     if (equipped && equippedKind != null) {
                        setEquippedSlot(player, equippedKind, stack.copy());
                     } else {
                        player.getInventory().setChanged();
                        player.inventoryMenu.broadcastChanges();
                     }

                     applyPlayerModifiers(player);
                     CyberwareCapacity.refreshPlayer(player);
                     ServerLevel level = (ServerLevel)player.level();
                     level.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.55F, 1.45F);
                     level.playSound(
                        null, player.getX(), player.getY() + 1.0, player.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7F, 1.35F
                     );
                     level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.15, player.getZ(), 14, 0.35, 0.3, 0.35, 0.08);
                  }
               }
            }
         } else {
            failSound(player);
         }
      }
   }

   public static int projectedTotalLoadAfterUpgrade(Player player, ImplantSlot.Kind kind, ItemStack stack, CyberwareTier nextTier) {
      int currentTotal = CyberwareCapacity.totalLoad(player);
      int oldW = CyberwareCapacity.weightOf(player, stack);
      int newRaw = CyberwareUpgradeHelper.capacityAtTier(stack, nextTier);
      int newW = CyberwareCapacity.applyPerkWeightDiscount(player, stack, newRaw);
      return Math.max(0, currentTotal - oldW + newW);
   }

   private static void setEquippedSlot(ServerPlayer player, ImplantSlot.Kind kind, ItemStack stack) {
      switch (kind) {
         case BACK:
            player.setAttached(ModAttachments.IMPLANT, stack);
            break;
         case HEAD:
            player.setAttached(ModAttachments.HEAD_IMPLANT, stack);
            break;
         case ARMS:
            player.setAttached(ModAttachments.ARMS_IMPLANT, stack);
            break;
         case LEGS:
            player.setAttached(ModAttachments.LEGS_IMPLANT, stack);
            break;
         case SKIN:
            player.setAttached(ModAttachments.SKIN_IMPLANT, stack);
      }
   }

   private static void failSound(ServerPlayer player) {
      player.level().playSound(null, player.getX(), player.getY() + 1.0, player.getZ(), ModSounds.QUICKHACK_FAIL, SoundSource.PLAYERS, 0.65F, 0.85F);
   }

   public static float totalBlastResistance(@Nullable Player player) {
      if (player != null && !ModAttachments.hasMech(player)) {
         float pct = 0.0F;

         for (ImplantSlot.Kind k : ImplantSlot.Kind.values()) {
            ItemStack st = CyberwareCapacity.getSlotItem(player, k);
            CyberwareUpgradeData d = CyberwareUpgradeHelper.getData(st);
            if (d != null) {
               pct += d.bonusBlastRes();
            }

            if (CyberwareAttunement.of(st) == CyberwareAttunement.TECH) {
               pct += CyberwareAttunement.TECH.currentBonus(player);
            }
         }

         return Math.min(0.55F, pct / 100.0F);
      } else {
         return 0.0F;
      }
   }

   public static float totalMeleeResistance(@Nullable Player player) {
      if (player != null && !ModAttachments.hasMech(player)) {
         float pct = 0.0F;

         for (ImplantSlot.Kind k : ImplantSlot.Kind.values()) {
            CyberwareUpgradeData d = CyberwareUpgradeHelper.getData(CyberwareCapacity.getSlotItem(player, k));
            if (d != null) {
               pct += d.bonusMeleeRes();
            }
         }

         return Math.min(0.4F, pct / 100.0F);
      } else {
         return 0.0F;
      }
   }

   private static void tick(MinecraftServer server) {
      for (ServerPlayer player : server.getPlayerList().getPlayers()) {
         applyPlayerModifiers(player);
      }
   }

   public static void applyPlayerModifiers(ServerPlayer player) {
      boolean inMech = ModAttachments.hasMech(player);
      double bonusHp = 0.0;
      double bonusMeleeDmgPct = 0.0;
      double bonusAtkSpeedPct = 0.0;
      if (!inMech) {
         for (ImplantSlot.Kind k : ImplantSlot.Kind.values()) {
            ItemStack st = CyberwareCapacity.getSlotItem(player, k);
            CyberwareUpgradeData d = CyberwareUpgradeHelper.getData(st);
            if (d != null) {
               bonusHp += d.bonusHealth();
               bonusMeleeDmgPct += d.bonusMeleeDmg();
            }

            CyberwareAttunement att = CyberwareAttunement.of(st);
            if (att != null) {
               switch (att) {
                  case BODY:
                     bonusHp += att.currentBonus(player);
                     break;
                  case REFLEX:
                     bonusAtkSpeedPct += att.currentBonus(player);
                     break;
                  case COOL:
                     bonusMeleeDmgPct += att.currentBonus(player);
               }
            }
         }
      }

      setModifier(player.getAttribute(Attributes.MAX_HEALTH), BONUS_HP_ID, bonusHp, Operation.ADD_VALUE, bonusHp > 0.05);
      setModifier(
         player.getAttribute(Attributes.ATTACK_DAMAGE), BONUS_MELEE_DMG_ID, bonusMeleeDmgPct / 100.0, Operation.ADD_MULTIPLIED_BASE, bonusMeleeDmgPct > 0.05
      );
      setModifier(
         player.getAttribute(Attributes.ATTACK_SPEED), BONUS_ATK_SPEED_ID, bonusAtkSpeedPct / 100.0, Operation.ADD_MULTIPLIED_BASE, bonusAtkSpeedPct > 0.05
      );
   }

   private static void setModifier(@Nullable AttributeInstance attr, ResourceLocation id, double amount, Operation op, boolean on) {
      if (attr != null) {
         AttributeModifier existing = attr.getModifier(id);
         if (on) {
            if (existing == null || Math.abs(existing.amount() - amount) > 1.0E-4 || existing.operation() != op) {
               if (existing != null) {
                  attr.removeModifier(id);
               }

               attr.addTransientModifier(new AttributeModifier(id, amount, op));
            }
         } else if (existing != null) {
            attr.removeModifier(id);
         }
      }
   }
}
