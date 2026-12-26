package com.smi7i.sandevistan.client.compat;

import com.smi7i.sandevistan.Sandevistan;
import net.fabricmc.loader.api.FabricLoader;

public final class EmfCompat {
   private EmfCompat() {
   }

   public static void init() {
      if (FabricLoader.getInstance().isModLoaded("entity_model_features")) {
         try {
            EmfCompatImpl.register();
         } catch (Throwable t) {
            Sandevistan.LOGGER.warn("Sandevistan: не удалось подключить совместимость с EMF", t);
         }
      }
   }
}
