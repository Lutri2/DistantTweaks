package distantaircraft.common;

public final class M {
   private M() {
   }

   public static float[] identity() {
      return new float[]{1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F};
   }

   public static boolean isIdentity(float[] var0, float var1) {
      return Math.abs(var0[0] - 1.0F) < var1 && Math.abs(var0[1]) < var1 && Math.abs(var0[2]) < var1 && Math.abs(var0[3]) < var1 && Math.abs(var0[4]) < var1 && Math.abs(var0[5] - 1.0F) < var1 && Math.abs(var0[6]) < var1 && Math.abs(var0[7]) < var1 && Math.abs(var0[8]) < var1 && Math.abs(var0[9]) < var1 && Math.abs(var0[10] - 1.0F) < var1 && Math.abs(var0[11]) < var1;
   }

   public static float[] mul(float[] var0, float[] var1) {
      float[] var2 = new float[12];

      for(int var3 = 0; var3 < 3; ++var3) {
         int var4 = var3 * 4;
         float var5 = var0[var4];
         float var6 = var0[var4 + 1];
         float var7 = var0[var4 + 2];
         float var8 = var0[var4 + 3];
         var2[var4] = var5 * var1[0] + var6 * var1[4] + var7 * var1[8];
         var2[var4 + 1] = var5 * var1[1] + var6 * var1[5] + var7 * var1[9];
         var2[var4 + 2] = var5 * var1[2] + var6 * var1[6] + var7 * var1[10];
         var2[var4 + 3] = var5 * var1[3] + var6 * var1[7] + var7 * var1[11] + var8;
      }

      return var2;
   }

   public static float linearDiff(float[] var0, float[] var1) {
      float var2 = 0.0F;

      for(int var3 = 0; var3 < 12; ++var3) {
         if ((var3 & 3) != 3) {
            var2 = Math.max(var2, Math.abs(var0[var3] - var1[var3]));
         }
      }

      return var2;
   }

   public static float translationDiff(float[] var0, float[] var1) {
      return Math.max(Math.abs(var0[3] - var1[3]), Math.max(Math.abs(var0[7] - var1[7]), Math.abs(var0[11] - var1[11])));
   }

   public static boolean finite(float[] var0) {
      for(float var4 : var0) {
         if (Float.isNaN(var4) || Float.isInfinite(var4)) {
            return false;
         }
      }

      return true;
   }

   public static float[] quatFromColumns(double[] var0, double[] var1, double[] var2) {
      double var3 = var0[0];
      double var5 = var0[1];
      double var7 = var0[2];
      double var9 = var1[0];
      double var11 = var1[1];
      double var13 = var1[2];
      double var15 = var2[0];
      double var17 = var2[1];
      double var19 = var2[2];
      double var29 = var3 + var11 + var19;
      double var21;
      double var23;
      double var25;
      double var27;
      if (var29 > (double)0.0F) {
         double var31 = Math.sqrt(var29 + (double)1.0F) * (double)2.0F;
         var27 = (double)0.25F * var31;
         var21 = (var13 - var17) / var31;
         var23 = (var15 - var7) / var31;
         var25 = (var5 - var9) / var31;
      } else if (var3 > var11 && var3 > var19) {
         double var35 = Math.sqrt((double)1.0F + var3 - var11 - var19) * (double)2.0F;
         var27 = (var13 - var17) / var35;
         var21 = (double)0.25F * var35;
         var23 = (var9 + var5) / var35;
         var25 = (var15 + var7) / var35;
      } else if (var11 > var19) {
         double var33 = Math.sqrt((double)1.0F + var11 - var3 - var19) * (double)2.0F;
         var27 = (var15 - var7) / var33;
         var21 = (var9 + var5) / var33;
         var23 = (double)0.25F * var33;
         var25 = (var17 + var13) / var33;
      } else {
         double var34 = Math.sqrt((double)1.0F + var19 - var3 - var11) * (double)2.0F;
         var27 = (var5 - var9) / var34;
         var21 = (var15 + var7) / var34;
         var23 = (var17 + var13) / var34;
         var25 = (double)0.25F * var34;
      }

      float[] var36 = new float[]{(float)var21, (float)var23, (float)var25, (float)var27};
      normalize(var36);
      return var36;
   }

   public static void normalize(float[] var0) {
      double var1 = Math.sqrt((double)(var0[0] * var0[0] + var0[1] * var0[1] + var0[2] * var0[2] + var0[3] * var0[3]));
      if (!(var1 < 1.0E-9) && !Double.isNaN(var1)) {
         var0[0] = (float)((double)var0[0] / var1);
         var0[1] = (float)((double)var0[1] / var1);
         var0[2] = (float)((double)var0[2] / var1);
         var0[3] = (float)((double)var0[3] / var1);
      } else {
         var0[0] = 0.0F;
         var0[1] = 0.0F;
         var0[2] = 0.0F;
         var0[3] = 1.0F;
      }

   }

   public static void quatToMat3(float[] var0, float[] var1) {
      float var2 = var0[0];
      float var3 = var0[1];
      float var4 = var0[2];
      float var5 = var0[3];
      float var6 = var2 * var2;
      float var7 = var3 * var3;
      float var8 = var4 * var4;
      float var9 = var2 * var3;
      float var10 = var2 * var4;
      float var11 = var3 * var4;
      float var12 = var5 * var2;
      float var13 = var5 * var3;
      float var14 = var5 * var4;
      var1[0] = 1.0F - 2.0F * (var7 + var8);
      var1[1] = 2.0F * (var9 - var14);
      var1[2] = 2.0F * (var10 + var13);
      var1[3] = 2.0F * (var9 + var14);
      var1[4] = 1.0F - 2.0F * (var6 + var8);
      var1[5] = 2.0F * (var11 - var12);
      var1[6] = 2.0F * (var10 - var13);
      var1[7] = 2.0F * (var11 + var12);
      var1[8] = 1.0F - 2.0F * (var6 + var7);
   }

   public static void slerp(float[] var0, float[] var1, float var2, float[] var3) {
      float var4 = var1[0];
      float var5 = var1[1];
      float var6 = var1[2];
      float var7 = var1[3];
      float var8 = var0[0] * var4 + var0[1] * var5 + var0[2] * var6 + var0[3] * var7;
      if (var8 < 0.0F) {
         var8 = -var8;
         var4 = -var4;
         var5 = -var5;
         var6 = -var6;
         var7 = -var7;
      }

      float var9;
      float var10;
      if (var8 > 0.9995F) {
         var9 = 1.0F - var2;
         var10 = var2;
      } else {
         double var11 = Math.acos((double)var8);
         double var13 = Math.sin(var11);
         var9 = (float)(Math.sin((double)(1.0F - var2) * var11) / var13);
         var10 = (float)(Math.sin((double)var2 * var11) / var13);
      }

      var3[0] = var9 * var0[0] + var10 * var4;
      var3[1] = var9 * var0[1] + var10 * var5;
      var3[2] = var9 * var0[2] + var10 * var6;
      var3[3] = var9 * var0[3] + var10 * var7;
      normalize(var3);
   }

   public static float angleBetween(float[] var0, float[] var1) {
      float var2 = Math.abs(var0[0] * var1[0] + var0[1] * var1[1] + var0[2] * var1[2] + var0[3] * var1[3]);
      return var2 >= 1.0F ? 0.0F : (float)((double)2.0F * Math.acos((double)var2));
   }

   public static long hash64(byte[] var0) {
      long var1 = -3750763034362895579L;

      for(byte var6 : var0) {
         var1 ^= (long)(var6 & 255);
         var1 *= 1099511628211L;
      }

      return var1;
   }
}
