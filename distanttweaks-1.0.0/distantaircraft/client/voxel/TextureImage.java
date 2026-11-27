package distantaircraft.client.voxel;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;

public final class TextureImage implements Voxelizer.Texel {
   private final int width;
   private final int height;
   private final int[] argb;

   public TextureImage(int var1, int var2, int[] var3) {
      this.width = var1;
      this.height = var2;
      this.argb = var3;
   }

   public static TextureImage read(InputStream var0) throws IOException {
      BufferedImage var1 = ImageIO.read(var0);
      if (var1 == null) {
         throw new IOException("Not an image");
      } else {
         int var2 = var1.getWidth();
         int var3 = var1.getHeight();
         if (var2 > 0 && var3 > 0 && (long)var2 * (long)var3 <= 67108864L) {
            int[] var4 = var1.getRGB(0, 0, var2, var3, (int[])null, 0, var2);
            return new TextureImage(var2, var3, var4);
         } else {
            throw new IOException("Unreasonable image size " + var2 + "x" + var3);
         }
      }
   }

   public long memoryBytes() {
      return (long)this.argb.length * 4L;
   }

   public int argb(float var1, float var2) {
      var1 -= (float)Math.floor((double)var1);
      var2 -= (float)Math.floor((double)var2);
      int var3 = (int)(var1 * (float)this.width);
      int var4 = (int)(var2 * (float)this.height);
      if (var3 >= this.width) {
         var3 = this.width - 1;
      }

      if (var4 >= this.height) {
         var4 = this.height - 1;
      }

      return this.argb[var4 * this.width + var3];
   }
}
