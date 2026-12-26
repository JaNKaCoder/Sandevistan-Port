package com.smi7i.sandevistan;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.core.HolderLookup;
import org.jetbrains.annotations.Nullable;

public final class CyberwareWorldState extends SavedData {
   public static final String ID_SANDEVISTAN_DAVID = "sandevistan_david";
   public static final String ID_PLS_MAINE = "pls_maine";
   public static final List<String> ALL_UNIQUE_EDGERUNNERS = List.of("sandevistan_david", "pls_maine");
   public static final Codec<CyberwareWorldState> CODEC = RecordCodecBuilder.create(
      inst -> inst.group(
            Codec.STRING.listOf().optionalFieldOf("claimed_unique_implants", List.of()).forGetter(s -> new ArrayList<>(s.claimedUniqueImplants)),
            Codec.BOOL.optionalFieldOf("capri_spawned", false).forGetter(s -> s.capriSpawned),
            Codec.BOOL.optionalFieldOf("capri_found", false).forGetter(s -> s.capriFound),
            BlockPos.CODEC.optionalFieldOf("capri_stash_pos").forGetter(s -> Optional.ofNullable(s.capriStashPos))
         )
         .apply(inst, CyberwareWorldState::new)
   );
   public static final Factory<CyberwareWorldState> TYPE = new Factory<>(
      CyberwareWorldState::new,
      (tag, registries) -> CODEC.parse(NbtOps.INSTANCE, tag).result().orElseGet(CyberwareWorldState::new),
      null
   );
   private final Set<String> claimedUniqueImplants;
   private boolean capriSpawned;
   private boolean capriFound;
   @Nullable
   private BlockPos capriStashPos;

   public CyberwareWorldState() {
      this.claimedUniqueImplants = new HashSet<>();
      this.capriSpawned = false;
      this.capriFound = false;
      this.capriStashPos = null;
   }

   private CyberwareWorldState(List<String> claimed, boolean capriSpawned, boolean capriFound, Optional<BlockPos> capriPos) {
      this.claimedUniqueImplants = new HashSet<>(claimed);
      this.capriSpawned = capriSpawned;
      this.capriFound = capriFound;
      this.capriStashPos = capriPos.orElse(null);
   }

   public static CyberwareWorldState get(MinecraftServer server) {
      return server.overworld().getDataStorage().computeIfAbsent(TYPE, "sandevistan_cyberware_world_state");
   }

   @Override
   public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
      return (CompoundTag)CODEC.encodeStart(NbtOps.INSTANCE, this).result().orElseGet(CompoundTag::new);
   }

   public boolean isUniqueClaimed(String id) {
      return this.claimedUniqueImplants.contains(id);
   }

   public boolean tryClaimUniqueImplant(String id) {
      if (this.claimedUniqueImplants.add(id)) {
         this.setDirty();
         return true;
      } else {
         return false;
      }
   }

   public void markUniqueClaimed(String id) {
      if (this.claimedUniqueImplants.add(id)) {
         this.setDirty();
      }
   }

   public ItemStack claimNextUniqueEdgerunner(RandomSource random) {
      List<String> available = new ArrayList<>();

      for (String id : ALL_UNIQUE_EDGERUNNERS) {
         if (!this.claimedUniqueImplants.contains(id)) {
            available.add(id);
         }
      }

      if (available.isEmpty()) {
         return ItemStack.EMPTY;
      }

      String chosen = available.get(random.nextInt(available.size()));
      return !this.tryClaimUniqueImplant(chosen) ? ItemStack.EMPTY : createUniqueStack(chosen);
   }

   public static ItemStack createUniqueStack(String id) {
      ItemStack stack = switch (id) {
         case "sandevistan_david" -> new ItemStack(ModItems.SANDEVISTAN_DAVID);
         case "pls_maine" -> new ItemStack(ModItems.PLS_MAINE);
         default -> ItemStack.EMPTY;
      };
      if (!stack.isEmpty()) {
         CyberwareUpgradeData data = CyberwareUpgradeHelper.buildData(stack, CyberwareTier.TIER_5_PLUS_PLUS, true);
         stack.set(ModDataComponents.CYBERWARE_UPGRADE, data);
      }

      return stack;
   }

   @Nullable
   public static String uniqueIdOf(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return null;
      } else if (stack.is(ModItems.SANDEVISTAN_DAVID)) {
         return "sandevistan_david";
      } else {
         return stack.is(ModItems.PLS_MAINE) ? "pls_maine" : null;
      }
   }

   public boolean isCapriSpawned() {
      return this.capriSpawned;
   }

   public boolean isCapriFound() {
      return this.capriFound;
   }

   @Nullable
   public BlockPos getCapriStashPos() {
      return this.capriStashPos;
   }

   public void markCapriSpawned(BlockPos pos) {
      this.capriSpawned = true;
      this.capriStashPos = pos.immutable();
      this.setDirty();
   }

   public void markCapriFound() {
      if (!this.capriFound || !this.capriSpawned) {
         this.capriFound = true;
         this.capriSpawned = true;
         this.setDirty();
      }
   }
}
