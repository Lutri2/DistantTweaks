package distanttweaks.camo;

import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;

final class CamoClient {
   private CamoClient() {
   }

   static void init() {
      MinecraftForge.EVENT_BUS.addListener((var0) -> Camo.reset());
   }

   static int renderDistance() {
      return Minecraft.m_91087_().f_91066_.m_193772_();
   }
}
