package com.smi7i.sandevistan;

import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

public final class RipperdocRecipes {
   public static final List<RipperdocRecipes.Recipe> ALL = List.of(
      new RipperdocRecipes.Recipe(
         "sandevistan",
         "ОС",
         ModItems.SANDEVISTAN,
         List.of(
            new RipperdocRecipes.Ingredient(Items.NETHERITE_INGOT, 1),
            new RipperdocRecipes.Ingredient(Items.DIAMOND, 4),
            new RipperdocRecipes.Ingredient(Items.REDSTONE, 16),
            new RipperdocRecipes.Ingredient(ModItems.ITEM_COMPONENT_TIER3, 12)
         )
      ),
      new RipperdocRecipes.Recipe(
         "cyberdeck_paraline",
         "ОС",
         ModItems.CYBERDECK_PARALINE,
         List.of(
            new RipperdocRecipes.Ingredient(Items.IRON_INGOT, 8),
            new RipperdocRecipes.Ingredient(Items.COPPER_INGOT, 8),
            new RipperdocRecipes.Ingredient(Items.REDSTONE, 12),
            new RipperdocRecipes.Ingredient(ModItems.ITEM_COMPONENT_TIER1, 10)
         )
      ),
      new RipperdocRecipes.Recipe(
         "cyberdeck_rippler",
         "ОС",
         ModItems.CYBERDECK_RIPPLER,
         List.of(
            new RipperdocRecipes.Ingredient(Items.DIAMOND, 3),
            new RipperdocRecipes.Ingredient(Items.GOLD_INGOT, 6),
            new RipperdocRecipes.Ingredient(Items.REDSTONE, 16),
            new RipperdocRecipes.Ingredient(ModItems.ITEM_COMPONENT_TIER3, 10)
         )
      ),
      new RipperdocRecipes.Recipe(
         "kiroshi_optics",
         "ОПТИКА",
         ModItems.KIROSHI_OPTICS,
         List.of(
            new RipperdocRecipes.Ingredient(Items.GLASS, 4),
            new RipperdocRecipes.Ingredient(Items.COPPER_INGOT, 6),
            new RipperdocRecipes.Ingredient(Items.REDSTONE, 8),
            new RipperdocRecipes.Ingredient(ModItems.ITEM_COMPONENT_TIER1, 8)
         )
      ),
      new RipperdocRecipes.Recipe(
         "kiroshi_sentry",
         "ОПТИКА",
         ModItems.KIROSHI_SENTRY,
         List.of(
            new RipperdocRecipes.Ingredient(Items.AMETHYST_SHARD, 4),
            new RipperdocRecipes.Ingredient(Items.GOLD_INGOT, 4),
            new RipperdocRecipes.Ingredient(Items.REDSTONE, 12),
            new RipperdocRecipes.Ingredient(ModItems.ITEM_COMPONENT_TIER2, 10)
         )
      ),
      new RipperdocRecipes.Recipe(
         "kiroshi_oracle",
         "ОПТИКА",
         ModItems.KIROSHI_ORACLE,
         List.of(
            new RipperdocRecipes.Ingredient(Items.ENDER_PEARL, 2),
            new RipperdocRecipes.Ingredient(Items.GOLD_INGOT, 6),
            new RipperdocRecipes.Ingredient(Items.REDSTONE, 12),
            new RipperdocRecipes.Ingredient(ModItems.ITEM_COMPONENT_TIER2, 10)
         )
      ),
      new RipperdocRecipes.Recipe(
         "kiroshi_basilisk",
         "ОПТИКА",
         ModItems.KIROSHI_BASILISK,
         List.of(
            new RipperdocRecipes.Ingredient(Items.DIAMOND, 2),
            new RipperdocRecipes.Ingredient(Items.GOLD_INGOT, 6),
            new RipperdocRecipes.Ingredient(Items.REDSTONE, 12),
            new RipperdocRecipes.Ingredient(ModItems.ITEM_COMPONENT_TIER3, 8)
         )
      ),
      new RipperdocRecipes.Recipe(
         "cognitive_mesh",
         "КОЖА",
         ModItems.COGNITIVE_MESH,
         List.of(
            new RipperdocRecipes.Ingredient(Items.COPPER_INGOT, 8),
            new RipperdocRecipes.Ingredient(Items.LAPIS_LAZULI, 8),
            new RipperdocRecipes.Ingredient(Items.REDSTONE, 10),
            new RipperdocRecipes.Ingredient(ModItems.ITEM_COMPONENT_TIER2, 8)
         )
      ),
      new RipperdocRecipes.Recipe(
         "carapace",
         "КОЖА",
         ModItems.CARAPACE,
         List.of(
            new RipperdocRecipes.Ingredient(Items.IRON_INGOT, 14),
            new RipperdocRecipes.Ingredient(Items.DIAMOND, 2),
            new RipperdocRecipes.Ingredient(ModItems.ITEM_COMPONENT_TIER2, 10)
         )
      ),
      new RipperdocRecipes.Recipe(
         "nano_plating",
         "КОЖА",
         ModItems.NANO_PLATING,
         List.of(
            new RipperdocRecipes.Ingredient(Items.IRON_INGOT, 10),
            new RipperdocRecipes.Ingredient(Items.GOLD_INGOT, 6),
            new RipperdocRecipes.Ingredient(Items.REDSTONE, 8),
            new RipperdocRecipes.Ingredient(ModItems.ITEM_COMPONENT_TIER2, 10)
         )
      ),
      new RipperdocRecipes.Recipe(
         "fortified_ankles",
         "НОГИ",
         ModItems.FORTIFIED_ANKLES,
         List.of(
            new RipperdocRecipes.Ingredient(Items.IRON_INGOT, 10),
            new RipperdocRecipes.Ingredient(Items.COPPER_INGOT, 6),
            new RipperdocRecipes.Ingredient(Items.PISTON, 2),
            new RipperdocRecipes.Ingredient(ModItems.ITEM_COMPONENT_TIER1, 10)
         )
      ),
      new RipperdocRecipes.Recipe(
         "leeroy_ligament_system",
         "НОГИ",
         ModItems.LEEROY_LIGAMENT_SYSTEM,
         List.of(
            new RipperdocRecipes.Ingredient(Items.GOLD_INGOT, 6),
            new RipperdocRecipes.Ingredient(Items.COPPER_INGOT, 8),
            new RipperdocRecipes.Ingredient(Items.REDSTONE, 12),
            new RipperdocRecipes.Ingredient(ModItems.ITEM_COMPONENT_TIER2, 10)
         )
      ),
      new RipperdocRecipes.Recipe(
         "mantis_blades",
         "РУКИ",
         ModItems.MANTIS_BLADES,
         List.of(
            new RipperdocRecipes.Ingredient(Items.IRON_INGOT, 12),
            new RipperdocRecipes.Ingredient(Items.DIAMOND, 2),
            new RipperdocRecipes.Ingredient(ModItems.ITEM_COMPONENT_TIER2, 10)
         )
      ),
      new RipperdocRecipes.Recipe(
         "mantis_blades_thermal",
         "РУКИ",
         ModItems.MANTIS_BLADES_THERMAL,
         List.of(
            new RipperdocRecipes.Ingredient(Items.IRON_INGOT, 10),
            new RipperdocRecipes.Ingredient(Items.BLAZE_POWDER, 6),
            new RipperdocRecipes.Ingredient(Items.GOLD_INGOT, 4),
            new RipperdocRecipes.Ingredient(ModItems.ITEM_COMPONENT_TIER3, 8)
         )
      ),
      new RipperdocRecipes.Recipe(
         "mantis_blades_electric",
         "РУКИ",
         ModItems.MANTIS_BLADES_ELECTRIC,
         List.of(
            new RipperdocRecipes.Ingredient(Items.IRON_INGOT, 10),
            new RipperdocRecipes.Ingredient(Items.COPPER_INGOT, 10),
            new RipperdocRecipes.Ingredient(Items.REDSTONE, 12),
            new RipperdocRecipes.Ingredient(ModItems.ITEM_COMPONENT_TIER3, 8)
         )
      ),
      new RipperdocRecipes.Recipe(
         "gorilla_arms",
         "РУКИ",
         ModItems.GORILLA_ARMS,
         List.of(
            new RipperdocRecipes.Ingredient(Items.IRON_INGOT, 14),
            new RipperdocRecipes.Ingredient(Items.PISTON, 2),
            new RipperdocRecipes.Ingredient(ModItems.ITEM_COMPONENT_TIER2, 10)
         )
      ),
      new RipperdocRecipes.Recipe(
         "gorilla_arms_thermal",
         "РУКИ",
         ModItems.GORILLA_ARMS_THERMAL,
         List.of(
            new RipperdocRecipes.Ingredient(Items.IRON_INGOT, 12),
            new RipperdocRecipes.Ingredient(Items.BLAZE_POWDER, 6),
            new RipperdocRecipes.Ingredient(Items.GOLD_INGOT, 4),
            new RipperdocRecipes.Ingredient(ModItems.ITEM_COMPONENT_TIER3, 8)
         )
      ),
      new RipperdocRecipes.Recipe(
         "gorilla_arms_electric",
         "РУКИ",
         ModItems.GORILLA_ARMS_ELECTRIC,
         List.of(
            new RipperdocRecipes.Ingredient(Items.IRON_INGOT, 12),
            new RipperdocRecipes.Ingredient(Items.COPPER_INGOT, 10),
            new RipperdocRecipes.Ingredient(Items.REDSTONE, 12),
            new RipperdocRecipes.Ingredient(ModItems.ITEM_COMPONENT_TIER3, 8)
         )
      ),
      new RipperdocRecipes.Recipe(
         "monowire",
         "РУКИ",
         ModItems.MONOWIRE,
         List.of(
            new RipperdocRecipes.Ingredient(Items.COPPER_INGOT, 10),
            new RipperdocRecipes.Ingredient(Items.GOLD_INGOT, 4),
            new RipperdocRecipes.Ingredient(Items.REDSTONE, 10),
            new RipperdocRecipes.Ingredient(ModItems.ITEM_COMPONENT_TIER2, 10)
         )
      ),
      new RipperdocRecipes.Recipe(
         "monowire_thermal",
         "РУКИ",
         ModItems.MONOWIRE_THERMAL,
         List.of(
            new RipperdocRecipes.Ingredient(Items.COPPER_INGOT, 8),
            new RipperdocRecipes.Ingredient(Items.BLAZE_POWDER, 6),
            new RipperdocRecipes.Ingredient(Items.REDSTONE, 10),
            new RipperdocRecipes.Ingredient(ModItems.ITEM_COMPONENT_TIER3, 8)
         )
      ),
      new RipperdocRecipes.Recipe(
         "monowire_electric",
         "РУКИ",
         ModItems.MONOWIRE_ELECTRIC,
         List.of(
            new RipperdocRecipes.Ingredient(Items.COPPER_INGOT, 12),
            new RipperdocRecipes.Ingredient(Items.AMETHYST_SHARD, 4),
            new RipperdocRecipes.Ingredient(Items.REDSTONE, 12),
            new RipperdocRecipes.Ingredient(ModItems.ITEM_COMPONENT_TIER3, 8)
         )
      ),
      new RipperdocRecipes.Recipe(
         "pls_physical",
         "РУКИ",
         ModItems.PLS_PHYSICAL,
         List.of(
            new RipperdocRecipes.Ingredient(Items.IRON_INGOT, 12),
            new RipperdocRecipes.Ingredient(Items.TNT, 2),
            new RipperdocRecipes.Ingredient(Items.REDSTONE, 8),
            new RipperdocRecipes.Ingredient(ModItems.ITEM_COMPONENT_TIER2, 12)
         )
      ),
      new RipperdocRecipes.Recipe(
         "pls_thermal",
         "РУКИ",
         ModItems.PLS_THERMAL,
         List.of(
            new RipperdocRecipes.Ingredient(Items.IRON_INGOT, 10),
            new RipperdocRecipes.Ingredient(Items.TNT, 2),
            new RipperdocRecipes.Ingredient(Items.BLAZE_POWDER, 6),
            new RipperdocRecipes.Ingredient(ModItems.ITEM_COMPONENT_TIER3, 10)
         )
      ),
      new RipperdocRecipes.Recipe(
         "pls_electric",
         "РУКИ",
         ModItems.PLS_ELECTRIC,
         List.of(
            new RipperdocRecipes.Ingredient(Items.IRON_INGOT, 10),
            new RipperdocRecipes.Ingredient(Items.TNT, 2),
            new RipperdocRecipes.Ingredient(Items.COPPER_INGOT, 10),
            new RipperdocRecipes.Ingredient(ModItems.ITEM_COMPONENT_TIER3, 10)
         )
      )
   );

   private RipperdocRecipes() {
   }

   @Nullable
   public static RipperdocRecipes.Recipe byId(String id) {
      for (RipperdocRecipes.Recipe r : ALL) {
         if (r.id().equals(id)) {
            return r;
         }
      }

      return null;
   }

   public static int countItem(@Nullable Player player, Item item) {
      if (player == null) {
         return 0;
      }

      Inventory inv = player.getInventory();
      int total = 0;

      for (int i = 0; i < inv.getContainerSize(); i++) {
         ItemStack st = inv.getItem(i);
         if (!st.isEmpty() && st.is(item)) {
            total += st.getCount();
         }
      }

      return total;
   }

   public static boolean meetsReputation(@Nullable Player player, @Nullable RipperdocRecipes.Recipe recipe) {
      if (player == null || recipe == null) {
         return false;
      } else {
         return player.getAbilities().instabuild ? true : PerkManager.reputation(player) >= recipe.requiredReputation();
      }
   }

   public static boolean hasIngredients(@Nullable Player player, @Nullable RipperdocRecipes.Recipe recipe) {
      if (player != null && recipe != null) {
         if (player.getAbilities().instabuild) {
            return true;
         }

         for (RipperdocRecipes.Ingredient ing : recipe.ingredients()) {
            if (countItem(player, ing.item()) < ing.count()) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public static boolean canCraft(@Nullable Player player, @Nullable RipperdocRecipes.Recipe recipe) {
      return meetsReputation(player, recipe) && hasIngredients(player, recipe);
   }

   public static void onCraftRequest(ServerPlayer player, String recipeId) {
      if (player != null && player.isAlive() && !player.isSpectator()) {
         RipperdocRecipes.Recipe recipe = byId(recipeId);
         if (recipe != null && canCraft(player, recipe)) {
            ItemStack preview = recipe.createTier1Result();
            if (!CyberwareUpgradeHelper.isIconic(preview) && !CyberwareUpgradeHelper.isCapri(preview)) {
               if (!player.getAbilities().instabuild) {
                  for (RipperdocRecipes.Ingredient ing : recipe.ingredients()) {
                     consumeItem(player, ing.item(), ing.count());
                  }

                  player.getInventory().setChanged();
                  player.inventoryMenu.broadcastChanges();
               }

               if (!player.getInventory().add(preview)) {
                  player.drop(preview, false);
               }

               ServerLevel level = (ServerLevel)player.level();
               level.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.55F, 1.35F);
               level.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.65F, 1.45F);
               level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.15, player.getZ(), 12, 0.35, 0.3, 0.35, 0.08);
            }
         } else {
            player.level().playSound(null, player.getX(), player.getY() + 1.0, player.getZ(), ModSounds.QUICKHACK_FAIL, SoundSource.PLAYERS, 0.65F, 0.85F);
         }
      }
   }

   private static void consumeItem(ServerPlayer player, Item item, int count) {
      int remaining = count;
      Inventory inv = player.getInventory();

      for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
         ItemStack st = inv.getItem(i);
         if (!st.isEmpty() && st.is(item)) {
            int take = Math.min(remaining, st.getCount());
            st.shrink(take);
            remaining -= take;
         }
      }
   }

   public record Ingredient(Item item, int count) {
   }

   public record Recipe(String id, String categoryBadge, Item result, List<RipperdocRecipes.Ingredient> ingredients) {
      public int requiredReputation() {
         for (RipperdocRecipes.Ingredient ing : this.ingredients) {
            if (ing.item() == ModItems.ITEM_COMPONENT_TIER3) {
               return 20;
            }
         }

         return 0;
      }

      public ItemStack createTier1Result() {
         ItemStack stack = new ItemStack(this.result);
         CyberwareUpgradeData data = CyberwareUpgradeHelper.buildData(stack, CyberwareTier.TIER_1, false);
         stack.set(ModDataComponents.CYBERWARE_UPGRADE, data);
         return stack;
      }
   }
}
