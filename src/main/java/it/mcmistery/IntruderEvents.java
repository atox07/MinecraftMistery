package it.mcmistery;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Spawn raro: 5 secondi di battito cardiaco, poi compare davanti a te. */
@Mod.EventBusSubscriber(modid = McMistery.MODID)
public class IntruderEvents {
    private static final int MIN_SECONDI = 1800; // ogni 30-40 minuti, a caso
    private static final int MAX_SECONDI = 2400;

    private static final Random rand = new Random();
    private static final Map<UUID, Integer> battito = new HashMap<UUID, Integer>();
    private static final Map<UUID, Integer> attesa = new HashMap<UUID, Integer>();

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        Level w = p.level();
        UUID id = p.getUUID();
        Integer t = battito.get(id);
        if (w.dimension() != Level.OVERWORLD || !p.isAlive() || p.getAbilities().instabuild
                || !Impostazioni.attiva(p.server, "intruder")) {
            battito.remove(id);
            return;
        }
        if (t == null) {
            if (p.tickCount % 20 != 0) return;
            Integer secondi = attesa.get(id);
            if (secondi == null) secondi = pausa(p);
            if (--secondi > 0) {
                attesa.put(id, secondi);
            } else if (!Util.present(w, EntityIntruder.class)) {
                attesa.put(id, pausa(p));
                battito.put(id, 0);
            } else {
                attesa.put(id, 60);
            }
            return;
        }
        // doppio colpo "tu-tum" ogni secondo
        if (t % 20 == 0) Util.snd(p, "block.note_block.basedrum", 2.0F, 0.5F);
        if (t % 20 == 5) Util.snd(p, "block.note_block.basedrum", 1.4F, 0.6F);
        if (t < 100) {
            battito.put(id, t + 1);
            return;
        }
        battito.remove(id);
        appari(p);
    }

    private static int pausa(ServerPlayer p) {
        int base = MIN_SECONDI + rand.nextInt(MAX_SECONDI - MIN_SECONDI + 1);
        return (int) (base / Impostazioni.frequenza(p.server, "intruder"));
    }

    private static void appari(ServerPlayer p) {
        Level w = p.level();
        double rad = Math.toRadians(p.getYRot());
        for (int dist = 6; dist >= 2; dist--) {
            int x = Mth.floor(p.getX() - Math.sin(rad) * dist);
            int z = Mth.floor(p.getZ() + Math.cos(rad) * dist);
            int base = Mth.floor(p.getBoundingBox().minY);
            for (int y = base + 2; y >= base - 3; y--) {
                if (Util.solidTop(w, x, y - 1, z) && Util.air(w, x, y, z) && Util.air(w, x, y + 1, z)) {
                    entra(w, x + 0.5D, y, z + 0.5D, rand.nextInt(6) == 0); // 1 volta su 6 e' gigante
                    return;
                }
            }
        }
    }

    static void entra(Level w, double x, double y, double z, boolean gigante) {
        EntityIntruder e = McMistery.INTRUDER.get().create(w);
        if (e == null) return;
        e.configura(gigante);
        e.setPos(x, y, z);
        w.addFreshEntity(e);
        Util.tell(w, "\u00a7eTheIntruder joined the game");
    }
}
