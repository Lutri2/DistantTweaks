package distantaircraft.client.voxel;

public final class VoxelModel {
   public final Cloud[] clouds;
   public final float radius;
   public final double area;
   public final int[] measuredBoxes;
   public int[] palette;

   VoxelModel(Cloud[] var1, float var2, double var3) {
      this.clouds = var1;
      this.radius = var2;
      this.area = var3;
      this.measuredBoxes = new int[var1.length];
   }

   void makePalette() {
      if (!this.isEmpty()) {
         Cloud var1 = this.clouds[0];
         int[] var2 = new int[var1.n];
         int var3 = 0;

         for(int var4 = 0; var4 < var1.n; ++var4) {
            if (var1.skin == null || var1.skin[var4]) {
               var2[var3++] = var1.rgb[var4];
            }
         }

         this.palette = var3 > 0 ? Palette.build(var2, var3) : Palette.build(var1.rgb, var1.n);

         for(Cloud var7 : this.clouds) {
            var7.pal = Palette.assign(this.palette, var7.rgb, var7.n);
         }

      }
   }

   public boolean isEmpty() {
      return this.clouds.length == 0 || this.clouds[0].n == 0;
   }

   public float boxSize(int var1) {
      return this.clouds[var1].cell * 2.0F;
   }

   public int levelFor(float var1) {
      int var2 = 0;
      double var3 = Double.MAX_VALUE;

      for(int var5 = 0; var5 < this.clouds.length; ++var5) {
         double var6 = Math.abs(Math.log((double)(this.boxSize(var5) / Math.max(1.0E-4F, var1))));
         if (var6 < var3) {
            var3 = var6;
            var2 = var5;
         }
      }

      return var2;
   }

   public int wholeBlockLevel() {
      for(int var1 = 0; var1 < this.clouds.length; ++var1) {
         float var2 = this.boxSize(var1);
         if (var2 >= 0.999F && Math.abs(var2 - (float)Math.round(var2)) < 0.001F) {
            return var1;
         }
      }

      return this.clouds.length - 1;
   }

   public int estimateBoxes(int var1) {
      int var2 = this.measuredBoxes[var1];
      return var2 > 0 ? var2 : Math.max(1, this.clouds[var1].n / 5);
   }

   public long memoryBytes() {
      long var1 = 0L;

      for(Cloud var6 : this.clouds) {
         var1 += (long)var6.n * 16L;
      }

      return var1;
   }

   public static final class Cloud {
      public final float cell;
      public final int n;
      public final float[] xyz;
      public final int[] rgb;
      public byte[] pal;
      public final boolean[] skin;

      Cloud(float var1, int var2, float[] var3, int[] var4, boolean[] var5) {
         this.cell = var1;
         this.n = var2;
         this.xyz = var3;
         this.rgb = var4;
         this.skin = var5;
      }
   }
}
