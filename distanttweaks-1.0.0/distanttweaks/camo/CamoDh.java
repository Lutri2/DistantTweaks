package distanttweaks.camo;

import com.seibel.distanthorizons.api.DhApi;
import com.seibel.distanthorizons.api.DhApi.Delayed;
import com.seibel.distanthorizons.api.interfaces.block.IDhApiBlockStateWrapper;
import com.seibel.distanthorizons.api.interfaces.world.IDhApiLevelWrapper;
import com.seibel.distanthorizons.api.methods.events.abstractEvents.DhApiChunkProcessingEvent;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiEventParam;
import com.seibel.distanthorizons.api.objects.DhApiResult;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

final class CamoDh extends DhApiChunkProcessingEvent {
   private static final Map<BlockState, IDhApiBlockStateWrapper> WRAPPERS = new ConcurrentHashMap();
   static volatile long swapped;
   static volatile long missed;
   static volatile long calls;
   static volatile String lastSeen = "";
   private static boolean loggedSwapProblem;
   private static boolean loggedRedoProblem;
   private static boolean loggedBusyProblem;
   private static boolean loggedHashProblem;
   private static Object unchangedEntry;
   private static Boolean unchangedOriginal;
   private static int unchangedTicks;
   private static boolean loggedConfigProblem;

   static void bind() {
      DhApi.events.bind(DhApiChunkProcessingEvent.class, new CamoDh());
   }

   public void blockOrBiomeChangedDuringChunkProcessing(DhApiEventParam<DhApiChunkProcessingEvent.EventParam> var1) {
      try {
         DhApiChunkProcessingEvent.EventParam var2 = (DhApiChunkProcessingEvent.EventParam)var1.value;
         ++calls;
         IDhApiBlockStateWrapper var3 = var2.currentBlock;
         if (Camo.debug && var3 != null && (calls & 65535L) == 1L) {
            Object var4 = var3.getWrappedMcObject();
            String var10000 = var4 == null ? "null" : var4.getClass().getSimpleName() + " " + String.valueOf(var4);
            lastSeen = var10000 + " @" + String.valueOf(var2.levelWrapper.getWrappedMcObject());
         }

         if (var3 != null) {
            Object var5 = var3.getWrappedMcObject();
            if (var5 instanceof BlockState) {
               BlockState var11 = (BlockState)var5;
               if (Camo.isTarget(var11.m_60734_())) {
                  Object var6 = var2.levelWrapper.getWrappedMcObject();
                  if (!(var6 instanceof Level)) {
                     return;
                  }

                  Level var12 = (Level)var6;
                  int var13 = (var2.chunkX << 4) + var2.relativeBlockPosX;
                  int var7 = (var2.chunkZ << 4) + var2.relativeBlockPosZ;
                  BlockState var8 = CamoCache.get(var12, var2.chunkX, var2.chunkZ, var13, var2.blockPosY, var7);
                  if (var8 == null) {
                     ++missed;
                     return;
                  }

                  IDhApiBlockStateWrapper var9 = (IDhApiBlockStateWrapper)WRAPPERS.get(var8);
                  if (var9 == null) {
                     var9 = Delayed.wrapperFactory.getBlockStateWrapper(new Object[]{var8}, var2.levelWrapper);
                     if (var9 == null) {
                        return;
                     }

                     WRAPPERS.put(var8, var9);
                  }

                  var2.setBlockOverride(var9);
                  ++swapped;
                  return;
               }
            }
         }

         return;
      } catch (Throwable var10) {
         if (!loggedSwapProblem) {
            loggedSwapProblem = true;
            Camo.LOG.warn("Distant Tweaks: couldn't swap a framed/copycat block in Distant Horizons' terrain", var10);
         }
      }

   }

   static boolean redo(Level var0, LevelChunk var1) {
      try {
         if (Delayed.terrainRepo != null && Delayed.worldProxy != null && Delayed.worldProxy.worldLoaded()) {
            IDhApiLevelWrapper var2 = null;

            for(IDhApiLevelWrapper var4 : Delayed.worldProxy.getAllLoadedLevelWrappers()) {
               if (var4.getWrappedMcObject() == var0) {
                  var2 = var4;
                  break;
               }
            }

            if (var2 != null) {
               if (busy(var2, var1.m_7697_().f_45578_, var1.m_7697_().f_45579_)) {
                  return false;
               } else {
                  if (Camo.debug) {
                     Camo.LOG.info("Distant Tweaks: before redo of {}: {}", var1.m_7697_(), diagnose(var2, var1.m_7697_().f_45578_, var1.m_7697_().f_45579_));
                  }

                  forgetChunkHash(var2, var1.m_7697_().f_45578_, var1.m_7697_().f_45579_);
                  skipUnchangedCheckFor(400);
                  DhApiResult var8 = Delayed.terrainRepo.overwriteChunkDataAsync(var2, new Object[]{var1, var0});
                  if (Camo.debug) {
                     Camo.LOG.info("Distant Tweaks: asked Distant Horizons to redo chunk {} ({}): {} {}", var1.m_7697_(), var0.m_5776_() ? "client" : "server", var8.success, var8.message);
                  }

                  return true;
               }
            } else {
               if (Camo.debug) {
                  StringBuilder var7 = new StringBuilder();

                  for(IDhApiLevelWrapper var5 : Delayed.worldProxy.getAllLoadedLevelWrappers()) {
                     var7.append(var5.getDimensionName()).append('=').append(var5.getWrappedMcObject()).append(' ');
                  }

                  Camo.LOG.info("Distant Tweaks: DH levels: {}", var7);
                  Camo.LOG.info("Distant Tweaks: no Distant Horizons level for {} ({})", var0.m_46472_().m_135782_(), var0.m_5776_() ? "client" : "server");
               }

               return true;
            }
         } else {
            return false;
         }
      } catch (Throwable var6) {
         if (!loggedRedoProblem) {
            loggedRedoProblem = true;
            Camo.LOG.warn("Distant Tweaks: couldn't ask Distant Horizons to redo a chunk", var6);
         }

         return true;
      }
   }

   private static boolean busy(IDhApiLevelWrapper var0, int var1, int var2) {
      try {
         Object var3 = Class.forName("com.seibel.distanthorizons.core.pos.DhChunkPos").getConstructor(Integer.TYPE, Integer.TYPE).newInstance(var1, var2);
         Object var4 = Class.forName("com.seibel.distanthorizons.core.api.internal.SharedApi").getField("WORLD_CHUNK_UPDATE_MANAGER").get((Object)null);

         for(Method var8 : var4.getClass().getMethods()) {
            if (var8.getName().equals("getByLevelWrapper") && var8.getParameterCount() == 1) {
               Object var9 = var8.invoke(var4, var0);
               return var9 != null && Boolean.TRUE.equals(var9.getClass().getMethod("contains", var3.getClass()).invoke(var9, var3));
            }
         }
      } catch (Throwable var10) {
         if (!loggedBusyProblem) {
            loggedBusyProblem = true;
            Camo.LOG.warn("Distant Tweaks: couldn't check Distant Horizons' update queue ({})", var10.toString());
         }
      }

      return false;
   }

   private static void forgetChunkHash(IDhApiLevelWrapper var0, int var1, int var2) {
      try {
         Class var3 = Class.forName("com.seibel.distanthorizons.core.api.internal.SharedApi");
         Object var4 = var3.getMethod("getAbstractDhWorld").invoke((Object)null);
         if (var4 == null) {
            return;
         }

         Class var5 = Class.forName("com.seibel.distanthorizons.core.wrapperInterfaces.world.ILevelWrapper");
         Object var6 = var4.getClass().getMethod("getLevel", var5).invoke(var4, var0);
         if (var6 == null) {
            return;
         }

         Object var7 = Class.forName("com.seibel.distanthorizons.core.pos.DhChunkPos").getConstructor(Integer.TYPE, Integer.TYPE).newInstance(var1, var2);

         Class var8;
         for(var8 = var6.getClass(); var8 != null && !var8.getSimpleName().equals("AbstractDhLevel"); var8 = var8.getSuperclass()) {
         }

         if (var8 == null) {
            return;
         }

         Field var9 = var8.getDeclaredField("updatedChunkHashesByChunkPos");
         var9.setAccessible(true);
         ((Map)var9.get(var6)).remove(var7);
         Object var10 = var8.getField("chunkHashRepo").get(var6);
         if (var10 != null) {
            for(Method var14 : var10.getClass().getMethods()) {
               if (var14.getName().equals("deleteWithKey") && var14.getParameterCount() == 1) {
                  var14.invoke(var10, var7);
                  break;
               }
            }
         }
      } catch (Throwable var15) {
         if (!loggedHashProblem) {
            loggedHashProblem = true;
            Camo.LOG.warn("Distant Tweaks: couldn't make Distant Horizons forget a chunk fingerprint ({}); dressed-up blocks update far away once another block nearby changes.", var15.toString());
         }
      }

   }

   private static synchronized void skipUnchangedCheckFor(int var0) {
      try {
         if (unchangedEntry == null) {
            unchangedEntry = Class.forName("com.seibel.distanthorizons.core.config.Config$Common$LodBuilding").getField("disableUnchangedChunkCheck").get((Object)null);
         }

         if (unchangedOriginal == null) {
            unchangedOriginal = (Boolean)unchangedEntry.getClass().getMethod("get").invoke(unchangedEntry);
            if (!unchangedOriginal) {
               setEntry(Boolean.TRUE);
            }
         }

         unchangedTicks = Math.max(unchangedTicks, var0);
      } catch (Throwable var2) {
         if (!loggedConfigProblem) {
            loggedConfigProblem = true;
            Camo.LOG.warn("Distant Tweaks: couldn't adjust a Distant Horizons setting ({})", var2.toString());
         }
      }

   }

   static synchronized void tick() {
      if (unchangedOriginal != null && --unchangedTicks <= 0) {
         try {
            if (!unchangedOriginal) {
               setEntry(Boolean.FALSE);
            }
         } catch (Throwable var1) {
            Camo.LOG.warn("Distant Tweaks: couldn't restore a Distant Horizons setting ({})", var1.toString());
         }

         unchangedOriginal = null;
      }

   }

   private static void setEntry(Boolean var0) throws Exception {
      for(Method var4 : unchangedEntry.getClass().getMethods()) {
         if (var4.getParameterCount() == 1 && var4.getName().equals("setWithoutSaving")) {
            var4.invoke(unchangedEntry, var0);
            return;
         }
      }

      for(Method var8 : unchangedEntry.getClass().getMethods()) {
         if (var8.getParameterCount() == 1 && var8.getName().equals("setWithoutFiringEvents")) {
            var8.invoke(unchangedEntry, var0);
            return;
         }
      }

   }

   private static String diagnose(IDhApiLevelWrapper var0, int var1, int var2) {
      try {
         Object var3 = Class.forName("com.seibel.distanthorizons.core.pos.DhChunkPos").getConstructor(Integer.TYPE, Integer.TYPE).newInstance(var1, var2);
         Class var4 = Class.forName("com.seibel.distanthorizons.core.api.internal.SharedApi");
         Object var5 = var4.getField("WORLD_CHUNK_UPDATE_MANAGER").get((Object)null);
         Object var6 = null;

         for(Method var10 : var5.getClass().getMethods()) {
            if (var10.getName().equals("getByLevelWrapper") && var10.getParameterCount() == 1) {
               var6 = var10.invoke(var5, var0);
            }
         }

         String var13 = var6 == null ? "no queue" : "queued=" + String.valueOf(var6.getClass().getMethod("contains", var3.getClass()).invoke(var6, var3)) + " count=" + String.valueOf(var6.getClass().getMethod("getQueuedCount").invoke(var6)) + " max=" + String.valueOf(var6.getClass().getField("maxSize").get(var6));
         Object var14 = var4.getMethod("getAbstractDhWorld").invoke((Object)null);
         Class var15 = Class.forName("com.seibel.distanthorizons.core.wrapperInterfaces.world.ILevelWrapper");
         Object var16 = var14.getClass().getMethod("getLevel", var15).invoke(var14, var0);
         Object var11 = var16 == null ? "?" : var16.getClass().getMethod("getChunkHash", var3.getClass()).invoke(var16, var3);
         return var13 + " storedHash=" + String.valueOf(var11) + " dhLevel=" + (var16 == null ? "null" : var16.getClass().getSimpleName());
      } catch (Throwable var12) {
         return "diagnose failed: " + String.valueOf(var12);
      }
   }

   static void clear() {
      WRAPPERS.clear();
   }
}
