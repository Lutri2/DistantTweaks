package distantaircraft.client.voxel;

import java.util.Arrays;
import java.util.Random;

public final class Palette {
   static final int MAX_COLORS = 14;
   private static final int SAMPLE = 30000;
   private static final int ROUNDS = 12;
   private static final float MERGE_DISTANCE = 1764.0F;

   private Palette() {
   }

   static int[] build(int[] var0, int var1) {
      if (var1 == 0) {
         return new int[]{11843772};
      } else {
         int var2 = Math.max(1, var1 / 30000);
         int var3 = (var1 + var2 - 1) / var2;
         float[] var4 = new float[var3 * 3];
         int var5 = 0;

         for(int var6 = 0; var5 < var1 && var6 < var3; ++var6) {
            int var7 = var0[var5];
            var4[var6 * 3] = (float)(var7 >> 16 & 255);
            var4[var6 * 3 + 1] = (float)(var7 >> 8 & 255);
            var4[var6 * 3 + 2] = (float)(var7 & 255);
            var5 += var2;
         }

         var5 = Math.min(14, var3);
         float[] var23 = new float[var5 * 3];
         Random var24 = new Random(12345L);
         int var8 = var24.nextInt(var3);
         System.arraycopy(var4, var8 * 3, var23, 0, 3);
         float[] var9 = new float[var3];

         for(int var10 = 0; var10 < var3; ++var10) {
            var9[var10] = dist(var4, var10, var23, 0);
         }

         int var25;
         for(var25 = 1; var25 < var5; ++var25) {
            double var11 = (double)0.0F;

            for(int var13 = 0; var13 < var3; ++var13) {
               var11 += (double)var9[var13];
            }

            if (var11 <= (double)0.0F) {
               break;
            }

            double var27 = var24.nextDouble() * var11;
            int var15 = var3 - 1;

            for(int var16 = 0; var16 < var3; ++var16) {
               var27 -= (double)var9[var16];
               if (var27 <= (double)0.0F) {
                  var15 = var16;
                  break;
               }
            }

            System.arraycopy(var4, var15 * 3, var23, var25 * 3, 3);

            for(int var35 = 0; var35 < var3; ++var35) {
               var9[var35] = Math.min(var9[var35], dist(var4, var35, var23, var25));
            }
         }

         var5 = var25;
         int[] var26 = new int[var3];
         double[] var12 = new double[var25 * 4];

         for(int var28 = 0; var28 < 12; ++var28) {
            Arrays.fill(var12, (double)0.0F);

            for(int var14 = 0; var14 < var3; ++var14) {
               int var33 = nearest(var4, var14, var23, var5);
               var26[var14] = var33;
               var12[var33 * 4] += (double)var4[var14 * 3];
               var12[var33 * 4 + 1] += (double)var4[var14 * 3 + 1];
               var12[var33 * 4 + 2] += (double)var4[var14 * 3 + 2];
               ++var12[var33 * 4 + 3];
            }

            for(int var30 = 0; var30 < var5; ++var30) {
               if (var12[var30 * 4 + 3] > (double)0.0F) {
                  var23[var30 * 3] = (float)(var12[var30 * 4] / var12[var30 * 4 + 3]);
                  var23[var30 * 3 + 1] = (float)(var12[var30 * 4 + 1] / var12[var30 * 4 + 3]);
                  var23[var30 * 3 + 2] = (float)(var12[var30 * 4 + 2] / var12[var30 * 4 + 3]);
               }
            }
         }

         Integer[] var29 = new Integer[var5];

         for(int var31 = 0; var31 < var5; ++var31) {
            var29[var31] = var31;
         }

         Arrays.sort(var29, (var1x, var2x) -> Double.compare(var12[var2x * 4 + 3], var12[var1x * 4 + 3]));
         int var32 = 0;
         float[] var34 = new float[var5 * 3];
         int[] var36 = new int[var5];

         for(int var17 = 0; var17 < var5; ++var17) {
            int var18 = var29[var17];
            if (!(var12[var18 * 4 + 3] <= (double)0.0F)) {
               boolean var19 = false;

               for(int var20 = 0; var20 < var32 && !var19; ++var20) {
                  var19 = dist(var23, var18, var34, var20) < 1764.0F;
               }

               if (!var19) {
                  System.arraycopy(var23, var18 * 3, var34, var32 * 3, 3);
                  var36[var32++] = clamp(var23[var18 * 3]) << 16 | clamp(var23[var18 * 3 + 1]) << 8 | clamp(var23[var18 * 3 + 2]);
               }
            }
         }

         return Arrays.copyOf(var36, Math.max(1, var32));
      }
   }

   static byte[] assign(int[] var0, int[] var1, int var2) {
      float[] var3 = new float[var0.length * 3];

      for(int var4 = 0; var4 < var0.length; ++var4) {
         var3[var4 * 3] = (float)(var0[var4] >> 16 & 255);
         var3[var4 * 3 + 1] = (float)(var0[var4] >> 8 & 255);
         var3[var4 * 3 + 2] = (float)(var0[var4] & 255);
      }

      byte[] var8 = new byte[var2];
      float[] var5 = new float[3];

      for(int var6 = 0; var6 < var2; ++var6) {
         int var7 = var1[var6];
         var5[0] = (float)(var7 >> 16 & 255);
         var5[1] = (float)(var7 >> 8 & 255);
         var5[2] = (float)(var7 & 255);
         var8[var6] = (byte)nearest(var5, 0, var3, var0.length);
      }

      return var8;
   }

   private static int nearest(float[] var0, int var1, float[] var2, int var3) {
      int var4 = 0;
      float var5 = Float.MAX_VALUE;

      for(int var6 = 0; var6 < var3; ++var6) {
         float var7 = dist(var0, var1, var2, var6);
         if (var7 < var5) {
            var5 = var7;
            var4 = var6;
         }
      }

      return var4;
   }

   private static float dist(float[] var0, int var1, float[] var2, int var3) {
      float var4 = var0[var1 * 3] - var2[var3 * 3];
      float var5 = var0[var1 * 3 + 1] - var2[var3 * 3 + 1];
      float var6 = var0[var1 * 3 + 2] - var2[var3 * 3 + 2];
      float var7 = (var0[var1 * 3] + var2[var3 * 3]) * 0.5F;
      return (2.0F + var7 / 256.0F) * var4 * var4 + 4.0F * var5 * var5 + (2.0F + (255.0F - var7) / 256.0F) * var6 * var6;
   }

   private static int clamp(float var0) {
      return Math.max(0, Math.min(255, Math.round(var0)));
   }
}
