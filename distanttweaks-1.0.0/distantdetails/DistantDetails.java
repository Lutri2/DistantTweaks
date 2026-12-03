package distantdetails;

import distantdetails.client.ClientHooks;
import distantdetails.common.Config;
import java.nio.file.Path;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class DistantDetails {
   public static final String MODID = "distanttweaks";
   public static final Logger LOG = LogManager.getLogger("DistantTweaks/Details");

   private DistantDetails() {
   }

   public static void start(Path var0) {
      Config.load(var0);
      DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientHooks::init);
   }
}
