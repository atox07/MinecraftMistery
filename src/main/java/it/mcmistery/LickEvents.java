package it.mcmistery;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = McMistery.MODID)
public class LickEvents {
    private static final Random rand = new Random();
    private static final int SEGNO = 1200; // un segno circa ogni 20 minuti
    private static final int CROCE = 4;    // 1 segno su 4 e' una croce, gli altri una L
    private static final int APPARE = 6;   // 1 segno su 6 e' seguito dalla sua comparsa

    private static final Map<UUID, Integer> arrivo = new HashMap<UUID, Integer>();

    private static boolean libero(ServerPlayer p) {
        return p.level().dimension() == Level.OVERWORLD && p.isAlive() && !p.getAbilities().instabuild
                && p.getPersistentData().getInt("mcmisteryTunnel") != 2;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        if (p.tickCount % 20 != 0 || !libero(p) || !Impostazioni.attiva(p.server, "lick")) return;
        Integer t = arrivo.get(p.getUUID());
        if (t != null) {
            if (t <= 1) {
                arrivo.remove(p.getUUID());
                appariDietro(p);
            } else {
                arrivo.put(p.getUUID(), t - 1);
            }
            return;
        }
        if (!Impostazioni.caso(rand.nextDouble(), p.server, "lick", SEGNO)) return;
        segno(p, rand.nextInt(CROCE) == 0);
        cartelliVuoti(p);
        if (rand.nextInt(APPARE) == 0 && !Util.present(p.level(), EntityLick.class)) {
            arrivo.put(p.getUUID(), 20 + rand.nextInt(40)); // da 20 a 60 secondi dopo
        }
    }

    /** L o croce di blocchi bianchi sul terreno. */
    static void segno(ServerPlayer p, boolean croce) {
        Level w = p.level();
        if (!Util.griefing(w)) return;
        double ang = rand.nextDouble() * Math.PI * 2;
        int cx = Mth.floor(p.getX() + Math.cos(ang) * (14 + rand.nextInt(16)));
        int cz = Mth.floor(p.getZ() + Math.sin(ang) * (14 + rand.nextInt(16)));
        int rot = rand.nextInt(4);
        for (int i = 0; i < 7; i++) piazza(w, cx, cz, 0, i, rot);
        if (croce) {
            for (int j = -2; j <= 2; j++) if (j != 0) piazza(w, cx, cz, j, 2, rot);
        } else {
            for (int j = 1; j <= 3; j++) piazza(w, cx, cz, j, 0, rot);
        }
    }

    private static void piazza(Level w, int cx, int cz, int u, int v, int rot) {
        int x = cx, z = cz;
        switch (rot) {
            case 0: x += u; z += v; break;
            case 1: x += v; z -= u; break;
            case 2: x -= u; z -= v; break;
            default: x -= v; z += u; break;
        }
        if (!Util.loaded(w, x, z)) return;
        int y = Util.height(w, x, z) - 1;
        BlockPos pos = new BlockPos(x, y, z);
        BlockState b = w.getBlockState(pos);
        if (y > w.getMinBuildHeight() && b.getFluidState().isEmpty() && b.isSolidRender(w, pos)) {
            w.setBlock(pos, Blocks.WHITE_WOOL.defaultBlockState(), 3);
        }
    }

    /** Qualche cartello senza scritte. */
    private static void cartelliVuoti(ServerPlayer p) {
        Level w = p.level();
        if (!Util.griefing(w) || rand.nextBoolean()) return;
        for (int n = 1 + rand.nextInt(3); n > 0; n--) {
            for (int i = 0; i < 20; i++) {
                int x = Mth.floor(p.getX()) + rand.nextInt(25) - 12;
                int z = Mth.floor(p.getZ()) + rand.nextInt(25) - 12;
                if (!Util.loaded(w, x, z)) continue;
                int y = Util.height(w, x, z);
                BlockPos pos = new BlockPos(x, y, z);
                if (w.isEmptyBlock(pos) && w.getBlockState(pos.below()).isSolidRender(w, pos.below())) {
                    w.setBlock(pos, Blocks.OAK_SIGN.defaultBlockState()
                            .setValue(StandingSignBlock.ROTATION, rand.nextInt(16)), 3);
                    break;
                }
            }
        }
    }

    static boolean appariDietro(ServerPlayer p) {
        Level w = p.level();
        double rad = Math.toRadians(p.getYRot());
        for (int dist = 6; dist >= 3; dist--) {
            int x = Mth.floor(p.getX() + Math.sin(rad) * dist);
            int z = Mth.floor(p.getZ() - Math.cos(rad) * dist);
            int base = Mth.floor(p.getBoundingBox().minY);
            for (int y = base + 3; y >= base - 3; y--) {
                if (Util.solidTop(w, x, y - 1, z) && Util.air(w, x, y, z) && Util.air(w, x, y + 1, z)) {
                    EntityLick l = McMistery.LICK.get().create(w);
                    if (l == null) return false;
                    l.setPos(x + 0.5D, y, z + 0.5D);
                    w.addFreshEntity(l);
                    l.setHealth(l.getMaxHealth());
                    return true;
                }
            }
        }
        return false;
    }

    /** Il colpo mortale di Lick non uccide: schermo nero, esci, e al rientro sei lontano e senza nulla. */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !(event.getSource().getEntity() instanceof EntityLick)) return;
        if (p.getHealth() > event.getAmount()) return;
        event.setCanceled(true);
        event.getSource().getEntity().discard();

        Util.svuotaInventario(p);
        p.stopRiding();
        Util.teletrasportaLontano(p, rand);
        p.setHealth(p.getMaxHealth());
        p.getFoodData().eat(20, 1.0F);
        p.invulnerableTime = 200;
        Net.send(p, new Net.Crash(4));
    }
}
