package distantaircraft.net;

import distantaircraft.client.ClientHooks;
import distantaircraft.server.Tracker;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class Net {
   public static final String PROTOCOL = "1";
   public static final int MAX_ENTRIES = 4000;
   public static final int MAX_APPEARANCE_BYTES = 900000;
   public static SimpleChannel CHANNEL;

   private Net() {
   }

   public static void init() {
      CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation("distanttweaks", "aircraft"), () -> "1", NetworkRegistry.acceptMissingOr("1"), NetworkRegistry.acceptMissingOr("1"));
      int var0 = 0;
      CHANNEL.registerMessage(var0++, Hello.class, Hello::write, Hello::new, Hello::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
      CHANNEL.registerMessage(var0++, AppearanceRequest.class, AppearanceRequest::write, AppearanceRequest::new, AppearanceRequest::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
      CHANNEL.registerMessage(var0++, StatePacket.class, StatePacket::write, StatePacket::new, StatePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
      CHANNEL.registerMessage(var0++, AppearancePacket.class, AppearancePacket::write, AppearancePacket::new, AppearancePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
   }

   public static void sendTo(ServerPlayer var0, Object var1) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), var1);
   }

   public static final class Hello {
      public final int range;

      public Hello(int var1) {
         this.range = var1;
      }

      Hello(FriendlyByteBuf var1) {
         this.range = var1.m_130242_();
      }

      void write(FriendlyByteBuf var1) {
         var1.m_130130_(this.range);
      }

      void handle(Supplier<NetworkEvent.Context> var1) {
         ServerPlayer var2 = ((NetworkEvent.Context)var1.get()).getSender();
         ((NetworkEvent.Context)var1.get()).enqueueWork(() -> {
            if (var2 != null) {
               Tracker.onHello(var2, this.range);
            }

         });
         ((NetworkEvent.Context)var1.get()).setPacketHandled(true);
      }
   }

   public static final class AppearanceRequest {
      public final UUID vehicle;

      public AppearanceRequest(UUID var1) {
         this.vehicle = var1;
      }

      AppearanceRequest(FriendlyByteBuf var1) {
         this.vehicle = var1.m_130259_();
      }

      void write(FriendlyByteBuf var1) {
         var1.m_130077_(this.vehicle);
      }

      void handle(Supplier<NetworkEvent.Context> var1) {
         ServerPlayer var2 = ((NetworkEvent.Context)var1.get()).getSender();
         ((NetworkEvent.Context)var1.get()).enqueueWork(() -> {
            if (var2 != null) {
               Tracker.onAppearanceRequest(var2, this.vehicle);
            }

         });
         ((NetworkEvent.Context)var1.get()).setPacketHandled(true);
      }
   }

   public static final class StatePacket {
      public final boolean full;
      public final String dimension;
      public final long tick;
      public final int count;
      public final UUID[] ids;
      public final double[] pos;
      public final float[] quat;
      public final float[] vel;
      public final long[] appearance;
      public final boolean[] live;

      public StatePacket(boolean var1, String var2, long var3, int var5, UUID[] var6, double[] var7, float[] var8, float[] var9, long[] var10, boolean[] var11) {
         this.full = var1;
         this.dimension = var2;
         this.tick = var3;
         this.count = var5;
         this.ids = var6;
         this.pos = var7;
         this.quat = var8;
         this.vel = var9;
         this.appearance = var10;
         this.live = var11;
      }

      StatePacket(FriendlyByteBuf var1) {
         this.full = var1.readBoolean();
         this.dimension = var1.m_130136_(256);
         this.tick = var1.readLong();
         int var2 = var1.m_130242_();
         if (var2 >= 0 && var2 <= 4000) {
            this.count = var2;
            this.ids = new UUID[var2];
            this.pos = new double[var2 * 3];
            this.quat = new float[var2 * 4];
            this.vel = new float[var2 * 3];
            this.appearance = new long[var2];
            this.live = new boolean[var2];

            for(int var3 = 0; var3 < var2; ++var3) {
               this.ids[var3] = var1.m_130259_();
               this.pos[var3 * 3] = var1.readDouble();
               this.pos[var3 * 3 + 1] = var1.readDouble();
               this.pos[var3 * 3 + 2] = var1.readDouble();
               this.quat[var3 * 4] = var1.readFloat();
               this.quat[var3 * 4 + 1] = var1.readFloat();
               this.quat[var3 * 4 + 2] = var1.readFloat();
               this.quat[var3 * 4 + 3] = var1.readFloat();
               this.vel[var3 * 3] = var1.readFloat();
               this.vel[var3 * 3 + 1] = var1.readFloat();
               this.vel[var3 * 3 + 2] = var1.readFloat();
               this.appearance[var3] = var1.readLong();
               this.live[var3] = var1.readBoolean();
            }

         } else {
            throw new IllegalArgumentException("Bad entry count " + var2);
         }
      }

      void write(FriendlyByteBuf var1) {
         var1.writeBoolean(this.full);
         var1.m_130072_(this.dimension, 256);
         var1.writeLong(this.tick);
         var1.m_130130_(this.count);

         for(int var2 = 0; var2 < this.count; ++var2) {
            var1.m_130077_(this.ids[var2]);
            var1.writeDouble(this.pos[var2 * 3]);
            var1.writeDouble(this.pos[var2 * 3 + 1]);
            var1.writeDouble(this.pos[var2 * 3 + 2]);
            var1.writeFloat(this.quat[var2 * 4]);
            var1.writeFloat(this.quat[var2 * 4 + 1]);
            var1.writeFloat(this.quat[var2 * 4 + 2]);
            var1.writeFloat(this.quat[var2 * 4 + 3]);
            var1.writeFloat(this.vel[var2 * 3]);
            var1.writeFloat(this.vel[var2 * 3 + 1]);
            var1.writeFloat(this.vel[var2 * 3 + 2]);
            var1.writeLong(this.appearance[var2]);
            var1.writeBoolean(this.live[var2]);
         }

      }

      void handle(Supplier<NetworkEvent.Context> var1) {
         ((NetworkEvent.Context)var1.get()).enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.onState(this)));
         ((NetworkEvent.Context)var1.get()).setPacketHandled(true);
      }
   }

   public static final class AppearancePacket {
      public final UUID vehicle;
      public final long id;
      public final byte[] deflated;

      public AppearancePacket(UUID var1, long var2, byte[] var4) {
         this.vehicle = var1;
         this.id = var2;
         this.deflated = var4;
      }

      AppearancePacket(FriendlyByteBuf var1) {
         this.vehicle = var1.m_130259_();
         this.id = var1.readLong();
         this.deflated = var1.m_130101_(900000);
      }

      void write(FriendlyByteBuf var1) {
         var1.m_130077_(this.vehicle);
         var1.writeLong(this.id);
         var1.m_130087_(this.deflated);
      }

      void handle(Supplier<NetworkEvent.Context> var1) {
         ((NetworkEvent.Context)var1.get()).enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.onAppearance(this)));
         ((NetworkEvent.Context)var1.get()).setPacketHandled(true);
      }
   }
}
