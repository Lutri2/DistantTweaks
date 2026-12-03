package distantdetails.common;

import distantdetails.DistantDetails;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Properties;

public final class Config {
   public static boolean enabled = true;
   public static boolean airfieldLights = true;
   public static boolean hideAirfieldTint = true;
   public static int airfieldScanRadius = 3072;
   public static double lightMinPixels = (double)1.5F;
   public static boolean pictures = true;
   public static int picturePixelsPerBlock = 16;
   public static boolean shaderPackFix = true;
   public static boolean debugLog = false;

   private Config() {
   }

   public static void load(Path var0) {
      Path var1 = var0.resolve("distanttweaks").resolve("details.properties");
      Properties var2 = new Properties();
      if (Files.isRegularFile(var1, new LinkOption[0])) {
         try {
            BufferedReader var3 = Files.newBufferedReader(var1, StandardCharsets.UTF_8);

            try {
               var2.load(var3);
            } catch (Throwable var12) {
               if (var3 != null) {
                  try {
                     ((Reader)var3).close();
                  } catch (Throwable var9) {
                     var12.addSuppressed(var9);
                  }
               }

               throw var12;
            }

            if (var3 != null) {
               ((Reader)var3).close();
            }
         } catch (IllegalArgumentException | IOException var13) {
            DistantDetails.LOG.warn("Could not read {}, using defaults: {}", var1, ((Exception)var13).toString());
         }
      }

      enabled = bool(var2, "enabled", enabled);
      airfieldLights = bool(var2, "airfieldLights", airfieldLights);
      hideAirfieldTint = bool(var2, "hideAirfieldTint", hideAirfieldTint);
      airfieldScanRadius = integer(var2, "airfieldScanRadius", airfieldScanRadius, 0, 32768);

      try {
         lightMinPixels = Math.max((double)0.0F, Math.min((double)8.0F, Double.parseDouble(var2.getProperty("lightMinPixels", String.valueOf(lightMinPixels)).trim())));
      } catch (NumberFormatException var8) {
         lightMinPixels = (double)1.5F;
      }

      pictures = bool(var2, "pictures", pictures);
      picturePixelsPerBlock = integer(var2, "picturePixelsPerBlock", picturePixelsPerBlock, 1, 32);
      shaderPackFix = bool(var2, "shaderPackFix", shaderPackFix);
      debugLog = bool(var2, "debugLog", debugLog);

      try {
         Files.createDirectories(var1.getParent());
      } catch (IOException var7) {
      }

      try {
         BufferedWriter var14 = Files.newBufferedWriter(var1, StandardCharsets.UTF_8);

         try {
            ((Writer)var14).write("# Distant Tweaks - Airport Lighting and PictureCam in the Distant Horizons far terrain.\n\n");
            ((Writer)var14).write("enabled=" + enabled + "\n\n");
            ((Writer)var14).write("# Draw Airport Lighting (Mass Island's Airfields) lights, windsocks etc. at their real size far away.\n");
            ((Writer)var14).write("airfieldLights=" + airfieldLights + "\n");
            ((Writer)var14).write("# Stop Distant Horizons painting a full block under each light in its colour (adds the airfield\n");
            ((Writer)var14).write("# blocks to Distant Horizons' ignoredRenderBlockCsv setting).\n");
            ((Writer)var14).write("hideAirfieldTint=" + hideAirfieldTint + "\n");
            ((Writer)var14).write("# How far (blocks) to look through Distant Horizons' saved terrain for airfield blocks.\n");
            ((Writer)var14).write("airfieldScanRadius=" + airfieldScanRadius + "\n");
            ((Writer)var14).write("# Everything is drawn at its real size, except that far away a light's glowing lens is never drawn\n");
            ((Writer)var14).write("# smaller than this many pixels, so distant runway lights stay visible as points of light.\n");
            ((Writer)var14).write("# 0 = always exact size (lights then fade out of view beyond about 100-200 blocks).\n");
            ((Writer)var14).write("lightMinPixels=" + lightMinPixels + "\n\n");
            ((Writer)var14).write("# Draw PictureCam pictures far away (each picture is remembered once you have seen it).\n");
            ((Writer)var14).write("pictures=" + pictures + "\n");
            ((Writer)var14).write("# Most picture pixels per block when close (1-32).\n");
            ((Writer)var14).write("picturePixelsPerBlock=" + picturePixelsPerBlock + "\n\n");
            ((Writer)var14).write("# With an Oculus shader pack that has no program of its own for Distant Horizons' extra objects\n");
            ((Writer)var14).write("# (e.g. Photon), give it a copy of its terrain program that keeps small things at their real size.\n");
            ((Writer)var14).write("shaderPackFix=" + shaderPackFix + "\n\n");
            ((Writer)var14).write("debugLog=" + debugLog + "\n");
         } catch (Throwable var10) {
            if (var14 != null) {
               try {
                  ((Writer)var14).close();
               } catch (Throwable var6) {
                  var10.addSuppressed(var6);
               }
            }

            throw var10;
         }

         if (var14 != null) {
            ((Writer)var14).close();
         }
      } catch (IOException var11) {
         DistantDetails.LOG.warn("Could not write {}: {}", var1, var11.toString());
      }

   }

   private static boolean bool(Properties var0, String var1, boolean var2) {
      String var3 = var0.getProperty(var1);
      return var3 == null ? var2 : Boolean.parseBoolean(var3.trim());
   }

   private static int integer(Properties var0, String var1, int var2, int var3, int var4) {
      try {
         String var5 = var0.getProperty(var1);
         return var5 == null ? var2 : Math.max(var3, Math.min(var4, Integer.parseInt(var5.trim())));
      } catch (NumberFormatException var6) {
         return var2;
      }
   }
}
