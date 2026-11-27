package distantdetails.client;

import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.level.storage.LevelResource;

final class WorldKey {
   private WorldKey() {
   }

   static String of(Minecraft var0) {
      IntegratedServer var2 = var0.m_91092_();
      String var1;
      if (var2 != null) {
         Path var3 = var2.m_129843_(LevelResource.f_78182_).toAbsolutePath().normalize();
         var1 = "local_" + String.valueOf(var3.getFileName());
      } else if (var0.m_91089_() != null) {
         var1 = "server_" + var0.m_91089_().f_105363_;
      } else {
         var1 = "unknown";
      }

      String var10000 = var1.replaceAll("[^A-Za-z0-9._-]", "_");
      return var10000 + "/" + var0.f_91073_.m_46472_().m_135782_().toString().replaceAll("[^A-Za-z0-9._-]", "_");
   }

   static Path file(String var0, String var1) {
      return Minecraft.m_91087_().f_91069_.toPath().resolve("distanttweaks").resolve(var0).resolve(var1 + ".dat");
   }
}
