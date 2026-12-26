package com.smi7i.sandevistan.client;

import net.minecraft.resources.ResourceLocation;

public final class CapriSprites {
   public static final int TEX_W = 1254;
   public static final int TEX_H = 1254;
   public static final ResourceLocation INTRO_01_SIGNAL = gui("01-signal.png");
   public static final ResourceLocation INTRO_02_GAZE = gui("02-gaze.png");
   public static final ResourceLocation INTRO_03_ARRIVAL = gui("03-arrival.png");
   public static final ResourceLocation INTRO_04_LANDING = gui("04-landing.png");
   public static final ResourceLocation INTRO_05_GREETING = gui("05-greeting.png");
   public static final ResourceLocation INTRO_06_WINK = gui("06-wink.png");
   public static final ResourceLocation INTRO_07_READY = gui("07-ready.png");
   public static final ResourceLocation[] INTRO_FRAMES = new ResourceLocation[]{
      INTRO_01_SIGNAL, INTRO_02_GAZE, INTRO_03_ARRIVAL, INTRO_04_LANDING, INTRO_05_GREETING, INTRO_06_WINK, INTRO_07_READY
   };
   public static final ResourceLocation NEUTRAL = gui("capri-neutral.png");
   public static final ResourceLocation IDLE_SMIRK = gui("capri-idle-smirk.png");
   public static final ResourceLocation DOCK_RIGHT = gui("capri-dock-right.png");
   public static final ResourceLocation DOCK_LEFT = gui("capri-dock-left.png");
   public static final ResourceLocation WINK_HALF = gui("capri-idle-wink_half.png");
   public static final ResourceLocation WINK_CLOSED = gui("capri-idle-wink_closed.png");
   public static final ResourceLocation MOUTH_SMALL = gui("capri-idle-mouth_small.png");
   public static final ResourceLocation MOUTH_ROUND = gui("capri-idle-mouth_round.png");
   public static final ResourceLocation MOUTH_WIDE = gui("capri-idle-mouth_wide.png");
   public static final ResourceLocation[] LIPSYNC_FRAMES = new ResourceLocation[]{IDLE_SMIRK, MOUTH_SMALL, MOUTH_ROUND, MOUTH_WIDE};
   public static final ResourceLocation THINKING = gui("capri-idle-thinking.png");
   public static final ResourceLocation LOOK_UP = gui("capri-idle-look_up.png");
   public static final ResourceLocation LOOK_RIGHT = gui("capri-idle-look_right.png");
   public static final ResourceLocation SURPRISED = gui("capri-idle-surprised.png");
   public static final ResourceLocation SURPRISED_CLOSED = gui("capri-idle-surprised_closed.png");
   public static final ResourceLocation CROUCH = gui("capri-crouch.png");
   public static final ResourceLocation SKEPTICAL = gui("capri-idle-skeptical.png");
   public static final ResourceLocation SAD = gui("capri-idle-sad.png");
   public static final ResourceLocation CEILING = gui("capri-ceiling.png");
   public static final ResourceLocation CEILING_UPSIDE = gui("capri-ceiling-upside-down.png");
   public static final ResourceLocation SIT_EDGE = gui("capri-sit-edge.png");
   public static final ResourceLocation SIT_FLOOR = gui("capri-sit-floor.png");
   public static final ResourceLocation SLEEPY = gui("capri-idle-sleepy.png");
   public static final ResourceLocation SLEEP = gui("capri-sleep.png");

   private CapriSprites() {
   }

   private static ResourceLocation gui(String fileName) {
      return ResourceLocation.fromNamespaceAndPath("sandevistan", "textures/gui/" + fileName);
   }
}
