package com.smi7i.sandevistan.client;

import com.smi7i.sandevistan.CyberdeckServer;
import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.SandevistanManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import com.smi7i.sandevistan.shim.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import com.smi7i.sandevistan.shim.GuiGraphicsExtractor;
import net.minecraft.resources.ResourceLocation;

public class SandevistanGlitchHud {
   private static final long GLITCH_FRAME_MS = 70L;
   private static final int MAX_BARS = 8;
   private static final float TEXT_CHANCE = 0.45F;
   private static final int MAX_PANELS = 3;
   private static final float PANEL_CHANCE = 0.12F;
   private static final int PANEL_LIFE_MIN = 14;
   private static final int PANEL_LIFE_MAX = 36;
   public static final int RED = 16724032;
   public static final int GREEN = 3800938;
   private static final String[] ERRORS = new String[]{
      "SYSTEM OVERHEAT",
      "ERROR 0x5D3V",
      "CRITICAL TEMPERATURE",
      "NEURAL LINK UNSTABLE",
      "SANDEVISTAN // FAULT",
      "MEMORY CORRUPTED",
      "!! WARNING !!",
      "SYNC LOST",
      "REBOOTING...",
      "ERR_KIROSHI_0x3F"
   };
   private static final String[] DECK_ERRORS = new String[]{
      "FAIL / OVERLOAD",
      "CYBERDECK // RAM LEAK",
      "ICE BREACH CRITICAL",
      "NEURAL OVERLOAD",
      "RAM_CELLS CORRUPTED",
      "SHORT CIRCUIT 0xFF",
      "DAEMON FAULT",
      "VISOR SYNC LOST",
      "ERR_NETRUNNER_0x9A",
      "MEMORY DUMP FAILED"
   };
   private static final String[] GENERAL_ERRORS = new String[]{
      "NEURAL OVERLOAD", "SYNAPSE FAULT", "IMPLANT REJECTION", "CRITICAL STRESS", "MEMORY CORRUPTED", "!! WARNING !!", "SENSORY LOSS", "ERR_NEURO_0x4B"
   };
   private static final String[] PANEL_TITLES = new String[]{"ОШИБКА", "ПЕРЕГРЕВ", "СБОЙ", "ERROR"};
   private static final String[] DECK_PANEL_TITLES = new String[]{"FAIL / OVERLOAD", "RAM OVERFLOW", "ICE BREACH", "СБОЙ ДЕКИ"};
   private static final String[] PANEL_HEADERS = new String[]{"SYS://SANDEVISTAN", "MILITECH.KERNEL", "NEURO_BUS 07", "THERMAL.CTRL", "KIROSHI.OPT"};
   private static final String[] DECK_PANEL_HEADERS = new String[]{"SYS://CYBERDECK", "NET.DAEMON // ERR", "RAM_CTRL 0xFF", "ICE_WALL.FAIL", "KIROSHI.VISOR"};
   private static final String[] GENERAL_PANEL_HEADERS = new String[]{"NEURO_BUS 07", "SYNAPSE.CTRL", "IMPLANT.OS", "BIOMON // WARN"};
   private static final List<Holo3D.Panel> PANELS = new ArrayList<>();
   private static final Random SPAWN_RANDOM = new Random();
   private static int overclockFlashTicks = 0;

   public static void triggerOverclockFlash(int ticks) {
      overclockFlashTicks = Math.max(overclockFlashTicks, ticks);
   }

   public static void init() {
      HudElementRegistry.addLast(ResourceLocation.fromNamespaceAndPath("sandevistan", "overheat_glitch"), SandevistanGlitchHud::render);
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)mc -> tick());
   }

   public static float strength(float partialTick) {
      Minecraft mcDeath = Minecraft.getInstance();
      if (mcDeath.player != null && PsychosisDeathClient.dying(mcDeath.player)) {
         return 1.0F;
      }
      if (ClientSandevistanState.psychosis()) {
         return Math.max(0.85F, ClientSandevistanState.overheatForFrame(partialTick));
      }

      Minecraft mc = Minecraft.getInstance();
      float base = ClientSandevistanState.overheatForFrame(partialTick) * (0.25F + 0.75F * ClientSandevistanState.overheatFreshness());
      if (mc.player != null && ModAttachments.isDavidOverload(mc.player)) {
         base = Math.max(base, 0.72F);
      }

      if (overclockFlashTicks > 0) {
         base = Math.max(base, Math.min(0.85F, overclockFlashTicks / 16.0F));
      }

      if (mc.player != null && ModAttachments.edgerunnerFuryTicks(mc.player) > 0) {
         base = Math.max(base, 0.32F);
      }

      return base;
   }

   private static boolean isCyberdeckMode() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null && CyberdeckServer.hasCyberdeck(mc.player);
   }

   private static boolean isSandevistanMode() {
      Minecraft mc = Minecraft.getInstance();
      return SandevistanManager.hasAnySandevistan(mc.player);
   }

   private static void tick() {
      if (overclockFlashTicks > 0) {
         overclockFlashTicks--;
      }

      PANELS.removeIf(p -> p.ageTicks(0.0F) > p.life);
      float s = strength(1.0F);
      if (s <= 0.15F) {
         if (s <= 0.02F) {
            PANELS.forEach(Holo3D.Panel::remove);
            PANELS.clear();
         }
      } else {
         boolean deckPsy = ClientSandevistanState.psychosis() && isCyberdeckMode();
         int maxPanels = deckPsy ? 4 : 3;
         float chance = deckPsy ? 0.22F : 0.12F;
         if (PANELS.size() < maxPanels && SPAWN_RANDOM.nextFloat() < chance * s) {
            PANELS.add(spawnHologram(SPAWN_RANDOM));
         }
      }
   }

   private static Holo3D.Panel spawnHologram(Random r) {
      float right = (r.nextFloat() * 2.0F - 1.0F) * 0.8F;
      float up = -0.25F + r.nextFloat() * 0.7F;
      float forward = 1.4F + r.nextFloat() * 0.5F;
      float yaw = -right * 30.0F + (r.nextFloat() * 2.0F - 1.0F) * 10.0F;
      float pitch = -up * 15.0F + (r.nextFloat() * 2.0F - 1.0F) * 6.0F;
      float roll = (r.nextFloat() * 2.0F - 1.0F) * 5.0F;
      int width = 150 + r.nextInt(90);
      int height = Math.round(width * (0.5F + r.nextFloat() * 0.2F));
      int life = 14 + r.nextInt(23);
      boolean deck = isCyberdeckMode();
      boolean sandy = isSandevistanMode();
      int color = deck ? 16724032 : (r.nextFloat() < 0.65F ? 16724032 : 3800938);
      int type = r.nextInt(3);
      String[] titles = deck ? DECK_PANEL_TITLES : PANEL_TITLES;
      String[] headers = deck ? DECK_PANEL_HEADERS : (sandy ? PANEL_HEADERS : GENERAL_PANEL_HEADERS);
      String title = titles[r.nextInt(titles.length)];
      String header = headers[r.nextInt(headers.length)];
      String[] lines = new String[4 + r.nextInt(3)];

      for (int i = 0; i < lines.length; i++) {
         lines[i] = fakeDataLine(r);
      }

      long seed = r.nextLong();
      return Holo3D.add(
         right,
         up,
         forward,
         yaw,
         pitch,
         roll,
         width,
         height,
         life,
         (canvas, alpha, timeMs) -> drawPanel(canvas, alpha, timeMs, width, height, color, type, title, header, lines, seed)
      );
   }

   private static void drawPanel(
      Holo3D.Canvas c, float alpha, long timeMs, int w, int h, int color, int type, String title, String header, String[] lines, long seed
   ) {
      Random glitch = new Random(timeMs / 70L * 7919L + seed);
      int other = color == 16724032 ? 3800938 : 16724032;
      c.panel(w, h, color, alpha);
      c.fill(1.0F, 1.0F, w - 1, 13.0F, HoloUi.argb(0.5F * alpha, color));
      c.text(header, 5.0F, 3.0F, 1052688, Math.max(0.4F, alpha), 1.0F);
      if (type == 0) {
         float scale = Math.min(3.0F, w * 0.8F / Math.max(1, c.font.width(title)));
         float y = 13.0F + (h - 13) / 2.0F - 4.5F * scale;
         float split = glitch.nextFloat() < 0.35F ? 2.0F : 1.0F;
         c.glow(w * 0.15F, y - 2.0F, w * 0.85F, y + 9.0F * scale + 2.0F, color, 0.18F * alpha, 4);
         c.centeredText(title, w / 2.0F - split, y, other, 0.55F * alpha, scale);
         c.centeredText(title, w / 2.0F + split, y, color, alpha, scale);
      } else if (type == 1) {
         float y = 17.0F;

         for (String line : lines) {
            if (y + 9.0F > h - 3) {
               break;
            }

            c.text(line, 6.0F, y, glitch.nextFloat() < 0.15F ? other : color, alpha, 1.0F);
            y += 10.0F;
         }
      } else {
         Random bars = new Random(seed + timeMs / 140L);

         for (int i = 0; i < 5; i++) {
            float y = 17 + bars.nextInt(Math.max(1, h - 30));
            float x0 = 5 + bars.nextInt(Math.max(1, w / 2));
            float x1 = Math.min(w - 5, x0 + 12.0F + bars.nextInt(Math.max(1, w / 2)));
            c.fill(x0, y, x1, y + 2.0F + bars.nextInt(3), HoloUi.argb(0.6F * alpha, bars.nextBoolean() ? 16724032 : 3800938));
         }

         c.centeredText("NO SIGNAL", w / 2.0F, h - 13, color, 0.75F * alpha, 1.0F);
      }
   }

   private static String fakeDataLine(Random r) {
      String[] words = new String[]{"TEMP", "CORE", "SYNC", "BUS", "MEM", "NRV", "CLK", "VOLT"};
      return String.format(
         "%s_%02d  0x%04X  %3d%%  %s", words[r.nextInt(words.length)], r.nextInt(100), r.nextInt(65536), 80 + r.nextInt(70), r.nextBoolean() ? "FAIL" : "!!"
      );
   }

   private static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
      float partial = deltaTracker.getGameTimeDeltaPartialTick(true);
      float strength = strength(partial);
      if (!(strength <= 0.02F)) {
         Minecraft mc = Minecraft.getInstance();
         Font font = mc.font;
         int w = mc.getWindow().getGuiScaledWidth();
         int h = mc.getWindow().getGuiScaledHeight();
         long frame = System.currentTimeMillis() / 70L;
         Random random = new Random(frame * 31L + 17L);
         if (!(random.nextFloat() > 0.35F + 0.65F * strength)) {
            int bars = Math.round(8.0F * strength * random.nextFloat());

            for (int i = 0; i < bars; i++) {
               int y = random.nextInt(Math.max(1, h));
               int height = 1 + random.nextInt(random.nextFloat() < 0.2F ? 10 : 3);
               int x0 = random.nextFloat() < 0.5F ? 0 : random.nextInt(Math.max(1, w / 2));
               int x1 = x0 + w / 3 + random.nextInt(Math.max(1, w));
               int alpha = 60 + random.nextInt(110);
               int rgb = random.nextBoolean() ? 16724032 : 3800938;
               graphics.fill(x0, y, Math.min(w, x1), Math.min(h, y + height), alpha << 24 | rgb);
            }

            boolean deckPsy = ClientSandevistanState.psychosis() && isCyberdeckMode();
            if (deckPsy && random.nextFloat() < 0.55F) {
               int pad = 16 + random.nextInt(14);
               int jitterX = (random.nextInt(7) - 3) * 2;
               int visorCol = -1761660864;
               int len = 24;
               graphics.fill(pad + jitterX, pad, pad + jitterX + len, pad + 2, visorCol);
               graphics.fill(pad + jitterX, pad, pad + jitterX + 2, pad + len, visorCol);
               graphics.fill(w - pad - len + jitterX, pad, w - pad + jitterX, pad + 2, visorCol);
               graphics.fill(w - pad - 2 + jitterX, pad, w - pad + jitterX, pad + len, visorCol);
               graphics.fill(pad + jitterX, h - pad - 2, pad + jitterX + len, h - pad, visorCol);
               graphics.fill(pad + jitterX, h - pad - len, pad + jitterX + 2, h - pad, visorCol);
               graphics.fill(w - pad - len + jitterX, h - pad - 2, w - pad + jitterX, h - pad, visorCol);
               graphics.fill(w - pad - 2 + jitterX, h - pad - len, w - pad + jitterX, h - pad, visorCol);
            }

            if (random.nextFloat() < (deckPsy ? 0.72F : 0.45F) * strength) {
               String[] pool = deckPsy ? DECK_ERRORS : (isSandevistanMode() ? ERRORS : GENERAL_ERRORS);
               String text = pool[random.nextInt(pool.length)];
               int textW = font.width(text);
               int x = random.nextInt(Math.max(1, w - textW));
               int y = 10 + random.nextInt(Math.max(1, h - 50));
               int shift = 1 + random.nextInt(2);
               graphics.fill(x - 3, y - 2, x + textW + 3, y + 10, -1877999616);
               graphics.text(font, text, x - shift, y, -1073741824 | (deckPsy ? 2943221 : 3800938), false);
               graphics.text(font, text, x + shift, y, -53184, false);
            }
         }
      }
   }
}
