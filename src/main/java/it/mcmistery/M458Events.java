package it.mcmistery;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Stati salvati sul giocatore ("m458"):
 * 0 = niente, 1 = dopo il primo kick, 2 = dopo il secondo kick,
 * 3 = ucciso nella scena B (al respawn parte la C), 4 = finito per sempre.
 */
@Mod.EventBusSubscriber(modid = McMistery.MODID)
public class M458Events {
    private static final Random rand = new Random();
    private static final int PROBABILITA = 50000; // 1 su N al secondo, circa 14 ore
    private static final int ATTESA = 3600;       // 3 minuti prima che si arrabbi

    private static final String[] RIGHE = {
        "ETERNAL DAMNATION WILL COME UPON YOU!",
        "I AM ALL POWERFUL!",
        "FEAR ME 303! YOU AND YOUR HUMAN FRIENDS SHALL PERISH!",
        "YOU CANNOT COME ANY CLOSER!",
        "YOU WILL DIE!",
        "YOU AND ALL YOUR FRIENDS WILL DIE!!!!"};

    private static class Scena {
        final int tipo; // 1 = A, 2 = B, 3 = C
        int t;
        EntityM458 e;
        final List<BlockPos> modificati = new ArrayList<BlockPos>(); // blocchi finti da rimettere a posto

        Scena(int tipo) {
            this.tipo = tipo;
        }
    }

    private static final Map<UUID, Scena> scene = new HashMap<UUID, Scena>();

    /** Inizio di tutto: il primo kick. */
    static void inizia(ServerPlayer p) {
        Util.persisted(p).putInt("m458", 1);
        Net.send(p, new Net.Crash(5));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Scena s = scene.remove(event.getEntity().getUUID());
        if (s == null) return;
        if (s.e != null) s.e.discard();
        if (event.getEntity() instanceof ServerPlayer p) ripristina(p, s);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        if (!p.isAlive() || p.level().dimension() != Level.OVERWORLD) return;
        CompoundTag d = Util.persisted(p);
        int stato = d.getInt("m458");
        Scena s = scene.get(p.getUUID());

        if (s == null) {
            if (stato == 0) {
                if (p.tickCount % 20 == 0 && Impostazioni.caso(rand.nextDouble(), p.server, "entity_m458", PROBABILITA)
                        && p.getPersistentData().getInt("mcmisteryTunnel") != 2) inizia(p);
            } else if (stato >= 1 && stato <= 3 && p.tickCount > 60) {
                scene.put(p.getUUID(), new Scena(stato));
            }
            return;
        }
        s.t++;
        if (s.tipo == 1) scenaA(p, s);
        else if (s.tipo == 2) scenaB(p, s);
        else scenaC(p, s);
    }

    // ---------- utilita' ----------

    private static void chat(ServerPlayer p, String testo) {
        p.sendSystemMessage(Component.literal("<GREENCUBE> " + testo));
    }

    /** Compare a un blocco davanti a te con un suono da jumpscare. */
    private static void davanti(ServerPlayer p, Scena s, double distanza) {
        Level w = p.level();
        if (s.e == null || s.e.isRemoved()) {
            s.e = McMistery.ENTITY_M458.get().create(w);
            if (s.e == null) return;
            w.addFreshEntity(s.e);
        }
        double rad = Math.toRadians(p.getYRot());
        s.e.moveTo(p.getX() - Math.sin(rad) * distanza, p.getBoundingBox().minY, p.getZ() + Math.cos(rad) * distanza,
                s.e.getYRot(), s.e.getXRot());
        Util.snd(p, "entity.ghast.scream", 2.0F, 0.5F);
        Util.snd(p, "entity.enderman.scream", 2.0F, 0.4F);
        Util.snd(p, "entity.generic.explode", 1.5F, 0.5F);
    }

    /** Finge di costruire: piazza blocchi rossi vicino a lui, che poi vengono rimessi com'erano. */
    private static void costruisci(ServerPlayer p, Scena s) {
        Level w = p.level();
        if (s.e == null || s.e.isRemoved() || s.modificati.size() >= 90 || !Util.griefing(w)) return;
        int x = Mth.floor(s.e.getX()) + rand.nextInt(9) - 4;
        int z = Mth.floor(s.e.getZ()) + rand.nextInt(9) - 4;
        if (!Util.loaded(w, x, z)) return;
        int y = Util.height(w, x, z);
        BlockPos pos = new BlockPos(x, y, z);
        if (!w.isEmptyBlock(pos)) return;
        s.modificati.add(pos);
        w.setBlock(pos, rand.nextInt(3) == 0 ? Blocks.REDSTONE_BLOCK.defaultBlockState()
                : Blocks.RED_WOOL.defaultBlockState(), 3);
        s.e.swing(InteractionHand.MAIN_HAND);
        Util.snd(s.e, "block.stone.break", 1.0F, 0.8F);
    }

    private static void ripristina(ServerPlayer p, Scena s) {
        for (int i = s.modificati.size() - 1; i >= 0; i--) {
            p.level().setBlock(s.modificati.get(i), Blocks.AIR.defaultBlockState(), 3);
        }
        s.modificati.clear();
    }

    private static void via(Scena s) {
        if (s.e != null) {
            s.e.discard();
            s.e = null;
        }
    }

    private static void esplodi(ServerPlayer p, double raggio, float forza) {
        Level w = p.level();
        double x = p.getX() + (rand.nextDouble() - 0.5D) * 2 * raggio;
        double z = p.getZ() + (rand.nextDouble() - 0.5D) * 2 * raggio;
        w.explode(null, x, p.getY() + rand.nextInt(3), z,
                forza * (float) Math.sqrt(Impostazioni.forza(p.server, "entity_m458")), Level.ExplosionInteraction.MOB);
    }

    private static void fireball(ServerPlayer p, Scena s) {
        if (s.e == null) return;
        double dx = p.getX() - s.e.getX(), dy = p.getY() + 1 - (s.e.getY() + 1.5D), dz = p.getZ() - s.e.getZ();
        LargeFireball f = new LargeFireball(p.level(), s.e, dx, dy, dz, 1);
        f.setPos(s.e.getX() + dx * 0.1D, s.e.getY() + 1.5D, s.e.getZ() + dz * 0.1D);
        p.level().addFreshEntity(f);
        Util.snd(s.e, "entity.ghast.shoot", 2.0F, 0.6F);
    }

    // ---------- scene ----------

    /** A: dopo il primo kick. Compare, scrive, poi secondo kick. */
    private static void scenaA(ServerPlayer p, Scena s) {
        if (s.t == 500) davanti(p, s, 1.2D);
        if (s.t == 640) chat(p, "I am here to restore order. I am the one who will stop this.");
        if (s.t == 800) {
            via(s);
            Util.persisted(p).putInt("m458", 2);
            scene.remove(p.getUUID());
            Net.send(p, new Net.Crash(6));
        }
    }

    /**
     * B: dopo il secondo kick. Prima finge di costruire con lo schermo rosso e glitch,
     * poi si arrabbia: frasi, apparizioni, fireball ed esplosioni, e ti uccide.
     */
    private static void scenaB(ServerPlayer p, Scena s) {
        int t = s.t;
        if (t < ATTESA) {
            if (t == 60) {
                davanti(p, s, 6.0D);
                Net.send(p, new Net.Crash(8)); // schermo rosso
            }
            if (t == 150) chat(p, "This game must end.");
            if (t == 400) chat(p, "Remember 303 is over, this is a new era.");
            if (t >= 90 && t <= 1400 && t % 8 == 0) costruisci(p, s);
            if (t == 1100) Net.send(p, new Net.Crash(10)); // glitch
            if (t == 1500) {
                ripristina(p, s);
                Net.send(p, new Net.Crash(9)); // fine del rosso
                via(s);
            }
            return;
        }
        t -= ATTESA;
        if (t >= 100 && (t - 100) % 100 == 0 && (t - 100) / 100 < RIGHE.length) chat(p, RIGHE[(t - 100) / 100]);
        if (t == 150 || t == 330 || t == 480 || t == 620 || t == 740) davanti(p, s, 1.0D + rand.nextInt(3));
        if (t >= 200 && t % 60 == 0 && t < 800) fireball(p, s);
        if (t >= 250 && t % 90 == 0 && t < 800) esplodi(p, 6.0D, 3.0F);
        if (t == 820) {
            Util.persisted(p).putInt("m458", 3);
            esplodi(p, 0.5D, 5.0F);
            Util.uccidi(p, "greencube");
            via(s);
            scene.remove(p.getUUID());
        }
    }

    /** C: al respawn. Testo a schermo, sparisce, poi ti uccide per sempre. */
    private static void scenaC(ServerPlayer p, Scena s) {
        int t = s.t;
        if (t == 100) {
            davanti(p, s, 1.0D);
            Net.send(p, new Net.Crash(7));
        }
        if (t == 260) via(s);
        if (t == 400) davanti(p, s, 1.5D);
        if (t > 400 && t % 40 == 0 && t < 560) esplodi(p, 7.0D, 4.0F);
        if (t == 560) {
            Util.persisted(p).putInt("m458", 4); // non tornera' piu'
            esplodi(p, 0.5D, 6.0F);
            Util.uccidi(p, "greencube");
            via(s);
            scene.remove(p.getUUID());
        }
    }
}
