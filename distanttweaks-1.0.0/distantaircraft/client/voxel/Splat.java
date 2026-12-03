package distantaircraft.client.voxel;

import distantaircraft.common.M;
import java.util.Arrays;

public final class Splat {
   private static final int COORD_BITS = 13;
   private static final int COORD_OFFSET = 4096;
   private static final int INDEX_BITS = 24;

   private Splat() {
   }

   public static Result build(VoxelModel.Cloud var0, float[] var1, float var2, int var3) {
      return build(var0, var1, var2, var3, (int[])null);
   }

   public static Result build(VoxelModel.Cloud var0, float[] var1, float var2, int var3, int[] var4) {
      byte[] var5 = var4 != null ? var0.pal : null;
      boolean[] var6 = var0.skin;
      int var7 = var5 != null ? var4.length : 0;
      float[] var8 = new float[9];
      M.quatToMat3(var1, var8);
      float var9 = 1.0F / var2;
      int var10 = var0.n;
      float[] var11 = var0.xyz;
      int[] var12 = var0.rgb;
      int var13 = Integer.highestOneBit(Math.max(16, var10)) * 2;
      long[] var14 = new long[var13];
      int[] var15 = new int[var13];
      Arrays.fill(var15, -1);
      int var16 = var13 - 1;
      int var17 = Math.max(16, var10 / 2);
      int[] var18 = new int[var17];
      int[] var19 = new int[var17];
      int[] var20 = new int[var17];
      int[] var21 = new int[var17];
      int[] var22 = new int[var17];
      int[] var23 = new int[var17];
      int[] var24 = new int[var17];
      int[] var25 = var5 != null ? new int[var17 * var7] : null;
      int[] var26 = var5 != null ? new int[var10] : null;
      int var27 = 0;

      for(int var28 = 0; var28 < var10; ++var28) {
         float var29 = var11[var28 * 3];
         float var30 = var11[var28 * 3 + 1];
         float var31 = var11[var28 * 3 + 2];
         int var32 = fastFloor((var8[0] * var29 + var8[1] * var30 + var8[2] * var31) * var9);
         int var33 = fastFloor((var8[3] * var29 + var8[4] * var30 + var8[5] * var31) * var9);
         int var34 = fastFloor((var8[6] * var29 + var8[7] * var30 + var8[8] * var31) * var9);
         long var35 = (long)(var32 & 2097151) << 42 | (long)(var33 & 2097151) << 21 | (long)(var34 & 2097151);
         int var37 = mix(var35) & var16;

         int var38;
         while(true) {
            var38 = var15[var37];
            if (var38 < 0) {
               if (var27 == var18.length) {
                  int var39 = var27 * 2;
                  var18 = Arrays.copyOf(var18, var39);
                  var19 = Arrays.copyOf(var19, var39);
                  var20 = Arrays.copyOf(var20, var39);
                  var21 = Arrays.copyOf(var21, var39);
                  var22 = Arrays.copyOf(var22, var39);
                  var23 = Arrays.copyOf(var23, var39);
                  var24 = Arrays.copyOf(var24, var39);
                  if (var25 != null) {
                     var25 = Arrays.copyOf(var25, var39 * var7);
                  }
               }

               var14[var37] = var35;
               var15[var37] = var27;
               var38 = var27++;
               var18[var38] = var32;
               var19[var38] = var33;
               var20[var38] = var34;
               break;
            }

            if (var14[var37] == var35) {
               break;
            }

            var37 = var37 + 1 & var16;
         }

         if (var25 != null) {
            var25[var38 * var7 + (var5[var28] & 255)] += var6 != null && !var6[var28] ? 1 : 1024;
            var26[var28] = var38;
         }

         int var86 = var12[var28];
         var21[var38] += var86 >> 16 & 255;
         var22[var38] += var86 >> 8 & 255;
         var23[var38] += var86 & 255;
         int var10002 = var24[var38]++;
      }

      int[] var65 = null;
      if (var25 != null && var27 > 0) {
         var65 = new int[var27];

         for(int var67 = 0; var67 < var27; ++var67) {
            int var69 = 0;

            for(int var73 = 1; var73 < var7; ++var73) {
               if (var25[var67 * var7 + var73] > var25[var67 * var7 + var69]) {
                  var69 = var73;
               }
            }

            var65[var67] = var69;
         }

         var65 = despeckle(var65, var27, var7, var18, var19, var20, var14, var15, var16);
      }

      Object var63 = null;
      Object var64 = null;
      Result var68 = new Result();
      var68.cells = var27;
      if (var27 == 0) {
         var68.box = new float[0];
         var68.rgb = new int[0];
         return var68;
      } else {
         if (var65 != null) {
            Arrays.fill(var21, 0, var27, 0);
            Arrays.fill(var22, 0, var27, 0);
            Arrays.fill(var23, 0, var27, 0);
            Arrays.fill(var24, 0, var27, 0);

            for(int var70 = 0; var70 < var10; ++var70) {
               int var74 = var26[var70];
               if ((var5[var70] & 255) == var65[var74] && (var6 == null || var6[var70])) {
                  int var78 = var12[var70];
                  var21[var74] += var78 >> 16 & 255;
                  var22[var74] += var78 >> 8 & 255;
                  var23[var74] += var78 & 255;
                  int var92 = var24[var74]++;
               }
            }
         }

         for(int var71 = 0; var71 < var27; ++var71) {
            if (var65 != null) {
               if (var24[var71] > 0) {
                  var21[var71] /= var24[var71];
                  var22[var71] /= var24[var71];
                  var23[var71] /= var24[var71];
               } else {
                  int var75 = var4[var65[var71]];
                  var21[var71] = var75 >> 16 & 255;
                  var22[var71] = var75 >> 8 & 255;
                  var23[var71] = var75 & 255;
               }
            } else {
               int var76 = var24[var71];
               var21[var71] /= var76;
               var22[var71] /= var76;
               var23[var71] /= var76;
            }
         }

         byte var72 = 0;
         float var77 = Math.abs(var8[2]);
         if (Math.abs(var8[5]) > var77) {
            var77 = Math.abs(var8[5]);
            var72 = 1;
         }

         if (Math.abs(var8[8]) > var77) {
            var72 = 2;
         }

         int[] var79 = var72 == 0 ? var18 : (var72 == 1 ? var19 : var20);
         int[] var80 = var72 == 0 ? var19 : var18;
         int[] var81 = var72 == 2 ? var19 : var20;
         boolean var82 = var27 < 16777216;

         for(int var36 = 0; var36 < var27 && var82; ++var36) {
            if (var79[var36] < -4096 || var79[var36] >= 4096 || var80[var36] < -4096 || var80[var36] >= 4096 || var81[var36] < -4096 || var81[var36] >= 4096) {
               var82 = false;
            }
         }

         float[] var83 = new float[Math.max(6, var27 * 6 / (var82 ? 2 : 1))];
         int[] var84 = new int[var83.length / 6];
         int var85 = 0;
         if (!var82) {
            for(int var87 = 0; var87 < var27; ++var87) {
               var83[var85 * 6] = (float)var18[var87] * var2;
               var83[var85 * 6 + 1] = (float)var19[var87] * var2;
               var83[var85 * 6 + 2] = (float)var20[var87] * var2;
               var83[var85 * 6 + 3] = (float)(var18[var87] + 1) * var2;
               var83[var85 * 6 + 4] = (float)(var19[var87] + 1) * var2;
               var83[var85 * 6 + 5] = (float)(var20[var87] + 1) * var2;
               var84[var85] = var21[var87] << 16 | var22[var87] << 8 | var23[var87];
               ++var85;
            }
         } else {
            long[] var88 = new long[var27];

            for(int var40 = 0; var40 < var27; ++var40) {
               var88[var40] = (long)(var80[var40] + 4096) << 50 | (long)(var81[var40] + 4096) << 37 | (long)(var79[var40] + 4096) << 24 | (long)var40;
            }

            Arrays.sort(var88);

            int var55;
            for(int var89 = 0; var89 < var27; var89 = var55) {
               int var41 = (int)(var88[var89] & 16777215L);
               int var42 = var21[var41];
               int var43 = var22[var41];
               int var44 = var23[var41];
               long var45 = (long)var42;
               long var47 = (long)var43;
               long var49 = (long)var44;
               int var51 = 1;
               int var52 = var79[var41];
               long var53 = var88[var89] >>> 37;

               for(var55 = var89 + 1; var55 < var27; ++var55) {
                  long var56 = var88[var55];
                  if (var56 >>> 37 != var53) {
                     break;
                  }

                  int var58 = (int)(var56 & 16777215L);
                  if (var79[var58] != var52 + var51 || Math.abs(var21[var58] - var42) > var3 || Math.abs(var22[var58] - var43) > var3 || Math.abs(var23[var58] - var44) > var3) {
                     break;
                  }

                  var45 += (long)var21[var58];
                  var47 += (long)var22[var58];
                  var49 += (long)var23[var58];
                  ++var51;
               }

               if ((var85 + 1) * 6 > var83.length) {
                  var83 = Arrays.copyOf(var83, var83.length * 2);
                  var84 = Arrays.copyOf(var84, var83.length / 6);
               }

               int var90 = var85 * 6;
               float var57 = (float)var52 * var2;
               float var91 = (float)(var52 + var51) * var2;
               float var59 = (float)var80[var41] * var2;
               float var60 = (float)(var80[var41] + 1) * var2;
               float var61 = (float)var81[var41] * var2;
               float var62 = (float)(var81[var41] + 1) * var2;
               if (var72 == 0) {
                  var83[var90] = var57;
                  var83[var90 + 1] = var59;
                  var83[var90 + 2] = var61;
                  var83[var90 + 3] = var91;
                  var83[var90 + 4] = var60;
                  var83[var90 + 5] = var62;
               } else if (var72 == 1) {
                  var83[var90] = var59;
                  var83[var90 + 1] = var57;
                  var83[var90 + 2] = var61;
                  var83[var90 + 3] = var60;
                  var83[var90 + 4] = var91;
                  var83[var90 + 5] = var62;
               } else {
                  var83[var90] = var59;
                  var83[var90 + 1] = var61;
                  var83[var90 + 2] = var57;
                  var83[var90 + 3] = var60;
                  var83[var90 + 4] = var62;
                  var83[var90 + 5] = var91;
               }

               var84[var85] = (int)(var45 / (long)var51) << 16 | (int)(var47 / (long)var51) << 8 | (int)(var49 / (long)var51);
               ++var85;
            }
         }

         var68.n = var85;
         var68.box = var83;
         var68.rgb = var84;
         return var68;
      }
   }

   private static int[] despeckle(int[] var0, int var1, int var2, int[] var3, int[] var4, int[] var5, long[] var6, int[] var7, int var8) {
      int[] var9 = (int[])(([I)var0).clone();
      int[] var10 = new int[var2];

      for(int var11 = 0; var11 < var1; ++var11) {
         Arrays.fill(var10, 0);
         int var12 = 0;

         for(int var13 = -1; var13 <= 1; ++var13) {
            for(int var14 = -1; var14 <= 1; ++var14) {
               for(int var15 = -1; var15 <= 1; ++var15) {
                  if (var13 != 0 || var14 != 0 || var15 != 0) {
                     int var16 = find(var3[var11] + var13, var4[var11] + var14, var5[var11] + var15, var6, var7, var8);
                     if (var16 >= 0) {
                        ++var10[var0[var16]];
                        ++var12;
                     }
                  }
               }
            }
         }

         if (var12 >= 3 && var10[var0[var11]] <= 1) {
            int var17 = var0[var11];

            for(int var18 = 0; var18 < var2; ++var18) {
               if (var10[var18] > var10[var17]) {
                  var17 = var18;
               }
            }

            if (var10[var17] * 2 >= var12) {
               var9[var11] = var17;
            }
         }
      }

      return var9;
   }

   private static int find(int var0, int var1, int var2, long[] var3, int[] var4, int var5) {
      long var6 = (long)(var0 & 2097151) << 42 | (long)(var1 & 2097151) << 21 | (long)(var2 & 2097151);
      int var8 = mix(var6) & var5;

      while(true) {
         int var9 = var4[var8];
         if (var9 < 0) {
            return -1;
         }

         if (var3[var8] == var6) {
            return var9;
         }

         var8 = var8 + 1 & var5;
      }
   }

   private static int fastFloor(float var0) {
      int var1 = (int)var0;
      return var0 < (float)var1 ? var1 - 1 : var1;
   }

   private static int mix(long var0) {
      var0 ^= var0 >>> 33;
      var0 *= -49064778989728563L;
      var0 ^= var0 >>> 33;
      return (int)var0;
   }

   public static final class Result {
      public int n;
      public float[] box;
      public int[] rgb;
      public int cells;
   }
}
