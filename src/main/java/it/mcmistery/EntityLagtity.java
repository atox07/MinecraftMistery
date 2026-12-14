package it.mcmistery;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;

/** Lagtity: il corpo. Il blocco del mondo e il movimento li gestisce LagtityEvents. */
public class EntityLagtity extends Mob {
    public EntityLagtity(EntityType<? extends EntityLagtity> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        // se resta senza un bersaglio (es. evocato a mano) sparisce
        if (!level().isClientSide && !LagtityEvents.guida(this) && tickCount > 20) discard();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.FELL_OUT_OF_WORLD) || source.is(DamageTypes.GENERIC_KILL)) discard();
        return false;
    }

    @Override
    public boolean isPushable() { return false; }

    @Override
    public boolean removeWhenFarAway(double d) { return false; }

    @Override
    public boolean shouldBeSaved() { return false; }
}
