package distantaircraft.server;

import distantaircraft.DistantAircraft;
import distantaircraft.common.Config;
import distantaircraft.common.M;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import mcinterface1201.BuilderEntityExisting;
import mcinterface1201.WrapperWorld;
import minecrafttransportsimulator.baseclasses.AnimationSwitchbox;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.baseclasses.RotationMatrix;
import minecrafttransportsimulator.baseclasses.TransformationMatrix;
import minecrafttransportsimulator.entities.components.AEntityA_Base;
import minecrafttransportsimulator.entities.components.AEntityD_Definable;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.jsondefs.JSONLight;
import minecrafttransportsimulator.jsondefs.JSONVehicle;
import minecrafttransportsimulator.jsondefs.JSONRendering.ModelType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

final class IvBridge {
   private static Field builderEntityField;
   private static boolean builderFieldFailed;

   private IvBridge() {
   }

   static Collection<EntityVehicleF_Physics> vehicles(ServerLevel var0) {
      WrapperWorld var1 = WrapperWorld.getWrapperFor(var0);
      return var1.getEntitiesOfType(EntityVehicleF_Physics.class);
   }

   static boolean wanted(EntityVehicleF_Physics var0) {
      if (var0.isValid && var0.definition != null && ((JSONVehicle)var0.definition).motorized != null) {
         return Config.allVehicles || ((JSONVehicle)var0.definition).motorized.isAircraft || ((JSONVehicle)var0.definition).motorized.isBlimp;
      } else {
         return false;
      }
   }

   static UUID id(EntityVehicleF_Physics var0) {
      return var0.uniqueUUID;
   }

   static float[] transform(EntityVehicleF_Physics var0, double[] var1) {
      var1[0] = var0.position.x;
      var1[1] = var0.position.y;
      var1[2] = var0.position.z;
      return M.quatFromColumns(column(var0.orientation, 0), column(var0.orientation, 1), column(var0.orientation, 2));
   }

   static int partCount(EntityVehicleF_Physics var0) {
      return var0.allParts.size();
   }

   private static double[] column(RotationMatrix var0, int var1) {
      Point3D var2 = new Point3D(var1 == 0 ? (double)1.0F : (double)0.0F, var1 == 1 ? (double)1.0F : (double)0.0F, var1 == 2 ? (double)1.0F : (double)0.0F);
      var0.rotate(var2);
      return new double[]{var2.x, var2.y, var2.z};
   }

   static List<Raw> collect(EntityVehicleF_Physics var0) {
      ArrayList var1 = new ArrayList();
      double[] var2 = column(var0.orientation, 0);
      double[] var3 = column(var0.orientation, 1);
      double[] var4 = column(var0.orientation, 2);
      float[] var5 = M.identity();
      var5[0] = (float)var0.scale.x;
      var5[5] = (float)var0.scale.y;
      var5[10] = (float)var0.scale.z;
      addPiece(var1, "body", var0, var5);

      for(APart var8 : new ArrayList(var0.allParts)) {
         try {
            if (var8.isValid && !var8.isInvisible && !var8.isFake()) {
               double[] var9 = column(var8.orientation, 0);
               double[] var10 = column(var8.orientation, 1);
               double[] var11 = column(var8.orientation, 2);
               double var12 = var8.position.x - var0.position.x;
               double var14 = var8.position.y - var0.position.y;
               double var16 = var8.position.z - var0.position.z;
               double var18 = var8.scale.x;
               double var20 = var8.scale.y;
               double var22 = var8.scale.z;
               float[] var24 = new float[12];
               double[][] var25 = new double[][]{var2, var3, var4};
               double[][] var26 = new double[][]{var9, var10, var11};
               double[] var27 = new double[]{var18, var20, var22};

               for(int var28 = 0; var28 < 3; ++var28) {
                  for(int var29 = 0; var29 < 3; ++var29) {
                     var24[var28 * 4 + var29] = (float)((var25[var28][0] * var26[var29][0] + var25[var28][1] * var26[var29][1] + var25[var28][2] * var26[var29][2]) * var27[var29]);
                  }

                  var24[var28 * 4 + 3] = (float)(var25[var28][0] * var12 + var25[var28][1] * var14 + var25[var28][2] * var16);
               }

               if (M.finite(var24)) {
                  addPiece(var1, var8.uniqueUUID, var8, var24);
               }
            }
         } catch (Exception var30) {
            Tracker.logOnce("part:" + String.valueOf(var30), "Skipping a part of " + String.valueOf(var0) + " while taking its picture", var30);
         }
      }

      return var1;
   }

   private static void addPiece(List<Raw> var0, Object var1, AEntityD_Definable<?> var2, float[] var3) {
      if (var2.definition != null && var2.definition.rendering != null && var2.definition.rendering.modelType == ModelType.OBJ && var2.subDefinition != null) {
         String var4 = var2.definition.getModelLocation(var2.subDefinition);
         if (var4 != null) {
            Raw var5 = new Raw();
            var5.key = var1;
            var5.model = var4;

            try {
               var5.texture = var2.getTexture();
            } catch (Exception var11) {
               var5.texture = null;
            }

            var5.m = var3;

            for(Map.Entry var7 : var2.animatedObjectSwitchboxes.entrySet()) {
               boolean var8 = true;
               float[] var9 = null;

               try {
                  AnimationSwitchbox var10 = (AnimationSwitchbox)var7.getValue();
                  var8 = var10.runSwitchbox(0.0F, false);
                  if (var8) {
                     var9 = toArray(var10.netMatrix);
                     if (!M.finite(var9) || M.isIdentity(var9, 1.0E-4F)) {
                        var9 = null;
                     }
                  }
               } catch (Exception var12) {
                  var8 = true;
                  var9 = null;
               }

               var5.objNames.add((String)var7.getKey());
               var5.objVisible.add(var8);
               var5.objM.add(var9);
            }

            for(JSONLight var14 : var2.lightObjectDefinitions.values()) {
               if (var14.isBeam && var14.objectName != null) {
                  int var16 = var5.objNames.indexOf(var14.objectName);
                  if (var16 >= 0) {
                     var5.objVisible.set(var16, false);
                     var5.objM.set(var16, (Object)null);
                  } else {
                     var5.objNames.add(var14.objectName);
                     var5.objVisible.add(false);
                     var5.objM.add((Object)null);
                  }
               }
            }

            var0.add(var5);
         }
      }
   }

   private static float[] toArray(TransformationMatrix var0) {
      return new float[]{(float)var0.m00, (float)var0.m01, (float)var0.m02, (float)var0.m03, (float)var0.m10, (float)var0.m11, (float)var0.m12, (float)var0.m13, (float)var0.m20, (float)var0.m21, (float)var0.m22, (float)var0.m23};
   }

   static UUID vehicleIdOfBuilder(Entity var0) {
      if (var0 instanceof BuilderEntityExisting && !builderFieldFailed) {
         try {
            if (builderEntityField == null) {
               Field var1 = BuilderEntityExisting.class.getDeclaredField("entity");
               var1.setAccessible(true);
               builderEntityField = var1;
            }

            Object var3 = builderEntityField.get(var0);
            if (var3 instanceof EntityVehicleF_Physics) {
               return ((AEntityA_Base)var3).uniqueUUID;
            }
         } catch (Throwable var2) {
            builderFieldFailed = true;
            DistantAircraft.LOG.warn("Cannot look inside Immersive Vehicles' entity carrier; removed aircraft will be cleaned up a little later instead.", var2);
         }

         return null;
      } else {
         return null;
      }
   }

   static final class Raw {
      Object key;
      String model;
      String texture;
      float[] m;
      final List<String> objNames = new ArrayList();
      final List<Boolean> objVisible = new ArrayList();
      final List<float[]> objM = new ArrayList();
   }
}
