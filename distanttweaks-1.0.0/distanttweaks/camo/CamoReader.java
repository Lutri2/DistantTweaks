package distanttweaks.camo;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

final class CamoReader {
   private static final Reader NONE = (var0) -> null;
   private static final Map<Class<?>, Reader> READERS = new ConcurrentHashMap();
   private static final Map<String, Method> METHODS = new ConcurrentHashMap();
   private static final Method MISSING;

   private CamoReader() {
   }

   static BlockState camoOf(BlockEntity var0) {
      Reader var1 = (Reader)READERS.computeIfAbsent(var0.getClass(), CamoReader::make);

      try {
         return usable(var1.read(var0));
      } catch (Throwable var3) {
         READERS.put(var0.getClass(), NONE);
         Camo.LOG.warn("Distant Tweaks: can't read the appearance of {} ({}); those blocks keep their plain look far away.", var0.getClass().getName(), var3.toString());
         return null;
      }
   }

   private static BlockState usable(BlockState var0) {
      if (var0 != null && !var0.m_60795_()) {
         Block var1 = var0.m_60734_();
         return Camo.isTarget(var1) ? null : var0;
      } else {
         return null;
      }
   }

   private static Reader make(Class<?> var0) {
      Method var1 = method(var0, "getCamo");
      if (var1 != null && Camo.framed) {
         Method var4 = method(var0, "getCamoTwo");
         return (var2x) -> {
            BlockState var3 = usable(camoState(var1.invoke(var2x)));
            if (var3 == null && var4 != null) {
               var3 = camoState(var4.invoke(var2x));
            }

            return var3;
         };
      } else if (!Camo.copycats) {
         return NONE;
      } else {
         Method var2 = method(var0, "getMaterialItemStorage");
         Method var3 = method(var0, "getMaterial");
         return var3 != null && BlockState.class.isAssignableFrom(var3.getReturnType()) ? (var2x) -> {
            BlockState var3x = usable((BlockState)var3.invoke(var2x));
            if (var3x == null && var2 != null) {
               Object var4 = var2.invoke(var2x);
               Method var5 = var4 == null ? null : method(var4.getClass(), "getMaterialMap");
               if (var5 != null) {
                  Object var6 = var5.invoke(var4);
                  if (var6 instanceof Map) {
                     Map var7 = (Map)var6;
                     var3x = firstUsable(var7.values());
                  }
               }
            }

            return var3x;
         } : NONE;
      }
   }

   private static BlockState firstUsable(Collection<?> var0) {
      for(Object var2 : var0) {
         if (var2 instanceof BlockState var3) {
            if (usable(var3) != null) {
               return var3;
            }
         }
      }

      return null;
   }

   private static BlockState camoState(Object var0) throws Exception {
      if (var0 == null) {
         return null;
      } else {
         Method var1 = method(var0.getClass(), "isEmpty");
         if (var1 != null && Boolean.TRUE.equals(var1.invoke(var0))) {
            return null;
         } else {
            Method var2 = method(var0.getClass(), "getState");
            Object var3 = var2 == null ? null : var2.invoke(var0);
            BlockState var10000;
            if (var3 instanceof BlockState) {
               BlockState var4 = (BlockState)var3;
               var10000 = var4;
            } else {
               var10000 = null;
            }

            return var10000;
         }
      }
   }

   private static Method method(Class<?> var0, String var1) {
      Map var10000 = METHODS;
      String var10001 = var0.getName();
      Method var2 = (Method)var10000.computeIfAbsent(var10001 + "#" + var1, (var2x) -> {
         try {
            Method var3 = var0.getMethod(var1);
            var3.setAccessible(true);
            return var3;
         } catch (Throwable var4) {
            return MISSING;
         }
      });
      return var2 == MISSING ? null : var2;
   }

   static String id(Block var0) {
      ResourceLocation var1 = ForgeRegistries.BLOCKS.getKey(var0);
      return var1 == null ? "?" : var1.toString();
   }

   static {
      try {
         MISSING = Object.class.getMethod("hashCode");
      } catch (NoSuchMethodException var1) {
         throw new IllegalStateException(var1);
      }
   }

   private interface Reader {
      BlockState read(BlockEntity var1) throws Exception;
   }
}
