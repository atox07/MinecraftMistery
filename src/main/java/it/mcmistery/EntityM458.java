package it.mcmistery;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Fantoccio del regista: fissa il giocatore. Le azioni le decide M458Events. */
public class EntityM458 extends Mob {
    public EntityM458(EntityType<? extends EntityM458> type, Level level) {
        super(type, level);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        Player p = level().getNearestPlayer(this, 64.0D);
        if (p == null) {
            if (tickCount > 200) discard();
            return;
        }
        Util.faceFull(this, p);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) { return false; }

    @Override
    public boolean removeWhenFarAway(double d) { return false; }

    @Override
    public boolean shouldBeSaved() { return false; }
}
