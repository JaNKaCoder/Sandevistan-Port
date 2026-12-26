package com.smi7i.sandevistan;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class CyberwareCapacity {
   public static final int MAX_CAPACITY = 100;
   public static final int OVERLOAD_THRESHOLD = 81;
   private static final ResourceLocation OVERLOAD_DAMAGE_ID = ResourceLocation.fromNamespaceAndPath("sandevistan", "capacity_overload_damage");
   private static final ResourceLocation OVERLOAD_SPEED_ID = ResourceLocation.fromNamespaceAndPath("sandevistan", "capacity_overload_speed");
   private static final double OVERLOAD_BONUS = 0.1;
   private static final long OVERLOAD_PROC_COOLDOWN_TICKS = 100L;
   private static final Map<UUID, Long> LAST_OVERLOAD_PROC = new HashMap<>();

   private CyberwareCapacity() {
   }

   public static void init() {
      ServerTickEvents.END_SERVER_TICK.register(CyberwareCapacity::tick);
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> LAST_OVERLOAD_PROC.remove(handler.getPlayer().getUUID()));
   }

   public static int weightOf(@Nullable ItemStack stack) {
      return CyberwareUpgradeHelper.dynamicCapacityOf(stack);
   }

   public static ItemStack getSlotItem(@Nullable Player player, ImplantSlot.Kind kind) {
      if (player == null) {
         return ItemStack.EMPTY;
      }

      return switch (kind) {
         case BACK -> (ItemStack)player.getAttachedOrCreate(ModAttachments.IMPLANT);
         case HEAD -> (ItemStack)player.getAttachedOrCreate(ModAttachments.HEAD_IMPLANT);
         case ARMS -> (ItemStack)player.getAttachedOrCreate(ModAttachments.ARMS_IMPLANT);
         case LEGS -> (ItemStack)player.getAttachedOrCreate(ModAttachments.LEGS_IMPLANT);
         case SKIN -> (ItemStack)player.getAttachedOrCreate(ModAttachments.SKIN_IMPLANT);
      };
   }

   public static int maxCapacity(@Nullable Player player) {
      return 100 + PerkManager.extraCapacityLimit(player);
   }

   public static int weightOf(@Nullable Player player, @Nullable ItemStack stack) {
      int base = weightOf(stack);
      return applyPerkWeightDiscount(player, stack, base);
   }

   public static int applyPerkWeightDiscount(@Nullable Player player, @Nullable ItemStack stack, int rawWeight) {
      if (rawWeight <= 0 || player == null || stack == null) {
         return rawWeight;
      } else if (SkinImplantType.fromStack(stack) != null) {
         return Math.max(1, Math.round(rawWeight * PerkManager.skinWeightMultiplier(player)));
      } else {
         return MantisVariant.fromStack(stack) == null
               && GorillaVariant.fromStack(stack) == null
               && MonowireVariant.fromStack(stack) == null
               && PlsVariant.fromStack(stack) == null
            ? rawWeight
            : Math.max(1, Math.round(rawWeight * PerkManager.armsWeightMultiplier(player)));
      }
   }

   public static int totalLoad(@Nullable Player player) {
      if (player == null) {
         return 0;
      }

      int sum = 0;

      for (ImplantSlot.Kind k : ImplantSlot.Kind.values()) {
         sum += weightOf(player, getSlotItem(player, k));
      }

      return sum;
   }

   public static int projectedLoad(@Nullable Player player, ImplantSlot.Kind kind, ItemStack candidate) {
      if (player == null) {
         return weightOf(candidate);
      }

      int current = totalLoad(player);
      int oldWeight = weightOf(player, getSlotItem(player, kind));
      return current - oldWeight + weightOf(player, candidate);
   }

   public static boolean canEquipInSlot(@Nullable Player player, ImplantSlot.Kind kind, ItemStack candidate) {
      return candidate != null && !candidate.isEmpty() ? projectedLoad(player, kind, candidate) <= maxCapacity(player) : true;
   }

   public static boolean isOverloaded(@Nullable Player player) {
      int load = totalLoad(player);
      return load >= 81 && load <= maxCapacity(player);
   }

   public static double overloadBonusOf(@Nullable Player player) {
      if (player == null) {
         return 0.0;
      }

      int load = totalLoad(player);
      int limit = maxCapacity(player);
      if (load >= 81 && load <= limit) {
         double bonus = 0.1;
         if (load > 100 && PerkManager.has(player, PerkNode.TECH_EDGERUNNER)) {
            bonus += (load - 100) * 0.015;
         }

         return bonus;
      } else {
         return 0.0;
      }
   }

   public static void onActiveAbilityUse(ServerPlayer player, float baseRisk) {
      int load = totalLoad(player);
      if (load >= 81) {
         long now = player.level().getGameTime();
         Long last = LAST_OVERLOAD_PROC.get(player.getUUID());
         if (last == null || now - last >= 100L) {
            float intensity = Math.min(1.35F, (load - 81 + 4) / 23.0F);
            float chance = Math.min(0.45F, baseRisk * (0.35F + 0.45F * intensity));
            if (player.getRandom().nextFloat() < chance) {
               LAST_OVERLOAD_PROC.put(player.getUUID(), now);
               SandevistanManager.addNeuralLoad(player, 0.09F + 0.09F * intensity);
            }
         }
      }
   }

   private static void tick(MinecraftServer server) {
      for (ServerPlayer player : server.getPlayerList().getPlayers()) {
         refreshPlayer(player);
      }
   }

   public static void refreshPlayer(ServerPlayer player) {
      double bonus = !ModAttachments.hasMech(player) ? overloadBonusOf(player) : 0.0;
      boolean on = bonus > 1.0E-4;
      setModifier(player.getAttribute(Attributes.ATTACK_DAMAGE), OVERLOAD_DAMAGE_ID, bonus, on);
      setModifier(player.getAttribute(Attributes.ATTACK_SPEED), OVERLOAD_SPEED_ID, bonus, on);
   }

   private static void setModifier(@Nullable AttributeInstance attr, ResourceLocation id, double amount, boolean on) {
      if (attr != null) {
         AttributeModifier existing = attr.getModifier(id);
         if (on) {
            if (existing == null || Math.abs(existing.amount() - amount) > 1.0E-4) {
               if (existing != null) {
                  attr.removeModifier(id);
               }

               attr.addTransientModifier(new AttributeModifier(id, amount, Operation.ADD_MULTIPLIED_BASE));
            }
         } else if (existing != null) {
            attr.removeModifier(id);
         }
      }
   }
}
