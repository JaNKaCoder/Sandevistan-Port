package com.smi7i.sandevistan;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class CyberwareUpgradeHelper {
   private CyberwareUpgradeHelper() {
   }

   public static boolean isCapri(@Nullable ItemStack stack) {
      return stack != null && !stack.isEmpty() && stack.is(ModItems.CYBERDECK_CAPRI);
   }

   public static boolean isIconic(@Nullable ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return false;
      } else if (!stack.is(ModItems.SANDEVISTAN_DAVID) && !stack.is(ModItems.PLS_MAINE)) {
         CyberwareUpgradeData data = (CyberwareUpgradeData)stack.get(ModDataComponents.CYBERWARE_UPGRADE);
         return data != null && data.iconic();
      } else {
         return true;
      }
   }

   public static boolean hasTierSystem(@Nullable ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return false;
      } else {
         return isCapri(stack) ? false : ImplantSlot.isAnyImplant(stack);
      }
   }

   public static boolean canUpgrade(@Nullable ItemStack stack) {
      if (!hasTierSystem(stack)) {
         return false;
      } else {
         return isIconic(stack) ? false : !getTier(stack).isMax();
      }
   }

   public static CyberwareTier getTier(@Nullable ItemStack stack) {
      if (!hasTierSystem(stack)) {
         return CyberwareTier.TIER_3;
      }

      if (isIconic(stack)) {
         return CyberwareTier.TIER_5_PLUS_PLUS;
      }

      CyberwareUpgradeData data = (CyberwareUpgradeData)stack.get(ModDataComponents.CYBERWARE_UPGRADE);
      return data != null ? data.tier() : CyberwareTier.TIER_1;
   }

   @Nullable
   public static CyberwareUpgradeData getData(@Nullable ItemStack stack) {
      if (!hasTierSystem(stack)) {
         return null;
      } else {
         boolean iconic = isIconic(stack);
         CyberwareUpgradeData stored = (CyberwareUpgradeData)stack.get(ModDataComponents.CYBERWARE_UPGRADE);
         if (stored == null) {
            return buildData(stack, iconic ? CyberwareTier.TIER_5_PLUS_PLUS : CyberwareTier.TIER_1, iconic);
         } else {
            return !iconic || stored.tierOrdinal() == CyberwareTier.TIER_5_PLUS_PLUS.ordinal() && stored.iconic()
               ? stored
               : buildData(stack, CyberwareTier.TIER_5_PLUS_PLUS, true);
         }
      }
   }

   public static float statMultiplier(@Nullable ItemStack stack) {
      if (stack == null || stack.isEmpty() || !hasTierSystem(stack)) {
         return 1.0F;
      } else {
         return isIconic(stack) ? 1.15F : getTier(stack).statMult;
      }
   }

   public static int baseCapacityOf(@Nullable ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return 0;
      }

      if (stack.is(ModItems.CYBERDECK_CAPRI)) {
         return 44;
      }

      if (stack.is(ModItems.SANDEVISTAN)) {
         return 24;
      }

      if (stack.is(ModItems.SANDEVISTAN_DAVID)) {
         return 34;
      }

      CyberdeckTier deck = CyberdeckTier.fromStack(stack);
      if (deck != null) {
         return switch (deck) {
            case PARALINE -> 18;
            case RIPPLER -> 24;
            case CAPRI -> 44;
         };
      } else {
         KiroshiType kiroshi = KiroshiType.fromStack(stack);
         if (kiroshi != null) {
            return kiroshi == KiroshiType.BASIC ? 8 : 12;
         }

         MantisVariant mantis = MantisVariant.fromStack(stack);
         if (mantis != null) {
            return mantis == MantisVariant.PHYSICAL ? 16 : 18;
         }

         GorillaVariant gorilla = GorillaVariant.fromStack(stack);
         if (gorilla != null) {
            return gorilla == GorillaVariant.PHYSICAL ? 16 : 18;
         }

         MonowireVariant wire = MonowireVariant.fromStack(stack);
         if (wire != null) {
            return wire == MonowireVariant.PHYSICAL ? 14 : 16;
         }

         PlsVariant pls = PlsVariant.fromStack(stack);
         if (pls != null) {
            return switch (pls) {
               case PHYSICAL -> 10;
               case THERMAL -> 12;
               case ELECTRIC -> 14;
               case MAINE -> 12;
            };
         } else {
            if (stack.is(ModItems.FORTIFIED_ANKLES)) {
               return 12;
            }

            if (stack.is(ModItems.LEEROY_LIGAMENT_SYSTEM)) {
               return 14;
            }

            SkinImplantType skin = SkinImplantType.fromStack(stack);
            if (skin != null) {
               return switch (skin) {
                  case COGNITIVE_MESH -> 10;
                  case NANO_PLATING -> 12;
                  case CARAPACE -> 14;
               };
            } else {
               return ImplantSlot.isAnyImplant(stack) ? 10 : 0;
            }
         }
      }
   }

   public static int iconicCapacityPenalty(@Nullable ItemStack stack) {
      if (!isIconic(stack)) {
         return 0;
      } else {
         return stack.is(ModItems.SANDEVISTAN_DAVID) ? 6 : 4;
      }
   }

   public static int dynamicCapacityOf(@Nullable ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return 0;
      }

      if (isCapri(stack)) {
         return 44;
      }

      int base = baseCapacityOf(stack);
      if (base <= 0) {
         return 0;
      }

      if (!hasTierSystem(stack)) {
         return base;
      }

      CyberwareTier tier = getTier(stack);
      int scaled = Math.max(1, Math.round(base * tier.capacityMult));
      return scaled + iconicCapacityPenalty(stack);
   }

   public static int capacityAtTier(@Nullable ItemStack stack, CyberwareTier tier) {
      if (stack == null || stack.isEmpty()) {
         return 0;
      }

      if (isCapri(stack)) {
         return 44;
      }

      int base = baseCapacityOf(stack);
      if (base <= 0) {
         return 0;
      }

      int scaled = Math.max(1, Math.round(base * tier.capacityMult));
      return scaled + iconicCapacityPenalty(stack);
   }

   public static CyberwareUpgradeData buildData(ItemStack stack, CyberwareTier tier, boolean iconic) {
      int lvl = tier.ordinal();
      float factor = (lvl + 1) / 7.0F;
      if (iconic) {
         factor = 1.15F;
      }

      float hp = 0.0F;
      float blastRes = 0.0F;
      float meleeDmg = 0.0F;
      float meleeRes = 0.0F;
      if (stack.is(ImplantSlot.SKIN_IMPLANTS)) {
         hp = round1(0.6F + 3.4F * factor);
         blastRes = round1(1.0F + 6.5F * factor);
         meleeRes = round1(1.2F + 5.8F * factor);
      } else if (stack.is(ImplantSlot.ARMS_IMPLANTS)) {
         meleeDmg = round1(1.5F + 8.5F * factor);
         if (PlsVariant.fromStack(stack) != null) {
            blastRes = round1(1.5F + 7.5F * factor);
         } else {
            meleeRes = round1(0.8F + 4.2F * factor);
         }

         hp = round1(0.4F + 1.8F * factor);
      } else if (stack.is(ImplantSlot.IMPLANTS)) {
         hp = round1(0.8F + 3.2F * factor);
         meleeDmg = round1(1.0F + 6.0F * factor);
         blastRes = round1(0.8F + 4.2F * factor);
      } else if (stack.is(ImplantSlot.LEGS_IMPLANTS)) {
         hp = round1(0.5F + 2.5F * factor);
         blastRes = round1(1.0F + 5.0F * factor);
         meleeRes = round1(0.8F + 4.0F * factor);
      } else if (stack.is(ImplantSlot.HEAD_IMPLANTS)) {
         meleeDmg = round1(1.0F + 5.5F * factor);
         blastRes = round1(0.5F + 3.5F * factor);
         hp = round1(0.4F + 1.6F * factor);
      } else {
         hp = round1(0.5F + 2.0F * factor);
      }

      return new CyberwareUpgradeData(tier.ordinal(), iconic, hp, blastRes, meleeDmg, meleeRes);
   }

   private static float round1(float v) {
      return Math.round(v * 10.0F) / 10.0F;
   }

   public static int countComponents(@Nullable Player player, int componentTier) {
      if (player == null) {
         return 0;
      }

      Item target = CyberwareTier.componentItemForTier(componentTier);
      if (target == null) {
         return 0;
      }

      Inventory inv = player.getInventory();
      int total = 0;

      for (int i = 0; i < inv.getContainerSize(); i++) {
         ItemStack st = inv.getItem(i);
         if (!st.isEmpty() && st.is(target)) {
            total += st.getCount();
         }
      }

      return total;
   }

   public static int effectiveUpgradeCost(@Nullable Player player, CyberwareTier curTier) {
      if (!curTier.isMax() && curTier.upgradeCost > 0) {
         int discount = PerkManager.reputationUpgradeDiscount(player);
         return Math.max(1, curTier.upgradeCost - discount);
      } else {
         return 0;
      }
   }

   public static boolean hasEnoughComponents(@Nullable Player player, @Nullable ItemStack implant) {
      if (player == null || !canUpgrade(implant)) {
         return false;
      } else if (player.getAbilities().instabuild) {
         return true;
      } else {
         CyberwareTier cur = getTier(implant);
         CyberwareTier next = cur.next();
         if (!cur.isMax() && next != null && cur.upgradeCost > 0) {
            return PerkManager.reputation(player) < PerkManager.requiredReputationForTier(next)
               ? false
               : countComponents(player, cur.requiredComponentTier) >= effectiveUpgradeCost(player, cur);
         } else {
            return false;
         }
      }
   }

   public static boolean consumeComponents(ServerPlayer player, int componentTier, int count) {
      if (player.getAbilities().instabuild) {
         return true;
      }

      if (countComponents(player, componentTier) < count) {
         return false;
      }

      Item target = CyberwareTier.componentItemForTier(componentTier);
      if (target == null) {
         return false;
      }

      int remaining = count;
      Inventory inv = player.getInventory();

      for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
         ItemStack st = inv.getItem(i);
         if (!st.isEmpty() && st.is(target)) {
            int take = Math.min(remaining, st.getCount());
            st.shrink(take);
            remaining -= take;
         }
      }

      inv.setChanged();
      return remaining <= 0;
   }
}
