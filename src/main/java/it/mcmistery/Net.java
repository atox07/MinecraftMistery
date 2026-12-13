package it.mcmistery;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Canale di rete e i tre messaggi server -> client. */
public final class Net {
    private Net() {}

    private static final String PROTOCOL = "3";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(McMistery.MODID, "main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    public static void register() {
        CHANNEL.registerMessage(0, Grab.class, Grab::encode, Grab::decode, Grab::handle);
        CHANNEL.registerMessage(1, Crash.class, Crash::encode, Crash::decode, Crash::handle);
        CHANNEL.registerMessage(2, Skin.class, Skin::encode, Skin::decode, Skin::handle);
        CHANNEL.registerMessage(3, Lunar.class, Lunar::encode, Lunar::decode, Lunar::handle);
    }

    public static void send(ServerPlayer p, Object msg) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), msg);
    }

    public static void sendAll(Object msg) {
        CHANNEL.send(PacketDistributor.ALL.noArg(), msg);
    }

    /** Il server dice al client per quanti tick il giocatore resta bloccato (0 = libero). */
    public static class Grab {
        public final int entityId;
        public final int ticks;

        public Grab(int entityId, int ticks) {
            this.entityId = entityId;
            this.ticks = ticks;
        }

        static void encode(Grab m, FriendlyByteBuf b) {
            b.writeInt(m.entityId);
            b.writeInt(m.ticks);
        }

        static Grab decode(FriendlyByteBuf b) {
            return new Grab(b.readInt(), b.readInt());
        }

        static void handle(Grab m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> it.mcmistery.client.ClientHooks.grab(m.entityId, m.ticks)));
            ctx.get().setPacketHandled(true);
        }
    }

    /**
     * 0 = crash di NULL, 1 = crash di ERROR, 2 = glitch infinito, 3 = mondo in negativo,
     * 4 = schermo nero, 5/6 = kick, 7 = scritta, 8/9 = schermo rosso on/off, 10 = glitch breve,
     * 11 = riquadro dell'achievement "Run", 12 = fine del mondo in negativo.
     */
    public static class Crash {
        public final int tipo;

        public Crash(int tipo) {
            this.tipo = tipo;
        }

        static void encode(Crash m, FriendlyByteBuf b) {
            b.writeByte(m.tipo);
        }

        static Crash decode(FriendlyByteBuf b) {
            return new Crash(b.readByte());
        }

        static void handle(Crash m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> it.mcmistery.client.ClientHooks.crash(m.tipo)));
            ctx.get().setPacketHandled(true);
        }
    }

    /** Dice ai client quale giocatore ha la skin distrutta. */
    public static class Skin {
        public final int entityId;
        public final boolean attiva;

        public Skin(int entityId, boolean attiva) {
            this.entityId = entityId;
            this.attiva = attiva;
        }

        static void encode(Skin m, FriendlyByteBuf b) {
            b.writeInt(m.entityId);
            b.writeBoolean(m.attiva);
        }

        static Skin decode(FriendlyByteBuf b) {
            return new Skin(b.readInt(), b.readBoolean());
        }

        static void handle(Skin m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> it.mcmistery.client.ClientHooks.skin(m.entityId, m.attiva)));
            ctx.get().setPacketHandled(true);
        }
    }

    /** Lunar ha preso il posto della luna e/o Red Sun quello del sole. */
    public static class Lunar {
        public final boolean visibile;

        public final boolean sole;

        public Lunar(boolean visibile, boolean sole) {
            this.visibile = visibile;
            this.sole = sole;
        }

        static void encode(Lunar m, FriendlyByteBuf b) {
            b.writeBoolean(m.visibile);
            b.writeBoolean(m.sole);
        }

        static Lunar decode(FriendlyByteBuf b) {
            return new Lunar(b.readBoolean(), b.readBoolean());
        }

        static void handle(Lunar m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> it.mcmistery.client.ClientHooks.cielo(m.visibile, m.sole)));
            ctx.get().setPacketHandled(true);
        }
    }
}
