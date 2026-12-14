package it.mcmistery;

import com.mojang.brigadier.context.CommandContext;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Red Sun: l'opposto di Lunar. Prende il posto del sole all'alba (se e' notte la fa venire lui,
 * se e' giorno la prima volta aspetta l'alba)
 * e bombarda il bersaglio fino alla morte.
 * Resta in cielo senza fare niente e sparisce all'alba successiva.
 */
@Mod.EventBusSubscriber(modid = McMistery.MODID)
public class RedSunEvents {
    private static final Random rand = new Random();
    private static final int PROBABILITA = 50000; // 1 su N al secondo, circa 14 ore
    private static final int INIZIO = 60;         // 3 secondi per vederlo
    private static final int COLPO_FINALE = 200;  // dopo 7 secondi di bombe muore comunque

    private static final Map<UUID, Integer> attacco = new HashMap<UUID, Integer>();

    private static boolean giorno(ServerLevel w) {
        return w.getDayTime() % 24000L < 12000L;
    }

    private static String chiama(MinecraftServer server) {
        ServerLevel w = server.overworld();
        LunarData d = LunarData.sole(server);
        if (LunarData.get(server).stato != LunarData.ASSENTE) return "C'e' Lunar: Red Sun non puo' arrivare";
        if (d.stato == LunarData.IN_CIELO) return "Red Sun e' gia' in cielo";
        if (d.stato == LunarData.IN_ATTESA) return "Red Sun sta gia' aspettando l'alba";
        // solo la primissima volta aspetta l'alba; poi arriva subito
        if (!d.giaVenuto && giorno(w)) {
            d.stato = LunarData.IN_ATTESA;
            d.vistoGiorno = false;
            d.setDirty();
            return "E' gia' giorno: Red Sun arrivera' alla prossima alba";
        }
        compari(server);
        return "Red Sun sta sorgendo";
    }

    private static void compari(MinecraftServer server) {
        ServerLevel w = server.overworld();
        List<ServerPlayer> vivi = new ArrayList<ServerPlayer>();
        for (ServerPlayer p : w.players()) {
            if (p.isAlive() && !p.isSpectator()) vivi.add(p);
        }
        LunarData d = LunarData.sole(server);
        if (vivi.isEmpty()) {
            d.stato = LunarData.IN_ATTESA;
            d.setDirty();
            return;
        }
        // di notte: salta avanti fino all'alba (mai indietro)
        if (!giorno(w)) {
            long t = w.getDayTime();
            w.setDayTime(t - t % 24000L + 25000L); // sole gia' un po' alto, cosi' si vede tutto
        }
        d.stato = LunarData.IN_CIELO;
        d.vistoGiorno = false;
        d.bersagli.clear();
        attacco.clear();
        for (ServerPlayer p : vivi) {
            d.bersagli.add(p.getUUID());
            Util.snd(p, "entity.ender_dragon.growl", 2.0F, 0.5F);
        }
        if (!d.giaVenuto) {
            d.giaVenuto = true;
            for (ServerPlayer p : vivi) {
                p.sendSystemMessage(Component.literal("THIS IS MY WORLD").withStyle(ChatFormatting.RED));
            }
        }
        d.setDirty();
        Net.sendAll(LunarEvents.messaggio(server));
    }

    private static void sparisci(MinecraftServer server) {
        LunarData d = LunarData.sole(server);
        d.stato = LunarData.ASSENTE;
        d.bersagli.clear();
        attacco.clear();
        d.setDirty();
        Net.sendAll(LunarEvents.messaggio(server));
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 != 0) return;
        ServerLevel w = server.overworld();
        LunarData d = LunarData.sole(server);
        if (d.stato == LunarData.ASSENTE) {
            if (!w.players().isEmpty() && Impostazioni.caso(rand.nextDouble(), server, "redsun", PROBABILITA)) chiama(server);
        } else if (!giorno(w)) {
            if (!d.vistoGiorno) {
                d.vistoGiorno = true;
                d.setDirty();
            }
        } else if (d.vistoGiorno) { // e' sorta una nuova alba
            if (d.stato == LunarData.IN_ATTESA) compari(server);
            else sparisci(server);
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        if (!p.isAlive() || p.isSpectator() || p.level().dimension() != Level.OVERWORLD) return;
        LunarData d = LunarData.sole(p.server);
        if (d.stato != LunarData.IN_CIELO || !d.bersagli.contains(p.getUUID())) return;

        int t = attacco.merge(p.getUUID(), 1, Integer::sum);
        if (t < INIZIO) return;
        // tutto intorno
        if (t % 10 == 0) {
            int x = (int) Math.floor(p.getX()) + rand.nextInt(49) - 24;
            int z = (int) Math.floor(p.getZ()) + rand.nextInt(49) - 24;
            if (Util.loaded(p.level(), x, z)) bomba(p.level(), x + 0.5D, Util.height(p.level(), x, z), z + 0.5D, 8.0F);
        }
        // addosso a te
        if (t % 30 == 0) {
            p.setSecondsOnFire(8);
            bomba(p.level(), p.getX(), p.getY(), p.getZ(), 12.0F);
        }
        if (t >= COLPO_FINALE && p.isAlive()) Util.uccidi(p, "redsun");
    }

    /** Esplosione con fuoco; con mobGriefing spento non tocca il terreno. */
    private static void bomba(Level w, double x, double y, double z, float forza) {
        w.explode(null, x, y, z, forza * (float) Math.sqrt(Impostazioni.forza(w.getServer(), "redsun")), Util.griefing(w), Level.ExplosionInteraction.MOB);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        attacco.remove(event.getEntity().getUUID());
    }

    /** Morto (per qualsiasi causa): Red Sun non lo tocca piu'. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        LunarData d = LunarData.sole(p.server);
        // se muore prima che l'attacco sia partito su di lui (es. in un'altra dimensione) resta bersaglio
        if (attacco.remove(p.getUUID()) != null && d.bersagli.remove(p.getUUID())) d.setDirty();
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("redsun")
                .requires(s -> s.hasPermission(2))
                .executes(c -> rispondi(c, chiama(c.getSource().getServer())))
                .then(Commands.literal("reset").executes(c -> {
                    sparisci(c.getSource().getServer());
                    LunarData.sole(c.getSource().getServer()).giaVenuto = false;
                    return rispondi(c, "Red Sun azzerato: la prossima e' di nuovo la prima volta");
                })));
    }

    private static int rispondi(CommandContext<CommandSourceStack> c, String testo) {
        c.getSource().sendSuccess(() -> Component.literal(testo), false);
        return 1;
    }
}
