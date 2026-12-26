package com.smi7i.sandevistan;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record PerkData(int streetCred, int perkPoints, Map<String, Integer> perkRanks, int xpMilestone, int reputation) {
   public static final int CRED_PER_LEVEL = 100;
   public static final int MAX_REPUTATION = 100;
   public static final PerkData EMPTY = new PerkData(0, 0, Map.of(), 0, 0);
   public static final Codec<PerkData> CODEC = RecordCodecBuilder.create(
      inst -> inst.group(
            Codec.INT.optionalFieldOf("street_cred", 0).forGetter(PerkData::streetCred),
            Codec.INT.optionalFieldOf("perk_points", 0).forGetter(PerkData::perkPoints),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("perk_ranks", Map.of()).forGetter(PerkData::perkRanks),
            Codec.INT.optionalFieldOf("xp_milestone", 0).forGetter(PerkData::xpMilestone),
            Codec.INT.optionalFieldOf("reputation", -1).forGetter(PerkData::reputation)
         )
         .apply(inst, (cred, pts, map, xpM, rep) -> {
            int safeCred = Math.max(0, cred);
            int safeRep = rep < 0 ? Math.min(100, safeCred / 15) : Math.max(0, Math.min(100, rep));
            return new PerkData(safeCred, Math.max(0, pts), Map.copyOf(map), Math.max(0, xpM), safeRep);
         })
   );
   public static final StreamCodec<RegistryFriendlyByteBuf, PerkData> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT,
      PerkData::streetCred,
      ByteBufCodecs.VAR_INT,
      PerkData::perkPoints,
      ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_INT),
      d -> new HashMap<>(d.perkRanks),
      ByteBufCodecs.VAR_INT,
      PerkData::xpMilestone,
      ByteBufCodecs.VAR_INT,
      PerkData::reputation,
      (cred, pts, map, xpM, rep) -> new PerkData(
         Math.max(0, cred), Math.max(0, pts), Collections.unmodifiableMap(map), Math.max(0, xpM), Math.max(0, Math.min(100, rep))
      )
   );

   public int streetCredLevel() {
      return Math.max(1, 1 + this.streetCred / 100);
   }

   public int credIntoCurrentLevel() {
      return this.streetCred % 100;
   }

   public float credProgress() {
      return this.credIntoCurrentLevel() / 100.0F;
   }

   public float reputationProgress() {
      return Math.max(0.0F, Math.min(1.0F, this.reputation / 100.0F));
   }

   public int rankOf(PerkNode node) {
      return this.perkRanks.getOrDefault(node.id, 0);
   }

   public int totalSpentPoints() {
      int sum = 0;

      for (int v : this.perkRanks.values()) {
         sum += Math.max(0, v);
      }

      return sum;
   }

   public int pointsInBranch(PerkBranch branch) {
      int sum = 0;

      for (PerkNode node : PerkNode.values()) {
         if (node.branch == branch) {
            sum += this.rankOf(node);
         }
      }

      return sum;
   }

   public boolean meetsRequirements(PerkNode node) {
      PerkNode parent = node.parent();
      if (parent != null) {
         int pRank = this.rankOf(parent);
         if (pRank < parent.maxRank) {
            return false;
         }
      }

      return this.pointsInBranch(node.branch) >= node.minBranchPoints;
   }

   public boolean canUpgrade(PerkNode node) {
      return this.perkPoints > 0 && this.rankOf(node) < node.maxRank && this.meetsRequirements(node);
   }

   public PerkData withUpgrade(PerkNode node) {
      if (!this.canUpgrade(node)) {
         return this;
      }

      Map<String, Integer> next = new HashMap<>(this.perkRanks);
      next.put(node.id, this.rankOf(node) + 1);
      return new PerkData(this.streetCred, this.perkPoints - 1, Collections.unmodifiableMap(next), this.xpMilestone, this.reputation);
   }

   public PerkData withRespec() {
      int refunded = this.totalSpentPoints();
      return refunded <= 0 ? this : new PerkData(this.streetCred, this.perkPoints + refunded, Map.of(), this.xpMilestone, this.reputation);
   }

   public PerkData withAddedCred(int delta) {
      if (delta <= 0) {
         return this;
      }

      int oldLvl = this.streetCred / 100;
      int newCred = this.streetCred + delta;
      int newLvl = newCred / 100;
      int gainedPoints = Math.max(0, newLvl - oldLvl);
      return new PerkData(newCred, this.perkPoints + gainedPoints, this.perkRanks, this.xpMilestone, this.reputation);
   }

   public PerkData withAddedReputation(int delta) {
      return delta > 0 && this.reputation < 100
         ? new PerkData(this.streetCred, this.perkPoints, this.perkRanks, this.xpMilestone, Math.min(100, this.reputation + delta))
         : this;
   }

   public PerkData withReputation(int value) {
      return new PerkData(this.streetCred, this.perkPoints, this.perkRanks, this.xpMilestone, Math.max(0, Math.min(100, value)));
   }

   public PerkData withAddedPerkPoints(int delta) {
      return delta <= 0 ? this : new PerkData(this.streetCred, this.perkPoints + delta, this.perkRanks, this.xpMilestone, this.reputation);
   }

   public PerkData withXpMilestone(int newMilestone, int gainedPoints) {
      return new PerkData(this.streetCred, this.perkPoints + Math.max(0, gainedPoints), this.perkRanks, newMilestone, this.reputation);
   }
}
