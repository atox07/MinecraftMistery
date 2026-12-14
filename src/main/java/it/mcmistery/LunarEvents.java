package it.mcmistery;

import com.mojang.brigadier.context.CommandContext;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Lunar: rarissimo. Compare in cielo di notte (se e' giorno la fa venire lui, se e' gia' notte
 * aspetta il giorno dopo), la prima volta mette un cartello "You Lose", poi fulmina fino alla morte.
 * Resta in cielo senza fare niente e sparisce la notte successiva.
 */
@Mod.EventBusSubscriber(modid = McMistery.MODID)
public class LunarEvents {
    private static final Random rand = new Random();
    private static final int PROBABILITA = 50000;      // 1 su N al secondo, circa 14 ore
    private static final int PRIMO_FULMINE = 100;      // 5 secondi per guardarlo (e leggere il cartello)
    private static final int INTERVALLO = 8;           // tick tra un fulmine e l'altro

    /** Tick di attacco gia' passati per ogni bersaglio. */
    private static final Map<UUID, Integer> attacco = new HashMap<UUID, Integer>();

    private static boolean notte(ServerLevel w) {
        long t = w.getDayTime() % 24000L;
        return t >= 13000L && t < 23000L;
    }

    // ---------- inizio e fine ----------

    /** Restituisce il messaggio per il comando. */
    private static String chiama(MinecraftServer server) {
        ServerLevel w = server.overworld();
        LunarData d = LunarData.get(server);
        if (LunarData.sole(server).stato != LunarData.ASSENTE) return "C'e' Red Sun: Lunar non puo' arrivare";
        if (d.stato == LunarData.IN_CIELO) return "Lunar e' gia' in cielo";
        if (d.stato == LunarData.IN_ATTESA) return "Lunar sta gia' aspettando il giorno dopo";
        if (notte(w)) {
            d.stato = LunarData.IN_ATTESA;
            d.setDirty();
            return "E' gia' notte: Lunar arrivera' il giorno dopo";
        }
        compari(server);
        return "Lunar sta arrivando";
    }

    private static void compari(MinecraftServer server) {
        ServerLevel w = server.overworld();
        List<ServerPlayer> vivi = new ArrayList<ServerPlayer>();
        for (ServerPlayer p : w.players()) {
            if (p.isAlive() && !p.isSpectator()) vivi.add(p);
        }
        LunarData d = LunarData.get(server);
        if (vivi.isEmpty()) { // nessuno da colpire: riprova piu' tardi
            d.stato = LunarData.IN_ATTESA;
            d.setDirty();
            return;
        }
        long t = w.getDayTime();
        w.setDayTime(t - t % 24000L + 14500L); // luna appena sorta, a est
        d.stato = LunarData.IN_CIELO;
        d.vistoGiorno = false;
        d.bersagli.clear();
        attacco.clear();
        for (ServerPlayer p : vivi) {
            d.bersagli.add(p.getUUID());
            Util.snd(p, "entity.wither.spawn", 1.5F, 0.5F);
        }
        d.setDirty();
        sincronizza(server);
    }

    private static void sparisci(MinecraftServer server) {
        LunarData d = LunarData.get(server);
        d.stato = LunarData.ASSENTE;
        d.bersagli.clear();
        attacco.clear();
        d.setDirty();
        sincronizza(server);
    }

    static Net.Lunar messaggio(MinecraftServer server) {
        return new Net.Lunar(LunarData.get(server).stato == LunarData.IN_CIELO,
                LunarData.sole(server).stato == LunarData.IN_CIELO);
    }

    private static void sincronizza(MinecraftServer server) {
        Net.sendAll(messaggio(server));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) Net.send(p, messaggio(p.server));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        attacco.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 != 0) return;
        ServerLevel w = server.overworld();
        LunarData d = LunarData.get(server);
        if (d.stato == LunarData.ASSENTE) {
            if (!w.players().isEmpty() && Impostazioni.caso(rand.nextDouble(), server, "lunar", PROBABILITA)) chiama(server);
        } else if (d.stato == LunarData.IN_ATTESA) {
            long t = w.getDayTime() % 24000L;
            if (t >= 1000L && t < 12000L) compari(server); // e' arrivato il giorno dopo
        } else {
            if (!notte(w)) {
                if (!d.vistoGiorno) {
                    d.vistoGiorno = true;
                    d.setDirty();
                }
            } else if (d.vistoGiorno) {
                sparisci(server);
                return;
            }
            if (server.getTickCount() % 100 == 0) sincronizza(server);
        }
    }

    // ---------- attacco ----------

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        if (!p.isAlive() || p.isSpectator() || p.level().dimension() != Level.OVERWORLD) return;
        LunarData d = LunarData.get(p.server);
        if (d.stato != LunarData.IN_CIELO || !d.bersagli.contains(p.getUUID())) return;

        int t = attacco.merge(p.getUUID(), 1, Integer::sum);
        if (t == 20 && !Util.persisted(p).getBoolean("lunarCartello") && cartello(p)) {
            Util.persisted(p).putBoolean("lunarCartello", true);
        }
        if (t < PRIMO_FULMINE || (t - PRIMO_FULMINE) % INTERVALLO != 0) return;
        Util.fulmine(p.level(), p.getX(), p.getY(), p.getZ());
        p.invulnerableTime = 0;
        // dopo 10 fulmini il colpo successivo e' mortale comunque
        float danno = t >= PRIMO_FULMINE + 10 * INTERVALLO ? Float.MAX_VALUE : 4.0F;
        p.hurt(Util.source(p.level(), "lunar"), danno);
    }

    /** Morto (per qualsiasi causa): Lunar non lo tocca piu'. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        LunarData d = LunarData.get(p.server);
        // se muore prima che l'attacco sia partito su di lui (es. in un'altra dimensione) resta bersaglio
        if (attacco.remove(p.getUUID()) != null && d.bersagli.remove(p.getUUID())) d.setDirty();
    }

    /** Cartello "You Lose" davanti al giocatore, senza distruggere blocchi. */
    private static boolean cartello(ServerPlayer p) {
        Level w = p.level();
        int[] angoli = {0, 45, -45, 90, -90, 180};
        for (int angolo : angoli) {
            double rad = Math.toRadians(p.getYRot() + angolo);
            for (int dist = 2; dist >= 1; dist--) {
                int x = Mth.floor(p.getX() - Math.sin(rad) * dist);
                int z = Mth.floor(p.getZ() + Math.cos(rad) * dist);
                for (int y = Mth.floor(p.getY()) + 1; y >= Mth.floor(p.getY()) - 3; y--) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (!libero(w, pos) || !Util.solidTop(w, x, y - 1, z)) continue;
                    piazza(p, pos);
                    return true;
                }
            }
        }
        // in aria o sull'acqua: mette una pietra sotto il cartello
        double rad = Math.toRadians(p.getYRot());
        BlockPos pos = BlockPos.containing(p.getX() - Math.sin(rad) * 2, p.getY(), p.getZ() + Math.cos(rad) * 2);
        if (!libero(w, pos) || !w.getBlockState(pos.below()).canBeReplaced()) return false;
        w.setBlock(pos.below(), Blocks.STONE.defaultBlockState(), 3);
        piazza(p, pos);
        return true;
    }

    private static boolean libero(Level w, BlockPos pos) {
        BlockState s = w.getBlockState(pos);
        return s.canBeReplaced() && s.getFluidState().isEmpty();
    }

    private static void piazza(ServerPlayer p, BlockPos pos) {
        Level w = p.level();
        w.setBlock(pos, Blocks.OAK_SIGN.defaultBlockState()
                .setValue(StandingSignBlock.ROTATION, RotationSegment.convertToSegment(p.getYRot() + 180.0F)), 3);
        Util.setSign(w, pos, "", "You Lose");
    }

    // ---------- comando di prova ----------

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("lunar")
                .requires(s -> s.hasPermission(2))
                .executes(c -> rispondi(c, chiama(c.getSource().getServer())))
                .then(Commands.literal("reset").executes(c -> {
                    sparisci(c.getSource().getServer());
                    ServerPlayer p = c.getSource().getPlayer();
                    if (p != null) Util.persisted(p).remove("lunarCartello");
                    return rispondi(c, "Lunar azzerato: il prossimo evento rimette il cartello");
                })));
    }

    private static int rispondi(CommandContext<CommandSourceStack> c, String testo) {
        c.getSource().sendSuccess(() -> Component.literal(testo), false);
        return 1;
    }
}
