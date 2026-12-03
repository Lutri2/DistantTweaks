package distantdetails.client;

import distantdetails.DistantDetails;
import distantdetails.common.Config;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

final class DhIgnore {
   private static boolean done;

   private DhIgnore() {
   }

   static void apply() {
      if (!done && Config.enabled && Config.hideAirfieldTint) {
         done = true;

         try {
            ArrayList var0 = new ArrayList();

            for(Block var2 : Airfield.blocks()) {
               var0.add(BuiltInRegistries.f_256975_.m_7981_(var2).toString());
            }

            if (var0.isEmpty()) {
               return;
            }

            var0.sort((Comparator)null);
            Class var13 = Class.forName("com.seibel.distanthorizons.core.config.Config$Client$Advanced$Graphics$Culling");
            Object var14 = var13.getField("ignoredRenderBlockCsv").get((Object)null);
            Method var3 = var14.getClass().getMethod("get");
            Method var4 = null;
            Method var5 = null;

            for(Method var9 : var14.getClass().getMethods()) {
               if (var9.getParameterCount() == 1 && var9.getName().equals("set")) {
                  var4 = var9;
               }

               if (var9.getParameterCount() == 1 && var9.getName().equals("setWithoutFiringEvents")) {
                  var5 = var9;
               }
            }

            if (var5 != null) {
               var4 = var5;
            }

            String var15 = String.valueOf(var3.invoke(var14));
            LinkedHashSet var16 = new LinkedHashSet();

            for(String var11 : var15.split(",")) {
               if (!var11.trim().isEmpty()) {
                  var16.add(var11.trim());
               }
            }

            int var18 = var16.size();
            var16.addAll(var0);
            if (var16.size() == var18) {
               DistantDetails.LOG.info("Distant Tweaks: Distant Horizons already skips the airfield blocks in its terrain.");
               return;
            }

            var4.invoke(var14, String.join(",", var16));
            DistantDetails.LOG.info("Distant Tweaks: told Distant Horizons to skip {} airfield blocks in its terrain (they are drawn to scale instead).", var16.size() - var18);
         } catch (Throwable var12) {
            DistantDetails.LOG.warn("Distant Tweaks: could not change Distant Horizons' ignored blocks ({}). Add the mass_island_airfields blocks to ignoredRenderBlockCsv in DistantHorizons.toml by hand to remove the coloured squares.", var12.toString());
         }

      }
   }
}
