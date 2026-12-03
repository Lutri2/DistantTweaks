package distantaircraft.client;

import distantaircraft.DistantAircraft;
import distantaircraft.common.Config;
import java.lang.reflect.Method;

final class ShaderPacks {
   private static boolean looked;
   private static Object api;
   private static Method inUse;
   private static Boolean lastLogged;

   private ShaderPacks() {
   }

   static boolean wholeBlocks() {
      if (Config.shaderMode.equals("on")) {
         return true;
      } else if (Config.shaderMode.equals("off")) {
         return false;
      } else {
         boolean var0 = shaderPackInUse();
         if (lastLogged == null || lastLogged != var0) {
            lastLogged = var0;
            DistantAircraft.LOG.info("Distant Tweaks: shader pack {}; building distant aircraft from {} blocks.", var0 ? "in use" : "not in use", var0 ? "whole" : "small");
         }

         return var0;
      }
   }

   private static boolean shaderPackInUse() {
      if (!looked) {
         looked = true;

         try {
            Class var0 = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            api = var0.getMethod("getInstance").invoke((Object)null);
            inUse = var0.getMethod("isShaderPackInUse");
         } catch (Throwable var2) {
            api = null;
         }
      }

      if (api == null) {
         return false;
      } else {
         try {
            return (Boolean)inUse.invoke(api);
         } catch (Throwable var1) {
            api = null;
            return false;
         }
      }
   }
}
