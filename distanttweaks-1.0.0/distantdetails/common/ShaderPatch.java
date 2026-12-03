package distantdetails.common;

import distantdetails.DistantDetails;
import java.lang.reflect.Constructor;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ShaderPatch {
   private static final Pattern SNAP = Pattern.compile("pos\\s*=\\s*floor\\s*\\(\\s*pos\\s*\\+\\s*camera_offset\\s*\\+\\s*0\\.5\\s*\\)\\s*-\\s*camera_offset\\s*;");
   private static final Pattern FADE = Pattern.compile("if\\s*\\(\\s*dither\\s*>\\s*fade\\s*\\)\\s*\\{\\s*discard\\s*;\\s*(return\\s*;\\s*)?\\}");
   private static final Pattern NOISE = Pattern.compile("clamp01\\s*\\(\\s*color\\s*\\*\\s*\\(\\s*noise\\s*\\*\\s*0\\.25\\s*\\+\\s*0\\.85\\s*\\)\\s*\\)");
   private static final Pattern NOISE2 = Pattern.compile("clamp\\s*\\(\\s*color\\s*\\*\\s*\\(\\s*noise\\s*\\*\\s*0\\.25\\s*\\+\\s*0\\.85\\s*\\)\\s*,\\s*0\\.0\\s*,\\s*1\\.0\\s*\\)");
   private static final Map<Object, Object> CACHE = Collections.synchronizedMap(new WeakHashMap());
   public static volatile String lastResult = "no shader pack program seen";

   private ShaderPatch() {
   }

   public static Object patch(Object var0) {
      if (Config.enabled && Config.shaderPackFix) {
         Object var1 = CACHE.get(var0);
         if (var1 != null) {
            return var1;
         } else {
            Object var2 = var0;

            try {
               Class var3 = var0.getClass();
               String var4 = (String)var3.getMethod("getName").invoke(var0);
               if (!"dh_terrain".equals(var4)) {
                  lastResult = "shader pack has its own program (" + var4 + "), left as is";
               } else {
                  String var5 = text(var3.getMethod("getVertexSource").invoke(var0));
                  String var6 = text(var3.getMethod("getFragmentSource").invoke(var0));
                  int[] var7 = new int[3];
                  String var8 = var5 == null ? null : replace(SNAP, var5, "", var7, 0);
                  String var9 = var6;
                  if (var6 != null) {
                     var9 = replace(FADE, var6, "", var7, 1);
                     var9 = replace(NOISE, var9, "color", var7, 2);
                     var9 = replace(NOISE2, var9, "color", var7, 2);
                  }

                  if (var7[0] + var7[1] + var7[2] == 0) {
                     lastResult = "shader pack terrain program has nothing to change";
                  } else {
                     Constructor var10 = null;

                     for(Constructor var14 : var3.getDeclaredConstructors()) {
                        if (var14.getParameterCount() == 8) {
                           var10 = var14;
                        }
                     }

                     if (var10 == null) {
                        lastResult = "unknown Oculus version, left as is";
                     } else {
                        var10.setAccessible(true);
                        var2 = var10.newInstance(var4, var8, text(var3.getMethod("getGeometrySource").invoke(var0)), text(var3.getMethod("getTessControlSource").invoke(var0)), text(var3.getMethod("getTessEvalSource").invoke(var0)), var9, var3.getMethod("getDirectives").invoke(var0), var3.getMethod("getParent").invoke(var0));
                        lastResult = "shader pack fix active (block rounding " + (var7[0] > 0 ? "removed" : "not found") + ", near fade " + (var7[1] > 0 ? "removed" : "not found") + ", noise " + (var7[2] > 0 ? "removed" : "not found") + ")";
                     }
                  }
               }
            } catch (Throwable var15) {
               lastResult = "shader pack fix failed: " + String.valueOf(var15);
               var2 = var0;
            }

            DistantDetails.LOG.info("Distant Tweaks: {}", lastResult);
            CACHE.put(var0, var2);
            return var2;
         }
      } else {
         return var0;
      }
   }

   private static String replace(Pattern var0, String var1, String var2, int[] var3, int var4) {
      Matcher var5 = var0.matcher(var1);
      if (!var5.find()) {
         return var1;
      } else {
         int var10002 = var3[var4]++;
         return var5.replaceAll(var2);
      }
   }

   private static String text(Object var0) {
      return var0 instanceof Optional ? (String)((Optional)var0).orElse((Object)null) : (String)var0;
   }
}
