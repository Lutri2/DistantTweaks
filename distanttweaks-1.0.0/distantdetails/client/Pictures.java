package distantdetails.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.seibel.distanthorizons.api.interfaces.render.IDhApiCustomRenderRegister;
import com.seibel.distanthorizons.api.interfaces.render.IDhApiRenderableBoxGroup;
import distantdetails.DistantDetails;
import distantdetails.common.Config;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class Pictures {
   private static final String ENTITY_CLASS = "de.maxhenkel.camera.entities.ImageEntity";
   private static final int FILE_MAGIC = 1145327665;
   private static final Map<UUID, Frame> FRAMES = new HashMap();
   private static String storeKey;
   private static boolean dirty;
   private static int ticks;
   private static Object groupsRegister;
   private static int shown;
   private static int boxes;
   private static Method getImageUUID;
   private static Method getFacing;
   private static Method getFrameWidth;
   private static Method getFrameHeight;
   private static Method cacheInstance;
   private static Method getNativeImage;
   private static Method getImage;
   private static boolean reflectionFailed;
   private static int marginColor = -1;

   private Pictures() {
   }

   static boolean installed() {
      try {
         Class.forName("de.maxhenkel.camera.entities.ImageEntity");
         return true;
      } catch (Throwable var1) {
         return false;
      }
   }

   static void tick() {
      Minecraft var0 = Minecraft.m_91087_();
      if (var0.f_91073_ != null && var0.f_91074_ != null && Config.pictures) {
         String var1 = WorldKey.of(var0);
         if (!var1.equals(storeKey)) {
            save();
            clearGroups();
            FRAMES.clear();
            storeKey = var1;
            load();
         }

         if (++ticks % 20 == 0 && !reflectionFailed) {
            long var2 = System.currentTimeMillis();
            HashMap var4 = new HashMap();

            for(Entity var6 : var0.f_91073_.m_104735_()) {
               if (var6.getClass().getName().equals("de.maxhenkel.camera.entities.ImageEntity")) {
                  var4.put(var6.m_20148_(), var6);
                  record(var6);
               }
            }

            Vec3 var17 = var0.f_91074_.m_20182_();
            double var18 = (double)48.0F;
            Iterator var8 = FRAMES.values().iterator();

            while(var8.hasNext()) {
               Frame var9 = (Frame)var8.next();
               if (var4.containsKey(var9.entity)) {
                  var9.missingSince = 0L;
               } else {
                  double var10 = (var9.x0 + var9.x1) / (double)2.0F;
                  double var12 = (var9.y0 + var9.y1) / (double)2.0F;
                  double var14 = (var9.z0 + var9.z1) / (double)2.0F;
                  boolean var16 = var17.m_82531_(var10, var12, var14) < var18 * var18 && var0.f_91073_.m_7232_((int)Math.floor(var10) >> 4, (int)Math.floor(var14) >> 4);
                  if (!var16) {
                     var9.missingSince = 0L;
                  } else if (var9.missingSince == 0L) {
                     var9.missingSince = var2;
                  } else if (var2 - var9.missingSince > 10000L) {
                     if (var9.group != null) {
                        var9.group.setActive(false);
                     }

                     var8.remove();
                     dirty = true;
                  }
               }
            }

            if (dirty && ticks % 1200 == 0) {
               save();
            }

         }
      }
   }

   private static void record(Entity var0) {
      try {
         if (getImageUUID == null) {
            Class var1 = var0.getClass();
            getImageUUID = var1.getMethod("getImageUUID");
            getFacing = var1.getMethod("getFacing");
            getFrameWidth = var1.getMethod("getFrameWidth");
            getFrameHeight = var1.getMethod("getFrameHeight");
            Class var2 = Class.forName("de.maxhenkel.camera.TextureCache");
            cacheInstance = var2.getMethod("instance");
            getNativeImage = var2.getMethod("getNativeImage", UUID.class);
            getImage = var2.getMethod("getImage", UUID.class);
         }

         Optional var13 = (Optional)getImageUUID.invoke(var0);
         if (var13 == null || !var13.isPresent()) {
            return;
         }

         UUID var14 = (UUID)var13.get();
         Direction var3 = (Direction)getFacing.invoke(var0);
         if (var3 == null || var3.m_122434_() == Axis.Y) {
            return;
         }

         int var4 = (Integer)getFrameWidth.invoke(var0);
         int var5 = (Integer)getFrameHeight.invoke(var0);
         AABB var6 = var0.m_20191_();
         Frame var7 = (Frame)FRAMES.get(var0.m_20148_());
         boolean var8 = var7 != null && var7.image.equals(var14) && var7.facing == var3.m_122411_() && var7.w == var4 && var7.h == var5 && Math.abs(var7.x0 - var6.f_82288_) < 0.001 && Math.abs(var7.y0 - var6.f_82289_) < 0.001 && Math.abs(var7.z0 - var6.f_82290_) < 0.001 && var7.ppb == Config.picturePixelsPerBlock && var7.rgb != null;
         if (var8) {
            return;
         }

         Object var9 = cacheInstance.invoke((Object)null);
         NativeImage var10 = (NativeImage)getNativeImage.invoke(var9, var14);
         if (var10 == null) {
            getImage.invoke(var9, var14);
            return;
         }

         Frame var11 = new Frame();
         var11.entity = var0.m_20148_();
         var11.image = var14;
         var11.facing = var3.m_122411_();
         var11.w = var4;
         var11.h = var5;
         var11.x0 = var6.f_82288_;
         var11.y0 = var6.f_82289_;
         var11.z0 = var6.f_82290_;
         var11.x1 = var6.f_82291_;
         var11.y1 = var6.f_82292_;
         var11.z1 = var6.f_82293_;
         var11.ppb = Config.picturePixelsPerBlock;
         var11.rgb = sample(var10, var4 * var11.ppb, var5 * var11.ppb);
         if (var7 != null) {
            var11.group = var7.group;
         }

         FRAMES.put(var11.entity, var11);
         dirty = true;
      } catch (Throwable var12) {
         reflectionFailed = true;
         DistantDetails.LOG.warn("Distant Tweaks: this PictureCam version isn't understood, pictures won't be drawn far away: {}", var12.toString());
      }

   }

   private static int[] sample(NativeImage var0, int var1, int var2) {
      int var3 = var0.m_84982_();
      int var4 = var0.m_85084_();
      float var5 = (float)var3 / (float)var4;
      float var6 = (float)var1 / (float)var2;
      float var7 = 0.0F;
      float var8 = 0.0F;
      float var9 = (float)var1;
      float var10 = (float)var2;
      if (var5 > var6) {
         float var11 = (float)var1 / var5;
         var8 = ((float)var2 - var11) / 2.0F;
         var10 = var8 + var11;
      } else {
         float var32 = (float)var2 * var5;
         var7 = ((float)var1 - var32) / 2.0F;
         var9 = var7 + var32;
      }

      int var33 = marginColor();
      int[] var12 = new int[var1 * var2];

      for(int var13 = 0; var13 < var2; ++var13) {
         for(int var14 = 0; var14 < var1; ++var14) {
            float var15 = (float)var14 + 0.5F;
            float var16 = (float)var13 + 0.5F;
            if (!(var15 < var7) && !(var15 > var9) && !(var16 < var8) && !(var16 > var10)) {
               int var17 = (int)Math.floor((double)(((float)var14 - var7) / (var9 - var7) * (float)var3));
               int var18 = (int)Math.ceil((double)(((float)(var14 + 1) - var7) / (var9 - var7) * (float)var3));
               int var19 = (int)Math.floor((double)(((float)var13 - var8) / (var10 - var8) * (float)var4));
               int var20 = (int)Math.ceil((double)(((float)(var13 + 1) - var8) / (var10 - var8) * (float)var4));
               var17 = Math.max(0, Math.min(var3 - 1, var17));
               var19 = Math.max(0, Math.min(var4 - 1, var19));
               var18 = Math.max(var17 + 1, Math.min(var3, var18));
               var20 = Math.max(var19 + 1, Math.min(var4, var20));
               long var21 = 0L;
               long var23 = 0L;
               long var25 = 0L;
               long var27 = 0L;

               for(int var29 = var19; var29 < var20; ++var29) {
                  for(int var30 = var17; var30 < var18; ++var30) {
                     int var31 = var0.m_84985_(var30, var29);
                     var21 += (long)(var31 & 255);
                     var23 += (long)(var31 >> 8 & 255);
                     var25 += (long)(var31 >> 16 & 255);
                     ++var27;
                  }
               }

               var12[var13 * var1 + var14] = (int)(var21 / var27) << 16 | (int)(var23 / var27) << 8 | (int)(var25 / var27);
            } else {
               var12[var13 * var1 + var14] = var33;
            }
         }
      }

      return var12;
   }

   private static int marginColor() {
      if (marginColor >= 0) {
         return marginColor;
      } else {
         marginColor = 5916210;

         try {
            Optional var0 = Minecraft.m_91087_().m_91098_().m_213713_(new ResourceLocation("picturecam", "textures/images/frame_back.png"));
            if (var0.isPresent()) {
               InputStream var1 = ((Resource)var0.get()).m_215507_();

               try {
                  NativeImage var2 = NativeImage.m_85058_(var1);

                  try {
                     long var3 = 0L;
                     long var5 = 0L;
                     long var7 = 0L;
                     long var9 = 0L;

                     for(int var11 = 0; var11 < var2.m_85084_(); ++var11) {
                        for(int var12 = 0; var12 < var2.m_84982_(); ++var12) {
                           int var13 = var2.m_84985_(var12, var11);
                           var3 += (long)(var13 & 255);
                           var5 += (long)(var13 >> 8 & 255);
                           var7 += (long)(var13 >> 16 & 255);
                           ++var9;
                        }
                     }

                     if (var9 > 0L) {
                        marginColor = (int)(var3 / var9) << 16 | (int)(var5 / var9) << 8 | (int)(var7 / var9);
                     }
                  } catch (Throwable var16) {
                     if (var2 != null) {
                        try {
                           var2.close();
                        } catch (Throwable var15) {
                           var16.addSuppressed(var15);
                        }
                     }

                     throw var16;
                  }

                  if (var2 != null) {
                     var2.close();
                  }
               } catch (Throwable var17) {
                  if (var1 != null) {
                     try {
                        var1.close();
                     } catch (Throwable var14) {
                        var17.addSuppressed(var14);
                     }
                  }

                  throw var17;
               }

               if (var1 != null) {
                  var1.close();
               }
            }
         } catch (Exception var18) {
         }

         return marginColor;
      }
   }

   static void frame() {
      IDhApiCustomRenderRegister var0 = Dh.register();
      if (var0 != groupsRegister) {
         for(Frame var2 : FRAMES.values()) {
            var2.group = null;
            var2.shownLevel = -1;
         }

         groupsRegister = var0;
      }

      if (var0 != null && Config.pictures) {
         Minecraft var29 = Minecraft.m_91087_();
         if (var29.f_91073_ != null) {
            Camera var30 = var29.f_91063_.m_109153_();
            Vec3 var3 = var30.m_90583_();
            HashMap var4 = new HashMap();

            for(Entity var6 : var29.f_91073_.m_104735_()) {
               if (var6.getClass().getName().equals("de.maxhenkel.camera.entities.ImageEntity")) {
                  var4.put(var6.m_20148_(), var6);
               }
            }

            double var31 = Math.toRadians((double)(Integer)var29.f_91066_.m_231837_().m_231551_());
            double var7 = (double)Math.max(1, var29.m_91268_().m_85442_());
            long var9 = System.currentTimeMillis();
            int var11 = 0;
            int var12 = 0;

            for(Frame var14 : FRAMES.values()) {
               Entity var15 = (Entity)var4.get(var14.entity);
               boolean var16 = var15 != null && var15.m_6000_(var3.f_82479_, var3.f_82480_, var3.f_82481_);
               double var17 = (var14.x0 + var14.x1) / (double)2.0F;
               double var19 = (var14.y0 + var14.y1) / (double)2.0F;
               double var21 = (var14.z0 + var14.z1) / (double)2.0F;
               double var23 = Math.sqrt(var3.m_82531_(var17, var19, var21));
               double var25 = var7 / ((double)2.0F * Math.tan(var31 / (double)2.0F) * Math.max(var23, (double)1.0F));
               if (!var16 && !(var25 * (double)Math.max(var14.w, var14.h) < (double)1.5F)) {
                  int var27;
                  for(var27 = 0; var14.ppb >> var27 + 1 >= 1 && (double)(var14.ppb >> var27) > var25 / (double)1.5F; ++var27) {
                  }

                  if (var14.group == null) {
                     var14.group = Dh.newGroup(var0, "picture", var14.x0, var14.y0, var14.z0, false);
                  }

                  if (var27 != var14.shownLevel && var9 - var14.lastBuild > 500L) {
                     List var28 = mosaic(var14, var27);
                     if (Config.debugLog) {
                        DistantDetails.LOG.info("Distant Tweaks: picture {} level {} -> {} boxes, frame box {} {} {} .. {} {} {}", var14.image, var27, var28.size(), var14.x0, var14.y0, var14.z0, var14.x1, var14.y1, var14.z1);
                     }

                     Dh.setBoxes(var14.group, Dh.toDh(var28));
                     var14.shownLevel = var27;
                     var14.lastBuild = var9;
                  }

                  if (!var14.group.isActive()) {
                     var14.group.setActive(true);
                  }

                  ++var11;
                  var12 += var14.group.size();
               } else if (var14.group != null && var14.group.isActive()) {
                  var14.group.setActive(false);
               }
            }

            shown = var11;
            boxes = var12;
         }
      }
   }

   private static List<Dh.Box> mosaic(Frame var0, int var1) {
      int var2 = 1 << var1;
      int var3 = Math.max(1, var0.ppb / var2);
      int var4 = var0.w * var3;
      int var5 = var0.h * var3;
      int var6 = var0.w * var0.ppb;
      int[] var7 = new int[var4 * var5];

      for(int var8 = 0; var8 < var5; ++var8) {
         for(int var9 = 0; var9 < var4; ++var9) {
            long var10 = 0L;
            long var12 = 0L;
            long var14 = 0L;
            int var16 = 0;

            for(int var17 = var8 * var2; var17 < (var8 + 1) * var2 && var17 < var0.h * var0.ppb; ++var17) {
               for(int var18 = var9 * var2; var18 < (var9 + 1) * var2 && var18 < var6; ++var18) {
                  int var19 = var0.rgb[var17 * var6 + var18];
                  var10 += (long)(var19 >> 16 & 255);
                  var12 += (long)(var19 >> 8 & 255);
                  var14 += (long)(var19 & 255);
                  ++var16;
               }
            }

            var16 = Math.max(var16, 1);
            var7[var8 * var4 + var9] = (int)(var10 / (long)var16) << 16 | (int)(var12 / (long)var16) << 8 | (int)(var14 / (long)var16);
         }
      }

      Direction var35 = Direction.m_122376_(var0.facing);
      Direction var36 = var35.m_122428_();
      double var37 = var0.x1 - var0.x0;
      double var38 = var0.z1 - var0.z0;
      double var39 = var0.y1 - var0.y0;
      boolean var41 = var36.m_122434_() == Axis.X;
      double var42 = var41 ? var37 : var38;
      boolean var43 = var36.m_122421_() == AxisDirection.POSITIVE;
      ArrayList var20 = new ArrayList();

      for(int var21 = 0; var21 < var5; ++var21) {
         float var22 = (float)(var39 - (double)var21 * var39 / (double)var5);
         float var23 = (float)(var39 - (double)(var21 + 1) * var39 / (double)var5);

         int var26;
         for(int var24 = 0; var24 < var4; var24 = var26) {
            int var25 = var7[var21 * var4 + var24] & 16579836;

            for(var26 = var24 + 1; var26 < var4 && (var7[var21 * var4 + var26] & 16579836) == var25; ++var26) {
            }

            double var27 = (double)var24 * var42 / (double)var4;
            double var29 = (double)var26 * var42 / (double)var4;
            double var31 = var43 ? var27 : var42 - var29;
            double var33 = var43 ? var29 : var42 - var27;
            if (var41) {
               var20.add(new Dh.Box((float)var31, var23, 0.0F, (float)var33, var22, (float)var38, var7[var21 * var4 + var24]));
            } else {
               var20.add(new Dh.Box(0.0F, var23, (float)var31, (float)var37, var22, (float)var33, var7[var21 * var4 + var24]));
            }
         }
      }

      return var20;
   }

   private static void clearGroups() {
      for(Frame var1 : FRAMES.values()) {
         if (var1.group != null) {
            var1.group.setActive(false);
         }
      }

   }

   static void reset() {
      save();
      clearGroups();
      FRAMES.clear();
      storeKey = null;
      groupsRegister = null;
   }

   private static void load() {
      Path var0 = WorldKey.file("pictures", storeKey);
      if (Files.isRegularFile(var0, new LinkOption[0])) {
         try {
            DataInputStream var1 = new DataInputStream(new GZIPInputStream(Files.newInputStream(var0)));

            label63: {
               try {
                  if (var1.readInt() == 1145327665) {
                     int var2 = var1.readInt();
                     int var3 = 0;

                     while(true) {
                        if (var3 >= var2 || var3 >= 100000) {
                           break label63;
                        }

                        Frame var4 = new Frame();
                        var4.entity = new UUID(var1.readLong(), var1.readLong());
                        var4.image = new UUID(var1.readLong(), var1.readLong());
                        var4.facing = var1.readByte();
                        var4.w = var1.readShort();
                        var4.h = var1.readShort();
                        var4.x0 = var1.readDouble();
                        var4.y0 = var1.readDouble();
                        var4.z0 = var1.readDouble();
                        var4.x1 = var1.readDouble();
                        var4.y1 = var1.readDouble();
                        var4.z1 = var1.readDouble();
                        var4.ppb = var1.readByte();
                        int var5 = var1.readInt();
                        if (var5 != var4.w * var4.h * var4.ppb * var4.ppb || var5 > 4000000) {
                           throw new IOException("bad picture size");
                        }

                        var4.rgb = new int[var5];

                        for(int var6 = 0; var6 < var5; ++var6) {
                           var4.rgb[var6] = var1.readUnsignedByte() << 16 | var1.readUnsignedByte() << 8 | var1.readUnsignedByte();
                        }

                        FRAMES.put(var4.entity, var4);
                        ++var3;
                     }
                  }
               } catch (Throwable var8) {
                  try {
                     var1.close();
                  } catch (Throwable var7) {
                     var8.addSuppressed(var7);
                  }

                  throw var8;
               }

               var1.close();
               return;
            }

            var1.close();
         } catch (IOException var9) {
            DistantDetails.LOG.warn("Distant Tweaks: could not read saved pictures {}: {}", var0, var9.toString());
         }

      }
   }

   static void save() {
      if (storeKey != null && dirty) {
         dirty = false;
         Path var0 = WorldKey.file("pictures", storeKey);

         try {
            Files.createDirectories(var0.getParent());
            Path var1 = var0.resolveSibling(String.valueOf(var0.getFileName()) + ".tmp");
            DataOutputStream var2 = new DataOutputStream(new GZIPOutputStream(Files.newOutputStream(var1)));

            try {
               var2.writeInt(1145327665);
               var2.writeInt(FRAMES.size());

               for(Frame var4 : FRAMES.values()) {
                  var2.writeLong(var4.entity.getMostSignificantBits());
                  var2.writeLong(var4.entity.getLeastSignificantBits());
                  var2.writeLong(var4.image.getMostSignificantBits());
                  var2.writeLong(var4.image.getLeastSignificantBits());
                  var2.writeByte(var4.facing);
                  var2.writeShort(var4.w);
                  var2.writeShort(var4.h);
                  var2.writeDouble(var4.x0);
                  var2.writeDouble(var4.y0);
                  var2.writeDouble(var4.z0);
                  var2.writeDouble(var4.x1);
                  var2.writeDouble(var4.y1);
                  var2.writeDouble(var4.z1);
                  var2.writeByte(var4.ppb);
                  var2.writeInt(var4.rgb.length);

                  for(int var8 : var4.rgb) {
                     var2.writeByte(var8 >> 16);
                     var2.writeByte(var8 >> 8);
                     var2.writeByte(var8);
                  }
               }
            } catch (Throwable var10) {
               try {
                  var2.close();
               } catch (Throwable var9) {
                  var10.addSuppressed(var9);
               }

               throw var10;
            }

            var2.close();
            Files.move(var1, var0, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
         } catch (IOException var11) {
            DistantDetails.LOG.warn("Distant Tweaks: could not save pictures {}: {}", var0, var11.toString());
         }

      }
   }

   static String status() {
      int var10000 = FRAMES.size();
      return "pictures remembered " + var10000 + ", drawn far away " + shown + " (" + boxes + " boxes)";
   }

   private static final class Frame {
      UUID entity;
      UUID image;
      int facing;
      int w;
      int h;
      double x0;
      double y0;
      double z0;
      double x1;
      double y1;
      double z1;
      int ppb;
      int[] rgb;
      transient IDhApiRenderableBoxGroup group;
      transient int shownLevel = -1;
      transient long missingSince;
      transient long lastBuild;
   }
}
