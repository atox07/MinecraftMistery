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
        if (vita % 25 == 0) teletrasportaVerso(p);
    }

    private void teletrasportaVerso(Player p) {
        double distanza = distanceTo(p);
        double nuova = distanza < 6 ? 1.5D : distanza * 0.65D;
        double base = Math.atan2(getZ() - p.getZ(), getX() - p.getX());
        for (int i = 0; i < 12; i++) {
            double ang = base + (random.nextDouble() - 0.5D) * 1.2D;
            int x = Mth.floor(p.getX() + Math.cos(ang) * nuova);
            int z = Mth.floor(p.getZ() + Math.sin(ang) * nuova);
            int py = Mth.floor(p.getBoundingBox().minY);
            for (int y = py + 4; y >= py - 4; y--) {
                if (Util.solidTop(level(), x, y - 1, z) && Util.air(level(), x, y, z) && Util.air(level(), x, y + 1, z)) {
                    effetto();
                    moveTo(x + 0.5D, y, z + 0.5D, getYRot(), getXRot());
                    Util.snd(this, "entity.enderman.teleport", 1.5F, 0.3F + random.nextFloat() * 1.7F);
                    return;
                }
            }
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
