package distantdetails.client;

import com.mojang.blaze3d.platform.NativeImage;
import distantdetails.DistantDetails;
import distantdetails.common.Config;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

final class AirfieldShapes {
   private static final Map<BlockState, List<Part>> SHAPES = new IdentityHashMap();
   private static final Map<ResourceLocation, Integer> TEXTURE_COLORS = new HashMap();
   private static final float MIN_SIZE = 0.02F;

   private AirfieldShapes() {
   }

   static List<Part> parts(BlockState var0) {
      List var1 = (List)SHAPES.get(var0);
      if (var1 == null) {
         var1 = build(var0);
         SHAPES.put(var0, var1);
      }

      return var1;
   }

   static void clear() {
      SHAPES.clear();
      TEXTURE_COLORS.clear();
   }

   private static List<Part> build(BlockState var0) {
      ArrayList var1 = new ArrayList();

      try {
         BakedModel var2 = Minecraft.m_91087_().m_91289_().m_110910_(var0);
         RandomSource var3 = RandomSource.m_216335_(42L);
         LinkedHashMap var4 = new LinkedHashMap();
         ArrayList var5 = new ArrayList(var2.m_213637_(var0, (Direction)null, var3));

         for(Direction var9 : Direction.values()) {
            var3.m_188584_(42L);
            var5.addAll(var2.m_213637_(var0, var9, var3));
         }

         for(BakedQuad var21 : var5) {
            ResourceLocation var23 = var21.m_173410_().m_245424_().m_246162_();
            float[] var25 = (float[])var4.computeIfAbsent(var23, (var0x) -> new float[]{Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE});
            int[] var10 = var21.m_111303_();
            int var11 = var10.length / 4;

            for(int var12 = 0; var12 < 4; ++var12) {
               for(int var13 = 0; var13 < 3; ++var13) {
                  float var14 = Float.intBitsToFloat(var10[var12 * var11 + var13]);
                  var25[var13] = Math.min(var25[var13], var14);
                  var25[var13 + 3] = Math.max(var25[var13 + 3], var14);
               }
            }
         }

         for(Map.Entry var22 : var4.entrySet()) {
            float[] var24 = (float[])var22.getValue();

            for(int var26 = 0; var26 < 3; ++var26) {
               if (var24[var26 + 3] - var24[var26] < 0.02F) {
                  float var28 = (var24[var26] + var24[var26 + 3]) / 2.0F;
                  var24[var26] = var28 - 0.01F;
                  var24[var26 + 3] = var28 + 0.01F;
               }
            }

            ResourceLocation var27 = (ResourceLocation)var22.getKey();
            boolean var29 = var27.m_135815_().contains("glow");
            var1.add(new Part(var24[0], var24[1], var24[2], var24[3], var24[4], var24[5], textureColor(var27), var29));
         }
      } catch (RuntimeException var15) {
         DistantDetails.LOG.warn("Distant Tweaks: could not read the model of {}: {}", var0, var15.toString());
      }

      var1.sort((var0x, var1x) -> Boolean.compare(var0x.glow, var1x.glow));
      if (Config.debugLog) {
         StringBuilder var16 = new StringBuilder();

         for(Part var18 : var1) {
            var16.append(String.format(" [%.3f %.3f %.3f .. %.3f %.3f %.3f #%06x%s]", var18.x0, var18.y0, var18.z0, var18.x1, var18.y1, var18.z1, var18.rgb, var18.glow ? " glow" : ""));
         }

         DistantDetails.LOG.info("Distant Tweaks: shape of {}:{}", var0, var16);
      }

      return var1;
   }

   private static int textureColor(ResourceLocation var0) {
      Integer var1 = (Integer)TEXTURE_COLORS.get(var0);
      if (var1 != null) {
         return var1;
      } else {
         int var2 = 8421504;
         ResourceLocation var3 = new ResourceLocation(var0.m_135827_(), "textures/" + var0.m_135815_() + ".png");
         Optional var4 = Minecraft.m_91087_().m_91098_().m_213713_(var3);
         if (var4.isPresent()) {
            try {
               InputStream var5 = ((Resource)var4.get()).m_215507_();

               try {
                  NativeImage var6 = NativeImage.m_85058_(var5);

                  try {
                     long var7 = 0L;
                     long var9 = 0L;
                     long var11 = 0L;
                     long var13 = 0L;

                     for(int var15 = 0; var15 < var6.m_85084_(); ++var15) {
                        for(int var16 = 0; var16 < var6.m_84982_(); ++var16) {
                           int var17 = var6.m_84985_(var16, var15);
                           if ((var17 >>> 24 & 255) >= 128) {
                              var7 += (long)(var17 & 255);
                              var9 += (long)(var17 >> 8 & 255);
                              var11 += (long)(var17 >> 16 & 255);
                              ++var13;
                           }
                        }
                     }

                     if (var13 > 0L) {
                        var2 = (int)(var7 / var13) << 16 | (int)(var9 / var13) << 8 | (int)(var11 / var13);
                     }
                  } catch (Throwable var20) {
                     if (var6 != null) {
                        try {
                           var6.close();
                        } catch (Throwable var19) {
                           var20.addSuppressed(var19);
                        }
                     }

                     throw var20;
                  }

                  if (var6 != null) {
                     var6.close();
                  }
               } catch (Throwable var21) {
                  if (var5 != null) {
                     try {
                        var5.close();
                     } catch (Throwable var18) {
                        var21.addSuppressed(var18);
                     }
                  }

                  throw var21;
               }

               if (var5 != null) {
                  var5.close();
               }
            } catch (Exception var22) {
               DistantDetails.LOG.debug("Distant Tweaks: texture {} unreadable: {}", var3, var22.toString());
            }
         }

         TEXTURE_COLORS.put(var0, var2);
         return var2;
      }
   }

   static final class Part {
      final float x0;
      final float y0;
      final float z0;
      final float x1;
      final float y1;
      final float z1;
      final int rgb;
      final boolean glow;

      Part(float var1, float var2, float var3, float var4, float var5, float var6, int var7, boolean var8) {
         this.x0 = var1;
         this.y0 = var2;
         this.z0 = var3;
         this.x1 = var4;
         this.y1 = var5;
         this.z1 = var6;
         this.rgb = var7;
         this.glow = var8;
      }
   }
}
