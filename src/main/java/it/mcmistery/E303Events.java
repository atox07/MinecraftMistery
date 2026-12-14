package it.mcmistery;

import java.util.Random;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = McMistery.MODID)
public class E303Events {
    private static final int PROBABILITA = 25000; // 1 su N al secondo, circa 7 ore
    private static final Random rand = new Random();

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        if (p.tickCount % 20 != 0 || p.level().dimension() != Level.OVERWORLD || !p.isAlive()
                || p.getPersistentData().getInt("mcmisteryTunnel") == 2
                || !Impostazioni.caso(rand.nextDouble(), p.server, "entity303", PROBABILITA)) return;
        if (Util.present(p.level(), EntityE303.class)) return;
        spawna(p);
    }

    static boolean spawna(ServerPlayer p) {
        Level w = p.level();
        for (int i = 0; i < 25; i++) {
            double rad = Math.toRadians(p.getYRot() + rand.nextInt(121) - 60);
            double dist = 14 + rand.nextInt(13);
            int x = Mth.floor(p.getX() - Math.sin(rad) * dist);
            int z = Mth.floor(p.getZ() + Math.cos(rad) * dist);
            if (!Util.loaded(w, x, z)) continue;
            int y = Util.height(w, x, z);
            if (y <= w.getMinBuildHeight() || Util.liquid(w, x, y - 1, z)) continue;
            EntityE303 e = McMistery.ENTITY303.get().create(w);
            if (e == null) return false;
            e.setPos(x + 0.5D, y, z + 0.5D);
            if (e.hasLineOfSight(p)) {
                // conta le visite: dalla seconda in poi e' molto piu' aggressivo
                int visite = Util.persisted(p).getInt("e303Visite") + 1;
                Util.persisted(p).putInt("e303Visite", visite);
                if (visite >= 2) e.setAggressivo();
                w.addFreshEntity(e);
                return true;
            }
        }
        return false;
    }
}
