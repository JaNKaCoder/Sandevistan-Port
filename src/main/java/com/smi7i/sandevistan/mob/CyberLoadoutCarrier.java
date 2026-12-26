package com.smi7i.sandevistan.mob;

import com.smi7i.sandevistan.GorillaVariant;
import com.smi7i.sandevistan.MantisVariant;
import com.smi7i.sandevistan.MonowireVariant;
import com.smi7i.sandevistan.PlsVariant;

public interface CyberLoadoutCarrier {
   MobArmImplant getArmImplant();

   int getArmElement();

   boolean isArmDeployed();

   float getArmChargeProgress();

   float getArmActionPulse();

   default MobArmImplant.BackImplant getBackImplant() {
      return MobArmImplant.BackImplant.NONE;
   }

   default boolean isBackImplantActive() {
      return false;
   }

   default PlsVariant getPlsVariant() {
      return PlsVariant.byOrdinal(this.getArmElement());
   }

   default MantisVariant getMantisVariant() {
      int e = this.getArmElement();
      if (e == 1) {
         return MantisVariant.THERMAL;
      } else {
         return e == 2 ? MantisVariant.ELECTRIC : MantisVariant.PHYSICAL;
      }
   }

   default GorillaVariant getGorillaVariant() {
      return GorillaVariant.byOrdinal(Math.min(2, Math.max(0, this.getArmElement())));
   }

   default MonowireVariant getMonowireVariant() {
      return MonowireVariant.byOrdinal(Math.min(2, Math.max(0, this.getArmElement())));
   }
}
