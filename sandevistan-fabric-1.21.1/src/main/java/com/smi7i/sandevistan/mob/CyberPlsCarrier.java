package com.smi7i.sandevistan.mob;

import com.smi7i.sandevistan.PlsVariant;

public interface CyberPlsCarrier {
   PlsVariant getPlsVariant();

   boolean isPlsDeployed();

   float getPlsChargeProgress();

   float getPlsRecoilProgress();
}
