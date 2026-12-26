package com.smi7i.sandevistan.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.smi7i.sandevistan.Sandevistan;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

public final class SandevistanConfig {
   public float filterStrength = 1.0F;
   public float soundVolume = 1.0F;
   public float afterimageSeconds = 2.5F;
   public int afterimageCount = 60;
   public AfterimagePalette afterimagePalette = AfterimagePalette.ORIGINAL;
   public float glowStrength = 1.0F;
   public boolean soulMode = true;
   public boolean hitEffects = true;
   public boolean slowWorldSounds = true;
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static SandevistanConfig instance;

   public static SandevistanConfig get() {
      if (instance == null) {
         load();
      }

      return instance;
   }

   public AfterimagePalette effectiveAfterimagePalette() {
      return this.afterimagePalette == null ? AfterimagePalette.ORIGINAL : this.afterimagePalette;
   }

   private static Path path() {
      return FabricLoader.getInstance().getConfigDir().resolve("sandevistan.json");
   }

   public static void load() {
      try {
         Path p = path();
         if (Files.exists(p)) {
            try (Reader r = Files.newBufferedReader(p)) {
               instance = (SandevistanConfig)GSON.fromJson(r, SandevistanConfig.class);
            }
         }
      } catch (Exception e) {
         Sandevistan.LOGGER.warn("Sandevistan: не удалось прочитать настройки, беру стандартные", e);
      }

      if (instance == null) {
         instance = new SandevistanConfig();
      }
   }

   public static void save() {
      try (Writer w = Files.newBufferedWriter(path())) {
         GSON.toJson(get(), w);
      } catch (Exception e) {
         Sandevistan.LOGGER.warn("Sandevistan: не удалось сохранить настройки", e);
      }
   }
}
