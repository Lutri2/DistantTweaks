package distanttweaks;

import distantaircraft.DistantAircraft;
import distantdetails.DistantDetails;
import distanttweaks.camo.Camo;
import java.nio.file.Path;
import net.minecraftforge.fml.IExtensionPoint;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod("distanttweaks")
public final class DistantTweaks {
   public static final String MODID = "distanttweaks";
   public static final Logger LOG = LogManager.getLogger("DistantTweaks");

   public DistantTweaks() {
      ModLoadingContext.get().registerExtensionPoint(IExtensionPoint.DisplayTest.class, () -> new IExtensionPoint.DisplayTest(() -> "OHNOES\ud83d\ude31\ud83d\ude31\ud83d\ude31\ud83d\ude31\ud83d\ude31\ud83d\ude31\ud83d\ude31\ud83d\ude31\ud83d\ude31\ud83d\ude31\ud83d\ude31\ud83d\ude31\ud83d\ude31\ud83d\ude31\ud83d\ude31\ud83d\ude31\ud83d\ude31", (var0, var1) -> true));
      Path var1 = FMLPaths.CONFIGDIR.get();
      ModList var2 = ModList.get();
      boolean var3 = var2.isLoaded("distanthorizons");
      if (var2.isLoaded("mts")) {
         DistantAircraft.start(var1);
      }

      boolean var4 = var2.isLoaded("mass_island_airfields");
      boolean var5 = var2.isLoaded("picturecam");
      boolean var6 = var2.isLoaded("oculus");
      if (var4 || var5 || var6) {
         DistantDetails.start(var1);
      }

      boolean var7 = var2.isLoaded("framedblocks");
      boolean var8 = var2.isLoaded("create");
      if (var3 && (var7 || var8)) {
         Camo.start(var1, var7, var8);
      }

      LOG.info("Distant Tweaks parts: aircraft {}, airport lighting {}, pictures {}, Photon/Oculus fix {}, FramedBlocks {}, copycats {}{}", on(var2.isLoaded("mts")), on(var4), on(var5), on(var6), on(var7 && var3), on(var8 && var3), var3 ? "" : " (Distant Horizons not installed: nothing is drawn far away)");
   }

   private static String on(boolean var0) {
      return var0 ? "on" : "off (mod not installed)";
   }
}
