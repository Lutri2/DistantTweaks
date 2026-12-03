package distantdetails.client;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import distantdetails.DistantDetails;
import distantdetails.common.Config;
import distantdetails.common.ShaderPatch;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

public final class ClientHooks {
   private static boolean active;
   private static boolean airfield;
   private static boolean pictures;
   private static boolean broken;
   private static boolean loggedProblem;
   private static int debugTicks;

   private ClientHooks() {
   }

   public static void init() {
      if (Config.enabled) {
         if (!ModList.get().isLoaded("distanthorizons")) {
            DistantDetails.LOG.warn("Distant Tweaks: Distant Horizons is not installed, nothing to do.");
         } else {
            active = true;
            MinecraftForge.EVENT_BUS.register(ClientHooks.class);
            FMLJavaModLoadingContext.get().getModEventBus().addListener(ClientHooks::onClientSetup);
         }
      }
   }

   private static void onClientSetup(FMLClientSetupEvent var0) {
      var0.enqueueWork(() -> guarded(() -> {
            airfield = ModList.get().isLoaded("mass_island_airfields") && Airfield.installed();
            pictures = ModList.get().isLoaded("picturecam") && Pictures.installed();
            DistantDetails.LOG.info("Distant Tweaks: Airport Lighting {}, PictureCam {}.", airfield ? "found" : "not installed", pictures ? "found" : "not installed");
            if (airfield) {
               DhIgnore.apply();
            }

         }));
   }

   @SubscribeEvent
   public static void onChunkLoad(ChunkEvent.Load var0) {
      if (airfield && !broken && var0.getLevel().m_5776_() && var0.getChunk() instanceof LevelChunk) {
         guarded(() -> Airfield.onChunkLoad((LevelChunk)var0.getChunk()));
      }

   }

   @SubscribeEvent
   public static void onChunkUnload(ChunkEvent.Unload var0) {
      if (airfield && !broken && var0.getLevel().m_5776_()) {
         guarded(() -> Airfield.onChunkUnload(var0.getChunk().m_7697_()));
      }

   }

   @SubscribeEvent
   public static void onLevelUnload(LevelEvent.Unload var0) {
      if (var0.getLevel().m_5776_()) {
         reset();
      }

   }

   @SubscribeEvent
   public static void onLogout(ClientPlayerNetworkEvent.LoggingOut var0) {
      reset();
   }

   private static void reset() {
      if (!broken) {
         guarded(() -> {
            if (airfield) {
               Airfield.reset();
            }

            if (pictures) {
               Pictures.reset();
            }

         });
      }

   }

   @SubscribeEvent
   public static void onClientTick(TickEvent.ClientTickEvent var0) {
      if (var0.phase == Phase.END && !broken && Minecraft.m_91087_().f_91073_ != null) {
         if (Config.debugLog && ++debugTicks % 200 == 0) {
            DistantDetails.LOG.info(status());
         }

         guarded(() -> {
            if (airfield) {
               Airfield.tick();
            }

            if (pictures) {
               Pictures.tick();
            }

         });
      }
   }

   @SubscribeEvent
   public static void onRenderTick(TickEvent.RenderTickEvent var0) {
      if (var0.phase == Phase.START && !broken && Minecraft.m_91087_().f_91073_ != null) {
         guarded(() -> {
            if (airfield) {
               Airfield.frame();
            }

            if (pictures) {
               Pictures.frame();
            }

         });
      }
   }

   @SubscribeEvent
   public static void onCommands(RegisterClientCommandsEvent var0) {
      var0.getDispatcher().register((LiteralArgumentBuilder)Commands.m_82127_("distantdetails").executes((var0x) -> {
         ((CommandSourceStack)var0x.getSource()).m_288197_(() -> Component.m_237113_(status()), false);
         return 1;
      }));
   }

   public static String status() {
      StringBuilder var0 = new StringBuilder("Distant Tweaks: ");
      if (!active) {
         return var0.append("off (Distant Horizons missing or disabled in config)").toString();
      } else {
         if (broken) {
            var0.append("switched itself off after an error (see log). ");
         }

         var0.append(airfield ? Airfield.status() : "Airport Lighting not installed").append("; ");
         var0.append(pictures ? Pictures.status() : "PictureCam not installed").append("; ");
         var0.append(ShaderPatch.lastResult);
         return var0.toString();
      }
   }

   private static void guarded(Runnable var0) {
      try {
         var0.run();
      } catch (LinkageError var2) {
         broken = true;
         DistantDetails.LOG.error("Distant Tweaks: a mod it works with isn't the version it expects, so it has switched itself off.", var2);
      } catch (RuntimeException var3) {
         if (!loggedProblem) {
            loggedProblem = true;
            DistantDetails.LOG.error("Distant Tweaks: unexpected problem (further ones are not logged)", var3);
         }
      }

   }
}
