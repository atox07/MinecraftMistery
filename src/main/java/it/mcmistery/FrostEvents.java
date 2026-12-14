package it.mcmistery;

import java.util.Random;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = McMistery.MODID)
public class FrostEvents {
    private static final int PROBABILITA = 3600; // 1 su N al secondo, circa 1 ora
    private static final Random rand = new Random();

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        for (EntityFrostGirl f : Util.all(event.getPlayer().level(), EntityFrostGirl.class)) {
            f.ascolta(event.getRawText());
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        if (p.tickCount % 20 != 0 || p.level().dimension() != Level.OVERWORLD || !p.isAlive()
                || p.getPersistentData().getInt("mcmisteryTunnel") == 2
                || !Impostazioni.caso(rand.nextDouble(), p.server, "frostgirl", PROBABILITA) || Util.present(p.level(), EntityFrostGirl.class)) return;
        double rad = Math.toRadians(p.getYRot());
        int x = Mth.floor(p.getX() - Math.sin(rad) * 6);
        int z = Mth.floor(p.getZ() + Math.cos(rad) * 6);
        int base = Mth.floor(p.getBoundingBox().minY);
        for (int y = base + 3; y >= base - 3; y--) {
            if (Util.solidTop(p.level(), x, y - 1, z) && Util.air(p.level(), x, y, z) && Util.air(p.level(), x, y + 1, z)) {
                entra(p.level(), x + 0.5D, y, z + 0.5D);
                return;
            }
        }
    }

    static void entra(Level w, double x, double y, double z) {
        // mezzanotte, senza cambiare il numero del giorno
        if (w instanceof ServerLevel sl) {
            long t = sl.getDayTime();
            sl.setDayTime(t - t % 24000L + 18000L);
        }
        EntityFrostGirl f = McMistery.FROSTGIRL.get().create(w);
        if (f == null) return;
        f.setPos(x, y, z);
        w.addFreshEntity(f);
        Util.tell(w, "\u00a7eFrostGirl joined the game");
    }
}
