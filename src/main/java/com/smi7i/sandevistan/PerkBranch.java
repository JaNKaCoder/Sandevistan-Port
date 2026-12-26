package com.smi7i.sandevistan;

public enum PerkBranch {
   BODY("body", 16731195),
   REFLEX("reflex", 2943221),
   TECH("tech", 16107576),
   INTELLIGENCE("intelligence", 12081407),
   COOL("cool", 2683552);

   public final String id;
   public final int accentRgb;

   PerkBranch(String id, int accentRgb) {
      this.id = id;
      this.accentRgb = accentRgb;
   }

   public String translationKey() {
      return "perk.branch.sandevistan." + this.id;
   }

   public PerkBranch next() {
      PerkBranch[] all = values();
      return all[(this.ordinal() + 1) % all.length];
   }

   public PerkBranch prev() {
      PerkBranch[] all = values();
      return all[(this.ordinal() - 1 + all.length) % all.length];
   }

   public enum Tier {
      ROOKIE(0, "rookie"),
      PRO(1, "pro"),
      PHENOM(2, "phenom"),
      LEGEND(3, "legend");

      public final int index;
      public final String id;

      Tier(int index, String id) {
         this.index = index;
         this.id = id;
      }

      public String translationKey() {
         return "perk.tier.sandevistan." + this.id;
      }
   }
}
