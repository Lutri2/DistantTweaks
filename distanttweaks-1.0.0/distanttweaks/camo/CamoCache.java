package distanttweaks.camo;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

final class CamoCache {
   private static final Map<Key, Map<Long, Map<Long, BlockState>>> DIMS = new ConcurrentHashMap();

   private CamoCache() {
   }

   static BlockState get(Level var0, int var1, int var2, int var3, int var4, int var5) {
      Map var6 = (Map)DIMS.get(new Key(var0.m_46472_(), var0.m_5776_()));
      if (var6 == null) {
         return null;
      } else {
         Map var7 = (Map)var6.get(ChunkPos.m_45589_(var1, var2));
         return var7 == null ? null : (BlockState)var7.get(BlockPos.m_121882_(var3, var4, var5));
      }
   }

   static boolean put(Level var0, long var1, Map<Long, BlockState> var3) {
      Map var4 = (Map)DIMS.computeIfAbsent(new Key(var0.m_46472_(), var0.m_5776_()), (var0x) -> new ConcurrentHashMap());
      if (var3.isEmpty()) {
         return var4.remove(var1) != null;
      } else {
         Map var5 = (Map)var4.put(var1, var3);
         return !var3.equals(var5);
      }
   }

   static int count() {
      int var0 = 0;

      for(Map.Entry var2 : DIMS.entrySet()) {
         if (!((Key)var2.getKey()).client() || !DIMS.keySet().stream().anyMatch((var0x) -> !var0x.client())) {
            Map var3 = (Map)var2.getValue();

            for(Map var5 : var3.values()) {
               var0 += var5.size();
            }
         }
      }

      return var0;
   }

   static void clear() {
      DIMS.clear();
   }

   private static record Key(ResourceKey<Level> dim, boolean client) {
   }
}
