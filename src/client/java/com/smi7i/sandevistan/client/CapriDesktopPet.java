package com.smi7i.sandevistan.client;

import com.smi7i.sandevistan.CyberdeckServer;
import com.smi7i.sandevistan.client.mech.MechShowdownClient;
import com.smi7i.sandevistan.mixin.client.AbstractContainerScreenAccessor;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterInit;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public final class CapriDesktopPet {
   private static final int PET_SIZE = 54;
   private static final int HOTBAR_W = 182;
   private static final int HOTBAR_H = 22;
   private static final float WALK_SPEED = 1.75F;
   private static final int TELEPORT_HALF_TICKS = 8;
   private static final Random R = new Random();
   private static CapriDesktopPet.Surface surface = CapriDesktopPet.Surface.FLOOR;
   private static CapriDesktopPet.PetState state = CapriDesktopPet.PetState.IDLE;
   private static CapriDesktopPet.PetState returnStateAfterHop = CapriDesktopPet.PetState.IDLE;
   private static boolean initializedPos = false;
   private static boolean wasContainerOpen = false;
   private static float x = 0.0F;
   private static float y = 0.0F;
   private static float prevX = 0.0F;
   private static float prevY = 0.0F;
   private static float angle = 0.0F;
   private static float prevAngle = 0.0F;
   private static float targetAngle = 0.0F;
   private static float targetCoord = 0.0F;
   private static boolean facingPositive = true;
   private static float walkPhase = 0.0F;
   private static float jumpStartX;
   private static float jumpStartY;
   private static float jumpEndX;
   private static float jumpEndY;
   private static float jumpArcHeight = 28.0F;
   private static float jumpProgress = 0.0F;
   private static CapriDesktopPet.Surface jumpTargetSurface = CapriDesktopPet.Surface.FLOOR;
   private static CapriDesktopPet.PetState jumpLandingState = CapriDesktopPet.PetState.IDLE;
   private static int teleportTick = 0;
   private static float tpDestX;
   private static float tpDestY;
   private static CapriDesktopPet.Surface tpDestSurface = CapriDesktopPet.Surface.CEILING;
   private static CapriDesktopPet.PetState tpDestState = CapriDesktopPet.PetState.IDLE;
   private static boolean tpSwapped = false;
   private static float hopOffset = 0.0F;
   private static float prevHopOffset = 0.0F;
   private static float hopVel = 0.0F;
   private static int stateTicksLeft = 75;
   private static int scanHackTicksLeft = 0;
   private static int scanHackColor = 2943221;
   private static String scanHackTag = "SCANNING";

   private CapriDesktopPet() {
   }

   public static void init() {
      HudElementRegistry.addLast(ResourceLocation.fromNamespaceAndPath("sandevistan", "capri_desktop_pet"), CapriDesktopPet::renderHud);
      ScreenEvents.AFTER_INIT.register((AfterInit)(client, screen, scaledWidth, scaledHeight) ->
         ScreenEvents.afterRender(screen).register((ScreenEvents.AfterRender)(scr, guiGraphics, mouseX, mouseY, tickDelta) ->
            renderOverScreen(scr, new GuiGraphicsExtractor(guiGraphics), tickDelta)));
      ClientTickEvents.END_CLIENT_TICK.register(CapriDesktopPet::tick);
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> reset());
   }

   public static void reset() {
      surface = CapriDesktopPet.Surface.FLOOR;
      state = CapriDesktopPet.PetState.IDLE;
      returnStateAfterHop = CapriDesktopPet.PetState.IDLE;
      initializedPos = false;
      wasContainerOpen = false;
      angle = 0.0F;
      prevAngle = 0.0F;
      targetAngle = 0.0F;
      hopOffset = 0.0F;
      prevHopOffset = 0.0F;
      hopVel = 0.0F;
      scanHackTicksLeft = 0;
      stateTicksLeft = 70;
   }

   public static CapriDesktopPet.PetState getState() {
      return state;
   }

   public static void triggerNotificationHop() {
      if (state != CapriDesktopPet.PetState.PANIC_ALERT && state != CapriDesktopPet.PetState.JUMPING && state != CapriDesktopPet.PetState.GLITCH_TELEPORT) {
         if (state != CapriDesktopPet.PetState.NOTIFICATION_HOP) {
            returnStateAfterHop = state == CapriDesktopPet.PetState.SCANNING_HACKING ? CapriDesktopPet.PetState.IDLE : state;
         }

         state = CapriDesktopPet.PetState.NOTIFICATION_HOP;
         hopVel = 4.8F;
         hopOffset = 0.1F;
      }
   }

   public static void triggerScanOrHack(int durationTicks, int accentColorRgb, String tag) {
      scanHackTicksLeft = Math.max(scanHackTicksLeft, durationTicks);
      scanHackColor = accentColorRgb;
      scanHackTag = tag != null && !tag.isBlank() ? tag : "HACKING";
      if (state != CapriDesktopPet.PetState.PANIC_ALERT && state != CapriDesktopPet.PetState.JUMPING && state != CapriDesktopPet.PetState.GLITCH_TELEPORT) {
         state = CapriDesktopPet.PetState.SCANNING_HACKING;
         hopVel = 2.8F;
         hopOffset = 0.1F;
      }
   }

   private static void tick(Minecraft mc) {
      LocalPlayer player = mc.player;
      if (player != null && mc.level != null && CyberdeckServer.hasCapri(player)) {
         int sw = Math.max(240, mc.getWindow().getGuiScaledWidth());
         int sh = Math.max(160, mc.getWindow().getGuiScaledHeight());
         Screen screen = mc.screen;
         boolean hasScreen = screen != null;
         CapriDesktopPet.Rect winRect = getContainerRect(screen, sw, sh);
         CapriDesktopPet.Rect ramRect = hasScreen ? null : getRamWidgetRect(mc);
         CapriDesktopPet.Rect hotbarRect = hasScreen ? null : new CapriDesktopPet.Rect(sw * 0.5F - 91.0F, sh - 22, sw * 0.5F + 91.0F, sh);
         if (!initializedPos) {
            surface = CapriDesktopPet.Surface.FLOOR;
            x = Math.min(sw - 38.0F, sw * 0.5F + 91.0F + 40.0F);
            y = sh - 1.0F;
            prevX = x;
            prevY = y;
            angle = 0.0F;
            prevAngle = 0.0F;
            targetAngle = 0.0F;
            state = CapriDesktopPet.PetState.IDLE;
            stateTicksLeft = 55 + R.nextInt(55);
            initializedPos = true;
         }

         prevX = x;
         prevY = y;
         prevAngle = angle;
         prevHopOffset = hopOffset;
         targetAngle = surfaceRotation(surface);
         angle = approachAngle(angle, targetAngle, 0.28F);
         if (hopOffset > 0.0F || hopVel > 0.0F) {
            hopOffset = hopOffset + hopVel;
            hopVel -= 0.55F;
            if (hopOffset <= 0.0F) {
               hopOffset = 0.0F;
               hopVel = 0.0F;
               if (state == CapriDesktopPet.PetState.NOTIFICATION_HOP) {
                  state = scanHackTicksLeft > 0 ? CapriDesktopPet.PetState.SCANNING_HACKING : returnStateAfterHop;
               }
            }
         }

         boolean containerOpen = winRect != null;
         if (containerOpen && !wasContainerOpen) {
            onContainerOpened(winRect, sw, sh);
         } else if (!containerOpen && wasContainerOpen && isWindowSurface(surface)) {
            jumpOffMissingSurface(sw, sh, hotbarRect, ramRect);
         }

         wasContainerOpen = containerOpen;
         if ((
               surface == CapriDesktopPet.Surface.HOTBAR_TOP && hotbarRect == null
                  || surface == CapriDesktopPet.Surface.RAM_WIDGET_TOP && ramRect == null
                  || isWindowSurface(surface) && winRect == null
            )
            && state != CapriDesktopPet.PetState.JUMPING
            && state != CapriDesktopPet.PetState.GLITCH_TELEPORT) {
            if (winRect != null) {
               onContainerOpened(winRect, sw, sh);
            } else {
               jumpOffMissingSurface(sw, sh, hotbarRect, ramRect);
            }
         }

         boolean danger = player.getHealth() < player.getMaxHealth() * 0.3F || ClientSandevistanState.psychosis() || ClientSandevistanState.streak >= 2;
         if (danger) {
            if (state != CapriDesktopPet.PetState.JUMPING && state != CapriDesktopPet.PetState.GLITCH_TELEPORT) {
               state = CapriDesktopPet.PetState.PANIC_ALERT;
               snapToSurface(sw, sh, hotbarRect, ramRect, winRect);
            }

            if (scanHackTicksLeft > 0) {
               scanHackTicksLeft--;
            }

            if (state == CapriDesktopPet.PetState.PANIC_ALERT) {
               return;
            }
         } else if (state == CapriDesktopPet.PetState.PANIC_ALERT) {
            state = CapriDesktopPet.PetState.IDLE;
            stateTicksLeft = 45;
         }

         if (scanHackTicksLeft > 0) {
            scanHackTicksLeft--;
            if (state != CapriDesktopPet.PetState.JUMPING
               && state != CapriDesktopPet.PetState.GLITCH_TELEPORT
               && state != CapriDesktopPet.PetState.NOTIFICATION_HOP) {
               state = CapriDesktopPet.PetState.SCANNING_HACKING;
            }

            if (scanHackTicksLeft == 0 && state == CapriDesktopPet.PetState.SCANNING_HACKING) {
               state = surface != CapriDesktopPet.Surface.HOTBAR_TOP
                     && surface != CapriDesktopPet.Surface.RAM_WIDGET_TOP
                     && surface != CapriDesktopPet.Surface.WIN_TOP
                  ? CapriDesktopPet.PetState.IDLE
                  : CapriDesktopPet.PetState.SITTING;
               stateTicksLeft = 55 + R.nextInt(55);
            }
         }

         switch (state) {
            case IDLE:
            case SITTING:
               snapToSurface(sw, sh, hotbarRect, ramRect, winRect);
               if (--stateTicksLeft <= 0) {
                  chooseNextAction(sw, sh, hotbarRect, ramRect, winRect);
               }
               break;
            case WALKING:
               tickWalking(sw, sh, hotbarRect, ramRect, winRect);
               break;
            case JUMPING:
               jumpProgress += 0.062F;
               float t = Mth.clamp(jumpProgress, 0.0F, 1.0F);
               x = Mth.lerp(t, jumpStartX, jumpEndX);
               float linearY = Mth.lerp(t, jumpStartY, jumpEndY);
               float arc = 4.0F * t * (1.0F - t) * jumpArcHeight;
               y = linearY - arc;
               facingPositive = jumpEndX >= jumpStartX;
               if (t >= 1.0F) {
                  surface = jumpTargetSurface;
                  x = jumpEndX;
                  y = jumpEndY;
                  state = jumpLandingState;
                  snapToSurface(sw, sh, hotbarRect, ramRect, winRect);
                  stateTicksLeft = state == CapriDesktopPet.PetState.SITTING ? 120 + R.nextInt(130) : 50 + R.nextInt(65);
               }
               break;
            case GLITCH_TELEPORT:
               teleportTick++;
               if (!tpSwapped && teleportTick >= 8) {
                  tpSwapped = true;
                  surface = tpDestSurface;
                  x = tpDestX;
                  y = tpDestY;
                  prevX = x;
                  prevY = y;
                  angle = surfaceRotation(surface);
                  prevAngle = angle;
                  targetAngle = angle;
               }

               if (teleportTick >= 16) {
                  state = tpDestState;
                  snapToSurface(sw, sh, hotbarRect, ramRect, winRect);
                  stateTicksLeft = state == CapriDesktopPet.PetState.SITTING ? 110 + R.nextInt(110) : 50 + R.nextInt(60);
               }
               break;
            case NOTIFICATION_HOP:
            case SCANNING_HACKING:
               snapToSurface(sw, sh, hotbarRect, ramRect, winRect);
               if (state == CapriDesktopPet.PetState.NOTIFICATION_HOP && hopOffset <= 0.0F && hopVel <= 0.0F) {
                  state = returnStateAfterHop;
               }
               break;
            case PANIC_ALERT:
               snapToSurface(sw, sh, hotbarRect, ramRect, winRect);
         }
      } else {
         initializedPos = false;
         wasContainerOpen = false;
         scanHackTicksLeft = 0;
      }
   }

   private static void onContainerOpened(CapriDesktopPet.Rect win, int sw, int sh) {
      if (!(win.width() < 40.0F)) {
         float destX = Mth.lerp(0.18F + R.nextFloat() * 0.64F, win.x0 + 18.0F, win.x1 - 18.0F);
         float destY = win.y0;
         if (R.nextFloat() < 0.72F) {
            startJump(
               destX, destY, CapriDesktopPet.Surface.WIN_TOP, R.nextBoolean() ? CapriDesktopPet.PetState.SITTING : CapriDesktopPet.PetState.WALKING, 34.0F
            );
            targetCoord = Mth.lerp(0.15F + R.nextFloat() * 0.7F, win.x0 + 16.0F, win.x1 - 16.0F);
         } else if (R.nextBoolean()) {
            startGlitchTeleport(destX, destY, CapriDesktopPet.Surface.WIN_TOP, CapriDesktopPet.PetState.SITTING);
         } else {
            boolean left = R.nextBoolean() && win.x0 > 46.0F;
            CapriDesktopPet.Surface side = left ? CapriDesktopPet.Surface.WIN_LEFT : CapriDesktopPet.Surface.WIN_RIGHT;
            float sy = Mth.lerp(0.25F + R.nextFloat() * 0.5F, win.y0 + 20.0F, win.y1 - 20.0F);
            startGlitchTeleport(left ? win.x0 : win.x1, sy, side, CapriDesktopPet.PetState.IDLE);
         }
      }
   }

   private static void jumpOffMissingSurface(int sw, int sh, @Nullable CapriDesktopPet.Rect hotbar, @Nullable CapriDesktopPet.Rect ram) {
      float roll = R.nextFloat();
      if (hotbar != null && roll < 0.35F) {
         float hx = Mth.lerp(0.2F + R.nextFloat() * 0.6F, hotbar.x0 + 14.0F, hotbar.x1 - 14.0F);
         startJump(hx, hotbar.y0, CapriDesktopPet.Surface.HOTBAR_TOP, CapriDesktopPet.PetState.SITTING, 26.0F);
      } else if (ram != null && roll < 0.55F) {
         float rx = Mth.lerp(0.25F + R.nextFloat() * 0.5F, ram.x0 + 14.0F, ram.x1 - 14.0F);
         startJump(rx, ram.y0, CapriDesktopPet.Surface.RAM_WIDGET_TOP, CapriDesktopPet.PetState.SITTING, 26.0F);
      } else {
         float fx = Mth.clamp(x, 30.0F, sw - 30.0F);
         startJump(fx, sh - 1.0F, CapriDesktopPet.Surface.FLOOR, CapriDesktopPet.PetState.IDLE, 24.0F);
      }
   }

   private static void tickWalking(
      int sw, int sh, @Nullable CapriDesktopPet.Rect hotbar, @Nullable CapriDesktopPet.Rect ram, @Nullable CapriDesktopPet.Rect win
   ) {
      walkPhase += 0.44F;
      if (--stateTicksLeft <= 0) {
         state = CapriDesktopPet.PetState.IDLE;
         stateTicksLeft = 45 + R.nextInt(60);
      } else {
         switch (surface) {
            case FLOOR:
               y = sh - 1.0F;
               float dir = Math.signum(targetCoord - x);
               if (dir == 0.0F) {
                  dir = facingPositive ? 1.0F : -1.0F;
               }

               facingPositive = dir > 0.0F;
               x += dir * 1.75F;
               if (x <= 18.0F && dir < 0.0F) {
                  surface = CapriDesktopPet.Surface.LEFT_WALL;
                  x = 1.0F;
                  y = sh - 22.0F;
                  targetCoord = Mth.lerp(0.15F + R.nextFloat() * 0.65F, 26.0F, sh - 30.0F);
                  facingPositive = targetCoord > y;
                  return;
               }

               if (x >= sw - 18.0F && dir > 0.0F) {
                  surface = CapriDesktopPet.Surface.RIGHT_WALL;
                  x = sw - 1.0F;
                  y = sh - 22.0F;
                  targetCoord = Mth.lerp(0.15F + R.nextFloat() * 0.65F, 26.0F, sh - 30.0F);
                  facingPositive = targetCoord > y;
                  return;
               }

               if (Math.abs(targetCoord - x) <= 2.55F) {
                  x = Mth.clamp(targetCoord, 20.0F, sw - 20.0F);
                  state = CapriDesktopPet.PetState.IDLE;
                  stateTicksLeft = 45 + R.nextInt(65);
               }
               break;
            case LEFT_WALL:
            case RIGHT_WALL:
               x = surface == CapriDesktopPet.Surface.LEFT_WALL ? 1.0F : sw - 1.0F;
               float dirWall = Math.signum(targetCoord - y);
               if (dirWall == 0.0F) {
                  dirWall = -1.0F;
               }

               facingPositive = dirWall > 0.0F;
               y += dirWall * 1.75F;
               if (y <= 18.0F && dirWall < 0.0F) {
                  boolean fromLeft = surface == CapriDesktopPet.Surface.LEFT_WALL;
                  surface = CapriDesktopPet.Surface.CEILING;
                  y = 1.0F;
                  x = fromLeft ? 22.0F : sw - 22.0F;
                  targetCoord = Mth.lerp(0.15F + R.nextFloat() * 0.7F, 28.0F, sw - 28.0F);
                  facingPositive = targetCoord > x;
                  return;
               }

               if (y >= sh - 18.0F && dirWall > 0.0F) {
                  boolean fromLeft = surface == CapriDesktopPet.Surface.LEFT_WALL;
                  surface = CapriDesktopPet.Surface.FLOOR;
                  y = sh - 1.0F;
                  x = fromLeft ? 22.0F : sw - 22.0F;
                  targetCoord = Mth.lerp(0.15F + R.nextFloat() * 0.7F, 28.0F, sw - 28.0F);
                  facingPositive = targetCoord > x;
                  return;
               }

               if (Math.abs(targetCoord - y) <= 2.55F) {
                  y = Mth.clamp(targetCoord, 22.0F, sh - 22.0F);
                  state = CapriDesktopPet.PetState.IDLE;
                  stateTicksLeft = 45 + R.nextInt(60);
               }
               break;
            case CEILING:
               y = 1.0F;
               float dirCeil = Math.signum(targetCoord - x);
               if (dirCeil == 0.0F) {
                  dirCeil = facingPositive ? 1.0F : -1.0F;
               }

               facingPositive = dirCeil > 0.0F;
               x += dirCeil * 1.75F;
               if (x <= 18.0F && dirCeil < 0.0F) {
                  surface = CapriDesktopPet.Surface.LEFT_WALL;
                  x = 1.0F;
                  y = 22.0F;
                  targetCoord = Mth.lerp(0.25F + R.nextFloat() * 0.6F, 30.0F, sh - 28.0F);
                  return;
               }

               if (x >= sw - 18.0F && dirCeil > 0.0F) {
                  surface = CapriDesktopPet.Surface.RIGHT_WALL;
                  x = sw - 1.0F;
                  y = 22.0F;
                  targetCoord = Mth.lerp(0.25F + R.nextFloat() * 0.6F, 30.0F, sh - 28.0F);
                  return;
               }

               if (Math.abs(targetCoord - x) <= 2.55F) {
                  x = Mth.clamp(targetCoord, 22.0F, sw - 22.0F);
                  state = R.nextFloat() < 0.65F ? CapriDesktopPet.PetState.SITTING : CapriDesktopPet.PetState.IDLE;
                  stateTicksLeft = 65 + R.nextInt(80);
               }
               break;
            case HOTBAR_TOP:
               if (hotbar == null) {
                  jumpOffMissingSurface(sw, sh, null, ram);
                  return;
               }

               y = hotbar.y0;
               walkOnBoundedHorizontal(hotbar.x0 + 12.0F, hotbar.x1 - 12.0F, true);
               break;
            case RAM_WIDGET_TOP:
               if (ram == null) {
                  jumpOffMissingSurface(sw, sh, hotbar, null);
                  return;
               }

               y = ram.y0;
               walkOnBoundedHorizontal(ram.x0 + 12.0F, ram.x1 - 12.0F, true);
               break;
            case WIN_TOP:
               if (win == null) {
                  jumpOffMissingSurface(sw, sh, hotbar, ram);
                  return;
               }

               y = win.y0;
               float dirWinTop = Math.signum(targetCoord - x);
               if (dirWinTop == 0.0F) {
                  dirWinTop = facingPositive ? 1.0F : -1.0F;
               }

               facingPositive = dirWinTop > 0.0F;
               x += dirWinTop * 1.5749999F;
               if (x <= win.x0 + 6.0F && dirWinTop < 0.0F && win.x0 > 40.0F) {
                  surface = CapriDesktopPet.Surface.WIN_LEFT;
                  x = win.x0;
                  y = win.y0 + 18.0F;
                  targetCoord = Mth.lerp(0.25F + R.nextFloat() * 0.6F, win.y0 + 20.0F, win.y1 - 20.0F);
                  return;
               }

               if (x >= win.x1 - 6.0F && dirWinTop > 0.0F && sw - win.x1 > 40.0F) {
                  surface = CapriDesktopPet.Surface.WIN_RIGHT;
                  x = win.x1;
                  y = win.y0 + 18.0F;
                  targetCoord = Mth.lerp(0.25F + R.nextFloat() * 0.6F, win.y0 + 20.0F, win.y1 - 20.0F);
                  return;
               }

               if (Math.abs(targetCoord - x) <= 2.55F || x <= win.x0 + 10.0F || x >= win.x1 - 10.0F) {
                  x = Mth.clamp(x, win.x0 + 12.0F, win.x1 - 12.0F);
                  state = CapriDesktopPet.PetState.SITTING;
                  stateTicksLeft = 90 + R.nextInt(100);
               }
               break;
            case WIN_LEFT:
            case WIN_RIGHT:
               if (win == null) {
                  jumpOffMissingSurface(sw, sh, hotbar, ram);
                  return;
               }

               x = surface == CapriDesktopPet.Surface.WIN_LEFT ? win.x0 : win.x1;
               float dirWinSide = Math.signum(targetCoord - y);
               if (dirWinSide == 0.0F) {
                  dirWinSide = -1.0F;
               }

               facingPositive = dirWinSide > 0.0F;
               y += dirWinSide * 1.54F;
               if (y <= win.y0 + 8.0F && dirWinSide < 0.0F) {
                  boolean fromLeft = surface == CapriDesktopPet.Surface.WIN_LEFT;
                  surface = CapriDesktopPet.Surface.WIN_TOP;
                  y = win.y0;
                  x = fromLeft ? win.x0 + 14.0F : win.x1 - 14.0F;
                  targetCoord = Mth.lerp(0.2F + R.nextFloat() * 0.6F, win.x0 + 16.0F, win.x1 - 16.0F);
                  return;
               }

               if (Math.abs(targetCoord - y) <= 2.55F || y >= win.y1 - 14.0F) {
                  y = Mth.clamp(y, win.y0 + 18.0F, win.y1 - 16.0F);
                  state = CapriDesktopPet.PetState.IDLE;
                  stateTicksLeft = 55 + R.nextInt(65);
               }
         }
      }
   }

   private static void walkOnBoundedHorizontal(float minX, float maxX, boolean sitAfter) {
      if (maxX <= minX + 4.0F) {
         state = CapriDesktopPet.PetState.SITTING;
         stateTicksLeft = 75;
      } else {
         float dir = Math.signum(targetCoord - x);
         if (dir == 0.0F) {
            dir = facingPositive ? 1.0F : -1.0F;
         }

         facingPositive = dir > 0.0F;
         x += dir * 1.4875001F;
         if (Math.abs(targetCoord - x) <= 2.55F || x <= minX || x >= maxX) {
            x = Mth.clamp(x, minX, maxX);
            state = sitAfter ? CapriDesktopPet.PetState.SITTING : CapriDesktopPet.PetState.IDLE;
            stateTicksLeft = 95 + R.nextInt(100);
         }
      }
   }

   private static void chooseNextAction(
      int sw, int sh, @Nullable CapriDesktopPet.Rect hotbar, @Nullable CapriDesktopPet.Rect ram, @Nullable CapriDesktopPet.Rect win
   ) {
      float roll = R.nextFloat();
      if (roll < 0.18F) {
         pickRandomGlitchDestination(sw, sh, hotbar, ram, win);
      } else {
         if (win != null) {
            if (isWindowSurface(surface)) {
               if (roll < 0.56F) {
                  startWalkAlongCurrent(sw, sh, hotbar, ram, win, true);
               } else if (roll < 0.78F && surface == CapriDesktopPet.Surface.WIN_TOP && state != CapriDesktopPet.PetState.SITTING) {
                  state = CapriDesktopPet.PetState.SITTING;
                  stateTicksLeft = 95 + R.nextInt(95);
               } else {
                  jumpToRandomPerimeter(sw, sh);
               }

               return;
            }

            if (roll < 0.52F) {
               float destX = Mth.lerp(0.15F + R.nextFloat() * 0.7F, win.x0 + 16.0F, win.x1 - 16.0F);
               startJump(
                  destX, win.y0, CapriDesktopPet.Surface.WIN_TOP, R.nextBoolean() ? CapriDesktopPet.PetState.SITTING : CapriDesktopPet.PetState.WALKING, 34.0F
               );
               targetCoord = Mth.lerp(0.15F + R.nextFloat() * 0.7F, win.x0 + 14.0F, win.x1 - 14.0F);
               return;
            }
         }

         if (win == null && roll < 0.48F) {
            if (surface != CapriDesktopPet.Surface.RAM_WIDGET_TOP && ram != null && ram.width() > 36.0F && R.nextFloat() < 0.45F) {
               float rx = Mth.lerp(0.2F + R.nextFloat() * 0.6F, ram.x0 + 14.0F, ram.x1 - 14.0F);
               startJump(rx, ram.y0, CapriDesktopPet.Surface.RAM_WIDGET_TOP, CapriDesktopPet.PetState.SITTING, 32.0F);
               return;
            }

            if (surface != CapriDesktopPet.Surface.HOTBAR_TOP && hotbar != null && R.nextFloat() < 0.62F) {
               float hx = Mth.lerp(0.15F + R.nextFloat() * 0.7F, hotbar.x0 + 14.0F, hotbar.x1 - 14.0F);
               startJump(hx, hotbar.y0, CapriDesktopPet.Surface.HOTBAR_TOP, CapriDesktopPet.PetState.SITTING, 30.0F);
               return;
            }

            if (surface == CapriDesktopPet.Surface.HOTBAR_TOP || surface == CapriDesktopPet.Surface.RAM_WIDGET_TOP) {
               jumpToRandomPerimeter(sw, sh);
               return;
            }
         }

         boolean aimForCorner = R.nextFloat() < 0.42F;
         startWalkAlongCurrent(sw, sh, hotbar, ram, win, aimForCorner);
      }
   }

   private static void startWalkAlongCurrent(
      int sw, int sh, @Nullable CapriDesktopPet.Rect hotbar, @Nullable CapriDesktopPet.Rect ram, @Nullable CapriDesktopPet.Rect win, boolean allowCorner
   ) {
      switch (surface) {
         case FLOOR:
         case CEILING:
            if (allowCorner) {
               targetCoord = R.nextBoolean() ? 4.0F : sw - 4.0F;
            } else {
               targetCoord = Mth.lerp(R.nextFloat(), 26.0F, sw - 26.0F);
            }

            facingPositive = targetCoord > x;
            break;
         case LEFT_WALL:
         case RIGHT_WALL:
            if (allowCorner) {
               targetCoord = R.nextBoolean() ? 4.0F : sh - 4.0F;
            } else {
               targetCoord = Mth.lerp(R.nextFloat(), 26.0F, sh - 26.0F);
            }

            facingPositive = targetCoord > y;
            break;
         case HOTBAR_TOP:
            if (hotbar == null) {
               return;
            }

            targetCoord = Mth.lerp(R.nextFloat(), hotbar.x0 + 14.0F, hotbar.x1 - 14.0F);
            facingPositive = targetCoord > x;
            break;
         case RAM_WIDGET_TOP:
            if (ram == null) {
               return;
            }

            targetCoord = Mth.lerp(R.nextFloat(), ram.x0 + 14.0F, ram.x1 - 14.0F);
            facingPositive = targetCoord > x;
            break;
         case WIN_TOP:
            if (win == null) {
               return;
            }

            if (allowCorner && (win.x0 > 40.0F || sw - win.x1 > 40.0F)) {
               targetCoord = R.nextBoolean() && win.x0 > 40.0F ? win.x0 - 4.0F : win.x1 + 4.0F;
            } else {
               targetCoord = Mth.lerp(R.nextFloat(), win.x0 + 14.0F, win.x1 - 14.0F);
            }

            facingPositive = targetCoord > x;
            break;
         case WIN_LEFT:
         case WIN_RIGHT:
            if (win == null) {
               return;
            }

            if (allowCorner) {
               targetCoord = win.y0 - 4.0F;
            } else {
               targetCoord = Mth.lerp(R.nextFloat(), win.y0 + 18.0F, win.y1 - 18.0F);
            }

            facingPositive = targetCoord > y;
      }

      state = CapriDesktopPet.PetState.WALKING;
      stateTicksLeft = 175;
   }

   private static void jumpToRandomPerimeter(int sw, int sh) {
      int pick = R.nextInt(4);
      switch (pick) {
         case 0:
            startJump(Mth.lerp(R.nextFloat(), 30.0F, sw - 30.0F), sh - 1.0F, CapriDesktopPet.Surface.FLOOR, CapriDesktopPet.PetState.IDLE, 28.0F);
            break;
         case 1:
            startJump(1.0F, Mth.lerp(R.nextFloat(), 32.0F, sh - 32.0F), CapriDesktopPet.Surface.LEFT_WALL, CapriDesktopPet.PetState.IDLE, 26.0F);
            break;
         case 2:
            startJump(sw - 1.0F, Mth.lerp(R.nextFloat(), 32.0F, sh - 32.0F), CapriDesktopPet.Surface.RIGHT_WALL, CapriDesktopPet.PetState.IDLE, 26.0F);
            break;
         default:
            startJump(Mth.lerp(R.nextFloat(), 34.0F, sw - 34.0F), 1.0F, CapriDesktopPet.Surface.CEILING, CapriDesktopPet.PetState.SITTING, 22.0F);
      }
   }

   private static void pickRandomGlitchDestination(
      int sw, int sh, @Nullable CapriDesktopPet.Rect hotbar, @Nullable CapriDesktopPet.Rect ram, @Nullable CapriDesktopPet.Rect win
   ) {
      List<CapriDesktopPet.Surface> options = new ArrayList<>();
      options.add(CapriDesktopPet.Surface.FLOOR);
      options.add(CapriDesktopPet.Surface.LEFT_WALL);
      options.add(CapriDesktopPet.Surface.RIGHT_WALL);
      options.add(CapriDesktopPet.Surface.CEILING);
      if (hotbar != null) {
         options.add(CapriDesktopPet.Surface.HOTBAR_TOP);
      }

      if (ram != null && ram.width() > 36.0F) {
         options.add(CapriDesktopPet.Surface.RAM_WIDGET_TOP);
      }

      if (win != null && win.width() > 40.0F) {
         options.add(CapriDesktopPet.Surface.WIN_TOP);
         if (win.x0 > 40.0F) {
            options.add(CapriDesktopPet.Surface.WIN_LEFT);
         }

         if (sw - win.x1 > 40.0F) {
            options.add(CapriDesktopPet.Surface.WIN_RIGHT);
         }
      }

      options.remove(surface);
      if (!options.isEmpty()) {
         CapriDesktopPet.Surface dest = options.get(R.nextInt(options.size()));
         float dx = x;
         float dy = y;
         CapriDesktopPet.PetState nextSt = CapriDesktopPet.PetState.IDLE;
         switch (dest) {
            case FLOOR:
               dx = Mth.lerp(R.nextFloat(), 30.0F, sw - 30.0F);
               dy = sh - 1.0F;
               break;
            case LEFT_WALL:
               dx = 1.0F;
               dy = Mth.lerp(R.nextFloat(), 32.0F, sh - 32.0F);
               break;
            case RIGHT_WALL:
               dx = sw - 1.0F;
               dy = Mth.lerp(R.nextFloat(), 32.0F, sh - 32.0F);
               break;
            case CEILING:
               dx = Mth.lerp(R.nextFloat(), 34.0F, sw - 34.0F);
               dy = 1.0F;
               nextSt = CapriDesktopPet.PetState.SITTING;
               break;
            case HOTBAR_TOP:
               dx = Mth.lerp(R.nextFloat(), hotbar.x0 + 14.0F, hotbar.x1 - 14.0F);
               dy = hotbar.y0;
               nextSt = CapriDesktopPet.PetState.SITTING;
               break;
            case RAM_WIDGET_TOP:
               dx = Mth.lerp(R.nextFloat(), ram.x0 + 14.0F, ram.x1 - 14.0F);
               dy = ram.y0;
               nextSt = CapriDesktopPet.PetState.SITTING;
               break;
            case WIN_TOP:
               dx = Mth.lerp(R.nextFloat(), win.x0 + 14.0F, win.x1 - 14.0F);
               dy = win.y0;
               nextSt = CapriDesktopPet.PetState.SITTING;
               break;
            case WIN_LEFT:
               dx = win.x0;
               dy = Mth.lerp(R.nextFloat(), win.y0 + 18.0F, win.y1 - 18.0F);
               break;
            case WIN_RIGHT:
               dx = win.x1;
               dy = Mth.lerp(R.nextFloat(), win.y0 + 18.0F, win.y1 - 18.0F);
         }

         startGlitchTeleport(dx, dy, dest, nextSt);
      }
   }

   private static void startJump(float ex, float ey, CapriDesktopPet.Surface targetSurf, CapriDesktopPet.PetState landingState, float arcH) {
      jumpStartX = x;
      jumpStartY = y;
      jumpEndX = ex;
      jumpEndY = ey;
      jumpTargetSurface = targetSurf;
      jumpLandingState = landingState;
      jumpArcHeight = arcH;
      jumpProgress = 0.0F;
      facingPositive = ex >= x;
      state = CapriDesktopPet.PetState.JUMPING;
   }

   private static void startGlitchTeleport(float ex, float ey, CapriDesktopPet.Surface destSurf, CapriDesktopPet.PetState destState) {
      tpDestX = ex;
      tpDestY = ey;
      tpDestSurface = destSurf;
      tpDestState = destState;
      teleportTick = 0;
      tpSwapped = false;
      state = CapriDesktopPet.PetState.GLITCH_TELEPORT;
   }

   private static void snapToSurface(
      int sw, int sh, @Nullable CapriDesktopPet.Rect hotbar, @Nullable CapriDesktopPet.Rect ram, @Nullable CapriDesktopPet.Rect win
   ) {
      switch (surface) {
         case FLOOR:
            y = sh - 1.0F;
            x = Mth.clamp(x, 22.0F, sw - 22.0F);
            break;
         case LEFT_WALL:
            x = 1.0F;
            y = Mth.clamp(y, 22.0F, sh - 22.0F);
            break;
         case RIGHT_WALL:
            x = sw - 1.0F;
            y = Mth.clamp(y, 22.0F, sh - 22.0F);
            break;
         case CEILING:
            y = 1.0F;
            x = Mth.clamp(x, 22.0F, sw - 22.0F);
            break;
         case HOTBAR_TOP:
            if (hotbar != null) {
               y = hotbar.y0;
               x = Mth.clamp(x, hotbar.x0 + 12.0F, hotbar.x1 - 12.0F);
            }
            break;
         case RAM_WIDGET_TOP:
            if (ram != null) {
               y = ram.y0;
               x = Mth.clamp(x, ram.x0 + 12.0F, ram.x1 - 12.0F);
            }
            break;
         case WIN_TOP:
            if (win != null) {
               y = win.y0;
               x = Mth.clamp(x, win.x0 + 12.0F, win.x1 - 12.0F);
            }
            break;
         case WIN_LEFT:
            if (win != null) {
               x = win.x0;
               y = Mth.clamp(y, win.y0 + 16.0F, win.y1 - 16.0F);
            }
            break;
         case WIN_RIGHT:
            if (win != null) {
               x = win.x1;
               y = Mth.clamp(y, win.y0 + 16.0F, win.y1 - 16.0F);
            }
      }
   }

   private static void renderHud(GuiGraphicsExtractor g, DeltaTracker deltaTracker) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.screen == null) {
         renderInternal(g, mc, deltaTracker.getGameTimeDeltaPartialTick(true), false);
      }
   }

   private static void renderOverScreen(Screen screen, GuiGraphicsExtractor g, float tickDelta) {
      if (!(screen instanceof CapriPromptScreen)) {
         Minecraft mc = Minecraft.getInstance();
         renderInternal(g, mc, tickDelta, true);
      }
   }

   private static void renderInternal(GuiGraphicsExtractor g, Minecraft mc, float partial, boolean overScreen) {
      if (!MechShowdownClient.hideHud()) {
         LocalPlayer player = mc.player;
         if (player != null && CyberdeckServer.hasCapri(player)) {
            if (!CapriDialogueManager.isIntroPlaying()) {
               if (initializedPos) {
                  if (overScreen) {
                     g.nextStratum();
                  }

                  long now = System.currentTimeMillis();
                  float flick = HoloUi.flicker(now, 61);
                  float rx = Mth.lerp(partial, prevX, x);
                  float ry = Mth.lerp(partial, prevY, y);
                  float rot = Mth.lerp(partial, prevAngle, angle);
                  float hop = Mth.lerp(partial, prevHopOffset, hopOffset);
                  float walkBounce = state == CapriDesktopPet.PetState.WALKING ? Math.abs(Mth.sin(walkPhase)) * 3.4F : 0.0F;
                  float idleBreath = state != CapriDesktopPet.PetState.IDLE && state != CapriDesktopPet.PetState.SCANNING_HACKING
                     ? 0.0F
                     : Mth.sin((float)now * 0.0035F) * 1.3F;
                  CapriDesktopPet.SpriteChoice choice = selectPetSprite(now);
                  float drawRot = choice.useNativeCeilingSprite ? 0.0F : rot;
                  float normalX = Mth.sin(rot);
                  float normalY = -Mth.cos(rot);
                  int size = 54;
                  float centerDist = choice.sittingEdge ? size * 0.13F : (choice.useNativeCeilingSprite ? size * 0.44F : size * 0.4F);
                  float lift = centerDist + hop + walkBounce + idleBreath;
                  float centerX = rx + normalX * lift;
                  float centerY = ry + normalY * lift;
                  float alpha = 0.96F * flick;
                  boolean glitch = state == CapriDesktopPet.PetState.PANIC_ALERT
                     || state == CapriDesktopPet.PetState.GLITCH_TELEPORT
                     || state == CapriDesktopPet.PetState.SCANNING_HACKING && scanHackColor == 16718908;
                  if (state == CapriDesktopPet.PetState.GLITCH_TELEPORT) {
                     float half = 8.0F;
                     float phase = teleportTick < half ? 1.0F - teleportTick / half : (teleportTick - half) / half;
                     alpha *= Mth.clamp(phase, 0.12F, 1.0F);
                  }

                  if (glitch && now / 45L % 3L == 0L) {
                     centerX += (int)(now * 17L % 5L) - 2;
                     centerY += (int)(now * 23L % 5L) - 2;
                  }

                  if (state == CapriDesktopPet.PetState.SCANNING_HACKING) {
                     drawScanRingUi(g, Math.round(centerX), Math.round(centerY), size / 2 + 2, scanHackColor, flick, now);
                  }

                  if (state == CapriDesktopPet.PetState.GLITCH_TELEPORT) {
                     drawGlitchWarpSlices(g, Math.round(centerX), Math.round(centerY), size / 2, now, flick);
                  }

                  boolean flipX = shouldFlipHorizontal();
                  if (glitch) {
                     int shift = state == CapriDesktopPet.PetState.GLITCH_TELEPORT ? 5 : (now / 55L % 2L == 0L ? 2 : -2);
                     blitRotatedSprite(g, choice.texture, centerX + shift, centerY, size, drawRot, flipX, HoloUi.argb(0.48F * alpha, 16059976));
                     blitRotatedSprite(g, choice.texture, centerX - shift, centerY, size, drawRot, flipX, HoloUi.argb(0.42F * alpha, 1634912));
                  }

                  blitRotatedSprite(g, choice.texture, centerX, centerY, size, drawRot, flipX, HoloUi.argb(alpha, 16777215));
                  if (state == CapriDesktopPet.PetState.PANIC_ALERT || state == CapriDesktopPet.PetState.SCANNING_HACKING) {
                     String tag = state == CapriDesktopPet.PetState.PANIC_ALERT ? "ALERT // DANGER" : scanHackTag;
                     int col = state == CapriDesktopPet.PetState.PANIC_ALERT ? (now / 180L % 2L == 0L ? 16721990 : 15775784) : scanHackColor;
                     float scale = 0.5F;
                     int tw = Math.round(mc.font.width(tag) * scale) + 6;
                     int sw = mc.getWindow().getGuiScaledWidth();
                     int sh = mc.getWindow().getGuiScaledHeight();
                     int tx = Mth.clamp(Math.round(centerX - tw * 0.5F), 4, sw - tw - 4);
                     int ty = Mth.clamp(Math.round(centerY - size * 0.5F - 8.0F), 4, sh - 12);
                     g.fill(tx, ty, tx + tw, ty + 8, -938867442);
                     g.fill(tx, ty, tx + tw, ty + 1, HoloUi.argb(0.9F * flick, col));
                     g.pose().pushMatrix();
                     g.pose().translate(tx + 3, ty + 2);
                     g.pose().scale(scale, scale);
                     HoloUi.text(g, mc.font, tag, 0, 0, col, 0.96F * flick);
                     g.pose().popMatrix();
                  }
               }
            }
         }
      }
   }

   private static CapriDesktopPet.SpriteChoice selectPetSprite(long now) {
      if (state != CapriDesktopPet.PetState.PANIC_ALERT) {
         if (state == CapriDesktopPet.PetState.GLITCH_TELEPORT) {
            return new CapriDesktopPet.SpriteChoice(CapriSprites.INTRO_01_SIGNAL, false, false);
         }

         if (state == CapriDesktopPet.PetState.SCANNING_HACKING) {
            int phase = (int)(now / 260L % 3L);
            ResourceLocation tex = phase == 0 ? CapriSprites.THINKING : (phase == 1 ? CapriSprites.CROUCH : CapriSprites.LOOK_UP);
            return new CapriDesktopPet.SpriteChoice(tex, false, false);
         }

         if (state == CapriDesktopPet.PetState.NOTIFICATION_HOP) {
            return new CapriDesktopPet.SpriteChoice(now / 140L % 2L == 0L ? CapriSprites.SURPRISED : CapriSprites.WINK_CLOSED, false, false);
         }

         if (state == CapriDesktopPet.PetState.JUMPING) {
            return new CapriDesktopPet.SpriteChoice(CapriSprites.CROUCH, false, false);
         }

         if (state == CapriDesktopPet.PetState.SITTING) {
            if (surface == CapriDesktopPet.Surface.CEILING) {
               ResourceLocation tex = now / 2400L % 3L == 0L ? CapriSprites.CEILING_UPSIDE : CapriSprites.CEILING;
               return new CapriDesktopPet.SpriteChoice(tex, false, true);
            } else {
               return new CapriDesktopPet.SpriteChoice(CapriSprites.SIT_EDGE, true, false);
            }
         } else if (state == CapriDesktopPet.PetState.WALKING) {
            ResourceLocation tex = (int)(walkPhase / 1.35F) % 2 == 0 ? CapriSprites.IDLE_SMIRK : CapriSprites.NEUTRAL;
            return new CapriDesktopPet.SpriteChoice(tex, false, false);
         } else if (surface == CapriDesktopPet.Surface.CEILING) {
            return new CapriDesktopPet.SpriteChoice(CapriSprites.CEILING, false, true);
         } else if (CapriDialogueManager.isThinking()) {
            return new CapriDesktopPet.SpriteChoice(CapriSprites.THINKING, false, false);
         } else if (CapriDialogueManager.isSpeakingNow()) {
            int mouthIdx = (int)(now / 95L % CapriSprites.LIPSYNC_FRAMES.length);
            return new CapriDesktopPet.SpriteChoice(CapriSprites.LIPSYNC_FRAMES[mouthIdx], false, false);
         } else {
            long blinkCycle = now % 3600L;
            if (blinkCycle >= 3380L && blinkCycle < 3440L) {
               return new CapriDesktopPet.SpriteChoice(CapriSprites.WINK_HALF, false, false);
            } else if (blinkCycle >= 3440L && blinkCycle < 3530L) {
               return new CapriDesktopPet.SpriteChoice(CapriSprites.WINK_CLOSED, false, false);
            } else {
               return blinkCycle >= 3530L
                  ? new CapriDesktopPet.SpriteChoice(CapriSprites.WINK_HALF, false, false)
                  : new CapriDesktopPet.SpriteChoice(now / 6500L % 3L == 0L ? CapriSprites.LOOK_RIGHT : CapriSprites.IDLE_SMIRK, false, false);
            }
         }
      } else {
         if (!ClientSandevistanState.psychosis() && ClientSandevistanState.streak < 2) {
            return new CapriDesktopPet.SpriteChoice(now / 380L % 2L == 0L ? CapriSprites.SURPRISED_CLOSED : CapriSprites.SAD, false, false);
         }

         boolean ceil = surface == CapriDesktopPet.Surface.CEILING;
         return new CapriDesktopPet.SpriteChoice(
            now / 420L % 2L == 0L ? CapriSprites.CEILING_UPSIDE : CapriSprites.SURPRISED_CLOSED, false, ceil && now / 420L % 2L == 0L
         );
      }
   }

   private static boolean shouldFlipHorizontal() {
      return switch (surface) {
         case LEFT_WALL, WIN_RIGHT -> facingPositive;
         case RIGHT_WALL, WIN_LEFT -> !facingPositive;
         case CEILING -> !facingPositive;
         default -> facingPositive;
      };
   }

   private static float surfaceRotation(CapriDesktopPet.Surface s) {
      return switch (s) {
         case FLOOR, HOTBAR_TOP, RAM_WIDGET_TOP, WIN_TOP -> 0.0F;
         case LEFT_WALL, WIN_RIGHT -> (float) (Math.PI / 2);
         case RIGHT_WALL, WIN_LEFT -> (float) (-Math.PI / 2);
         case CEILING -> (float) Math.PI;
      };
   }

   private static float approachAngle(float current, float target, float factor) {
      float diff = target - current;

      while (diff > Math.PI) {
         diff -= (float) (Math.PI * 2);
      }

      while (diff < -Math.PI) {
         diff += (float) (Math.PI * 2);
      }

      return Math.abs(diff) < 0.015F ? target : current + diff * factor;
   }

   private static boolean isWindowSurface(CapriDesktopPet.Surface s) {
      return s == CapriDesktopPet.Surface.WIN_TOP || s == CapriDesktopPet.Surface.WIN_LEFT || s == CapriDesktopPet.Surface.WIN_RIGHT;
   }

   @Nullable
   private static CapriDesktopPet.Rect getContainerRect(@Nullable Screen screen, int sw, int sh) {
      if (screen instanceof AbstractContainerScreen<?> container) {
         AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor)container;
         int lx = acc.sandevistan$getLeftPos();
         int ty = acc.sandevistan$getTopPos();
         int w = acc.sandevistan$getImageWidth();
         int h = acc.sandevistan$getImageHeight();
         if (w > 20 && h > 20) {
            int topEdge = screen instanceof CreativeModeInventoryScreen ? Math.max(8, ty - 28) : Math.max(8, ty);
            return new CapriDesktopPet.Rect(Mth.clamp(lx, 4, sw - 24), topEdge, Mth.clamp(lx + w, 24, sw - 4), Mth.clamp(ty + h, topEdge + 24, sh - 4));
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   @Nullable
   private static CapriDesktopPet.Rect getRamWidgetRect(Minecraft mc) {
      int[] b = SandevistanBars.getPanelBounds(mc);
      return b != null && b.length >= 4 ? new CapriDesktopPet.Rect(b[0], b[1], b[2], b[3]) : null;
   }

   private static void drawScanRingUi(GuiGraphicsExtractor g, int cx, int cy, int r, int rgb, float flick, long now) {
      int scanY = cy - r + (int)(now / 22L % Math.max(1, r * 2));
      g.fill(cx - r, scanY, cx + r, scanY + 1, HoloUi.argb(0.75F * flick, rgb));
      int corner = HoloUi.argb(0.85F * flick, rgb);
      int len = 7;
      g.fill(cx - r, cy - r, cx - r + len, cy - r + 1, corner);
      g.fill(cx - r, cy - r, cx - r + 1, cy - r + len, corner);
      g.fill(cx + r - len, cy - r, cx + r, cy - r + 1, corner);
      g.fill(cx + r - 1, cy - r, cx + r, cy - r + len, corner);
      g.fill(cx - r, cy + r - 1, cx - r + len, cy + r, corner);
      g.fill(cx - r, cy + r - len, cx - r + 1, cy + r, corner);
      g.fill(cx + r - len, cy + r - 1, cx + r, cy + r, corner);
      g.fill(cx + r - 1, cy + r - len, cx + r, cy + r, corner);
   }

   private static void drawGlitchWarpSlices(GuiGraphicsExtractor g, int cx, int cy, int r, long now, float flick) {
      int mag = HoloUi.argb(0.75F * flick, 16059976);
      int grn = HoloUi.argb(0.7F * flick, 1634912);

      for (int i = -2; i <= 2; i++) {
         int sy = cy + i * 7 + (int)((now / 35L + i * 7L) % 5L - 2L);
         int off = (int)((now / 25L + i * 13L) % 15L - 7L);
         g.fill(cx - r + off, sy, cx + r + off, sy + 2, i % 2 == 0 ? mag : grn);
      }
   }

   private static void blitRotatedSprite(
      GuiGraphicsExtractor g, ResourceLocation tex, float centerX, float centerY, int size, float angleRad, boolean flipX, int argb
   ) {
      g.pose().pushMatrix();
      g.pose().translate(centerX, centerY);
      if (Math.abs(angleRad) > 0.001F) {
         g.pose().rotate(angleRad);
      }

      if (flipX) {
         g.pose().scale(-1.0F, 1.0F);
      }

      int half = size / 2;
      g.blit(RenderPipelines.GUI_TEXTURED, tex, -half, -half, 0.0F, 0.0F, size, size, 1254, 1254, 1254, 1254, argb);
      g.pose().popMatrix();
   }

   public enum PetState {
      IDLE,
      WALKING,
      SITTING,
      JUMPING,
      GLITCH_TELEPORT,
      NOTIFICATION_HOP,
      SCANNING_HACKING,
      PANIC_ALERT;
   }

   private record Rect(float x0, float y0, float x1, float y1) {
      float width() {
         return this.x1 - this.x0;
      }

      float height() {
         return this.y1 - this.y0;
      }
   }

   private record SpriteChoice(ResourceLocation texture, boolean sittingEdge, boolean useNativeCeilingSprite) {
   }

   public enum Surface {
      FLOOR,
      LEFT_WALL,
      RIGHT_WALL,
      CEILING,
      HOTBAR_TOP,
      RAM_WIDGET_TOP,
      WIN_TOP,
      WIN_LEFT,
      WIN_RIGHT;
   }
}