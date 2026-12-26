package com.smi7i.sandevistan;

import net.minecraft.sounds.SoundEvent;

public enum CapriCue {
   INTRO("capri_intro", CapriEmotion.SMIRK, 4000, true, false),
   INTRO_ALT("capri_intro_alt", CapriEmotion.WINK, 4000, true, false),
   SCAN("capri_scan", CapriEmotion.STEALTH, 2500, false, false),
   TARGET("capri_target", CapriEmotion.EXCITED, 3500, false, false),
   LAUGH("capri_laugh", CapriEmotion.GLITCH, 3500, true, true),
   BUFF("capri_buff", CapriEmotion.EXCITED, 4000, true, false),
   INTERCEPT("capri_intercept", CapriEmotion.WINK, 5000, true, true),
   GLITCH("capri_glitch", CapriEmotion.GLITCH, 4500, true, true);

   public final String id;
   public final CapriEmotion emotion;
   public final int durationMs;
   public final boolean defaultHolo;
   public final boolean highPriority;

   CapriCue(String id, CapriEmotion emotion, int durationMs, boolean defaultHolo, boolean highPriority) {
      this.id = id;
      this.emotion = emotion;
      this.durationMs = durationMs;
      this.defaultHolo = defaultHolo;
      this.highPriority = highPriority;
   }

   public String textKey() {
      return "capri.sandevistan." + this.id;
   }

   public SoundEvent soundEvent() {
      return switch (this) {
         case INTRO -> ModSounds.CAPRI_INTRO;
         case INTRO_ALT -> ModSounds.CAPRI_INTRO_ALT;
         case SCAN -> ModSounds.CAPRI_SCAN;
         case TARGET -> ModSounds.CAPRI_TARGET;
         case LAUGH -> ModSounds.CAPRI_LAUGH;
         case BUFF -> ModSounds.CAPRI_BUFF;
         case INTERCEPT -> ModSounds.CAPRI_INTERCEPT;
         case GLITCH -> ModSounds.CAPRI_GLITCH;
      };
   }

   public static CapriCue byOrdinal(int ord) {
      CapriCue[] all = values();
      return ord >= 0 && ord < all.length ? all[ord] : INTRO;
   }
}
