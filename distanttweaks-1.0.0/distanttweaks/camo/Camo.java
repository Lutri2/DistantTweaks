package distanttweaks.camo;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.io.BufferedWriter;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.ForgeRegistries;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class Camo {
   public static final Logger LOG = LogManager.getLogger("DistantTweaks/Camo");
   static boolean framed;
   static boolean copycats;
   static boolean debug;
   private static boolean enabled = true;
   private static int scanPerTick = 8;
   private static volatile Set<Block> targets = Collections.emptySet();
   private static boolean broken;
   private static final Map<Level, Map<Long, Long>> PENDING = new WeakHashMap();
   private static final Map<Level, int[]> CURSOR = new WeakHashMap();
   private static int[][] spiral = new int[0][];
   private static int spiralRadius = -1;
   private static final Map<Level, Map<Long, Integer>> RETRY = new WeakHashMap();

   private Camo() {
   }

   public static void start(Path var0, boolean var1, boolean var2) {
      loadConfig(var0.resolve("distanttweaks").resolve("camo.properties"));
      if (!enabled) {
         LOG.info("Distant Tweaks: framed/copycat part is turned off in config/distanttweaks/camo.properties.");
      } else {
         framed = var1 && framed;
         copycats = var2 && copycats;
         if (framed || copycats) {
            MinecraftForge.EVENT_BUS.register(Camo.class);
            FMLJavaModLoadingContext.get().getModEventBus().addListener(Camo::onSetup);
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> CamoClient::init);
         }
      }
   }

   private static void onSetup(FMLCommonSetupEvent var0) {
      var0.enqueueWork(() -> {
         Set var0 = Collections.newSetFromMap(new IdentityHashMap());

         for(Map.Entry var2 : ForgeRegistries.BLOCKS.getEntries()) {
            ResourceLocation var3 = ((ResourceKey)var2.getKey()).m_135782_();
            String var4 = var3.m_135827_();
            if (framed && var4.equals("framedblocks") || copycats && (var4.equals("copycats") || var4.equals("create") && var3.m_135815_().startsWith("copycat"))) {
               var0.add((Block)var2.getValue());
            }
         }

         targets = var0;

         try {
            CamoDh.bind();
            LOG.info("Distant Tweaks: {} framed/copycat block types will show their appearance in Distant Horizons ({}{}).", var0.size(), framed ? "FramedBlocks" : "", copycats ? (framed ? ", copycats" : "copycats") : "");
         } catch (Throwable var5) {
            broken = true;
            LOG.error("Distant Tweaks: this Distant Horizons version isn't the one the framed/copycat part expects; it is switched off.", var5);
         }

      });
   }

   static boolean isTarget(Block var0) {
      return targets.contains(var0);
   }

   private static synchronized void schedule(LevelAccessor var0, int var1, int var2, int var3) {
      if (!broken && var0 instanceof Level var4) {
         if (!targets.isEmpty()) {
            long var5 = var4.m_46467_() + (long)var3;
            ((Map)PENDING.computeIfAbsent(var4, (var0x) -> new HashMap())).merge(ChunkPos.m_45589_(var1, var2), var5, Math::max);
            return;
         }
      }

   }

   private static void schedule(LevelAccessor var0, BlockPos var1, int var2) {
      schedule(var0, var1.m_123341_() >> 4, var1.m_123343_() >> 4, var2);
   }

   @SubscribeEvent
   public static void onChunkLoad(ChunkEvent.Load var0) {
      ChunkAccess var2 = var0.getChunk();
      if (var2 instanceof LevelChunk var1) {
         schedule(var0.getLevel(), var1.m_7697_().f_45578_, var1.m_7697_().f_45579_, 1);
      }

   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onRightClick(PlayerInteractEvent.RightClickBlock var0) {
      if (isTarget(var0.getLevel().m_8055_(var0.getPos()).m_60734_())) {
         schedule(var0.getLevel(), var0.getPos(), 3);
         schedule(var0.getLevel(), var0.getPos(), 20);
      }

   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onPlace(BlockEvent.EntityPlaceEvent var0) {
      schedule(var0.getLevel(), var0.getPos(), 3);
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onBreak(BlockEvent.BreakEvent var0) {
      if (isTarget(var0.getState().m_60734_())) {
         schedule(var0.getLevel(), var0.getPos(), 2);
      }

   }

   @SubscribeEvent
   public static void onLevelTick(TickEvent.LevelTickEvent var0) {
      if (var0.phase == Phase.END && !broken && !targets.isEmpty()) {
         try {
            Level var1 = var0.level;
            if (!var1.m_5776_() && var1.m_46472_() == Level.f_46428_ || var1.m_5776_()) {
               CamoDh.tick();
            }

            runDue(var1);
            runRetries(var1);
            roll(var1);
         } catch (Throwable var2) {
            broken = true;
            LOG.error("Distant Tweaks: unexpected problem in the framed/copycat part; it is switched off.", var2);
         }

      }
   }

   private static void runDue(Level var0) {
      ArrayList var1 = new ArrayList();
      synchronized(Camo.class) {
         Map var3 = (Map)PENDING.get(var0);
         if (var3 == null || var3.isEmpty()) {
            return;
         }

         long var4 = var0.m_46467_();
         var3.entrySet().removeIf((var3x) -> {
            if ((Long)var3x.getValue() <= var4) {
               var1.add((Long)var3x.getKey());
               return true;
            } else {
               return false;
            }
         });
      }

      for(long var9 : var1) {
         scan(var0, ChunkPos.m_45592_(var9), ChunkPos.m_45602_(var9));
      }

   }

   private static void roll(Level var0) {
      List var1 = var0.m_6907_();
      if (!var1.isEmpty() && scanPerTick > 0) {
         int var2 = Math.min(32, var0.m_5776_() ? clientRadius() : serverRadius(var0));
         if (var2 != spiralRadius) {
            spiral = spiral(var2);
            spiralRadius = var2;
         }

         int[] var3 = (int[])CURSOR.computeIfAbsent(var0, (var0x) -> new int[1]);

         for(int var4 = 0; var4 < scanPerTick; ++var4) {
            int var10003 = var3[0];
            int var10000 = var3[0];
            var3[0] = var10003 + 1;
            int var5 = var10000;
            if (var3[0] < 0) {
               var3[0] = 0;
            }

            Player var6 = (Player)var1.get(var5 / spiral.length % var1.size());
            int[] var7 = spiral[var5 % spiral.length];
            scan(var0, (var6.m_146903_() >> 4) + var7[0], (var6.m_146907_() >> 4) + var7[1]);
         }

      }
   }

   private static int clientRadius() {
      return CamoClient.renderDistance();
   }

   private static int serverRadius(Level var0) {
      return var0.m_7654_() == null ? 10 : var0.m_7654_().m_6846_().m_11312_();
   }

   private static int[][] spiral(int var0) {
      ArrayList var1 = new ArrayList();

      for(int var2 = 0; var2 <= var0; ++var2) {
         for(int var3 = -var2; var3 <= var2; ++var3) {
            for(int var4 = -var2; var4 <= var2; ++var4) {
               if (Math.max(Math.abs(var3), Math.abs(var4)) == var2) {
                  var1.add(new int[]{var3, var4});
               }
            }
         }
      }

      return (int[][])var1.toArray(new int[0][]);
   }

   private static void scan(Level var0, int var1, int var2) {
      LevelChunk var3 = var0.m_7726_().m_7131_(var1, var2);
      if (var3 != null) {
         HashMap var4 = new HashMap();

         for(BlockEntity var6 : var3.m_62954_().values()) {
            if (var6 != null && !var6.m_58901_() && isTarget(var6.m_58900_().m_60734_())) {
               BlockState var7 = CamoReader.camoOf(var6);
               if (var7 != null) {
                  var4.put(var6.m_58899_().m_121878_(), var7);
               }
            }
         }

         if (CamoCache.put(var0, ChunkPos.m_45589_(var1, var2), (Map)(var4.isEmpty() ? Collections.emptyMap() : var4))) {
            if (debug) {
               LOG.info("Distant Tweaks: chunk {},{} ({}) now has {} dressed-up blocks", var1, var2, var0.m_5776_() ? "client" : "server", var4.size());
            }

            if (!CamoDh.redo(var0, var3)) {
               retryLater(var0, var1, var2);
            }
         }

      }
   }

   private static synchronized void retryLater(Level var0, int var1, int var2) {
      ((Map)RETRY.computeIfAbsent(var0, (var0x) -> new HashMap())).merge(ChunkPos.m_45589_(var1, var2), 1, Integer::sum);
   }

   private static void runRetries(Level var0) {
      if (var0.m_46467_() % 100L == 0L) {
         ArrayList var1;
         Map var2;
         synchronized(Camo.class) {
            var2 = (Map)RETRY.get(var0);
            if (var2 == null || var2.isEmpty()) {
               return;
            }

            var1 = new ArrayList(var2.keySet());
         }

         for(long var4 : var1) {
            LevelChunk var6 = var0.m_7726_().m_7131_(ChunkPos.m_45592_(var4), ChunkPos.m_45602_(var4));
            boolean var7 = var6 == null || CamoDh.redo(var0, var6);
            synchronized(Camo.class) {
               if (!var7 && (Integer)var2.getOrDefault(var4, 0) <= 60) {
                  var2.merge(var4, 1, Integer::sum);
               } else {
                  var2.remove(var4);
               }
            }
         }

      }
   }

   @SubscribeEvent
   public static void onLevelUnload(LevelEvent.Unload var0) {
      LevelAccessor var2 = var0.getLevel();
      if (var2 instanceof Level) {
         Level var1 = (Level)var2;
         synchronized(Camo.class) {
            PENDING.remove(var1);
            RETRY.remove(var1);
         }

         CURSOR.remove(var1);
      }

   }

   static void reset() {
      CamoCache.clear();
      CamoDh.clear();
      synchronized(Camo.class) {
         PENDING.clear();
         RETRY.clear();
      }

      CURSOR.clear();
   }

   @SubscribeEvent
   public static void onServerStopped(ServerStoppedEvent var0) {
      reset();
   }

   @SubscribeEvent
   public static void onCommands(RegisterCommandsEvent var0) {
      var0.getDispatcher().register((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.m_82127_("distanttweaks_camo").requires((var0x) -> var0x.m_6761_(2))).executes((var0x) -> {
         CommandSourceStack var1 = (CommandSourceStack)var0x.getSource();
         var1.m_288197_(() -> Component.m_237113_(status()), false);
         return 1;
      }));
   }

   static String status() {
      String var10000 = broken ? "switched off after a problem; " : "";
      return "Distant Tweaks (framed/copycat): " + var10000 + targets.size() + " block types, " + CamoCache.count() + " dressed-up blocks known, " + CamoDh.swapped + " swapped in Distant Horizons terrain, " + CamoDh.missed + " not known yet" + (debug ? " | DH calls " + CamoDh.calls + " last " + CamoDh.lastSeen : "");
   }

   private static void loadConfig(Path var0) {
      framed = true;
      copycats = true;
      Properties var1 = new Properties();
      if (Files.isRegularFile(var0, new LinkOption[0])) {
         try {
            InputStream var2 = Files.newInputStream(var0);

            try {
               var1.load(var2);
            } catch (Throwable var10) {
               if (var2 != null) {
                  try {
                     var2.close();
                  } catch (Throwable var7) {
                     var10.addSuppressed(var7);
                  }
               }

               throw var10;
            }

            if (var2 != null) {
               var2.close();
            }
         } catch (Exception var11) {
            LOG.warn("Distant Tweaks: could not read {}: {}", var0, var11.toString());
         }
      }

      enabled = !"false".equalsIgnoreCase(var1.getProperty("enabled", "true").trim());
      framed = !"false".equalsIgnoreCase(var1.getProperty("framedBlocks", "true").trim());
      copycats = !"false".equalsIgnoreCase(var1.getProperty("copycats", "true").trim());
      debug = "true".equalsIgnoreCase(var1.getProperty("debugLog", "false").trim());

      try {
         scanPerTick = Math.max(0, Math.min(64, Integer.parseInt(var1.getProperty("chunksCheckedPerTick", "8").trim())));
      } catch (NumberFormatException var6) {
         scanPerTick = 8;
      }

      try {
         Files.createDirectories(var0.getParent());
         BufferedWriter var12 = Files.newBufferedWriter(var0, StandardCharsets.UTF_8);

         try {
            var12.write("# Distant Tweaks - FramedBlocks and copycat blocks in the Distant Horizons far terrain.\n");
            var12.write("# Far away, these blocks are drawn as the block they are dressed up as.\n\n");
            var12.write("# Turn this whole part on or off.\nenabled=" + enabled + "\n\n");
            var12.write("# FramedBlocks blocks.\nframedBlocks=" + framed + "\n\n");
            var12.write("# Create copycat blocks and Create: Copycats+ blocks.\ncopycats=" + copycats + "\n\n");
            var12.write("# How many nearby chunks are re-checked each tick for appearance changes (0 = only when you click a block).\nchunksCheckedPerTick=" + scanPerTick + "\n\n");
            var12.write("# Extra lines in the log, for troubleshooting.\ndebugLog=" + debug + "\n");
         } catch (Throwable var8) {
            if (var12 != null) {
               try {
                  var12.close();
               } catch (Throwable var5) {
                  var8.addSuppressed(var5);
               }
            }

            throw var8;
         }

         if (var12 != null) {
            var12.close();
         }
      } catch (Exception var9) {
         LOG.warn("Distant Tweaks: could not write {}: {}", var0, var9.toString());
      }

   }
}
