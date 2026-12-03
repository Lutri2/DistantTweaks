package distantaircraft.client;

import com.seibel.distanthorizons.api.interfaces.render.IDhApiCustomRenderRegister;
import com.seibel.distanthorizons.api.objects.render.DhApiRenderableBox;
import distantaircraft.DistantAircraft;
import distantaircraft.client.voxel.Splat;
import distantaircraft.client.voxel.VoxelModel;
import distantaircraft.common.Appearance;
import distantaircraft.common.Config;
import distantaircraft.common.M;
import distantaircraft.net.Net;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

final class Ghosts {
   private static final long MS = 1000000L;
   static boolean wholeBlocks;
   private static final double PIXEL_TARGET = 1.6;
   private static final ThreadPoolExecutor BUILD = worker("DistantAircraft-Models");
   private static final ThreadPoolExecutor SPLAT = worker("DistantAircraft-Boxes");
   private static final Map<UUID, Ghost> GHOSTS = new HashMap();
   private static final Map<Long, ModelEntry> MODELS = new HashMap();
   private static final List<Ghost> VISIBLE = new ArrayList();
   private static IDhApiCustomRenderRegister lastRegister;
   static int range = 4096;
   private static int shownCount;
   private static int boxTotal;

   private Ghosts() {
   }

   private static ThreadPoolExecutor worker(String var0) {
      ThreadPoolExecutor var1 = new ThreadPoolExecutor(1, 1, 30L, TimeUnit.SECONDS, new PriorityBlockingQueue(), (var1x) -> {
         Thread var2 = new Thread(var1x, var0);
         var2.setDaemon(true);
         var2.setPriority(2);
         return var2;
      });
      var1.allowCoreThreadTimeOut(true);
      return var1;
   }

   static int ghostCount() {
      return GHOSTS.size();
   }

   static int shownCount() {
      return shownCount;
   }

   static int boxTotal() {
      return boxTotal;
   }

   static void onState(Net.StatePacket var0) {
      Minecraft var1 = Minecraft.m_91087_();
      if (var1.f_91073_ != null && var0.dimension.equals(var1.f_91073_.m_46472_().m_135782_().toString())) {
         long var2 = System.nanoTime();
         HashSet var4 = var0.full ? new HashSet() : null;

         for(int var5 = 0; var5 < var0.count; ++var5) {
            UUID var6 = var0.ids[var5];
            Ghost var7 = (Ghost)GHOSTS.get(var6);
            if (var7 == null) {
               var7 = new Ghost(var6);
               GHOSTS.put(var6, var7);
            }

            double var8 = var0.pos[var5 * 3];
            double var10 = var0.pos[var5 * 3 + 1];
            double var12 = var0.pos[var5 * 3 + 2];
            boolean var14 = var0.live[var5];
            boolean var15 = Math.abs(var8 - var7.x) + Math.abs(var10 - var7.y) + Math.abs(var12 - var7.z) > (double)96.0F;
            if (var7.initialized && var14 && var7.live && !var15) {
               pose(var7, var2);
               var7.ax = var7.x;
               var7.ay = var7.y;
               var7.az = var7.z;
               System.arraycopy(var7.q, 0, var7.aq, 0, 4);
               var7.aTime = var2;
               long var16 = Math.max(40000000L, Math.min(400000000L, var2 - var7.lastUpdate));
               var7.bTime = var2 + var16;
            } else {
               var7.ax = var8;
               var7.ay = var10;
               var7.az = var12;
               System.arraycopy(var0.quat, var5 * 4, var7.aq, 0, 4);
               var7.aTime = var2;
               var7.bTime = var2;
            }

            var7.bx = var8;
            var7.by = var10;
            var7.bz = var12;
            System.arraycopy(var0.quat, var5 * 4, var7.bq, 0, 4);
            M.normalize(var7.bq);
            var7.vx = var0.vel[var5 * 3];
            var7.vy = var0.vel[var5 * 3 + 1];
            var7.vz = var0.vel[var5 * 3 + 2];
            var7.live = var14;
            var7.lastUpdate = var2;
            var7.initialized = true;
            if (var7.wanted == null || var7.appearanceId != var0.appearance[var5]) {
               var7.appearanceId = var0.appearance[var5];
               var7.wanted = (ModelEntry)MODELS.computeIfAbsent(var7.appearanceId, ModelEntry::new);
            }

            if (var4 != null) {
               var4.add(var6);
            }
         }

         if (var4 != null) {
            Iterator var18 = GHOSTS.values().iterator();

            while(var18.hasNext()) {
               Ghost var19 = (Ghost)var18.next();
               if (!var4.contains(var19.id)) {
                  dispose(var19);
                  var18.remove();
               }
            }
         }

      }
   }

   static void onAppearance(Net.AppearancePacket var0) {
      final Appearance var1;
      try {
         var1 = Appearance.decode(Appearance.inflate(var0.deflated));
      } catch (Exception var7) {
         DistantAircraft.LOG.warn("Ignoring an aircraft description that could not be read", var7);
         return;
      }

      final ModelEntry var2 = (ModelEntry)MODELS.computeIfAbsent(var0.id, ModelEntry::new);
      if (var2.model == null && !var2.building) {
         var2.building = true;
         Ghost var3 = (Ghost)GHOSTS.get(var0.vehicle);
         double var4 = var3 == null ? (double)1.0E9F : var3.distance;
         final float var6 = Config.detail >= (double)1.5F ? 0.0625F : 0.125F;
         BUILD.execute(new Job(var4) {
            public void run() {
               try {
                  long var1x = System.nanoTime();
                  VoxelModel var3 = ModelBuilder.build(var1, IvClientBridge.INSTANCE, var6);
                  var2.model = var3;
                  if (Config.debugLog) {
                     DistantAircraft.LOG.info("Built distant model {}: {} pieces, {} points, radius {} in {} ms", Long.toHexString(var2.id), var1.pieces.length, var3.isEmpty() ? 0 : var3.clouds[0].n, var3.radius, (System.nanoTime() - var1x) / 1000000L);
                  }
               } catch (Throwable var4) {
                  var2.failed = true;
                  DistantAircraft.LOG.warn("Could not build the distant model for an aircraft; it will not be shown at a distance.", var4);
               }

            }
         });
      }
   }

   static void tick() {
      if (!GHOSTS.isEmpty()) {
         long var0 = System.nanoTime();
         int var2 = 0;

         for(int var3 = 0; var3 < 4; ++var3) {
            Ghost var4 = null;

            for(Ghost var6 : GHOSTS.values()) {
               ModelEntry var7 = var6.wanted;
               if (var7 != null && var7.model == null && !var7.failed && !var7.building && (var7.requestedAt == 0L || var0 - var7.requestedAt > 4000000000L) && (var4 == null || var6.distance < var4.distance)) {
                  var4 = var6;
               }
            }

            if (var4 == null) {
               break;
            }

            var4.wanted.requestedAt = var0;
            Net.CHANNEL.sendToServer(new Net.AppearanceRequest(var4.id));
            ++var2;
         }

         if (var2 == 0 && MODELS.size() > GHOSTS.size() + 32) {
            HashSet var8 = new HashSet();

            for(Ghost var10 : GHOSTS.values()) {
               if (var10.wanted != null) {
                  var8.add(var10.wanted.id);
               }

               if (var10.shown != null) {
                  var8.add(var10.shown.id);
               }
            }

            MODELS.keySet().removeIf((var1) -> !var8.contains(var1));
         }

      }
   }

   static void frame() {
      IDhApiCustomRenderRegister var0 = DhBridge.register();
      if (var0 != lastRegister) {
         for(Ghost var2 : GHOSTS.values()) {
            forgetGroup(var2);
         }

         lastRegister = var0;
      }

      shownCount = 0;
      boxTotal = 0;
      if (var0 != null && !GHOSTS.isEmpty()) {
         Minecraft var23 = Minecraft.m_91087_();
         if (var23.f_91073_ != null) {
            long var24 = System.nanoTime();
            Vec3 var4 = var23.f_91063_.m_109153_().m_90583_();
            double var5 = (double)Math.max(30, Math.min(140, (Integer)var23.f_91066_.m_231837_().m_231551_()));
            double var7 = (double)var23.m_91268_().m_85442_() / ((double)2.0F * Math.tan(Math.toRadians(var5) / (double)2.0F));
            double var9 = (double)Config.minDistance;
            double var11 = (double)range;
            wholeBlocks = ShaderPacks.wholeBlocks();
            VISIBLE.clear();

            for(Ghost var14 : GHOSTS.values()) {
               pose(var14, var24);
               double var15 = var14.x - var4.f_82479_;
               double var17 = var14.y - var4.f_82480_;
               double var19 = var14.z - var4.f_82481_;
               var14.distance = Math.sqrt(var15 * var15 + var17 * var17 + var19 * var19);
               if (var14.wanted != null && var14.wanted.model != null) {
                  var14.shown = var14.wanted;
               }

               VoxelModel var21 = var14.shown == null ? null : var14.shown.model;
               boolean var22 = var21 != null && !var21.isEmpty() && var14.distance >= var9 && var14.distance <= var11 && (double)(2.0F * var21.radius) / var14.distance * var7 >= (double)2.0F && !IvClientBridge.hasRealEntity(var14.id);
               if (var22) {
                  VISIBLE.add(var14);
               } else {
                  hide(var14, var24, var0);
               }
            }

            double var25 = 1.6 / Config.detail;
            long var26 = 0L;

            for(Ghost var18 : VISIBLE) {
               VoxelModel var33 = var18.shown.model;
               float var20 = (float)(var25 * var18.distance / var7);
               int var36 = var33.levelFor(var20);
               if (var18.builtModel == var33 && var18.level >= 0 && var18.level < var33.clouds.length && Math.abs(Math.log((double)(var20 / var33.boxSize(var18.level))) / Math.log((double)2.0F)) < (double)0.75F) {
                  var36 = var18.level;
               }

               if (wholeBlocks) {
                  var36 = Math.max(var36, var33.wholeBlockLevel());
               }

               var18.level = var36;
               var26 += (long)var33.estimateBoxes(var36);
            }

            while(var26 > (long)Config.maxBoxes) {
               Ghost var29 = null;
               int var31 = 0;

               for(Ghost var35 : VISIBLE) {
                  VoxelModel var37 = var35.shown.model;
                  int var38 = var37.estimateBoxes(var35.level);
                  if (var35.level < var37.clouds.length - 1 && var38 > var31) {
                     var29 = var35;
                     var31 = var38;
                  }
               }

               if (var29 == null) {
                  break;
               }

               var26 -= (long)var31;
               ++var29.level;
               var26 += (long)var29.shown.model.estimateBoxes(var29.level);
            }

            boxTotal = (int)Math.min(2147483647L, var26);
            shownCount = VISIBLE.size();

            for(Ghost var32 : VISIBLE) {
               draw(var32, var24, var0);
            }

         }
      }
   }

   private static void draw(final Ghost var0, long var1, IDhApiCustomRenderRegister var3) {
      final VoxelModel var4 = var0.shown.model;
      if (var0.group == null) {
         var0.group = DhBridge.acquire(var3);
         var0.active = false;
         var0.builtLevel = -1;
         var0.builtModel = null;
      }

      if (wholeBlocks) {
         DhBridge.setOrigin(var0.group, Math.floor(var0.x + (double)0.5F), Math.floor(var0.y + (double)0.5F), Math.floor(var0.z + (double)0.5F));
      } else {
         DhBridge.setOrigin(var0.group, var0.x, var0.y, var0.z);
      }

      var0.hiddenSince = 0L;
      SplatResult var5 = var0.pending;
      if (var5 != null) {
         var0.pending = null;
         var0.jobRunning = false;
         if (var5.boxes != null && var5.generation == var0.generation) {
            DhBridge.setBoxes(var0.group, var5.boxes);
            var0.builtLevel = var5.level;
            var0.builtModel = var5.model;
            var0.builtWhole = var5.whole;
            System.arraycopy(var5.quat, 0, var0.builtQuat, 0, 4);
            var5.model.measuredBoxes[var5.level] = Math.max(1, var5.boxes.size());
            var0.retriggerAt = var1 + 300000000L;
         }
      }

      if (!var0.active && var0.builtLevel >= 0) {
         var0.group.group.setActive(true);
         var0.active = true;
      }

      boolean var6 = var0.builtLevel != var0.level || var0.builtModel != var4 || var0.builtWhole != wholeBlocks || M.angleBetween(var0.q, var0.builtQuat) * var4.radius > 0.4F * var4.boxSize(var0.level);
      if (var6 && !var0.jobRunning && var1 - var0.lastJob > 60000000L) {
         var0.jobRunning = true;
         var0.lastJob = var1;
         final int var7 = var0.generation;
         final int var8 = var0.level;
         final boolean var9 = wholeBlocks && var4.palette != null;
         final VoxelModel.Cloud var10 = var4.clouds[var9 ? Math.max(0, var8 - 1) : var8];
         final int[] var11 = var9 ? var4.palette : null;
         final float var12 = var4.boxSize(var8);
         final float[] var13 = (float[])var0.q.clone();
         SPLAT.execute(new Job(var0.distance) {
            public void run() {
               SplatResult var1 = new SplatResult();
               var1.level = var8;
               var1.model = var4;
               var1.quat = var13;
               var1.generation = var7;
               var1.whole = var9;

               try {
                  var1.boxes = DhBridge.toBoxes(Splat.build(var10, var13, var12, 10, var11));
               } catch (Throwable var3) {
                  var1.boxes = null;
               }

               var0.pending = var1;
            }
         });
      } else if (var0.retriggerAt != 0L && var1 >= var0.retriggerAt && !var0.jobRunning) {
         var0.group.group.triggerBoxChange();
         var0.retriggerAt = 0L;
      }

   }

   private static void hide(Ghost var0, long var1, IDhApiCustomRenderRegister var3) {
      if (var0.group != null) {
         if (var0.active) {
            var0.group.group.setActive(false);
            var0.active = false;
         }

         if (var0.hiddenSince == 0L) {
            var0.hiddenSince = var1;
         } else if (var1 - var0.hiddenSince > 5000000000L) {
            DhBridge.release(var0.group, var3);
            forgetGroup(var0);
         }

      }
   }

   private static void forgetGroup(Ghost var0) {
      var0.group = null;
      var0.active = false;
      var0.builtLevel = -1;
      var0.builtModel = null;
      var0.level = -1;
      ++var0.generation;
      var0.hiddenSince = 0L;
      var0.retriggerAt = 0L;
      if (var0.pending != null) {
         var0.pending = null;
         var0.jobRunning = false;
      }

   }

   private static void dispose(Ghost var0) {
      if (var0.group != null) {
         DhBridge.release(var0.group, lastRegister);
         forgetGroup(var0);
      }

   }

   static void reset() {
      for(Ghost var1 : GHOSTS.values()) {
         try {
            dispose(var1);
         } catch (RuntimeException var3) {
         }
      }

      GHOSTS.clear();
      MODELS.clear();
      VISIBLE.clear();
      lastRegister = null;
   }

   static double[] debugPose(UUID var0) {
      Ghost var1 = (Ghost)GHOSTS.get(var0);
      return var1 == null ? null : new double[]{var1.x, var1.y, var1.z, (double)var1.q[0], (double)var1.q[1], (double)var1.q[2], (double)var1.q[3], var1.active ? (double)1.0F : (double)0.0F};
   }

   private static void pose(Ghost var0, long var1) {
      if (var0.live && var0.bTime > var0.aTime) {
         double var3 = (double)(var1 - var0.aTime) / (double)(var0.bTime - var0.aTime);
         if (var3 <= (double)1.0F) {
            var0.x = var0.ax + (var0.bx - var0.ax) * var3;
            var0.y = var0.ay + (var0.by - var0.ay) * var3;
            var0.z = var0.az + (var0.bz - var0.az) * var3;
            M.slerp(var0.aq, var0.bq, (float)var3, var0.q);
         } else {
            double var5 = Math.min((double)10.0F, (double)(var1 - var0.bTime) / (double)5.0E7F);
            var0.x = var0.bx + (double)var0.vx * var5;
            var0.y = var0.by + (double)var0.vy * var5;
            var0.z = var0.bz + (double)var0.vz * var5;
            System.arraycopy(var0.bq, 0, var0.q, 0, 4);
         }

      } else {
         var0.x = var0.bx;
         var0.y = var0.by;
         var0.z = var0.bz;
         System.arraycopy(var0.bq, 0, var0.q, 0, 4);
      }
   }

   static final class ModelEntry {
      final long id;
      volatile VoxelModel model;
      volatile boolean failed;
      boolean building;
      long requestedAt;

      ModelEntry(long var1) {
         this.id = var1;
      }
   }

   private static final class SplatResult {
      List<DhApiRenderableBox> boxes;
      int level;
      VoxelModel model;
      float[] quat;
      int generation;
      boolean whole;
   }

   static final class Ghost {
      final UUID id;
      double ax;
      double ay;
      double az;
      double bx;
      double by;
      double bz;
      final float[] aq = new float[]{0.0F, 0.0F, 0.0F, 1.0F};
      final float[] bq = new float[]{0.0F, 0.0F, 0.0F, 1.0F};
      float vx;
      float vy;
      float vz;
      long aTime;
      long bTime;
      long lastUpdate;
      boolean initialized;
      boolean live;
      long appearanceId;
      ModelEntry wanted;
      ModelEntry shown;
      double x;
      double y;
      double z;
      double distance = (double)1.0E9F;
      final float[] q = new float[]{0.0F, 0.0F, 0.0F, 1.0F};
      DhBridge.Group group;
      boolean active;
      boolean jobRunning;
      int level = -1;
      int builtLevel = -1;
      int generation;
      boolean builtWhole;
      VoxelModel builtModel;
      final float[] builtQuat = new float[]{0.0F, 0.0F, 0.0F, 1.0F};
      long lastJob;
      long retriggerAt;
      long hiddenSince;
      volatile SplatResult pending;

      Ghost(UUID var1) {
         this.id = var1;
      }
   }

   private abstract static class Job implements Runnable, Comparable<Job> {
      final double priority;

      Job(double var1) {
         this.priority = var1;
      }

      public int compareTo(Job var1) {
         return Double.compare(this.priority, var1.priority);
      }
   }
}
