package com.smi7i.sandevistan;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/**
 * Optional bridge to Create: Chromeware (NeoForge mod, present only in modded NeoForge/Connector
 * environments). All access is reflective so Fabric builds and environments without Chromeware
 * stay untouched.
 */
public final class ChromewareCompat {
   private static boolean initialized;
   private static boolean available;
   private static Method isActiveMethod;
   private static Method toggleMethod;
   private static Method stopMethod;
   private static Method stateMethod;
   private static Method stateActiveTicksMethod;
   private static Method stateCooldownMethod;
   private static Method hasImplantMethod;
   private static Method fieldsMethod;
   private static Method fieldOwnerMethod;

   private ChromewareCompat() {
   }

   private static synchronized void init() {
      if (initialized) {
         return;
      }

      initialized = true;
      try {
         Class<?> sandevistan = findClass("com.chromeware.sandevistan.Sandevistan");
         Class<?> implant = findClass("com.chromeware.cyberware.SandevistanImplant");
         Class<?> state = findClass("com.chromeware.cyberware.SandevistanState");
         Class<?> field = findClass("com.chromeware.sandevistan.TimeField");
         if (sandevistan == null || implant == null || state == null || field == null) {
            return;
         }

         isActiveMethod = sandevistan.getMethod("isActive", Entity.class);
         toggleMethod = sandevistan.getMethod("toggle", ServerPlayer.class, boolean.class);
         stopMethod = sandevistan.getMethod("stop", net.minecraft.world.entity.LivingEntity.class);
         stateMethod = sandevistan.getMethod("state", net.minecraft.world.entity.LivingEntity.class);
         stateActiveTicksMethod = state.getMethod("activeTicks");
         stateCooldownMethod = state.getMethod("cooldown");
         hasImplantMethod = implant.getMethod("active", net.minecraft.world.entity.LivingEntity.class);
         fieldsMethod = sandevistan.getMethod("fields", Level.class);
         fieldOwnerMethod = field.getMethod("owner");
         available = true;
      } catch (Throwable ignored) {
         available = false;
      }
   }

   private static Class<?> findClass(String name) {
      ClassLoader[] loaders = new ClassLoader[]{
         ChromewareCompat.class.getClassLoader(),
         Thread.currentThread().getContextClassLoader(),
         Entity.class.getClassLoader(),
         ClassLoader.getSystemClassLoader()
      };

      for (ClassLoader loader : loaders) {
         if (loader == null) {
            continue;
         }

         try {
            return Class.forName(name, false, loader);
         } catch (Throwable ignored) {
         }
      }

      return null;
   }

   public static boolean isAvailable() {
      init();
      return available;
   }

   public static boolean isActive(ServerPlayer player) {
      if (!isAvailable()) {
         return false;
      }

      try {
         return Boolean.TRUE.equals(isActiveMethod.invoke(null, player));
      } catch (Throwable ignored) {
         return false;
      }
   }

   public static boolean hasInstalled(ServerPlayer player) {
      if (!isAvailable()) {
         return false;
      }

      try {
         return Boolean.TRUE.equals(hasImplantMethod.invoke(null, player));
      } catch (Throwable ignored) {
         return false;
      }
   }

   public static boolean startIfPossible(ServerPlayer player) {
      if (!isAvailable()) {
         return false;
      }

      try {
         if (Boolean.TRUE.equals(isActiveMethod.invoke(null, player))) {
            return true;
         }

         if (!Boolean.TRUE.equals(hasImplantMethod.invoke(null, player))) {
            return false;
         }

         return Boolean.TRUE.equals(toggleMethod.invoke(null, player, false));
      } catch (Throwable ignored) {
         return false;
      }
   }

   public static void stop(ServerPlayer player) {
      if (!isAvailable()) {
         return;
      }

      try {
         if (Boolean.TRUE.equals(isActiveMethod.invoke(null, player))) {
            stopMethod.invoke(null, player);
         }
      } catch (Throwable ignored) {
      }
   }

   public static int activeTicks(ServerPlayer player) {
      if (!isAvailable()) {
         return 0;
      }

      try {
         Object state = stateMethod.invoke(null, player);
         return state == null ? 0 : ((Number)stateActiveTicksMethod.invoke(state)).intValue();
      } catch (Throwable ignored) {
         return 0;
      }
   }

   public static int cooldown(ServerPlayer player) {
      if (!isAvailable()) {
         return 0;
      }

      try {
         Object state = stateMethod.invoke(null, player);
         return state == null ? 0 : ((Number)stateCooldownMethod.invoke(state)).intValue();
      } catch (Throwable ignored) {
         return 0;
      }
   }

   /** True only when this player owns an actual Chromeware time field (Blink does not create one). */
   public static boolean hasTimeField(ServerPlayer player) {
      if (!isAvailable()) {
         return false;
      }

      try {
         Object result = fieldsMethod.invoke(null, player.level());
         if (result instanceof Collection<?> collection) {
            UUID id = player.getUUID();
            for (Object field : collection) {
               if (field != null && id.equals(fieldOwnerMethod.invoke(field))) {
                  return true;
               }
            }
         }
      } catch (Throwable ignored) {
      }

      return false;
   }
}
