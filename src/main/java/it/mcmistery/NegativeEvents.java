package it.mcmistery;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = McMistery.MODID)
public class NegativeEvents {
    private static final int PROBABILITA = 10800; // 1 su N al secondo, circa 3 ore
    private static final int VENDETTA = 480;     // 1 su N al secondo dopo che e' stato ucciso
    private static final Random rand = new Random();
    private static final java.util.Set<UUID> inVendetta = new java.util.HashSet<UUID>();
    private static final Map<UUID, Integer> preludio = new HashMap<UUID, Integer>();

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        Level w = p.level();
        UUID id = p.getUUID();
        if (w.dimension() != Level.OVERWORLD || !p.isAlive() || p.getPersistentData().getInt("mcmisteryTunnel") == 2) {
            preludio.remove(id);
            return;
        }
        Integer t = preludio.get(id);
        if (t == null) {
            // dopo averlo ucciso puo' tornare molto prima (circa 8 minuti), e con rabbia
            boolean vendetta = Util.persisted(p).getBoolean("negVendetta");
            if (p.tickCount % 20 == 0 && Impostazioni.caso(rand.nextDouble(), p.server, "negative", vendetta ? VENDETTA : PROBABILITA)
                    && !Util.present(w, EntityNegative.class)) {
                preludio.put(id, 0);
                if (vendetta) {
                    Util.persisted(p).putBoolean("negVendetta", false);
                    inVendetta.add(id);
                }
            }
            return;
        }
        // portale acuto e distorto per 6 secondi
        if (t % 10 == 0) Util.snd(p, "block.portal.trigger", 0.6F, 2.0F);
        if (t % 7 == 0) Util.snd(p, "block.portal.ambient", 1.0F, 1.8F + rand.nextFloat() * 0.2F);
        if (t == 60) {
            p.sendSystemMessage(Component.literal("<14.5.7.1.20.9.22> You must pay for what you have done."));
        }
        if (t < 120) {
            preludio.put(id, t + 1);
            return;
        }
        preludio.remove(id);
        double rad = Math.toRadians(p.getYRot());
        int x = Mth.floor(p.getX() - Math.sin(rad) * 6);
        int z = Mth.floor(p.getZ() + Math.cos(rad) * 6);
        int base = Mth.floor(p.getBoundingBox().minY);
        double y = base;
        for (int k = base + 3; k >= base - 3; k--) {
            if (Util.solidTop(w, x, k - 1, z) && Util.air(w, x, k, z)) {
                y = k;
                break;
            }
        }
        EntityNegative n = McMistery.NEGATIVE.get().create(w);
        if (n == null) return;
        n.setPos(x + 0.5D, y, z + 0.5D);
        if (inVendetta.remove(id)) n.vendicati();
        w.addFreshEntity(n);
    }
}
