package distantaircraft.server;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import distantaircraft.DistantAircraft;
import distantaircraft.common.Appearance;
import distantaircraft.common.Config;
import distantaircraft.net.Net;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.jsondefs.JSONVehicle;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class Tracker {
   private static final int SAMPLE_INTERVAL = 20;
   private static final int FULL_INTERVAL = 40;
   private static final int VALIDATE_INTERVAL = 20;
   private static final int MISSING_LIMIT = 200;
   private static final int MAX_REQUESTS_PER_TICK = 6;
   private static final int FILE_MAGIC = 1145127729;
   private static final Map<ResourceKey<Level>, Dim> DIMS = new HashMap();
   private static final Map<UUID, Client> CLIENTS = new HashMap();
   private static final Set<UUID> DESTROYED = new HashSet();
   private static final Set<String> LOGGED = new HashSet();
   private static long tick;
   private static boolean broken;

   private Tracker() {
   }

   static void logOnce(String var0, String var1, Throwable var2) {
      if (LOGGED.size() < 200 && LOGGED.add(var0)) {
         DistantAircraft.LOG.warn(var1, var2);
      }

   }

   public static void onHello(ServerPlayer var0, int var1) {
      Client var2 = (Client)CLIENTS.computeIfAbsent(var0.m_20148_(), (var0x) -> new Client());
      var2.range = Math.max(0, var1);
      var2.needFull = true;
      if (Config.debugLog) {
         DistantAircraft.LOG.info("{} asked for distant aircraft within {} blocks", var0.m_36316_().getName(), var1);
      }

   }

   public static void onAppearanceRequest(ServerPlayer var0, UUID var1) {
      Client var2 = (Client)CLIENTS.get(var0.m_20148_());
      if (var2 != null && var2.requestsThisTick < 6) {
         ++var2.requestsThisTick;
         Dim var3 = (Dim)DIMS.get(var0.m_9236_().m_46472_());
         Rec var4 = var3 == null ? null : (Rec)var3.recs.get(var1);
         if (var4 != null && var4.appearance != null) {
            byte[] var5 = var4.appearance.deflated();
            if (var5.length <= 900000) {
               Net.sendTo(var0, new Net.AppearancePacket(var1, var4.appearance.id, var5));
            }

         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(TickEvent.ServerTickEvent var0) {
      if (var0.phase == Phase.END && !broken) {
         MinecraftServer var1 = var0.getServer();
         ++tick;

         try {
            for(ServerLevel var3 : var1.m_129785_()) {
               tickLevel(var1, var3);
            }

            DESTROYED.clear();
            send(var1);
         } catch (LinkageError var4) {
            broken = true;
            DistantAircraft.LOG.error("Distant Tweaks is not compatible with this version of Immersive Vehicles and has switched itself off.", var4);
         } catch (RuntimeException var5) {
            logOnce("tick:" + String.valueOf(var5), "Problem while tracking aircraft (will keep trying)", var5);
         }

      }
   }

   private static void tickLevel(MinecraftServer var0, ServerLevel var1) {
      Dim var2 = (Dim)DIMS.get(var1.m_46472_());
      if (var2 == null) {
         var2 = load(var0, var1);
         DIMS.put(var1.m_46472_(), var2);
      }

      if (!DESTROYED.isEmpty()) {
         for(UUID var4 : DESTROYED) {
            if (var2.recs.remove(var4) != null) {
               var2.dirty = true;
            }
         }
      }

      HashSet var13 = new HashSet();
      double[] var14 = new double[3];

      for(EntityVehicleF_Physics var6 : IvBridge.vehicles(var1)) {
         if (IvBridge.wanted(var6)) {
            UUID var7 = IvBridge.id(var6);
            if (!DESTROYED.contains(var7)) {
               var13.add(var7);
               Rec var8 = (Rec)var2.recs.get(var7);
               if (var8 == null) {
                  var8 = new Rec(var7);
                  var2.recs.put(var7, var8);
               }

               var8.q = IvBridge.transform(var6, var14);
               var8.x = var14[0];
               var8.y = var14[1];
               var8.z = var14[2];
               if (var8.hasLast) {
                  var8.vx = (float)(var8.x - var8.lx);
                  var8.vy = (float)(var8.y - var8.ly);
                  var8.vz = (float)(var8.z - var8.lz);
                  if (var8.vx != 0.0F || var8.vy != 0.0F || var8.vz != 0.0F) {
                     var2.dirty = true;
                  }
               } else {
                  var2.dirty = true;
               }

               var8.lx = var8.x;
               var8.ly = var8.y;
               var8.lz = var8.z;
               var8.hasLast = true;
               var8.loaded = true;
               var8.missingTicks = 0;
               int var9 = IvBridge.partCount(var6);
               boolean var10 = var8.sampler == null || var9 != var8.parts || (tick + (var7.getLeastSignificantBits() & 65535L)) % 20L == 0L;
               if (var10) {
                  if (var8.sampler == null) {
                     var8.sampler = new Sampler();
                  }

                  var8.parts = var9;

                  try {
                     if (var8.sampler.sample(var6, tick) || var8.appearance == null) {
                        var8.appearance = var8.sampler.current;
                        var2.dirty = true;
                     }
                  } catch (RuntimeException var12) {
                     logOnce("sample:" + ((JSONVehicle)var6.definition).packID + ":" + ((JSONVehicle)var6.definition).systemName, "Could not work out what " + String.valueOf(var6) + " looks like", var12);
                  }
               }
            }
         }
      }

      boolean var15 = tick % 20L == 0L;
      Iterator var16 = var2.recs.values().iterator();

      while(var16.hasNext()) {
         Rec var17 = (Rec)var16.next();
         if (!var13.contains(var17.id)) {
            if (var17.loaded) {
               var17.loaded = false;
               var17.sampler = null;
               var17.parts = -1;
               var17.hasLast = false;
               var17.vx = var17.vy = var17.vz = 0.0F;
               var17.missingTicks = 0;
               var2.dirty = true;
            }

            if (var17.appearance != null && Config.rememberParked) {
               if (var15) {
                  BlockPos var18 = BlockPos.m_274561_(var17.x, var17.y, var17.z);
                  if (var1.m_143340_(var18)) {
                     var17.missingTicks += 20;
                     if (var17.missingTicks >= 200) {
                        var16.remove();
                        var2.dirty = true;
                     }
                  } else {
                     var17.missingTicks = 0;
                  }
               }
            } else {
               var16.remove();
               var2.dirty = true;
            }
         }
      }

   }

   private static void send(MinecraftServer var0) {
      for(Client var2 : CLIENTS.values()) {
         var2.requestsThisTick = 0;
      }

      boolean var26 = tick % (long)Config.updateIntervalTicks == 0L;
      boolean var27 = tick % 40L == 0L;
      if (!CLIENTS.isEmpty()) {
         for(ServerPlayer var4 : var0.m_6846_().m_11314_()) {
            Client var5 = (Client)CLIENTS.get(var4.m_20148_());
            if (var5 != null) {
               boolean var6 = var27 || var5.needFull;
               if (var6 || var26) {
                  Dim var7 = (Dim)DIMS.get(var4.m_9236_().m_46472_());
                  if (var7 != null) {
                     double var8 = (double)Math.min(var5.range, Config.serverMaxDistance);
                     double var10 = var8 * var8;
                     double var12 = var4.m_20185_();
                     double var14 = var4.m_20189_();
                     ArrayList var16 = new ArrayList();

                     for(Rec var18 : var7.recs.values()) {
                        if (var18.appearance != null && (var6 || var18.loaded)) {
                           double var19 = var18.x - var12;
                           double var21 = var18.z - var14;
                           if (var19 * var19 + var21 * var21 <= var10) {
                              var16.add(var18);
                              if (var16.size() >= 4000) {
                                 break;
                              }
                           }
                        }
                     }

                     if (!var16.isEmpty() || var6) {
                        int var28 = var16.size();
                        UUID[] var29 = new UUID[var28];
                        double[] var30 = new double[var28 * 3];
                        float[] var20 = new float[var28 * 4];
                        float[] var31 = new float[var28 * 3];
                        long[] var22 = new long[var28];
                        boolean[] var23 = new boolean[var28];

                        for(int var24 = 0; var24 < var28; ++var24) {
                           Rec var25 = (Rec)var16.get(var24);
                           var29[var24] = var25.id;
                           var30[var24 * 3] = var25.x;
                           var30[var24 * 3 + 1] = var25.y;
                           var30[var24 * 3 + 2] = var25.z;
                           System.arraycopy(var25.q, 0, var20, var24 * 4, 4);
                           var31[var24 * 3] = var25.vx;
                           var31[var24 * 3 + 1] = var25.vy;
                           var31[var24 * 3 + 2] = var25.vz;
                           var22[var24] = var25.appearance.id;
                           var23[var24] = var25.loaded;
                        }

                        Net.sendTo(var4, new Net.StatePacket(var6, var7.name, tick, var28, var29, var30, var20, var31, var22, var23));
                        var5.needFull = false;
                     }
                  }
               }
            }
         }

      }
   }

   @SubscribeEvent
   public static void onEntityLeave(EntityLeaveLevelEvent var0) {
      if (!var0.getLevel().m_5776_() && !broken) {
         try {
            Entity var1 = var0.getEntity();
            Entity.RemovalReason var2 = var1.m_146911_();
            if (var2 != null && var2.m_146965_()) {
               UUID var3 = IvBridge.vehicleIdOfBuilder(var1);
               if (var3 != null) {
                  DESTROYED.add(var3);
               }
            }
         } catch (LinkageError var4) {
            broken = true;
            DistantAircraft.LOG.error("Distant Tweaks is not compatible with this version of Immersive Vehicles and has switched itself off.", var4);
         }

      }
   }

   @SubscribeEvent
   public static void onLevelSave(LevelEvent.Save var0) {
      LevelAccessor var2 = var0.getLevel();
      if (var2 instanceof ServerLevel var1) {
         Dim var3 = (Dim)DIMS.get(var1.m_46472_());
         if (var3 != null && var3.dirty) {
            save(var3);
         }
      }

   }

   @SubscribeEvent
   public static void onLevelUnload(LevelEvent.Unload var0) {
      LevelAccessor var2 = var0.getLevel();
      if (var2 instanceof ServerLevel var1) {
         Dim var3 = (Dim)DIMS.remove(var1.m_46472_());
         if (var3 != null && var3.dirty) {
            save(var3);
         }
      }

   }

   @SubscribeEvent
   public static void onServerStopped(ServerStoppedEvent var0) {
      for(Dim var2 : DIMS.values()) {
         if (var2.dirty) {
            save(var2);
         }
      }

      DIMS.clear();
      CLIENTS.clear();
      DESTROYED.clear();
      tick = 0L;
   }

   @SubscribeEvent
   public static void onLogout(PlayerEvent.PlayerLoggedOutEvent var0) {
      CLIENTS.remove(var0.getEntity().m_20148_());
   }

   @SubscribeEvent
   public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent var0) {
      Client var1 = (Client)CLIENTS.get(var0.getEntity().m_20148_());
      if (var1 != null) {
         var1.needFull = true;
      }

   }

   @SubscribeEvent
   public static void onCommands(RegisterCommandsEvent var0) {
      CommandDispatcher var1 = var0.getDispatcher();
      var1.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.m_82127_("distantaircraft").executes((var0x) -> {
         CommandSourceStack var1 = (CommandSourceStack)var0x.getSource();
         Dim var2 = (Dim)DIMS.get(var1.m_81372_().m_46472_());
         int var3 = 0;
         int var4 = 0;
         if (var2 != null) {
            for(Rec var6 : var2.recs.values()) {
               if (var6.loaded) {
                  ++var3;
               } else {
                  ++var4;
               }
            }
         }

         int var7 = CLIENTS.size();
         var1.m_288197_(() -> Component.m_237113_("Distant Tweaks: " + var3 + " aircraft in loaded areas, " + var4 + " remembered in unloaded areas (this dimension). Players receiving them: " + var7 + "."), false);
         return var3 + var4;
      })).then(((LiteralArgumentBuilder)Commands.m_82127_("forget").requires((var0x) -> var0x.m_6761_(2))).executes((var0x) -> {
         CommandSourceStack var1 = (CommandSourceStack)var0x.getSource();
         Dim var2 = (Dim)DIMS.get(var1.m_81372_().m_46472_());
         int var3 = 0;
         if (var2 != null) {
            Iterator var4 = var2.recs.values().iterator();

            while(var4.hasNext()) {
               if (!((Rec)var4.next()).loaded) {
                  var4.remove();
                  ++var3;
               }
            }

            var2.dirty = true;

            for(Client var5 : CLIENTS.values()) {
               var5.needFull = true;
            }
         }

         var1.m_288197_(() -> Component.m_237113_("Distant Tweaks: forgot " + var3 + " remembered aircraft in this dimension. They come back when their area is visited again."), true);
         return var3;
      })));
   }

   private static Dim load(MinecraftServer var0, ServerLevel var1) {
      Path var2 = DimensionType.m_196975_(var1.m_46472_(), var0.m_129843_(LevelResource.f_78182_)).resolve("data");
      Dim var3 = new Dim(var1.m_46472_().m_135782_().toString(), var2.resolve("distantaircraft.dat"));
      if (Config.rememberParked && Files.isRegularFile(var3.file, new LinkOption[0])) {
         try {
            DataInputStream var4 = new DataInputStream(new BufferedInputStream(new GZIPInputStream(Files.newInputStream(var3.file))));

            try {
               if (var4.readInt() != 1145127729) {
                  throw new IOException("Not a Distant Tweaks file");
               }

               int var5 = var4.readInt();
               int var6 = 0;

               while(true) {
                  if (var6 < var5 && var6 < 100000) {
                     Rec var7 = new Rec(new UUID(var4.readLong(), var4.readLong()));
                     var7.x = var4.readDouble();
                     var7.y = var4.readDouble();
                     var7.z = var4.readDouble();

                     for(int var8 = 0; var8 < 4; ++var8) {
                        var7.q[var8] = var4.readFloat();
                     }

                     int var13 = var4.readInt();
                     if (var13 >= 0 && var13 <= 4194304) {
                        byte[] var9 = new byte[var13];
                        var4.readFully(var9);
                        var7.appearance = Appearance.decode(var9);
                        var3.recs.put(var7.id, var7);
                        ++var6;
                        continue;
                     }

                     throw new IOException("Bad entry size");
                  }

                  DistantAircraft.LOG.info("Remembering {} parked aircraft in {}", var3.recs.size(), var3.name);
                  break;
               }
            } catch (Throwable var11) {
               try {
                  var4.close();
               } catch (Throwable var10) {
                  var11.addSuppressed(var10);
               }

               throw var11;
            }

            var4.close();
         } catch (Exception var12) {
            DistantAircraft.LOG.warn("Could not read {}; parked aircraft will be found again as their areas are visited.", var3.file, var12);
            var3.recs.clear();
         }

         return var3;
      } else {
         return var3;
      }
   }

   private static void save(Dim var0) {
      if (!Config.rememberParked) {
         var0.dirty = false;
      } else {
         try {
            Files.createDirectories(var0.file.getParent());
            Path var1 = var0.file.resolveSibling(String.valueOf(var0.file.getFileName()) + ".tmp");
            ArrayList var2 = new ArrayList();

            for(Rec var4 : var0.recs.values()) {
               if (var4.appearance != null) {
                  var2.add(var4);
               }
            }

            DataOutputStream var10 = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(Files.newOutputStream(var1))));

            try {
               var10.writeInt(1145127729);
               var10.writeInt(var2.size());

               for(Rec var5 : var2) {
                  var10.writeLong(var5.id.getMostSignificantBits());
                  var10.writeLong(var5.id.getLeastSignificantBits());
                  var10.writeDouble(var5.x);
                  var10.writeDouble(var5.y);
                  var10.writeDouble(var5.z);

                  for(int var6 = 0; var6 < 4; ++var6) {
                     var10.writeFloat(var5.q[var6]);
                  }

                  var10.writeInt(var5.appearance.bytes.length);
                  var10.write(var5.appearance.bytes);
               }
            } catch (Throwable var8) {
               try {
                  var10.close();
               } catch (Throwable var7) {
                  var8.addSuppressed(var7);
               }

               throw var8;
            }

            var10.close();
            Files.move(var1, var0.file, StandardCopyOption.REPLACE_EXISTING);
            var0.dirty = false;
         } catch (Exception var9) {
            logOnce("save:" + String.valueOf(var0.file), "Could not save " + String.valueOf(var0.file), var9);
         }

      }
   }

   static final class Rec {
      final UUID id;
      double x;
      double y;
      double z;
      float[] q = new float[]{0.0F, 0.0F, 0.0F, 1.0F};
      float vx;
      float vy;
      float vz;
      Appearance appearance;
      boolean loaded;
      Sampler sampler;
      int parts = -1;
      int missingTicks;
      boolean hasLast;
      double lx;
      double ly;
      double lz;

      Rec(UUID var1) {
         this.id = var1;
      }
   }

   static final class Dim {
      final String name;
      final Path file;
      final Map<UUID, Rec> recs = new HashMap();
      boolean dirty;

      Dim(String var1, Path var2) {
         this.name = var1;
         this.file = var2;
      }
   }

   private static final class Client {
      int range;
      int requestsThisTick;
      boolean needFull = true;
   }
}
