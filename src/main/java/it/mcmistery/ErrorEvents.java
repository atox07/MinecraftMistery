package it.mcmistery;

import java.util.Random;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = McMistery.MODID)
public class ErrorEvents {
    private static final int PRIMA_VOLTA = 7200; // 1 su N al secondo: circa 2 ore
    private static final int DOPO = 900;         // poi circa ogni 15 minuti
    private static final Random rand = new Random();

    static void preso(ServerPlayer p) {
        CompoundTag d = Util.persisted(p);
        if (d.getInt("errorTimer") == 0) {
            d.putInt("errorTimer", 120); // 6 secondi di glitch
            Net.send(p, new Net.Crash(2));
        }
    }

    static void appari(ServerPlayer p) {
        Level w = p.level();
        double rad = Math.toRadians(p.getYRot());
        for (int i = 0; i < 20; i++) {
            int dist = 30 - i;
            int x = Mth.floor(p.getX() - Math.sin(rad) * dist);
            int z = Mth.floor(p.getZ() + Math.cos(rad) * dist);
            if (!Util.loaded(w, x, z)) continue;
            int y = Util.height(w, x, z);
            if (y <= w.getMinBuildHeight() || Math.abs(y - p.getY()) > 12) continue;
            EntityError e = McMistery.ERROR.get().create(w);
            if (e == null) return;
            e.setPos(x + 0.5D, y, z + 0.5D);
            w.addFreshEntity(e);
            Util.persisted(p).putBoolean("errorVisto", true);
            return;
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        if (!p.isAlive()) return;
        CompoundTag d = Util.persisted(p);
        int timer = d.getInt("errorTimer");
        if (timer > 0) {
            d.putInt("errorTimer", timer - 1);
            if (timer == 1) punisci(p);
            return;
        }
        if (p.tickCount % 20 != 0 || p.level().dimension() != Level.OVERWORLD || p.getAbilities().instabuild
                || p.getPersistentData().getInt("mcmisteryTunnel") == 2) return;
        if (rand.nextInt(d.getBoolean("errorVisto") ? DOPO : PRIMA_VOLTA) == 0) appari(p);
    }

    /** Inventario cancellato, teletrasporto lontano e finto errore. */
    private static void punisci(ServerPlayer p) {
        Util.svuotaInventario(p);
        Level w = p.level();
        if (w.dimension() == Level.OVERWORLD) {
            p.stopRiding();
            Util.teletrasportaLontano(p, rand);
        }
        Net.send(p, new Net.Crash(1));
    }
}
