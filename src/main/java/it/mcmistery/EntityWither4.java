package it.mcmistery;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** Wither a 4 teste: come il Wither, con vita doppia e piu' teschi. */
public class EntityWither4 extends WitherBoss {
    public EntityWither4(EntityType<? extends WitherBoss> type, Level level) {
        super(type, level);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (getInvulnerableTicks() > 0 || tickCount % 25 != 0) return;
        LivingEntity t = getTarget();
        if (t == null || !t.isAlive() || !hasLineOfSight(t)) return;

        // una raffica in piu' da una delle due teste esterne, a turno
        double lato = (tickCount / 25) % 2 == 0 ? 1.6D : -1.6D;
        double rad = yBodyRot * Math.PI / 180.0D;
        double x = getX() + Math.cos(rad) * lato;
        double y = getY() + 2.6D;
        double z = getZ() + Math.sin(rad) * lato;
        WitherSkull s = new WitherSkull(level(), this, t.getX() - x, t.getY() + t.getEyeHeight() * 0.5D - y, t.getZ() - z);
        if (random.nextInt(8) == 0) s.setDangerous(true); // teschio blu
        s.setPos(x, y, z);
        Util.snd(this, "entity.wither.shoot", 1.0F, 1.0F);
        level().addFreshEntity(s);
    }

    /** Due stelle del Nether invece di una. */
    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        spawnAtLocation(Items.NETHER_STAR);
    }
}
