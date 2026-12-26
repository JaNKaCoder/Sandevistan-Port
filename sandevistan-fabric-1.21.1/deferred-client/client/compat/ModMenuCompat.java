package com.smi7i.sandevistan.client.compat;

import com.smi7i.sandevistan.client.SandevistanConfigScreen;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

public class ModMenuCompat implements ModMenuApi {
   public ConfigScreenFactory<?> getModConfigScreenFactory() {
      return SandevistanConfigScreen::new;
   }
}
