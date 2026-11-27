package distantaircraft.common;

import distantaircraft.DistantAircraft;
import java.io.BufferedWriter;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

public final class Config {
   public static boolean enabled = true;
   public static boolean allVehicles = false;
   public static int serverMaxDistance = 8192;
   public static boolean rememberParked = true;
   public static int updateIntervalTicks = 2;
   public static int maxDistance = 0;
   public static int minDistance = 32;
   public static double detail = (double)1.0F;
   public static int maxBoxes = 400000;
   public static boolean debugLog = false;
   public static String shaderMode = "auto";

   private Config() {
   }

   public static void load(Path var0) {
      Path var1 = var0.resolve("distanttweaks").resolve("aircraft.properties");
      Properties var2 = new Properties();
      if (Files.isRegularFile(var1, new LinkOption[0])) {
         try {
            InputStream var3 = Files.newInputStream(var1);

            try {
               var2.load(var3);
            } catch (Throwable var7) {
               if (var3 != null) {
                  try {
                     var3.close();
                  } catch (Throwable var6) {
                     var7.addSuppressed(var6);
                  }
               }

               throw var7;
            }

            if (var3 != null) {
               var3.close();
            }
         } catch (Exception var8) {
            DistantAircraft.LOG.warn("Could not read {}, using defaults", var1, var8);
         }
      }

      enabled = bool(var2, "enabled", enabled);
      allVehicles = "all".equalsIgnoreCase(var2.getProperty("vehicles", allVehicles ? "all" : "aircraft").trim());
      serverMaxDistance = clamp(integer(var2, "serverMaxDistance", serverMaxDistance), 256, 100000);
      rememberParked = bool(var2, "rememberParked", rememberParked);
      updateIntervalTicks = clamp(integer(var2, "updateIntervalTicks", updateIntervalTicks), 1, 20);
      maxDistance = clamp(integer(var2, "maxDistance", maxDistance), 0, 100000);
      minDistance = clamp(integer(var2, "minDistance", minDistance), 0, 1024);
      detail = Math.max((double)0.25F, Math.min((double)4.0F, dbl(var2, "detail", detail)));
      maxBoxes = clamp(integer(var2, "maxBoxes", maxBoxes), 10000, 5000000);
      debugLog = bool(var2, "debugLog", debugLog);
      String var9 = var2.getProperty("shaderMode", shaderMode).trim().toLowerCase(Locale.ROOT);
      shaderMode = !var9.equals("on") && !var9.equals("off") ? "auto" : var9;
      save(var1);
   }

   private static void save(Path var0) {
      try {
         Files.createDirectories(var0.getParent());
         BufferedWriter var1 = Files.newBufferedWriter(var0, StandardCharsets.UTF_8);

         try {
            var1.write("# Distant Tweaks (Immersive Vehicles + Distant Horizons)\n");
            var1.write("# Changes take effect after restarting the game.\n\n");
            var1.write("# Master switch.\n");
            boolean var10001 = enabled;
            var1.write("enabled=" + var10001 + "\n\n");
            var1.write("# ----- Settings used by whoever hosts the world (single player, LAN/World Host host, or server) -----\n\n");
            var1.write("# Which vehicles are shown at a distance: aircraft (planes, helicopters, blimps) or all.\n");
            var1.write("vehicles=" + (allVehicles ? "all" : "aircraft") + "\n\n");
            var1.write("# Furthest distance (in blocks) the host will tell players about aircraft.\n");
            var1.write("serverMaxDistance=" + serverMaxDistance + "\n\n");
            var1.write("# Remember where aircraft were left, so parked aircraft in unloaded areas still show up.\n");
            var1.write("rememberParked=" + rememberParked + "\n\n");
            var1.write("# How often (in game ticks, 20 per second) positions of flying aircraft are sent. 1-20.\n");
            var1.write("updateIntervalTicks=" + updateIntervalTicks + "\n\n");
            var1.write("# ----- Settings used by each player's own game -----\n\n");
            var1.write("# Furthest distance (in blocks) to draw distant aircraft. 0 = same as Distant Horizons' LOD distance.\n");
            var1.write("maxDistance=" + maxDistance + "\n\n");
            var1.write("# Distant stand-ins are never drawn closer than this many blocks.\n");
            var1.write("minDistance=" + minDistance + "\n\n");
            var1.write("# Level of detail. 1.0 is the default, 2.0 is twice as fine (heavier), 0.5 is coarser (lighter).\n");
            var1.write("detail=" + detail + "\n\n");
            var1.write("# Upper limit on the number of little boxes used for all distant aircraft together.\n");
            var1.write("# Lower this if you see frame-rate drops near busy airports.\n");
            var1.write("maxBoxes=" + maxBoxes + "\n\n");
            var1.write("# Shader packs (Oculus/Iris, e.g. Photon) round Distant Horizons shapes to whole blocks, which breaks up\n");
            var1.write("# fine detail. auto = build distant aircraft from whole blocks while a shader pack is on;\n");
            var1.write("# on = always use whole blocks; off = never.\n");
            var1.write("shaderMode=" + shaderMode + "\n\n");
            var1.write("# Extra log output for troubleshooting.\n");
            var1.write("debugLog=" + debugLog + "\n");
         } catch (Throwable var5) {
            if (var1 != null) {
               try {
                  var1.close();
               } catch (Throwable var4) {
                  var5.addSuppressed(var4);
               }
            }

            throw var5;
         }

         if (var1 != null) {
            var1.close();
         }
      } catch (Exception var6) {
         DistantAircraft.LOG.warn("Could not write {}", var0, var6);
      }

   }

   private static boolean bool(Properties var0, String var1, boolean var2) {
      String var3 = var0.getProperty(var1);
      return var3 == null ? var2 : "true".equalsIgnoreCase(var3.trim());
   }

   private static int integer(Properties var0, String var1, int var2) {
      try {
         String var3 = var0.getProperty(var1);
         return var3 == null ? var2 : Integer.parseInt(var3.trim());
      } catch (NumberFormatException var4) {
         return var2;
      }
   }

   private static double dbl(Properties var0, String var1, double var2) {
      try {
         String var4 = var0.getProperty(var1);
         return var4 == null ? var2 : Double.parseDouble(var4.trim());
      } catch (NumberFormatException var5) {
         return var2;
      }
   }

   private static int clamp(int var0, int var1, int var2) {
      return Math.max(var1, Math.min(var2, var0));
   }
}
