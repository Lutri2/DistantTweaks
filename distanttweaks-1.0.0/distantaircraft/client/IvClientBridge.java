package distantaircraft.client;

import distantaircraft.client.voxel.TextureImage;
import java.io.InputStream;
import java.lang.ref.SoftReference;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import minecrafttransportsimulator.mcinterface.AWrapperWorld;
import minecrafttransportsimulator.mcinterface.InterfaceManager;
import minecrafttransportsimulator.rendering.AModelParser;
import minecrafttransportsimulator.rendering.RenderableVertices;

final class IvClientBridge implements ModelBuilder.Resources {
   static final IvClientBridge INSTANCE = new IvClientBridge();
   private final Map<String, SoftReference<List<RenderableVertices>>> models = lru(8);
   private final Map<String, SoftReference<TextureImage>> textures = lru(16);

   private static <V> Map<String, SoftReference<V>> lru(final int var0) {
      return Collections.synchronizedMap(new LinkedHashMap<String, SoftReference<V>>(16, 0.75F, true) {
         private static final long serialVersionUID = 1L;

         protected boolean removeEldestEntry(Map.Entry<String, SoftReference<V>> var1) {
            return this.size() > var0;
         }
      });
   }

   static boolean hasRealEntity(UUID var0) {
      AWrapperWorld var1 = InterfaceManager.clientInterface.getClientWorld();
      return var1 != null && var1.getEntity(var0) != null;
   }

   public List<RenderableVertices> model(String var1) throws Exception {
      SoftReference var2 = (SoftReference)this.models.get(var1);
      List var3 = var2 == null ? null : (List)var2.get();
      if (var3 != null) {
         return var3;
      } else {
         List var4 = AModelParser.parseModel(var1, false);
         this.models.put(var1, new SoftReference(var4));
         return var4;
      }
   }

   public TextureImage texture(String var1) {
      SoftReference var2 = (SoftReference)this.textures.get(var1);
      TextureImage var3 = var2 == null ? null : (TextureImage)var2.get();
      if (var3 != null) {
         return var3;
      } else {
         try {
            InputStream var4 = InterfaceManager.coreInterface.getPackResource(var1);

            TextureImage var10;
            label58: {
               TextureImage var6;
               try {
                  if (var4 == null) {
                     var10 = null;
                     break label58;
                  }

                  var10 = TextureImage.read(var4);
                  this.textures.put(var1, new SoftReference(var10));
                  var6 = var10;
               } catch (Throwable var8) {
                  if (var4 != null) {
                     try {
                        var4.close();
                     } catch (Throwable var7) {
                        var8.addSuppressed(var7);
                     }
                  }

                  throw var8;
               }

               if (var4 != null) {
                  var4.close();
               }

               return var6;
            }

            if (var4 != null) {
               var4.close();
            }

            return var10;
         } catch (LinkageError | Exception var9) {
            return null;
         }
      }
   }
}
