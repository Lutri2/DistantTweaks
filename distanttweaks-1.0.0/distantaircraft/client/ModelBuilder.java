package distantaircraft.client;

import distantaircraft.client.voxel.TextureImage;
import distantaircraft.client.voxel.VoxelModel;
import distantaircraft.client.voxel.Voxelizer;
import distantaircraft.common.Appearance;
import distantaircraft.common.M;
import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import minecrafttransportsimulator.rendering.RenderableVertices;

public final class ModelBuilder {
   static final int GLASS = 3425364;
   static final int FALLBACK = 11843772;
   private static final int FLOATS_PER_VERTEX = 8;

   private ModelBuilder() {
   }

   public static VoxelModel build(Appearance var0, Resources var1, float var2) {
      HashMap var3 = new HashMap();
      double var4 = (double)0.0F;

      for(Appearance.Piece var9 : var0.pieces) {
         List var10 = load(var3, var1, var9.model);
         if (var10 != null) {
            Map var11 = poseIndex(var9);

            for(RenderableVertices var13 : var10) {
               float[] var14 = objectMatrix(var9, var11, var13);
               if (var14 != null) {
                  var4 += area(var13.vertices, var14);
               }
            }
         }
      }

      Voxelizer var18 = new Voxelizer(Voxelizer.cellForArea(var4, var2));

      for(Appearance.Piece var22 : var0.pieces) {
         List var23 = load(var3, var1, var22.model);
         if (var23 != null) {
            TextureImage var24 = !var22.texture.isEmpty() && !var22.texture.equals("GLOBAL") ? var1.texture(var22.texture) : null;
            Map var25 = poseIndex(var22);

            for(RenderableVertices var15 : var23) {
               float[] var16 = objectMatrix(var22, var25, var15);
               if (var16 != null) {
                  int var17 = -1;
                  if (var15.name.toLowerCase(Locale.ROOT).contains("window")) {
                     var17 = 3425364;
                  } else if (var24 == null) {
                     var17 = 11843772;
                  }

                  feed(var18, var15.vertices, var16, var24, var17);
               }
            }
         }
      }

      return var18.finish();
   }

   private static List<RenderableVertices> load(Map<String, List<RenderableVertices>> var0, Resources var1, String var2) {
      if (var0.containsKey(var2)) {
         return (List)var0.get(var2);
      } else {
         List var3 = null;

         try {
            var3 = var1.model(var2);
         } catch (LinkageError | Exception var5) {
         }

         var0.put(var2, var3);
         return var3;
      }
   }

   private static Map<String, Integer> poseIndex(Appearance.Piece var0) {
      HashMap var1 = new HashMap();

      for(int var2 = 0; var2 < var0.objNames.length; ++var2) {
         var1.put(var0.objNames[var2], var2);
      }

      return var1;
   }

   private static float[] objectMatrix(Appearance.Piece var0, Map<String, Integer> var1, RenderableVertices var2) {
      if (!var2.isLines && var2.vertices != null) {
         String var3 = var2.name.toLowerCase(Locale.ROOT);
         if (!var3.startsWith("url") && !var3.endsWith("url")) {
            Integer var4 = (Integer)var1.get(var2.name);
            if (var4 == null) {
               return var0.m;
            } else if (!var0.objVisible[var4]) {
               return null;
            } else {
               float[] var5 = var0.objM[var4];
               return var5 == null ? var0.m : M.mul(var0.m, var5);
            }
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private static double area(FloatBuffer var0, float[] var1) {
      int var2 = var0.limit() / 24;
      double var3 = (double)0.0F;
      double[] var5 = new double[9];

      for(int var6 = 0; var6 < var2; ++var6) {
         int var7 = var6 * 8 * 3;

         for(int var8 = 0; var8 < 3; ++var8) {
            int var9 = var7 + var8 * 8;
            transform(var1, var0.get(var9 + 5), var0.get(var9 + 6), var0.get(var9 + 7), var5, var8 * 3);
         }

         double var28 = var5[3] - var5[0];
         double var10 = var5[4] - var5[1];
         double var12 = var5[5] - var5[2];
         double var14 = var5[6] - var5[0];
         double var16 = var5[7] - var5[1];
         double var18 = var5[8] - var5[2];
         double var20 = var10 * var18 - var12 * var16;
         double var22 = var12 * var14 - var28 * var18;
         double var24 = var28 * var16 - var10 * var14;
         double var26 = (double)0.5F * Math.sqrt(var20 * var20 + var22 * var22 + var24 * var24);
         if (var26 == var26 && var26 < (double)1.0E7F) {
            var3 += var26;
         }
      }

      return var3;
   }

   private static void feed(Voxelizer var0, FloatBuffer var1, float[] var2, TextureImage var3, int var4) {
      int var5 = var1.limit() / 24;
      double[] var6 = new double[9];

      for(int var7 = 0; var7 < var5 && !var0.overflowed(); ++var7) {
         int var8 = var7 * 8 * 3;
         int var10 = var8 + 8;
         int var11 = var8 + 16;
         transform(var2, var1.get(var8 + 5), var1.get(var8 + 6), var1.get(var8 + 7), var6, 0);
         transform(var2, var1.get(var10 + 5), var1.get(var10 + 6), var1.get(var10 + 7), var6, 3);
         transform(var2, var1.get(var11 + 5), var1.get(var11 + 6), var1.get(var11 + 7), var6, 6);
         var0.addTriangle(var6[0], var6[1], var6[2], var1.get(var8 + 3), var1.get(var8 + 4), var6[3], var6[4], var6[5], var1.get(var10 + 3), var1.get(var10 + 4), var6[6], var6[7], var6[8], var1.get(var11 + 3), var1.get(var11 + 4), var3, var4);
      }

   }

   private static void transform(float[] var0, float var1, float var2, float var3, double[] var4, int var5) {
      var4[var5] = (double)var0[0] * (double)var1 + (double)var0[1] * (double)var2 + (double)var0[2] * (double)var3 + (double)var0[3];
      var4[var5 + 1] = (double)var0[4] * (double)var1 + (double)var0[5] * (double)var2 + (double)var0[6] * (double)var3 + (double)var0[7];
      var4[var5 + 2] = (double)var0[8] * (double)var1 + (double)var0[9] * (double)var2 + (double)var0[10] * (double)var3 + (double)var0[11];
   }

   public interface Resources {
      List<RenderableVertices> model(String var1) throws Exception;

      TextureImage texture(String var1);
   }
}
