package distantaircraft.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.seibel.distanthorizons.api.DhApi.Delayed;
import com.seibel.distanthorizons.api.enums.rendering.EDhApiBlockMaterial;
import com.seibel.distanthorizons.api.interfaces.render.IDhApiCustomRenderRegister;
import com.seibel.distanthorizons.api.interfaces.render.IDhApiRenderableBoxGroup;
import com.seibel.distanthorizons.api.interfaces.world.IDhApiLevelWrapper;
import com.seibel.distanthorizons.api.interfaces.world.IDhApiWorldProxy;
import com.seibel.distanthorizons.api.objects.math.DhApiVec3d;
import com.seibel.distanthorizons.api.objects.render.DhApiRenderableBox;
import com.seibel.distanthorizons.api.objects.render.DhApiRenderableBoxGroupShading;
import distantaircraft.client.voxel.Splat;
import java.awt.Color;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

final class DhBridge {
   private static final ArrayDeque<Group> POOL = new ArrayDeque();
   private static Object poolRegister;
   static volatile long preCalls;
   static volatile long postCalls;
   private static final Color[] COLORS = new Color[262144];
   private static final int DEBUG_COLOR = Integer.parseInt(System.getProperty("distantaircraft.debugColor", "-1"), 16);
   private static final EDhApiBlockMaterial MATERIAL = EDhApiBlockMaterial.valueOf(System.getProperty("distantaircraft.debugMaterial", "UNKNOWN"));
   private static final boolean DEBUG_GRADIENT = Boolean.getBoolean("distantaircraft.debugGradient");

   private DhBridge() {
   }

   static IDhApiCustomRenderRegister register() {
      try {
         if (Delayed.customRenderObjectFactory == null) {
            return null;
         } else {
            IDhApiWorldProxy var0 = Delayed.worldProxy;
            if (var0 != null && var0.worldLoaded()) {
               IDhApiLevelWrapper var1 = var0.getSinglePlayerLevel();
               return var1 == null ? null : var1.getRenderRegister();
            } else {
               return null;
            }
         }
      } catch (IllegalStateException var2) {
         return null;
      }
   }

   static int lodDistanceBlocks() {
      try {
         if (Delayed.configs == null) {
            return -1;
         } else {
            Integer var0 = (Integer)Delayed.configs.graphics().chunkRenderDistance().getValue();
            return var0 == null ? -1 : var0 * 16;
         }
      } catch (RuntimeException var1) {
         return -1;
      }
   }

   static Group acquire(IDhApiCustomRenderRegister var0) {
      if (var0 != poolRegister) {
         POOL.clear();
         poolRegister = var0;
      }

      Group var1 = (Group)POOL.poll();
      if (var1 != null) {
         return var1;
      } else {
         IDhApiRenderableBoxGroup var2 = Delayed.customRenderObjectFactory.createRelativePositionedGroup("distanttweaks:aircraft", new DhApiVec3d((double)0.0F, (double)0.0F, (double)0.0F), new ArrayList());
         var2.setActive(false);
         var2.setSkyLight(15);
         var2.setBlockLight(0);
         var2.setSsaoEnabled(false);
         var2.setShading(DhApiRenderableBoxGroupShading.getDefaultShaded());
         boolean[] var3 = new boolean[]{false};
         boolean[] var4 = new boolean[]{false};
         var2.setPreRenderFunc((var3x) -> {
            ++preCalls;
            if (var3[0] && var2.isActive()) {
               RenderSystem.disableBlend();
               var4[0] = true;
            }

         });
         var2.setPostRenderFunc((var2x) -> {
            ++postCalls;
            var3[0] = true;
            if (var4[0]) {
               RenderSystem.enableBlend();
               var4[0] = false;
            }

         });
         var0.add(var2);
         return new Group(var2);
      }
   }

   static void release(Group var0, Object var1) {
      var0.group.setActive(false);
      var0.group.clear();
      var0.group.triggerBoxChange();
      if (var1 == poolRegister && var1 != null) {
         POOL.add(var0);
      }

   }

   static void setBoxes(Group var0, List<DhApiRenderableBox> var1) {
      var0.group.clear();
      var0.group.addAll(var1);
      var0.group.triggerBoxChange();
   }

   static void setOrigin(Group var0, double var1, double var3, double var5) {
      var0.group.setOriginBlockPos(new DhApiVec3d(var1, var3, var5));
   }

   static List<DhApiRenderableBox> toBoxes(Splat.Result var0) {
      ArrayList var1 = new ArrayList(var0.n);
      float[] var2 = var0.box;

      for(int var3 = 0; var3 < var0.n; ++var3) {
         int var4 = var3 * 6;
         var1.add(new DhApiRenderableBox(new DhApiVec3d((double)var2[var4], (double)var2[var4 + 1], (double)var2[var4 + 2]), new DhApiVec3d((double)var2[var4 + 3], (double)var2[var4 + 4], (double)var2[var4 + 5]), color(DEBUG_COLOR >= 0 ? DEBUG_COLOR : (DEBUG_GRADIENT ? gradient(var2[var4 + 1]) : var0.rgb[var3])), MATERIAL));
      }

      return var1;
   }

   private static int gradient(float var0) {
      int var1 = Math.floorMod((int)Math.floor((double)(var0 / 2.0F)), 3);
      return var1 == 0 ? 14692400 : (var1 == 1 ? 3194928 : 3166432);
   }

   private static Color color(int var0) {
      int var1 = (var0 >> 18 & 63) << 12 | (var0 >> 10 & 63) << 6 | var0 >> 2 & 63;
      Color var2 = COLORS[var1];
      if (var2 == null) {
         int var3 = var1 >> 12 & 63;
         int var4 = var1 >> 6 & 63;
         int var5 = var1 & 63;
         var2 = new Color(var3 << 2 | var3 >> 4, var4 << 2 | var4 >> 4, var5 << 2 | var5 >> 4);
         COLORS[var1] = var2;
      }

      return var2;
   }

   static final class Group {
      final IDhApiRenderableBoxGroup group;

      Group(IDhApiRenderableBoxGroup var1) {
         this.group = var1;
      }
   }
}
