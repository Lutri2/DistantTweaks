package distantaircraft.client;

import distantaircraft.DistantAircraft;
import distantaircraft.common.Config;
import distantaircraft.net.Net;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;

public final class ClientHooks {
   private static boolean dhPresent;
   private static boolean broken;
   private static boolean helloSent;
   private static boolean warnedNoServer;
   private static int helloRange;
   private static int ticks;
   private static boolean loggedProblem;

   private ClientHooks() {
   }

   public static void init() {
      dhPresent = ModList.get().isLoaded("distanthorizons");
      if (!dhPresent) {
         DistantAircraft.LOG.warn("Distant Horizons is not installed, so distant aircraft cannot be drawn. (The hosting side of this mod still works for other players.)");
      }

      MinecraftForge.EVENT_BUS.register(ClientHooks.class);
   }

   public static void onState(Net.StatePacket var0) {
      if (dhPresent && !broken) {
         guarded(() -> Ghosts.onState(var0));
      }

   }

   public static void onAppearance(Net.AppearancePacket var0) {
      if (dhPresent && !broken) {
         guarded(() -> Ghosts.onAppearance(var0));
      }

   }

   @SubscribeEvent
   public static void onLogin(ClientPlayerNetworkEvent.LoggingIn var0) {
      helloSent = false;
      warnedNoServer = false;
      if (dhPresent && !broken) {
         guarded(Ghosts::reset);
      }

   }

   @SubscribeEvent
   public static void onLogout(ClientPlayerNetworkEvent.LoggingOut var0) {
      helloSent = false;
      if (dhPresent && !broken) {
         guarded(Ghosts::reset);
      }

   }

   @SubscribeEvent
   public static void onClientTick(TickEvent.ClientTickEvent var0) {
      if (var0.phase == Phase.END && dhPresent && !broken) {
         Minecraft var1 = Minecraft.m_91087_();
         if (var1.f_91073_ != null && var1.m_91403_() != null) {
            ++ticks;
            guarded(() -> {
               int var1x = Config.maxDistance > 0 ? Config.maxDistance : DhBridge.lodDistanceBlocks();
               if (var1x <= 0) {
                  var1x = 4096;
               }

               if (!helloSent || var1x != helloRange && ticks % 100 == 0) {
                  if (Net.CHANNEL.isRemotePresent(var1.m_91403_().m_104910_())) {
                     Net.CHANNEL.sendToServer(new Net.Hello(var1x));
                  } else if (!warnedNoServer) {
                     warnedNoServer = true;
                     DistantAircraft.LOG.info("The world host does not have Distant Tweaks installed; nothing will be shown at a distance here.");
                  }

                  helloSent = true;
                  helloRange = var1x;
                  Ghosts.range = var1x;
               }

               Ghosts.tick();
            });
         } else {
            helloSent = false;
         }
      }
   }

   @SubscribeEvent
   public static void onRenderTick(TickEvent.RenderTickEvent var0) {
      if (var0.phase == Phase.START && dhPresent && !broken) {
         if (Minecraft.m_91087_().f_91073_ != null) {
            guarded(Ghosts::frame);
         }
      }
   }

   private static void guarded(Runnable var0) {
      try {
         var0.run();
      } catch (LinkageError var2) {
         broken = true;
         DistantAircraft.LOG.error("Distant Tweaks is not compatible with the installed Distant Horizons / Immersive Vehicles version and has switched itself off.", var2);
      } catch (RuntimeException var3) {
         if (!loggedProblem) {
            loggedProblem = true;
            DistantAircraft.LOG.warn("Problem while showing distant aircraft (further ones are not logged)", var3);
         }
      }

   }

   public static double[] debugPose(UUID var0) {
      return Ghosts.debugPose(var0);
   }

   public static String status() {
      int var10000 = Ghosts.ghostCount();
      return "ghosts=" + var10000 + " shown=" + Ghosts.shownCount() + " boxes=" + Ghosts.boxTotal() + " dh=" + dhPresent + " broken=" + broken + " helloSent=" + helloSent + " range=" + helloRange + " dhSeen=" + DhBridge.preCalls + " dhDrawn=" + DhBridge.postCalls;
   }
}
