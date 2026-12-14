package it.mcmistery;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** ERROR: si avvicina a colpi di teletrasporto. Se lo vedi, scappa. */
public class EntityError extends Mob {
    private int vita;

    public EntityError(EntityType<? extends EntityError> type, Level level) {
        super(type, level);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        Player p = level().getNearestPlayer(getX(), getY(), getZ(), 80.0D, EntitySelector.NO_CREATIVE_OR_SPECTATOR);
        // dopo 45 secondi, o se sei abbastanza lontano, sei salvo
        if (++vita > 900 || (p == null && vita > 100)) {
            effetto();
            discard();
            return;
        }
        if (p == null) return;
        Util.face(this, p);
        if (distanceTo(p) < 2.5F && p instanceof ServerPlayer sp) {
            ErrorEvents.preso(sp);
            discard();
            return;
        }
        if (vita % (12 - (int) (6 * Impostazioni.extra(level().getServer(), "error"))) == 0) teletrasportaVerso(p);
    }

    /**
     * Salta verso il giocatore: ogni salto copre circa il 40% della distanza che resta, finche' non
     * e' a 1.5 blocchi. Il punto di arrivo si sceglie dal terreno (non da una finestra attorno al
     * giocatore), cosi' funziona anche su colline e in mezzo agli alberi.
     */
    private void teletrasportaVerso(Player p) {
        double distanza = distanceTo(p);
        double nuova = distanza < 6 ? 1.5D : distanza * 0.6D;
        double base = Math.atan2(getZ() - p.getZ(), getX() - p.getX());
        for (int i = 0; i < 16; i++) {
            double ang = base + (random.nextDouble() - 0.5D) * (i < 8 ? 0.8D : 2.4D);
            double raggio = i < 12 ? nuova : nuova + 2 + random.nextInt(4);
            int x = Mth.floor(p.getX() + Math.cos(ang) * raggio);
            int z = Mth.floor(p.getZ() + Math.sin(ang) * raggio);
            level().getChunk(x >> 4, z >> 4);
            int y = Util.height(level(), x, z);
            if (y <= level().getMinBuildHeight() || Math.abs(y - p.getY()) > 20 || Util.liquid(level(), x, y - 1, z)) continue;
            effetto();
            moveTo(x + 0.5D, y, z + 0.5D, getYRot(), getXRot());
            Util.snd(this, "entity.enderman.teleport", 1.5F, 0.5F + random.nextFloat() * 1.5F);
            effetto();
            return;
        }
    }

    private void effetto() {
        if (level() instanceof net.minecraft.server.level.ServerLevel sl) {
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.WITCH, getX(), getY() + 1.0D, getZ(),
                    40, 0.3D, 0.8D, 0.3D, 0.1D);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.FELL_OUT_OF_WORLD) || source.is(DamageTypes.GENERIC_KILL)) discard();
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double d) { return false; }

    @Override
    public boolean shouldBeSaved() { return false; }
}
