package distantdetails.client;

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
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

final class Dh {
   private static final Color[] COLORS = new Color[262144];

   private Dh() {
   }

   static IDhApiLevelWrapper level() {
      try {
         if (Delayed.customRenderObjectFactory == null) {
            return null;
         } else {
            IDhApiWorldProxy var0 = Delayed.worldProxy;
            return var0 != null && var0.worldLoaded() ? var0.getSinglePlayerLevel() : null;
         }
      } catch (IllegalStateException var1) {
         return null;
      }
   }

   static IDhApiCustomRenderRegister register() {
      IDhApiLevelWrapper var0 = level();
      return var0 == null ? null : var0.getRenderRegister();
   }

   static IDhApiRenderableBoxGroup newGroup(IDhApiCustomRenderRegister var0, String var1, double var2, double var4, double var6, boolean var8) {
      IDhApiRenderableBoxGroup var9 = Delayed.customRenderObjectFactory.createRelativePositionedGroup("distanttweaks:" + var1, new DhApiVec3d(var2, var4, var6), new ArrayList());
      var9.setActive(false);
      var9.setSkyLight(15);
      var9.setBlockLight(var8 ? 15 : 0);
      var9.setSsaoEnabled(false);
      var9.setShading(var8 ? DhApiRenderableBoxGroupShading.getUnshaded() : DhApiRenderableBoxGroupShading.getDefaultShaded());
      boolean[] var10 = new boolean[]{false};
      boolean[] var11 = new boolean[]{false};
      var9.setPreRenderFunc((var3) -> {
         if (var10[0] && var9.isActive()) {
            RenderSystem.disableBlend();
            var11[0] = true;
         }

      });
      var9.setPostRenderFunc((var2x) -> {
         var10[0] = true;
         if (var11[0]) {
            RenderSystem.enableBlend();
            var11[0] = false;
         }

      });
      var0.add(var9);
      return var9;
   }

   static void setBoxes(IDhApiRenderableBoxGroup var0, List<DhApiRenderableBox> var1) {
      var0.clear();
      var0.addAll(var1);
      var0.triggerBoxChange();
   }

   static List<DhApiRenderableBox> toDh(List<Box> var0) {
      ArrayList var1 = new ArrayList(var0.size());

      for(Box var3 : var0) {
         var1.add(new DhApiRenderableBox(new DhApiVec3d((double)var3.x0, (double)var3.y0, (double)var3.z0), new DhApiVec3d((double)var3.x1, (double)var3.y1, (double)var3.z1), color(var3.rgb), var3.glow ? EDhApiBlockMaterial.ILLUMINATED : EDhApiBlockMaterial.UNKNOWN));
      }

      return var1;
   }

   private static Color color(int var0) {
      int var1 = (var0 >> 18 & 63) << 12 | (var0 >> 10 & 63) << 6 | var0 >> 2 & 63;
      Color var2 = COLORS[var1];
      if (var2 == null) {
         var2 = new Color(var0 >> 16 & 252 | 2, var0 >> 8 & 252 | 2, var0 & 252 | 2);
         COLORS[var1] = var2;
      }

      return var2;
   }

   static final class Box {
      final float x0;
      final float y0;
      final float z0;
      final float x1;
      final float y1;
      final float z1;
      final int rgb;
      final boolean glow;

      Box(float var1, float var2, float var3, float var4, float var5, float var6, int var7) {
         this(var1, var2, var3, var4, var5, var6, var7, false);
      }

      Box(float var1, float var2, float var3, float var4, float var5, float var6, int var7, boolean var8) {
         this.glow = var8;
         this.x0 = var1;
         this.y0 = var2;
         this.z0 = var3;
         this.x1 = var4;
         this.y1 = var5;
         this.z1 = var6;
         this.rgb = var7;
      }
   }
}
