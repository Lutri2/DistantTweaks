package distantaircraft.server;

import distantaircraft.common.Appearance;
import distantaircraft.common.M;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;

final class Sampler {
   private static final float LINEAR_TOLERANCE = 0.035F;
   private static final float TRANSLATION_TOLERANCE = 0.06F;
   private static final int FLIP_WINDOW_TICKS = 2400;
   private static final int MAX_FLIPS = 4;
   private static final float[] IDENTITY = M.identity();
   private Map<Object, PieceState> pieces = new LinkedHashMap();
   Appearance current;

   boolean sample(EntityVehicleF_Physics var1, long var2) {
      List var4 = IvBridge.collect(var1);
      boolean var5 = this.current == null;
      LinkedHashMap var6 = new LinkedHashMap();

      for(IvBridge.Raw var8 : var4) {
         if (!var6.containsKey(var8.key)) {
            PieceState var9 = (PieceState)this.pieces.get(var8.key);
            String var10 = var8.texture == null ? "" : var8.texture;
            if (var9 != null) {
               if (!var9.model.equals(var8.model)) {
                  var9.model = var8.model;
                  var5 = true;
               }

               if (!var9.texture.equals(var10) && var9.textureFlips <= 8) {
                  var9.texture = var10;
                  ++var9.textureFlips;
                  var5 = true;
               }

               var5 |= var9.transform.offer(true, var8.m, var2);

               for(int var15 = 0; var15 < var8.objNames.size(); ++var15) {
                  String var16 = (String)var8.objNames.get(var15);
                  Debounced var13 = (Debounced)var9.objects.get(var16);
                  if (var13 == null) {
                     var13 = new Debounced();
                     var13.accVisible = (Boolean)var8.objVisible.get(var15);
                     var13.accM = (float[])var8.objM.get(var15);
                     var9.objects.put(var16, var13);
                     var5 = true;
                  } else {
                     var5 |= var13.offer((Boolean)var8.objVisible.get(var15), (float[])var8.objM.get(var15), var2);
                  }
               }
            } else {
               var9 = new PieceState();
               var9.model = var8.model;
               var9.texture = var10;
               var9.transform.accM = var8.m;

               for(int var11 = 0; var11 < var8.objNames.size(); ++var11) {
                  Debounced var12 = new Debounced();
                  var12.accVisible = (Boolean)var8.objVisible.get(var11);
                  var12.accM = (float[])var8.objM.get(var11);
                  var9.objects.put((String)var8.objNames.get(var11), var12);
               }

               var5 = true;
            }

            var6.put(var8.key, var9);
         }
      }

      if (var6.size() != this.pieces.size()) {
         var5 = true;
      }

      this.pieces = var6;
      if (var5) {
         Appearance var14 = this.build();
         if (this.current != null && var14.id == this.current.id) {
            return false;
         } else {
            this.current = var14;
            return true;
         }
      } else {
         return false;
      }
   }

   private Appearance build() {
      ArrayList var1 = new ArrayList(this.pieces.size());

      for(PieceState var3 : this.pieces.values()) {
         if (var1.size() >= 1024) {
            break;
         }

         ArrayList var4 = new ArrayList();
         ArrayList var5 = new ArrayList();
         ArrayList var6 = new ArrayList();

         for(Map.Entry var8 : var3.objects.entrySet()) {
            Debounced var9 = (Debounced)var8.getValue();
            if (!var9.accVisible || var9.accM != null) {
               var4.add((String)var8.getKey());
               var5.add(var9.accVisible);
               var6.add(var9.accVisible ? var9.accM : null);
            }
         }

         boolean[] var10 = new boolean[var5.size()];

         for(int var11 = 0; var11 < var10.length; ++var11) {
            var10[var11] = (Boolean)var5.get(var11);
         }

         float[] var12 = var3.transform.accM == null ? M.identity() : var3.transform.accM;
         var1.add(new Appearance.Piece(var3.model, var3.texture, var12, (String[])var4.toArray(new String[0]), var10, (float[][])var6.toArray(new float[0][])));
      }

      return new Appearance((Appearance.Piece[])var1.toArray(new Appearance.Piece[0]));
   }

   int pieceCount() {
      return this.pieces.size();
   }

   private static final class Debounced {
      boolean accVisible = true;
      float[] accM;
      boolean hasCandidate;
      boolean candVisible;
      float[] candM;
      int flips;
      long windowStart;
      boolean frozen;

      boolean offer(boolean var1, float[] var2, long var3) {
         if (same(var1, var2, this.accVisible, this.accM)) {
            this.hasCandidate = false;
            return false;
         } else if (this.frozen) {
            return false;
         } else if (this.hasCandidate && same(var1, var2, this.candVisible, this.candM)) {
            this.accVisible = var1;
            this.accM = var2;
            this.hasCandidate = false;
            if (var3 - this.windowStart > 2400L) {
               this.windowStart = var3;
               this.flips = 0;
            }

            if (++this.flips > 4) {
               this.frozen = true;
            }

            return true;
         } else {
            this.hasCandidate = true;
            this.candVisible = var1;
            this.candM = var2;
            return false;
         }
      }

      private static boolean same(boolean var0, float[] var1, boolean var2, float[] var3) {
         if (var0 != var2) {
            return false;
         } else if (!var0) {
            return true;
         } else if (var1 == null && var3 == null) {
            return true;
         } else {
            float[] var4 = var1 == null ? Sampler.IDENTITY : var1;
            float[] var5 = var3 == null ? Sampler.IDENTITY : var3;
            return M.linearDiff(var4, var5) < 0.035F && M.translationDiff(var4, var5) < 0.06F;
         }
      }
   }

   private static final class PieceState {
      String model;
      String texture;
      int textureFlips;
      final Debounced transform = new Debounced();
      final Map<String, Debounced> objects = new LinkedHashMap();
   }
}
