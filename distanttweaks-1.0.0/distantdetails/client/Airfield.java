package distantdetails.client;

import com.seibel.distanthorizons.api.DhApi;
import com.seibel.distanthorizons.api.DhApi.Delayed;
import com.seibel.distanthorizons.api.interfaces.data.IDhApiTerrainDataCache;
import com.seibel.distanthorizons.api.interfaces.render.IDhApiCustomRenderRegister;
import com.seibel.distanthorizons.api.interfaces.render.IDhApiRenderableBoxGroup;
import com.seibel.distanthorizons.api.interfaces.world.IDhApiLevelWrapper;
import com.seibel.distanthorizons.api.methods.events.abstractEvents.DhApiChunkModifiedEvent;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiEventParam;
import com.seibel.distanthorizons.api.objects.DhApiResult;
import com.seibel.distanthorizons.api.objects.data.DhApiTerrainDataPoint;
import distantdetails.DistantDetails;
import distantdetails.common.Config;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;

final class Airfield {
   static final String NAMESPACE = "mass_island_airfields";
   private static final int TILE_CHUNKS = 4;
   private static long lastBandCheck;
   private static Set<Block> blocks;
   private static final Map<Long, ChunkData> CHUNKS = new ConcurrentHashMap();
   private static final Set<Long> LOADED = ConcurrentHashMap.newKeySet();
   private static String storeKey;
   private static volatile boolean storeDirty;
   private static long lastSave;
   private static final Set<Long> DIRTY = ConcurrentHashMap.newKeySet();
   private static final Map<Long, Tile> TILES = new HashMap();
   private static Object tilesRegister;
   private static volatile Scanner scanner;
   private static final Set<Long> PENDING = ConcurrentHashMap.newKeySet();
   private static boolean eventBound;
   private static volatile int events;
   private static int boxCount;
   private static int tileCount;
   private static long lastLoadedCheck;

   private Airfield() {
   }

   private static double minLightSize(double var0) {
      if (Config.lightMinPixels <= (double)0.0F) {
         return (double)0.0F;
      } else {
         Minecraft var2 = Minecraft.m_91087_();
         double var3 = Math.toRadians((double)(Integer)var2.f_91066_.m_231837_().m_231551_());
         double var5 = (double)Math.max(1, var2.m_91268_().m_85442_()) / ((double)2.0F * Math.tan(var3 / (double)2.0F));
         return Config.lightMinPixels * var0 / var5;
      }
   }

   private static int band(double var0) {
      return var0 <= (double)0.0F ? -2147483647 : (int)Math.floor(Math.log(var0) / Math.log(1.4));
   }

   static void bindEvents() {
      if (!eventBound) {
         eventBound = true;
         DhApi.events.bind(DhApiChunkModifiedEvent.class, new DhApiChunkModifiedEvent() {
            public void onChunkModified(DhApiEventParam<DhApiChunkModifiedEvent.EventParam> var1) {
               if (var1 != null && var1.value != null) {
                  Airfield.PENDING.add(ChunkPos.m_45589_(((DhApiChunkModifiedEvent.EventParam)var1.value).chunkX, ((DhApiChunkModifiedEvent.EventParam)var1.value).chunkZ));
                  ++Airfield.events;
               }

            }
         });
      }
   }

   static Set<Block> blocks() {
      if (blocks == null) {
         HashSet var0 = new HashSet();

         for(Block var2 : BuiltInRegistries.f_256975_) {
            if ("mass_island_airfields".equals(BuiltInRegistries.f_256975_.m_7981_(var2).m_135827_())) {
               var0.add(var2);
            }
         }

         blocks = var0;
      }

      return blocks;
   }

   static boolean installed() {
      return !blocks().isEmpty();
   }

   private static long tileKey(int var0, int var1) {
      return ChunkPos.m_45589_(Math.floorDiv(var0, 4), Math.floorDiv(var1, 4));
   }

   static void onChunkLoad(LevelChunk var0) {
      ChunkPos var1 = var0.m_7697_();
      long var2 = var1.m_45588_();
      Set var4 = blocks();
      LongArrayList var5 = new LongArrayList();
      ArrayList var6 = new ArrayList();
      LevelChunkSection[] var7 = var0.m_7103_();

      for(int var8 = 0; var8 < var7.length; ++var8) {
         LevelChunkSection var9 = var7[var8];
         if (var9 != null && !var9.m_188008_() && var9.m_63019_().m_63109_((var1x) -> var4.contains(var1x.m_60734_()))) {
            int var10 = var0.m_151568_(var8) << 4;

            for(int var11 = 0; var11 < 16; ++var11) {
               for(int var12 = 0; var12 < 16; ++var12) {
                  for(int var13 = 0; var13 < 16; ++var13) {
                     BlockState var14 = var9.m_62982_(var13, var11, var12);
                     if (var4.contains(var14.m_60734_())) {
                        var5.add(BlockPos.m_121882_(var1.m_45604_() + var13, var10 + var11, var1.m_45605_() + var12));
                        var6.add(var14);
                     }
                  }
               }
            }
         }
      }

      if (var5.isEmpty()) {
         if (CHUNKS.remove(var2) != null) {
            storeDirty = true;
         }
      } else {
         CHUNKS.put(var2, new ChunkData(var5.toLongArray(), (BlockState[])var6.toArray(new BlockState[0]), true));
         storeDirty = true;
      }

      DIRTY.add(tileKey(var1.f_45578_, var1.f_45579_));
   }

   static void onChunkUnload(ChunkPos var0) {
   }

   private static boolean gameDraws(Minecraft var0, int var1, int var2) {
      if (var0.f_91073_ != null && var0.f_91073_.m_7232_(var1, var2)) {
         int var3 = var0.f_91066_.m_193772_();
         ChunkPos var4 = var0.f_91074_ == null ? new ChunkPos(0, 0) : var0.f_91074_.m_146902_();
         return Math.max(Math.abs(var1 - var4.f_45578_), Math.abs(var2 - var4.f_45579_)) <= var3;
      } else {
         return false;
      }
   }

   static void frame() {
      Minecraft var0 = Minecraft.m_91087_();
      long var1 = System.currentTimeMillis();
      if (var1 - lastLoadedCheck > 1000L) {
         lastLoadedCheck = var1;

         for(Long var4 : CHUNKS.keySet()) {
            int var5 = ChunkPos.m_45592_(var4);
            int var6 = ChunkPos.m_45602_(var4);
            boolean var7 = gameDraws(var0, var5, var6);
            if (var7 != LOADED.contains(var4)) {
               if (var7) {
                  LOADED.add(var4);
               } else {
                  LOADED.remove(var4);
               }

               DIRTY.add(tileKey(var5, var6));
            }
         }
      }

      IDhApiCustomRenderRegister var16 = Dh.register();
      if (var16 != tilesRegister) {
         TILES.clear();
         tilesRegister = var16;

         for(Long var19 : CHUNKS.keySet()) {
            DIRTY.add(tileKey(ChunkPos.m_45592_(var19), ChunkPos.m_45602_(var19)));
         }
      }

      if (var16 != null && Config.airfieldLights) {
         long var18 = System.currentTimeMillis();
         if (Config.lightMinPixels > (double)0.0F && var18 - lastBandCheck > 500L) {
            lastBandCheck = var18;
            Vec3 var20 = Minecraft.m_91087_().f_91063_.m_109153_().m_90583_();

            for(Map.Entry var8 : TILES.entrySet()) {
               Tile var9 = (Tile)var8.getValue();
               if (var9.hasGlow) {
                  double var10 = ((double)(ChunkPos.m_45592_((Long)var8.getKey()) * 4) + (double)2.0F) * (double)16.0F;
                  double var12 = ((double)(ChunkPos.m_45602_((Long)var8.getKey()) * 4) + (double)2.0F) * (double)16.0F;
                  double var14 = Math.sqrt((var10 - var20.f_82479_) * (var10 - var20.f_82479_) + (var12 - var20.f_82481_) * (var12 - var20.f_82481_));
                  if (band(minLightSize(var14)) != var9.band) {
                     DIRTY.add((Long)var8.getKey());
                  }
               }
            }
         }

         int var21 = 6;
         Iterator var23 = DIRTY.iterator();

         while(var23.hasNext() && var21-- > 0) {
            long var24 = (Long)var23.next();
            var23.remove();
            rebuild(var16, var24);
         }

      }
   }

   private static void rebuild(IDhApiCustomRenderRegister var0, long var1) {
      int var3 = ChunkPos.m_45592_(var1);
      int var4 = ChunkPos.m_45602_(var1);
      int var5 = var3 * 4 * 16;
      int var6 = var4 * 4 * 16;
      ArrayList var7 = new ArrayList();
      ArrayList var8 = new ArrayList();
      Vec3 var9 = Minecraft.m_91087_().f_91063_.m_109153_().m_90583_();

      for(int var10 = var3 * 4; var10 < (var3 + 1) * 4; ++var10) {
         for(int var11 = var4 * 4; var11 < (var4 + 1) * 4; ++var11) {
            long var12 = ChunkPos.m_45589_(var10, var11);
            ChunkData var14 = (ChunkData)CHUNKS.get(var12);
            if (var14 != null && !gameDraws(Minecraft.m_91087_(), var10, var11)) {
               for(int var15 = 0; var15 < var14.pos.length; ++var15) {
                  float var16 = (float)(BlockPos.m_121983_(var14.pos[var15]) - var5);
                  float var17 = (float)BlockPos.m_122008_(var14.pos[var15]);
                  float var18 = (float)(BlockPos.m_122015_(var14.pos[var15]) - var6);
                  double var19 = (double)(var16 + (float)var5);
                  double var21 = (double)(var18 + (float)var6);
                  double var23 = minLightSize(Math.sqrt((var19 - var9.f_82479_) * (var19 - var9.f_82479_) + ((double)var17 - var9.f_82480_) * ((double)var17 - var9.f_82480_) + (var21 - var9.f_82481_) * (var21 - var9.f_82481_)));

                  for(AirfieldShapes.Part var26 : AirfieldShapes.parts(var14.states[var15])) {
                     if (!var26.glow) {
                        var7.add(new Dh.Box(var16 + var26.x0, var17 + var26.y0, var18 + var26.z0, var16 + var26.x1, var17 + var26.y1, var18 + var26.z1, var26.rgb));
                     } else {
                        float var27 = (float)Math.max((double)((var26.x1 - var26.x0) / 2.0F), var23 / (double)2.0F);
                        float var28 = (float)Math.max((double)((var26.y1 - var26.y0) / 2.0F), var23 / (double)2.0F);
                        float var29 = (float)Math.max((double)((var26.z1 - var26.z0) / 2.0F), var23 / (double)2.0F);
                        float var30 = (var26.x0 + var26.x1) / 2.0F;
                        float var31 = (var26.y0 + var26.y1) / 2.0F;
                        float var32 = (var26.z0 + var26.z1) / 2.0F;
                        var8.add(new Dh.Box(var16 + var30 - var27, var17 + var31 - var28, var18 + var32 - var29, var16 + var30 + var27, var17 + var31 + var28, var18 + var32 + var29, var26.rgb, true));
                     }
                  }
               }
            }
         }
      }

      if (Config.debugLog) {
         float[] var33 = new float[]{Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};

         for(List var37 : List.of(var7, var8)) {
            for(Dh.Box var39 : var37) {
               var33[0] = Math.min(var33[0], var39.x0);
               var33[1] = Math.min(var33[1], var39.y0);
               var33[2] = Math.min(var33[2], var39.z0);
               var33[3] = Math.max(var33[3], var39.x1);
               var33[4] = Math.max(var33[4], var39.y1);
               var33[5] = Math.max(var33[5], var39.z1);
            }
         }

         DistantDetails.LOG.info("Distant Tweaks: tile {},{} origin {},{}: {} plain + {} glow boxes, extent {}", var3, var4, var5, var6, var7.size(), var8.size(), Arrays.toString(var33));
      }

      Tile var34 = (Tile)TILES.get(var1);
      if (var34 == null) {
         if (var7.isEmpty() && var8.isEmpty()) {
            return;
         }

         var34 = new Tile();
         var34.plain = Dh.newGroup(var0, "airfield", (double)var5, (double)0.0F, (double)var6, false);
         var34.glow = Dh.newGroup(var0, "airfield_lights", (double)var5, (double)0.0F, (double)var6, true);
         TILES.put(var1, var34);
      }

      apply(var34.plain, var7);
      apply(var34.glow, var8);
      var34.hasGlow = !var8.isEmpty();
      double var36 = (double)(var5 + 32);
      double var38 = (double)(var6 + 32);
      var34.band = band(minLightSize(Math.sqrt((var36 - var9.f_82479_) * (var36 - var9.f_82479_) + (var38 - var9.f_82481_) * (var38 - var9.f_82481_))));
      count();
   }

   private static void apply(IDhApiRenderableBoxGroup var0, List<Dh.Box> var1) {
      Dh.setBoxes(var0, Dh.toDh(var1));
      var0.setActive(!var1.isEmpty());
   }

   private static void count() {
      int var0 = 0;
      int var1 = 0;

      for(Tile var3 : TILES.values()) {
         if (var3.plain.isActive() || var3.glow.isActive()) {
            ++var1;
            var0 += var3.plain.size() + var3.glow.size();
         }
      }

      boxCount = var0;
      tileCount = var1;
   }

   static void reset() {
      save();
      storeKey = null;
      CHUNKS.clear();
      LOADED.clear();
      DIRTY.clear();

      for(Tile var1 : TILES.values()) {
         var1.plain.setActive(false);
         var1.glow.setActive(false);
      }

      TILES.clear();
      tilesRegister = null;
      Scanner var2 = scanner;
      if (var2 != null) {
         var2.stop = true;
      }

      scanner = null;
      AirfieldShapes.clear();
   }

   static void tick() {
      if (Config.airfieldLights) {
         Minecraft var0 = Minecraft.m_91087_();
         if (var0.f_91074_ != null && var0.f_91073_ != null) {
            String var1 = WorldKey.of(var0);
            if (!var1.equals(storeKey)) {
               save();
               storeKey = var1;
               load();
            }

            long var2 = System.currentTimeMillis();
            if (storeDirty && var2 - lastSave > 60000L) {
               save();
            }

            if (Config.airfieldScanRadius > 0) {
               IDhApiLevelWrapper var4 = Dh.level();
               if (var4 != null && Delayed.terrainRepo != null) {
                  int var5 = Math.floorDiv(var0.f_91074_.m_146903_(), 512);
                  int var6 = Math.floorDiv(var0.f_91074_.m_146907_(), 512);
                  Scanner var7 = scanner;
                  if (var7 == null || var7.level != var4 || Math.abs(var7.centerX - var5) > 1 || Math.abs(var7.centerZ - var6) > 1) {
                     if (var7 != null) {
                        var7.stop = true;
                     }

                     bindEvents();
                     var7 = new Scanner(var4, var5, var6, (Set)(var7 != null && var7.level == var4 ? var7.done : new HashSet()));
                     scanner = var7;
                     Thread var8 = new Thread(var7, "DistantDetails-AirfieldScan");
                     var8.setDaemon(true);
                     var8.setPriority(1);
                     var8.start();
                  }
               }
            }
         }
      }
   }

   private static void collect(DhApiTerrainDataPoint[][][] var0, int var1, int var2, Map<Long, LongArrayList> var3, Map<Long, List<BlockState>> var4) {
      Set var5 = blocks();

      for(int var6 = 0; var6 < var0.length; ++var6) {
         DhApiTerrainDataPoint[][] var7 = var0[var6];
         if (var7 != null) {
            for(int var8 = 0; var8 < var7.length; ++var8) {
               DhApiTerrainDataPoint[] var9 = var7[var8];
               if (var9 != null) {
                  for(DhApiTerrainDataPoint var13 : var9) {
                     if (var13 != null && var13.blockStateWrapper != null && var13.detailLevel == 0) {
                        Object var14 = var13.blockStateWrapper.getWrappedMcObject();
                        if (var14 instanceof BlockState && var5.contains(((BlockState)var14).m_60734_())) {
                           int var15 = var1 + var6;
                           int var16 = var2 + var8;
                           long var17 = ChunkPos.m_45589_(var15 >> 4, var16 >> 4);
                           if (Config.debugLog) {
                              DistantDetails.LOG.info("Distant Tweaks: DH terrain has {} at {},{} y {}..{}", var14, var15, var16, var13.bottomYBlockPos, var13.topYBlockPos);
                           }

                           for(int var19 = var13.bottomYBlockPos; var19 < var13.topYBlockPos && var19 < var13.bottomYBlockPos + 16; ++var19) {
                              ((LongArrayList)var3.computeIfAbsent(var17, (var0x) -> new LongArrayList())).add(BlockPos.m_121882_(var15, var19, var16));
                              ((List)var4.computeIfAbsent(var17, (var0x) -> new ArrayList())).add((BlockState)var14);
                           }
                        }
                     }
                  }
               }
            }
         }
      }

   }

   private static void load() {
      Path var0 = WorldKey.file("airfield", storeKey);
      if (Files.isRegularFile(var0, new LinkOption[0])) {
         try {
            CompoundTag var1 = NbtIo.m_128937_(var0.toFile());
            ListTag var2 = var1.m_128437_("palette", 10);
            BlockState[] var3 = new BlockState[var2.size()];

            for(int var4 = 0; var4 < var3.length; ++var4) {
               var3[var4] = NbtUtils.m_247651_(BuiltInRegistries.f_256975_.m_255303_(), var2.m_128728_(var4));
            }

            ListTag var15 = var1.m_128437_("chunks", 10);
            int var5 = 0;

            for(int var6 = 0; var6 < var15.size(); ++var6) {
               CompoundTag var7 = var15.m_128728_(var6);
               long[] var8 = var7.m_128467_("pos");
               int[] var9 = var7.m_128465_("state");
               if (var8.length == var9.length) {
                  BlockState[] var10 = new BlockState[var9.length];
                  boolean var11 = true;

                  for(int var12 = 0; var12 < var9.length; ++var12) {
                     if (var9[var12] < 0 || var9[var12] >= var3.length || !blocks().contains(var3[var9[var12]].m_60734_())) {
                        var11 = false;
                        break;
                     }

                     var10[var12] = var3[var9[var12]];
                  }

                  if (var11) {
                     long var16 = var7.m_128454_("chunk");
                     if (CHUNKS.putIfAbsent(var16, new ChunkData(var8, var10, false)) == null) {
                        DIRTY.add(tileKey(ChunkPos.m_45592_(var16), ChunkPos.m_45602_(var16)));
                        var5 += var8.length;
                     }
                  }
               }
            }

            if (Config.debugLog) {
               DistantDetails.LOG.info("Distant Tweaks: remembered {} airfield blocks from {}", var5, var0);
            }
         } catch (Exception var14) {
            DistantDetails.LOG.warn("Distant Tweaks: could not read saved airfield blocks {}: {}", var0, var14.toString());
         }

      }
   }

   static void save() {
      if (storeKey != null && storeDirty) {
         storeDirty = false;
         lastSave = System.currentTimeMillis();
         Path var0 = WorldKey.file("airfield", storeKey);

         try {
            Files.createDirectories(var0.getParent());
            CompoundTag var1 = new CompoundTag();
            ListTag var2 = new ListTag();
            IdentityHashMap var3 = new IdentityHashMap();
            ListTag var4 = new ListTag();

            for(Map.Entry var6 : CHUNKS.entrySet()) {
               ChunkData var7 = (ChunkData)var6.getValue();
               int[] var8 = new int[var7.states.length];

               for(int var9 = 0; var9 < var8.length; ++var9) {
                  Integer var10 = (Integer)var3.get(var7.states[var9]);
                  if (var10 == null) {
                     var10 = var2.size();
                     var3.put(var7.states[var9], var10);
                     var2.add(NbtUtils.m_129202_(var7.states[var9]));
                  }

                  var8[var9] = var10;
               }

               CompoundTag var13 = new CompoundTag();
               var13.m_128356_("chunk", (Long)var6.getKey());
               var13.m_128388_("pos", var7.pos);
               var13.m_128385_("state", var8);
               var4.add(var13);
            }

            var1.m_128365_("palette", var2);
            var1.m_128365_("chunks", var4);
            Path var12 = var0.resolveSibling(String.valueOf(var0.getFileName()) + ".tmp");
            NbtIo.m_128944_(var1, var12.toFile());
            Files.move(var12, var0, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
         } catch (Exception var11) {
            DistantDetails.LOG.warn("Distant Tweaks: could not save airfield blocks {}: {}", var0, var11.toString());
         }

      }
   }

   static String status() {
      int var0 = 0;

      for(ChunkData var2 : CHUNKS.values()) {
         var0 += var2.pos.length;
      }

      Scanner var3 = scanner;
      int var10000 = events;
      return "DH change events " + var10000 + ", airfield chunks the game draws itself " + LOADED.size() + ", airfield blocks known " + var0 + ", drawn in " + tileCount + " areas (" + boxCount + " boxes), terrain read " + (var3 == null ? 0 : var3.done.size()) + " chunks";
   }

   private static final class ChunkData {
      final long[] pos;
      final BlockState[] states;
      final boolean live;

      ChunkData(long[] var1, BlockState[] var2, boolean var3) {
         this.pos = var1;
         this.states = var2;
         this.live = var3;
      }
   }

   private static final class Tile {
      IDhApiRenderableBoxGroup plain;
      IDhApiRenderableBoxGroup glow;
      int band = Integer.MIN_VALUE;
      boolean hasGlow;
   }

   private static final class Scanner implements Runnable {
      final IDhApiLevelWrapper level;
      final int centerX;
      final int centerZ;
      final Set<Long> done;
      volatile boolean stop;
      private IDhApiTerrainDataCache cache;

      private IDhApiTerrainDataCache cache() {
         if (this.cache == null) {
            this.cache = Delayed.terrainRepo.createSoftCache();
         }

         return this.cache;
      }

      Scanner(IDhApiLevelWrapper var1, int var2, int var3, Set<Long> var4) {
         this.level = var1;
         this.centerX = var2;
         this.centerZ = var3;
         this.done = var4;
      }

      public void run() {
         int var1 = Config.airfieldScanRadius + 15 >> 4;
         int var2 = this.centerX * 32 + 16;
         int var3 = this.centerZ * 32 + 16;
         int var4 = 0;
         int var5 = 0;
         long var6 = System.currentTimeMillis();

         for(int var8 = 0; var8 <= var1 && !this.stop; ++var8) {
            for(int var9 = -var8; var9 <= var8 && !this.stop; ++var9) {
               for(int var10 = -var8; var10 <= var8 && !this.stop; ++var10) {
                  if (Math.max(Math.abs(var9), Math.abs(var10)) == var8) {
                     long var11 = ChunkPos.m_45589_(var2 + var9, var3 + var10);
                     if (this.done.add(var11)) {
                        try {
                           var4 += this.scanChunk(var2 + var9, var3 + var10);
                        } catch (Throwable var19) {
                           if (Config.debugLog && var5 < 3) {
                              DistantDetails.LOG.info("Distant Tweaks: chunk {},{} not readable: {}", var2 + var9, var3 + var10, var19.toString());
                           }
                        }

                        ++var5;
                        if (var5 % 256 == 0) {
                           if (Config.debugLog && var5 % 8192 == 0) {
                              DistantDetails.LOG.info("Distant Tweaks: read {} chunks of Distant Horizons terrain in {} s, {} airfield blocks", var5, (System.currentTimeMillis() - var6) / 1000L, var4);
                           }

                           try {
                              Thread.sleep(5L);
                           } catch (InterruptedException var17) {
                              return;
                           }
                        }
                     }
                  }
               }
            }
         }

         if (Config.debugLog) {
            DistantDetails.LOG.info("Distant Tweaks: finished reading Distant Horizons terrain ({} chunks in {} s), {} airfield blocks", var5, (System.currentTimeMillis() - var6) / 1000L, var4);
         }

         int var20 = Config.airfieldScanRadius + 15 >> 4;

         while(!this.stop) {
            try {
               Thread.sleep(500L);
            } catch (InterruptedException var16) {
               return;
            }

            Iterator var21 = Airfield.PENDING.iterator();
            int var22 = 64;

            while(var21.hasNext() && var22-- > 0 && !this.stop) {
               long var23 = (Long)var21.next();
               var21.remove();
               int var13 = ChunkPos.m_45592_(var23);
               int var14 = ChunkPos.m_45602_(var23);
               if (Math.abs(var13 - this.centerX * 32 - 16) <= var20 + 32 && Math.abs(var14 - this.centerZ * 32 - 16) <= var20 + 32) {
                  try {
                     this.scanChunk(var13, var14);
                  } catch (Throwable var18) {
                     if (Config.debugLog) {
                        DistantDetails.LOG.info("Distant Tweaks: chunk {},{} not readable: {}", var13, var14, var18.toString());
                     }
                  }
               }
            }
         }

      }

      private int scanChunk(int var1, int var2) {
         DhApiResult var3 = Delayed.terrainRepo.getAllTerrainDataAtChunkPos(this.level, var1, var2, this.cache());
         if (var3 != null && var3.success && var3.payload != null) {
            long var4 = ChunkPos.m_45589_(var1, var2);
            ChunkData var6 = (ChunkData)Airfield.CHUNKS.get(var4);
            if (var6 != null && var6.live) {
               return 0;
            } else {
               HashMap var7 = new HashMap();
               HashMap var8 = new HashMap();
               Airfield.collect((DhApiTerrainDataPoint[][][])var3.payload, var1 << 4, var2 << 4, var7, var8);
               LongArrayList var9 = (LongArrayList)var7.get(var4);
               if (var9 == null) {
                  if (var6 != null) {
                     Airfield.CHUNKS.remove(var4);
                     Airfield.DIRTY.add(Airfield.tileKey(var1, var2));
                     Airfield.storeDirty = true;
                  }

                  return 0;
               } else {
                  Airfield.CHUNKS.put(var4, new ChunkData(var9.toLongArray(), (BlockState[])((List)var8.get(var4)).toArray(new BlockState[0]), false));
                  Airfield.DIRTY.add(Airfield.tileKey(var1, var2));
                  Airfield.storeDirty = true;
                  return var9.size();
               }
            }
         } else {
            return 0;
         }
      }
   }
}
