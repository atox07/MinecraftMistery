package it.mcmistery;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = McMistery.MODID)
public class BloodEvents {
    private static final double LIMITE = 1000000.0D;

    static void uccidi(ServerPlayer p, boolean naturale) {
        CompoundTag d = Util.persisted(p);
        if (naturale) d.putBoolean("sangueUsato", true);
        d.putBoolean("sangueRitorno", true);
        Util.svuotaInventario(p);
        Util.uccidi(p, "sangue");
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        if (p.tickCount % 20 != 0 || p.level().dimension() != Level.OVERWORLD || !p.isAlive()
                || Util.persisted(p).getBoolean("sangueUsato")
                || !Impostazioni.attiva(p.server, "blood_creeper")
                || Math.max(Math.abs(p.getX()), Math.abs(p.getZ()))
                        <= LIMITE / Impostazioni.frequenza(p.server, "blood_creeper")) return;
        Level w = p.level();
        if (Util.present(w, EntityBloodCreeper.class)) return;
        double rad = Math.toRadians(p.getYRot());
        EntityBloodCreeper c = McMistery.BLOOD_CREEPER.get().create(w);
        if (c == null) return;
        c.setPos(p.getX() - Mth.sin((float) rad) * 2.0D, p.getBoundingBox().minY, p.getZ() + Mth.cos((float) rad) * 2.0D);
        c.naturale = true;
        c.punta(p);
        w.addFreshEntity(c);
    }

    /** Dopo la morte si rinasce al centro del mondo. */
    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !Util.persisted(p).getBoolean("sangueRitorno")) return;
        Util.persisted(p).putBoolean("sangueRitorno", false);
        if (p.level().dimension() != Level.OVERWORLD) return;
        p.level().getChunk(0, 0);
        int y = Math.max(Util.height(p.level(), 0, 0), 64);
        Util.tp(p, 0.5D, y + 0.5D, 0.5D);
    }
}
