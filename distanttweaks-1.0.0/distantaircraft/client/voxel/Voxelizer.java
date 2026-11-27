package distantaircraft.client.voxel;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;

public final class Voxelizer {
   private static final int BITS = 21;
   private static final long MASK = 2097151L;
   private static final int ALPHA_CUTOFF = 128;
   private static final int MAX_CELLS = 3000000;
   private static final long MAX_SAMPLES = 60000000L;
   private final float cell;
   private final double inv;
   private final double leafEdgeSq;
   private long[] keys;
   private int[] slots;
   private int mask;
   private int count;
   private float[] sx;
   private float[] sy;
   private float[] sz;
   private float[] sr;
   private float[] sg;
   private float[] sb;
   private int[] sn;
   private long samples;
   private double area;
   private boolean overflow;
   private final double[] stack = new double[960];
   private static final int CLOSE = 2;

   public Voxelizer(float var1) {
      this.cell = var1;
      this.inv = (double)1.0F / (double)var1;
      double var2 = (double)var1 * 0.95;
      this.leafEdgeSq = var2 * var2;
      short var4 = 16384;
      this.keys = new long[var4];
      this.slots = new int[var4];
      Arrays.fill(this.slots, -1);
      this.mask = var4 - 1;
      short var5 = 4096;
      this.sx = new float[var5];
      this.sy = new float[var5];
      this.sz = new float[var5];
      this.sr = new float[var5];
      this.sg = new float[var5];
      this.sb = new float[var5];
      this.sn = new int[var5];
   }

   public float cell() {
      return this.cell;
   }

   public boolean overflowed() {
      return this.overflow;
   }

   public int cellCount() {
      return this.count;
   }

   public static float cellForArea(double var0, float var2) {
      float var3;
      for(var3 = var2; var0 / ((double)var3 * (double)var3) > (double)1600000.0F && var3 < 2.0F; var3 *= 2.0F) {
      }

      return var3;
   }

   private static long key(int var0, int var1, int var2) {
      return ((long)var0 & 2097151L) << 42 | ((long)var1 & 2097151L) << 21 | (long)var2 & 2097151L;
   }

   private static int unpack(long var0, int var2) {
      int var3 = (int)(var0 >>> var2 & 2097151L);
      return var3 << 11 >> 11;
   }

   private static int mix(long var0) {
      var0 ^= var0 >>> 33;
      var0 *= -49064778989728563L;
      var0 ^= var0 >>> 33;
      return (int)var0;
   }

   private int slotFor(long var1) {
      int var3 = mix(var1) & this.mask;

      while(true) {
         int var4 = this.slots[var3];
         if (var4 < 0) {
            if (this.count >= 3000000) {
               this.overflow = true;
               return -1;
            } else {
               if (this.count == this.sn.length) {
                  int var5 = this.sn.length * 2;
                  this.sx = Arrays.copyOf(this.sx, var5);
                  this.sy = Arrays.copyOf(this.sy, var5);
                  this.sz = Arrays.copyOf(this.sz, var5);
                  this.sr = Arrays.copyOf(this.sr, var5);
                  this.sg = Arrays.copyOf(this.sg, var5);
                  this.sb = Arrays.copyOf(this.sb, var5);
                  this.sn = Arrays.copyOf(this.sn, var5);
               }

               this.keys[var3] = var1;
               this.slots[var3] = this.count;
               int var6 = this.count++;
               if (this.count * 2 > this.keys.length) {
                  this.rehash();
               }

               return var6;
            }
         }

         if (this.keys[var3] == var1) {
            return var4;
         }

         var3 = var3 + 1 & this.mask;
      }
   }

   private void rehash() {
      long[] var1 = this.keys;
      int[] var2 = this.slots;
      int var3 = var1.length * 2;
      this.keys = new long[var3];
      this.slots = new int[var3];
      Arrays.fill(this.slots, -1);
      this.mask = var3 - 1;

      for(int var4 = 0; var4 < var1.length; ++var4) {
         if (var2[var4] >= 0) {
            int var5;
            for(var5 = mix(var1[var4]) & this.mask; this.slots[var5] >= 0; var5 = var5 + 1 & this.mask) {
            }

            this.keys[var5] = var1[var4];
            this.slots[var5] = var2[var4];
         }
      }

   }

   private void sample(double var1, double var3, double var5, int var7) {
      int var8 = (int)Math.floor(var1 * this.inv);
      int var9 = (int)Math.floor(var3 * this.inv);
      int var10 = (int)Math.floor(var5 * this.inv);
      int var11 = this.slotFor(key(var8, var9, var10));
      if (var11 >= 0) {
         float[] var10000 = this.sx;
         var10000[var11] += (float)var1;
         var10000 = this.sy;
         var10000[var11] += (float)var3;
         var10000 = this.sz;
         var10000[var11] += (float)var5;
         var10000 = this.sr;
         var10000[var11] += (float)(var7 >> 16 & 255);
         var10000 = this.sg;
         var10000[var11] += (float)(var7 >> 8 & 255);
         var10000 = this.sb;
         var10000[var11] += (float)(var7 & 255);
         int var10002 = this.sn[var11]++;
      }
   }

   public void addTriangle(double var1, double var3, double var5, float var7, float var8, double var9, double var11, double var13, float var15, float var16, double var17, double var19, double var21, float var23, float var24, Texel var25, int var26) {
      if (!this.overflow && this.samples <= 60000000L) {
         if (finite(var1) && finite(var3) && finite(var5) && finite(var9) && finite(var11) && finite(var13) && finite(var17) && finite(var19) && finite(var21)) {
            double var27 = var9 - var1;
            double var29 = var11 - var3;
            double var31 = var13 - var5;
            double var33 = var17 - var1;
            double var35 = var19 - var3;
            double var37 = var21 - var5;
            double var39 = var29 * var37 - var31 * var35;
            double var41 = var31 * var33 - var27 * var37;
            double var43 = var27 * var35 - var29 * var33;
            double var45 = (double)0.5F * Math.sqrt(var39 * var39 + var41 * var41 + var43 * var43);
            if (!(var45 > (double)1.0E7F)) {
               this.area += var45;
               double[] var47 = this.stack;
               int var48 = 0;
               push(var47, 0, var1, var3, var5, (double)var7, (double)var8, var9, var11, var13, (double)var15, (double)var16, var17, var19, var21, (double)var23, (double)var24);
               var48 = 15;

               while(var48 > 0) {
                  var48 -= 15;
                  double var49 = var47[var48];
                  double var51 = var47[var48 + 1];
                  double var53 = var47[var48 + 2];
                  double var55 = var47[var48 + 3];
                  double var57 = var47[var48 + 4];
                  double var59 = var47[var48 + 5];
                  double var61 = var47[var48 + 6];
                  double var63 = var47[var48 + 7];
                  double var65 = var47[var48 + 8];
                  double var67 = var47[var48 + 9];
                  double var69 = var47[var48 + 10];
                  double var71 = var47[var48 + 11];
                  double var73 = var47[var48 + 12];
                  double var75 = var47[var48 + 13];
                  double var77 = var47[var48 + 14];
                  double var79 = sq(var59 - var49) + sq(var61 - var51) + sq(var63 - var53);
                  double var81 = sq(var69 - var59) + sq(var71 - var61) + sq(var73 - var63);
                  double var83 = sq(var49 - var69) + sq(var51 - var71) + sq(var53 - var73);
                  double var85 = Math.max(var79, Math.max(var81, var83));
                  if (!(var85 <= this.leafEdgeSq) && var48 + 30 <= var47.length) {
                     if (var85 == var79) {
                        double var98 = (var49 + var59) * (double)0.5F;
                        double var101 = (var51 + var61) * (double)0.5F;
                        double var104 = (var53 + var63) * (double)0.5F;
                        double var93 = (var55 + var65) * (double)0.5F;
                        double var95 = (var57 + var67) * (double)0.5F;
                        push(var47, var48, var49, var51, var53, var55, var57, var98, var101, var104, var93, var95, var69, var71, var73, var75, var77);
                        push(var47, var48 + 15, var98, var101, var104, var93, var95, var59, var61, var63, var65, var67, var69, var71, var73, var75, var77);
                     } else if (var85 == var81) {
                        double var99 = (var59 + var69) * (double)0.5F;
                        double var102 = (var61 + var71) * (double)0.5F;
                        double var105 = (var63 + var73) * (double)0.5F;
                        double var107 = (var65 + var75) * (double)0.5F;
                        double var109 = (var67 + var77) * (double)0.5F;
                        push(var47, var48, var49, var51, var53, var55, var57, var59, var61, var63, var65, var67, var99, var102, var105, var107, var109);
                        push(var47, var48 + 15, var49, var51, var53, var55, var57, var99, var102, var105, var107, var109, var69, var71, var73, var75, var77);
                     } else {
                        double var100 = (var69 + var49) * (double)0.5F;
                        double var103 = (var71 + var51) * (double)0.5F;
                        double var106 = (var73 + var53) * (double)0.5F;
                        double var108 = (var75 + var55) * (double)0.5F;
                        double var110 = (var77 + var57) * (double)0.5F;
                        push(var47, var48, var49, var51, var53, var55, var57, var59, var61, var63, var65, var67, var100, var103, var106, var108, var110);
                        push(var47, var48 + 15, var100, var103, var106, var108, var110, var59, var61, var63, var65, var67, var69, var71, var73, var75, var77);
                     }

                     var48 += 30;
                  } else {
                     ++this.samples;
                     double var87 = (var55 + var65 + var75) / (double)3.0F;
                     double var89 = (var57 + var67 + var77) / (double)3.0F;
                     int var91;
                     if (var26 >= 0) {
                        var91 = var26;
                     } else {
                        int var92 = var25.argb((float)var87, (float)var89);
                        if (var92 >>> 24 < 128) {
                           continue;
                        }

                        var91 = var92 & 16777215;
                     }

                     this.sample((var49 + var59 + var69) / (double)3.0F, (var51 + var61 + var71) / (double)3.0F, (var53 + var63 + var73) / (double)3.0F, var91);
                  }
               }

            }
         }
      } else {
         this.overflow = true;
      }
   }

   private static void push(double[] var0, int var1, double var2, double var4, double var6, double var8, double var10, double var12, double var14, double var16, double var18, double var20, double var22, double var24, double var26, double var28, double var30) {
      var0[var1] = var2;
      var0[var1 + 1] = var4;
      var0[var1 + 2] = var6;
      var0[var1 + 3] = var8;
      var0[var1 + 4] = var10;
      var0[var1 + 5] = var12;
      var0[var1 + 6] = var14;
      var0[var1 + 7] = var16;
      var0[var1 + 8] = var18;
      var0[var1 + 9] = var20;
      var0[var1 + 10] = var22;
      var0[var1 + 11] = var24;
      var0[var1 + 12] = var26;
      var0[var1 + 13] = var28;
      var0[var1 + 14] = var30;
   }

   private static double sq(double var0) {
      return var0 * var0;
   }

   private static boolean finite(double var0) {
      return !Double.isNaN(var0) && !Double.isInfinite(var0);
   }

   public VoxelModel finish() {
      if (this.count == 0) {
         return new VoxelModel(new VoxelModel.Cloud[0], 0.0F, this.area);
      } else {
         int var1 = this.count;
         int[] var2 = new int[var1];
         int[] var3 = new int[var1];
         int[] var4 = new int[var1];

         for(int var5 = 0; var5 < this.keys.length; ++var5) {
            int var6 = this.slots[var5];
            if (var6 >= 0) {
               long var7 = this.keys[var5];
               var2[var6] = unpack(var7, 42);
               var3[var6] = unpack(var7, 21);
               var4[var6] = unpack(var7, 0);
            }
         }

         boolean[] var54 = new boolean[var1];
         boolean[] var55 = this.exterior(var2, var3, var4, var1, var54);
         int var56 = 0;

         for(int var8 = 0; var8 < var1; ++var8) {
            if (var55[var8]) {
               ++var56;
            }
         }

         float[] var57 = new float[var56 * 3];
         int[] var9 = new int[var56];
         int[] var10 = new int[var56];
         boolean[] var11 = new boolean[var56];
         int[] var12 = new int[var56];
         int[] var13 = new int[var56];
         int[] var14 = new int[var56];
         double var15 = (double)0.0F;
         int var17 = 0;

         for(int var18 = 0; var18 < var1; ++var18) {
            if (var55[var18]) {
               float var19 = (float)this.sn[var18];
               float var20 = this.sx[var18] / var19;
               float var21 = this.sy[var18] / var19;
               float var22 = this.sz[var18] / var19;
               var57[var17 * 3] = var20;
               var57[var17 * 3 + 1] = var21;
               var57[var17 * 3 + 2] = var22;
               var9[var17] = clamp8(this.sr[var18] / var19) << 16 | clamp8(this.sg[var18] / var19) << 8 | clamp8(this.sb[var18] / var19);
               var10[var17] = this.sn[var18];
               var11[var17] = var54[var18];
               var12[var17] = var2[var18];
               var13[var17] = var3[var18];
               var14[var17] = var4[var18];
               var15 = Math.max(var15, (double)var20 * (double)var20 + (double)var21 * (double)var21 + (double)var22 * (double)var22);
               ++var17;
            }
         }

         this.sx = this.sy = this.sz = this.sr = this.sg = this.sb = null;
         this.sn = null;
         this.keys = null;
         this.slots = null;
         ArrayList var58 = new ArrayList();
         var58.add(new VoxelModel.Cloud(this.cell, var56, var57, var9, var11));
         float var59 = this.cell;
         int var60 = var56;
         float[] var61 = var57;
         int[] var62 = var9;
         int[] var23 = var10;
         int[] var24 = var12;
         int[] var25 = var13;
         int[] var26 = var14;

         int var33;
         for(boolean[] var27 = var11; var59 < 4.0F && var60 > 1; var60 = var33) {
            var59 *= 2.0F;
            int var28 = Integer.highestOneBit(Math.max(16, (int)((double)var60 * (double)1.5F))) * 2;
            long[] var29 = new long[var28];
            int[] var30 = new int[var28];
            Arrays.fill(var30, -1);
            int var31 = var28 - 1;
            int[] var32 = new int[var60];
            var33 = 0;

            for(int var34 = 0; var34 < var60; ++var34) {
               long var35 = key(var24[var34] >> 1, var25[var34] >> 1, var26[var34] >> 1);
               int var37 = mix(var35) & var31;

               while(true) {
                  int var38 = var30[var37];
                  if (var38 < 0) {
                     var29[var37] = var35;
                     var30[var37] = var33;
                     var32[var34] = var33++;
                     break;
                  }

                  if (var29[var37] == var35) {
                     var32[var34] = var38;
                     break;
                  }

                  var37 = var37 + 1 & var31;
               }
            }

            Object var64 = null;
            Object var65 = null;
            double[] var66 = new double[var33];
            double[] var67 = new double[var33];
            double[] var36 = new double[var33];
            long[] var68 = new long[var33];
            long[] var69 = new long[var33];
            long[] var39 = new long[var33];
            long[] var40 = new long[var33];
            long[] var41 = new long[var33];
            long[] var42 = new long[var33];
            int[] var43 = new int[var33];
            int[] var44 = new int[var33];
            int[] var45 = new int[var33];
            int[] var46 = new int[var33];
            int[] var47 = new int[var33];

            for(int var48 = 0; var48 < var60; ++var48) {
               int var49 = var32[var48];
               var45[var49] = var24[var48] >> 1;
               var46[var49] = var25[var48] >> 1;
               var47[var49] = var26[var48] >> 1;
               int var50 = var23[var48];
               var66[var49] += (double)var61[var48 * 3] * (double)var50;
               var67[var49] += (double)var61[var48 * 3 + 1] * (double)var50;
               var36[var49] += (double)var61[var48 * 3 + 2] * (double)var50;
               int var51 = var62[var48];
               var68[var49] += (long)(var51 >> 16 & 255) * (long)var50;
               var69[var49] += (long)(var51 >> 8 & 255) * (long)var50;
               var39[var49] += (long)(var51 & 255) * (long)var50;
               var44[var49] += var50;
               if (var27[var48]) {
                  var40[var49] += (long)(var51 >> 16 & 255) * (long)var50;
                  var41[var49] += (long)(var51 >> 8 & 255) * (long)var50;
                  var42[var49] += (long)(var51 & 255) * (long)var50;
                  var43[var49] += var50;
               }
            }

            float[] var70 = new float[var33 * 3];
            int[] var71 = new int[var33];
            boolean[] var72 = new boolean[var33];

            for(int var73 = 0; var73 < var33; ++var73) {
               double var52 = (double)var44[var73];
               var70[var73 * 3] = (float)(var66[var73] / var52);
               var70[var73 * 3 + 1] = (float)(var67[var73] / var52);
               var70[var73 * 3 + 2] = (float)(var36[var73] / var52);
               if (var43[var73] > 0) {
                  var72[var73] = true;
                  var71[var73] = (int)(var40[var73] / (long)var43[var73]) << 16 | (int)(var41[var73] / (long)var43[var73]) << 8 | (int)(var42[var73] / (long)var43[var73]);
               } else {
                  var71[var73] = (int)(var68[var73] / (long)var44[var73]) << 16 | (int)(var69[var73] / (long)var44[var73]) << 8 | (int)(var39[var73] / (long)var44[var73]);
               }
            }

            var58.add(new VoxelModel.Cloud(var59, var33, var70, var71, var72));
            var27 = var72;
            var61 = var70;
            var62 = var71;
            var23 = var44;
            var24 = var45;
            var25 = var46;
            var26 = var47;
         }

         VoxelModel var63 = new VoxelModel((VoxelModel.Cloud[])var58.toArray(new VoxelModel.Cloud[0]), (float)Math.sqrt(var15), this.area);
         var63.makePalette();
         return var63;
      }
   }

   private static int clamp8(float var0) {
      int var1 = Math.round(var0);
      return var1 < 0 ? 0 : (var1 > 255 ? 255 : var1);
   }

   private boolean[] exterior(int[] var1, int[] var2, int[] var3, int var4, boolean[] var5) {
      boolean[] var6 = new boolean[var4];
      int var7 = 0;

      for(float var8 = this.cell; var8 < 0.24F; ++var7) {
         var8 *= 2.0F;
      }

      while(true) {
         int var9 = Integer.MAX_VALUE;
         int var10 = Integer.MAX_VALUE;
         int var11 = Integer.MAX_VALUE;
         int var12 = Integer.MIN_VALUE;
         int var13 = Integer.MIN_VALUE;
         int var14 = Integer.MIN_VALUE;

         for(int var15 = 0; var15 < var4; ++var15) {
            int var16 = var1[var15] >> var7;
            int var17 = var2[var15] >> var7;
            int var18 = var3[var15] >> var7;
            var9 = Math.min(var9, var16);
            var12 = Math.max(var12, var16);
            var10 = Math.min(var10, var17);
            var13 = Math.max(var13, var17);
            var11 = Math.min(var11, var18);
            var14 = Math.max(var14, var18);
         }

         long var42 = (long)var12 - (long)var9 + 3L;
         long var43 = (long)var13 - (long)var10 + 3L;
         long var19 = (long)var14 - (long)var11 + 3L;
         long var21 = var42 * var43 * var19;
         if (var21 <= 24000000L) {
            int var23 = (int)var42;
            int var24 = (int)var43;
            int var25 = (int)var19;
            int var26 = var9 - 1;
            int var27 = var10 - 1;
            int var28 = var11 - 1;
            BitSet var29 = new BitSet((int)var21);

            for(int var30 = 0; var30 < var4; ++var30) {
               var29.set(index((var1[var30] >> var7) - var26, (var2[var30] >> var7) - var27, (var3[var30] >> var7) - var28, var23, var24));
            }

            BitSet var44 = new BitSet((int)var21);
            int[] var31 = new int[65536];
            int var32 = 0;
            var31[var32++] = 0;
            var44.set(0);
            int var33 = var23 * var24;

            while(var32 > 0) {
               --var32;
               int var34 = var31[var32];
               int var35 = var34 / var33;
               int var36 = var34 - var35 * var33;
               int var37 = var36 / var23;
               int var38 = var36 - var37 * var23;
               if (var32 + 6 > var31.length) {
                  var31 = Arrays.copyOf(var31, var31.length * 2);
               }

               if (var38 > 0) {
                  var32 = visit(var34 - 1, var29, var44, var31, var32);
               }

               if (var38 < var23 - 1) {
                  var32 = visit(var34 + 1, var29, var44, var31, var32);
               }

               if (var37 > 0) {
                  var32 = visit(var34 - var23, var29, var44, var31, var32);
               }

               if (var37 < var24 - 1) {
                  var32 = visit(var34 + var23, var29, var44, var31, var32);
               }

               if (var35 > 0) {
                  var32 = visit(var34 - var33, var29, var44, var31, var32);
               }

               if (var35 < var25 - 1) {
                  var32 = visit(var34 + var33, var29, var44, var31, var32);
               }
            }

            for(int var46 = 0; var46 < var4; ++var46) {
               int var47 = (var1[var46] >> var7) - var26;
               int var48 = (var2[var46] >> var7) - var27;
               int var49 = (var3[var46] >> var7) - var28;
               boolean var50 = false;

               label83:
               for(int var39 = -1; var39 <= 1; ++var39) {
                  for(int var40 = -1; var40 <= 1; ++var40) {
                     for(int var41 = -1; var41 <= 1; ++var41) {
                        if (var44.get(index(var47 + var39, var48 + var40, var49 + var41, var23, var24))) {
                           var50 = true;
                           break label83;
                        }
                     }
                  }
               }

               var6[var46] = var50;
            }

            markSkin(var1, var2, var3, var4, var7, var29, var23, var24, var25, var26, var27, var28, var6, var5);
            return var6;
         }

         if (var7 > 12) {
            Arrays.fill(var6, true);
            Arrays.fill(var5, true);
            return var6;
         }

         ++var7;
      }
   }

   private static void markSkin(int[] var0, int[] var1, int[] var2, int var3, int var4, BitSet var5, int var6, int var7, int var8, int var9, int var10, int var11, boolean[] var12, boolean[] var13) {
      byte var14 = 4;
      int var15 = var6 + 2 * var14;
      int var16 = var7 + 2 * var14;
      int var17 = var8 + 2 * var14;
      long var18 = (long)var15 * (long)var16 * (long)var17;
      if (var18 > 40000000L) {
         System.arraycopy(var12, 0, var13, 0, var3);
      } else {
         BitSet var20 = new BitSet((int)var18);

         for(int var21 = 0; var21 < var3; ++var21) {
            var20.set(index((var0[var21] >> var4) - var9 + var14, (var1[var21] >> var4) - var10 + var14, (var2[var21] >> var4) - var11 + var14, var15, var16));
         }

         var20 = dilate(var20, var15, var16, var17, 2);
         BitSet var32 = new BitSet((int)var18);
         int[] var22 = new int[65536];
         int var23 = 0;
         var22[var23++] = 0;
         var32.set(0);
         int var24 = var15 * var16;

         while(var23 > 0) {
            --var23;
            int var25 = var22[var23];
            int var26 = var25 / var24;
            int var27 = var25 - var26 * var24;
            int var28 = var27 / var15;
            int var29 = var27 - var28 * var15;
            if (var23 + 6 > var22.length) {
               var22 = Arrays.copyOf(var22, var22.length * 2);
            }

            if (var29 > 0) {
               var23 = visit(var25 - 1, var20, var32, var22, var23);
            }

            if (var29 < var15 - 1) {
               var23 = visit(var25 + 1, var20, var32, var22, var23);
            }

            if (var28 > 0) {
               var23 = visit(var25 - var15, var20, var32, var22, var23);
            }

            if (var28 < var16 - 1) {
               var23 = visit(var25 + var15, var20, var32, var22, var23);
            }

            if (var26 > 0) {
               var23 = visit(var25 - var24, var20, var32, var22, var23);
            }

            if (var26 < var17 - 1) {
               var23 = visit(var25 + var24, var20, var32, var22, var23);
            }
         }

         BitSet var34 = new BitSet((int)var18);

         for(int var35 = var20.nextSetBit(0); var35 >= 0; var35 = var20.nextSetBit(var35 + 1)) {
            int var37 = var35 / var24;
            int var39 = var35 - var37 * var24;
            int var40 = var39 / var15;
            int var30 = var39 - var40 * var15;
            if (var30 > 0 && var32.get(var35 - 1)) {
               var34.set(var35 - 1);
            }

            if (var30 < var15 - 1 && var32.get(var35 + 1)) {
               var34.set(var35 + 1);
            }

            if (var40 > 0 && var32.get(var35 - var15)) {
               var34.set(var35 - var15);
            }

            if (var40 < var16 - 1 && var32.get(var35 + var15)) {
               var34.set(var35 + var15);
            }

            if (var37 > 0 && var32.get(var35 - var24)) {
               var34.set(var35 - var24);
            }

            if (var37 < var17 - 1 && var32.get(var35 + var24)) {
               var34.set(var35 + var24);
            }
         }

         BitSet var36 = dilate(var34, var15, var16, var17, 3);

         for(int var38 = 0; var38 < var3; ++var38) {
            var13[var38] = var12[var38] && var36.get(index((var0[var38] >> var4) - var9 + var14, (var1[var38] >> var4) - var10 + var14, (var2[var38] >> var4) - var11 + var14, var15, var16));
         }

      }
   }

   private static BitSet dilate(BitSet var0, int var1, int var2, int var3, int var4) {
      BitSet var5 = var0;

      for(int var6 = 0; var6 < 3; ++var6) {
         BitSet var7 = new BitSet(var1 * var2 * var3);
         int var8 = var6 == 0 ? 1 : (var6 == 1 ? var1 : var1 * var2);
         int var9 = var6 == 0 ? var1 : (var6 == 1 ? var2 : var3);

         for(int var10 = var5.nextSetBit(0); var10 >= 0; var10 = var5.nextSetBit(var10 + 1)) {
            int var11 = var6 == 0 ? var10 % var1 : (var6 == 1 ? var10 / var1 % var2 : var10 / (var1 * var2));
            int var12 = Math.max(0, var11 - var4);
            int var13 = Math.min(var9 - 1, var11 + var4);
            int var14 = var10 - var11 * var8;
            if (var8 == 1) {
               var7.set(var14 + var12, var14 + var13 + 1);
            } else {
               for(int var15 = var12; var15 <= var13; ++var15) {
                  var7.set(var14 + var15 * var8);
               }
            }
         }

         var5 = var7;
      }

      return var5;
   }

   private static int visit(int var0, BitSet var1, BitSet var2, int[] var3, int var4) {
      if (!var1.get(var0) && !var2.get(var0)) {
         var2.set(var0);
         var3[var4++] = var0;
      }

      return var4;
   }

   private static int index(int var0, int var1, int var2, int var3, int var4) {
      return (var2 * var4 + var1) * var3 + var0;
   }

   public double area() {
      return this.area;
   }

   public long samples() {
      return this.samples;
   }

   public interface Texel {
      int argb(float var1, float var2);
   }
}
