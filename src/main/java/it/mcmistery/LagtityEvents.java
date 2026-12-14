package it.mcmistery;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Lagtity: ferma il mondo, ti obbliga a guardarlo e si avvicina. */
@Mod.EventBusSubscriber(modid = McMistery.MODID)
public class LagtityEvents {
    private static final int PROBABILITA = 10800; // 1 su N al secondo, circa 3 ore
    private static final double PASSO = 0.05D;    // 1 blocco al secondo
    private static final Random rand = new Random();

    /** Entita' non viventi (frecce, oggetti, TNT...) da tenere ferme. */
    private static class Fermo {
        final Entity e;
        final Vec3 posizione, velocita;

        Fermo(Entity e) {
            this.e = e;
            this.posizione = e.position();
            this.velocita = e.getDeltaMovement();
        }
    }

    private static class Sessione {
        ServerPlayer p;
        ServerLevel w;
        EntityLagtity lag;
        double x, y, z;
        long ora;
        int tick;
        boolean colpito;
        final List<Fermo> fermi = new ArrayList<Fermo>();
    }

    private static Sessione s; // una alla volta: il mondo si ferma per tutti

    static boolean guida(EntityLagtity e) {
        return s != null && s.lag == e;
    }

    static boolean inizia(ServerPlayer p) {
        if (s != null || !p.isAlive() || p.isSpectator()) return false;
        ServerLevel w = p.serverLevel();
        double rad = Math.toRadians(p.getYRot());
        int base = Mth.floor(p.getY());
        for (int dist = 4; dist >= 3; dist--) {
            int x = Mth.floor(p.getX() - Math.sin(rad) * dist);
            int z = Mth.floor(p.getZ() + Math.cos(rad) * dist);
            for (int y = base + 2; y >= base - 2; y--) {
                if (!Util.solidTop(w, x, y - 1, z) || !Util.air(w, x, y, z) || !Util.air(w, x, y + 1, z)) continue;
                EntityLagtity lag = McMistery.LAGTITY.get().create(w);
                if (lag == null) return false;
                lag.setPos(x + 0.5D, y, z + 0.5D);
                Sessione n = new Sessione();
                n.p = p;
                n.w = w;
                n.lag = lag;
                n.x = p.getX();
                n.y = p.getY();
                n.z = p.getZ();
                n.ora = w.getDayTime();
                for (Entity e : w.getAllEntities()) {
                    if (!(e instanceof LivingEntity)) n.fermi.add(new Fermo(e));
                }
                s = n;
                p.stopRiding();
                p.closeContainer();
                w.addFreshEntity(lag);
                Net.send(p, new Net.Crash(13));
                return true;
            }
        }
        return false;
    }

    /** Fa ripartire il mondo. */
    private static void fine() {
        if (s == null) return;
        for (Fermo f : s.fermi) {
            if (!f.e.isRemoved()) f.e.setDeltaMovement(f.velocita);
        }
        if (s.lag != null) s.lag.discard();
        Net.send(s.p, new Net.Crash(15));
        s = null;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || s == null) return;
        ServerPlayer p = s.p;
        if (!p.isAlive() || p.hasDisconnected() || p.level() != s.w
                || (!s.colpito && s.lag.isRemoved()) || ++s.tick > 400) {
            fine();
            return;
        }
        s.w.setDayTime(s.ora);
        for (Fermo f : s.fermi) {
            if (f.e.isRemoved()) continue;
            f.e.setPos(f.posizione.x, f.posizione.y, f.posizione.z);
            f.e.setDeltaMovement(Vec3.ZERO);
            if (f.e instanceof PrimedTnt tnt) tnt.setFuse(tnt.getFuse() + 1);
        }
        p.setDeltaMovement(Vec3.ZERO);
        p.fallDistance = 0;
        if (s.colpito) {
            Util.tp(p, s.x, s.y, s.z);
            return;
        }

        EntityLagtity lag = s.lag;
        double dx = lag.getX() - s.x, dz = lag.getZ() - s.z;
        double dy = lag.getY() + lag.getEyeHeight() - (s.y + p.getEyeHeight());
        float yaw = (float) (Math.atan2(dz, dx) * 180.0D / Math.PI) - 90.0F;
        float pitch = (float) -(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * 180.0D / Math.PI);
        Util.tp(p, s.x, s.y, s.z, yaw, pitch);
        Util.face(lag, p);

        if (s.tick < 20) return; // un secondo fermo a guardarti
        Vec3 verso = new Vec3(s.x, s.y, s.z).subtract(lag.position());
        if (verso.length() < 0.9D) {
            colpisci();
            return;
        }
        double passo = PASSO * (1.0D + Impostazioni.extra(s.w.getServer(), "lagtity"));
        Vec3 nuovo = lag.position().add(verso.normalize().scale(passo));
        lag.setPos(nuovo.x, nuovo.y, nuovo.z);
    }

    /** Meta' vita; se eri gia' a meta' o meno, resti con mezzo cuore. */
    private static void colpisci() {
        float meta = s.p.getMaxHealth() / 2.0F;
        s.p.setHealth(s.p.getHealth() > meta ? meta : 1.0F);
        s.colpito = true;
        s.lag.discard();
        Net.send(s.p, new Net.Crash(14));
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        if (s != null || p.tickCount % 20 != 0 || p.level().dimension() != Level.OVERWORLD || !p.onGround()
                || p.getAbilities().instabuild || p.getPersistentData().getInt("mcmisteryTunnel") == 2
                || !Impostazioni.caso(rand.nextDouble(), p.server, "lagtity", PROBABILITA)) return;
        inizia(p);
    }

    /** Mob e creature restano immobili. */
    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity e = event.getEntity();
        if (s != null && e.level() == s.w && !(e instanceof Player) && !(e instanceof EntityLagtity)) {
            event.setCanceled(true);
        }
    }

    /** Mentre sei bloccato niente altro puo' farti male. */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (s != null && event.getEntity() == s.p) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (s != null && event.getEntity() == s.p) fine();
    }

    @SubscribeEvent
    public static void onStop(ServerStoppingEvent event) {
        fine();
    }
}
