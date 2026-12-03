package distantaircraft.common;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;

public final class Appearance {
   public static final int MAX_PIECES = 1024;
   public static final int MAX_OBJECTS = 8192;
   public static final int MAX_STRING = 1024;
   public static final int MAX_BYTES = 4194304;
   public final Piece[] pieces;
   public final byte[] bytes;
   public final long id;

   public Appearance(Piece[] var1) {
      this.pieces = var1;
      this.bytes = encode(var1);
      this.id = M.hash64(this.bytes);
   }

   private Appearance(Piece[] var1, byte[] var2) {
      this.pieces = var1;
      this.bytes = var2;
      this.id = M.hash64(var2);
   }

   private static byte[] encode(Piece[] var0) {
      try {
         ByteArrayOutputStream var1 = new ByteArrayOutputStream(1024);
         DataOutputStream var2 = new DataOutputStream(var1);
         var2.writeByte(1);
         var2.writeInt(var0.length);

         for(Piece var6 : var0) {
            var2.writeUTF(var6.model);
            var2.writeUTF(var6.texture);

            for(int var7 = 0; var7 < 12; ++var7) {
               var2.writeFloat(var6.m[var7]);
            }

            var2.writeInt(var6.objNames.length);

            for(int var11 = 0; var11 < var6.objNames.length; ++var11) {
               var2.writeUTF(var6.objNames[var11]);
               int var8 = (var6.objVisible[var11] ? 1 : 0) | (var6.objM[var11] != null ? 2 : 0);
               var2.writeByte(var8);
               if (var6.objM[var11] != null) {
                  for(int var9 = 0; var9 < 12; ++var9) {
                     var2.writeFloat(var6.objM[var11][var9]);
                  }
               }
            }
         }

         var2.flush();
         return var1.toByteArray();
      } catch (IOException var10) {
         throw new IllegalStateException(var10);
      }
   }

   public static Appearance decode(byte[] var0) throws IOException {
      DataInputStream var1 = new DataInputStream(new ByteArrayInputStream(var0));
      byte var2 = var1.readByte();
      if (var2 != 1) {
         throw new IOException("Unknown appearance format " + var2);
      } else {
         int var3 = var1.readInt();
         if (var3 >= 0 && var3 <= 1024) {
            Piece[] var4 = new Piece[var3];
            int var5 = 0;

            for(int var6 = 0; var6 < var3; ++var6) {
               String var7 = readString(var1);
               String var8 = readString(var1);
               float[] var9 = new float[12];

               for(int var10 = 0; var10 < 12; ++var10) {
                  var9[var10] = var1.readFloat();
               }

               if (!M.finite(var9)) {
                  throw new IOException("Non-finite transform");
               }

               int var18 = var1.readInt();
               var5 += var18;
               if (var18 < 0 || var5 > 8192) {
                  throw new IOException("Bad object count " + var18);
               }

               String[] var11 = new String[var18];
               boolean[] var12 = new boolean[var18];
               float[][] var13 = new float[var18][];

               for(int var14 = 0; var14 < var18; ++var14) {
                  var11[var14] = readString(var1);
                  byte var15 = var1.readByte();
                  var12[var14] = (var15 & 1) != 0;
                  if ((var15 & 2) != 0) {
                     float[] var16 = new float[12];

                     for(int var17 = 0; var17 < 12; ++var17) {
                        var16[var17] = var1.readFloat();
                     }

                     if (!M.finite(var16)) {
                        throw new IOException("Non-finite object transform");
                     }

                     var13[var14] = var16;
                  }
               }

               var4[var6] = new Piece(var7, var8, var9, var11, var12, var13);
            }

            return new Appearance(var4, var0);
         } else {
            throw new IOException("Bad piece count " + var3);
         }
      }
   }

   private static String readString(DataInputStream var0) throws IOException {
      String var1 = var0.readUTF();
      if (var1.length() > 1024) {
         throw new IOException("String too long");
      } else {
         return var1;
      }
   }

   public byte[] deflated() {
      try {
         ByteArrayOutputStream var1 = new ByteArrayOutputStream(this.bytes.length / 3 + 64);
         DeflaterOutputStream var2 = new DeflaterOutputStream(var1);

         try {
            var2.write(this.bytes);
         } catch (Throwable var6) {
            try {
               var2.close();
            } catch (Throwable var5) {
               var6.addSuppressed(var5);
            }

            throw var6;
         }

         var2.close();
         return var1.toByteArray();
      } catch (IOException var7) {
         throw new IllegalStateException(var7);
      }
   }

   public static byte[] inflate(byte[] var0) throws IOException {
      InflaterInputStream var1 = new InflaterInputStream(new ByteArrayInputStream(var0));

      byte[] var5;
      try {
         ByteArrayOutputStream var2 = new ByteArrayOutputStream(var0.length * 4);
         byte[] var3 = new byte[8192];

         int var4;
         while((var4 = var1.read(var3)) > 0) {
            var2.write(var3, 0, var4);
            if (var2.size() > 4194304) {
               throw new IOException("Appearance too large");
            }
         }

         var5 = var2.toByteArray();
      } catch (Throwable var7) {
         try {
            var1.close();
         } catch (Throwable var6) {
            var7.addSuppressed(var6);
         }

         throw var7;
      }

      var1.close();
      return var5;
   }

   public static final class Piece {
      public final String model;
      public final String texture;
      public final float[] m;
      public final String[] objNames;
      public final boolean[] objVisible;
      public final float[][] objM;

      public Piece(String var1, String var2, float[] var3, String[] var4, boolean[] var5, float[][] var6) {
         this.model = var1;
         this.texture = var2 == null ? "" : var2;
         this.m = var3;
         this.objNames = var4;
         this.objVisible = var5;
         this.objM = var6;
      }
   }
}
