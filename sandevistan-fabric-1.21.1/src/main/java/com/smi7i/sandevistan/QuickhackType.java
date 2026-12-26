package com.smi7i.sandevistan;

import java.util.ArrayList;
import java.util.List;
import org.jetbrains.annotations.Nullable;

public enum QuickhackType {
   SHORT_CIRCUIT("short_circuit", "ЗАМЫКАНИЕ", "ЭЛЕКТРО-ШОК", 3, 0.06F, 2943231, true, false),
   OVERHEAT("overheat", "ПЕРЕГРЕВ", "ТЕРМО-ОЖОГ", 2, 0.04F, 16738836, true, false),
   CONTAGION("contagion", "ЗАРАЖЕНИЕ", "ВИРУС 5м", 4, 0.08F, 5963580, true, false),
   CYBERPSYCHOSIS("cyberpsychosis", "КИБЕРПСИХОЗ", "УЛЬТ // 12с", 8, 0.2F, 16722005, false, false),
   BLACKWALL_GATEWAY("blackwall_gateway", "ВРАТА ЧЁРНОГО ЗАСЛОНА", "ЧЁРНЫЙ ЗАСЛОН // ЦЕПЬ", 6, 0.16F, 16718908, true, true);

   public final String id;
   public final String ruName;
   public final String shortTag;
   public final int ramCost;
   public final float neuralLoad;
   public final int color;
   public final boolean combat;
   public final boolean capriOnly;

   QuickhackType(String id, String ruName, String shortTag, int ramCost, float neuralLoad, int color, boolean combat, boolean capriOnly) {
      this.id = id;
      this.ruName = ruName;
      this.shortTag = shortTag;
      this.ramCost = ramCost;
      this.neuralLoad = neuralLoad;
      this.color = color;
      this.combat = combat;
      this.capriOnly = capriOnly;
   }

   public boolean isAvailableFor(@Nullable CyberdeckTier tier) {
      return tier == null ? false : !this.capriOnly || tier == CyberdeckTier.CAPRI;
   }

   public static List<QuickhackType> availableFor(@Nullable CyberdeckTier tier) {
      List<QuickhackType> list = new ArrayList<>();

      for (QuickhackType q : values()) {
         if (q.isAvailableFor(tier)) {
            list.add(q);
         }
      }

      return list;
   }

   public static QuickhackType byOrdinal(int ord) {
      QuickhackType[] vals = values();
      return ord >= 0 && ord < vals.length ? vals[ord] : SHORT_CIRCUIT;
   }
}
