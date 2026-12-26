package com.smi7i.sandevistan.mob;

public enum MobArmImplant {
   PLS,
   MANTIS,
   GORILLA,
   MONOWIRE;

   public static MobArmImplant byOrdinal(int ord) {
      MobArmImplant[] vals = values();
      return ord >= 0 && ord < vals.length ? vals[ord] : PLS;
   }

   public enum BackImplant {
      NONE,
      SANDEVISTAN,
      SANDEVISTAN_DAVID;
   }
}
