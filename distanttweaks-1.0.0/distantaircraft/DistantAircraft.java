package distantaircraft;

import distantaircraft.client.ClientHooks;
import distantaircraft.common.Config;
import distantaircraft.net.Net;
import distantaircraft.server.Tracker;
import java.nio.file.Path;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.DistExecutor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class DistantAircraft {
   public static final String MODID = "distanttweaks";
   public static final Logger LOG = LogManager.getLogger("DistantTweaks/Aircraft");

   private DistantAircraft() {
   }

   public static void start(Path var0) {
      Config.load(var0);
      Net.init();
      if (!Config.enabled) {
         LOG.info("Aircraft part is turned off in config/distanttweaks/aircraft.properties.");
      } else {
         MinecraftForge.EVENT_BUS.register(Tracker.class);
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientHooks::init);
      }
   }
}
