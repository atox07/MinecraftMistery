package it.mcmistery;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Herobrine: lontano, immobile, lascia tracce e svanisce se ti avvicini a meno di 5 blocchi. */
public class EntityHerobrine extends Mob {
    private int vita;
    private int prossimaTraccia = 100;
    /** In 1 apparizione su 4 ti manda dei fulmini, e l'ultimo ti uccide. */
    private final boolean fulmini = random.nextInt(4) == 0;

    public EntityHerobrine(EntityType<? extends EntityHerobrine> type, Level level) {
        super(type, level);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        Player p = level().getNearestPlayer(this, 80.0D);
        if (p != null) Util.face(this, p);
        if (++vita > 1800 || (p != null && p.distanceTo(this) < 5.0F)) {
            svanisci();
            return;
        }
        if (fulmini && p instanceof ServerPlayer sp && !sp.getAbilities().instabuild && vita >= 120) {
            if (vita == 120 || vita == 150 || vita == 170) {
                Util.fulmine(level(), sp.getX() + random.nextInt(13) - 6, sp.getY(), sp.getZ() + random.nextInt(13) - 6);
            }
            if (vita == 190) {
                Util.fulmine(level(), sp.getX(), sp.getY(), sp.getZ());
                sp.invulnerableTime = 0;
                sp.hurt(Util.source(level(), "herobrine"), 1000.0F);
                svanisci();
                return;
            }
        }
        if (--prossimaTraccia <= 0) {
            prossimaTraccia = 200 + random.nextInt(300);
            traccia();
        }
    }

    private void svanisci() {
        Util.smoke(level(), getX(), getY() + 1.0D, getZ(), 60, 0.3D, 0.8D, 0.3D, 0.02D);
        Util.snd(this, "entity.enderman.teleport", 1.0F, 0.5F);
        discard();
    }

    private void traccia() {
        if (!Util.griefing(level())) return;
        int x = Mth.floor(getX()), z = Mth.floor(getZ());
        switch (random.nextInt(3)) {
            case 0: tunnel(x, z); break;
            case 1: piramide(x + random.nextInt(11) - 5, z + random.nextInt(11) - 5); break;
            default: senzaFoglie(x >> 4, z >> 4); break;
        }
    }

    private boolean scavabile(BlockPos pos) {
        BlockState b = level().getBlockState(pos);
        return !b.is(Blocks.BEDROCK) && b.getFluidState().isEmpty();
    }

    /** Pozzo 2x2 e poi un lungo tunnel 2x2. */
    private void tunnel(int x, int z) {
        int cima = Util.height(level(), x, z);
        int y = Math.max(level().getMinBuildHeight() + 8, cima - 3);
        int dx = 0, dz = 0;
        switch (random.nextInt(4)) {
            case 0: dx = 1; break;
            case 1: dx = -1; break;
            case 2: dz = 1; break;
            default: dz = -1; break;
        }
        for (int h = y; h <= cima + 1; h++) scava(x, h, z); // l'entrata
        int lunghezza = 24 + random.nextInt(25);
        for (int i = 1; i <= lunghezza; i++) {
            int tx = x + dx * i, tz = z + dz * i;
            if (!Util.loaded(level(), tx, tz)) return;
            if (Util.liquid(level(), tx, y, tz)) return; // si ferma davanti all'acqua e alla lava
            scava(tx, y, tz);
        }
    }

    private void scava(int x, int y, int z) {
        for (int a = 0; a < 2; a++) {
            for (int b = 0; b < 2; b++) {
                for (int h = 0; h < 2; h++) {
                    BlockPos pos = new BlockPos(x + a, y + h, z + b);
                    if (scavabile(pos)) level().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                }
            }
        }
    }

    /** Piramide di sabbia a gradoni. */
    private void piramide(int x, int z) {
        int base = Util.height(level(), x, z);
        if (Util.liquid(level(), x, base - 1, z)) return;
        int raggio = 3;
        for (int livello = 0; raggio >= 0; livello++, raggio--) {
            for (int a = -raggio; a <= raggio; a++) {
                for (int b = -raggio; b <= raggio; b++) {
                    BlockPos pos = new BlockPos(x + a, base + livello, z + b);
                    if (level().isEmptyBlock(pos)) level().setBlockAndUpdate(pos, Blocks.SAND.defaultBlockState());
                }
            }
        }
    }

    /** In un intero chunk gli alberi restano senza foglie. */
    private void senzaFoglie(int cx, int cz) {
        for (int a = 0; a < 16; a++) {
            for (int b = 0; b < 16; b++) {
                for (int y = 55; y < 140; y++) {
                    BlockPos pos = new BlockPos(cx * 16 + a, y, cz * 16 + b);
                    if (level().getBlockState(pos).is(BlockTags.LEAVES)) {
                        level().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && !source.is(DamageTypes.FELL_OUT_OF_WORLD) && !isRemoved()) svanisci();
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double d) { return false; }

    @Override
    public boolean shouldBeSaved() { return false; }
}
