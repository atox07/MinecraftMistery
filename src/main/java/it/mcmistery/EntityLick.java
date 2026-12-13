package it.mcmistery;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Lick: ti insegue finche' non ti uccide. Ha moltissima vita. */
public class EntityLick extends PathfinderMob {
    private int pausaAttacco = 30;

    public EntityLick(EntityType<? extends EntityLick> type, Level level) {
        super(type, level);
        setMaxUpStep(1.0F);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        if (getHealth() < getMaxHealth()) heal(0.05F); // quasi niente lo scalfisce
        Player p = level().getNearestPlayer(getX(), getY(), getZ(), 64.0D, EntitySelector.NO_CREATIVE_OR_SPECTATOR);
        if (p == null) {
            if (tickCount > 400) discard();
            return;
        }
        getLookControl().setLookAt(p, 40.0F, 40.0F);
        double d = distanceTo(p);
        if (d > 40) {
            setPos(p.getX() + (random.nextBoolean() ? 6 : -6), p.getY() + 1, p.getZ() + 6);
        } else if (tickCount % 8 == 0) {
            getNavigation().moveTo(p, Util.v(Util.CORSA)); // circa 5.5 blocchi al secondo
        }
        if (pausaAttacco > 0) pausaAttacco--;
        if (pausaAttacco == 0 && d < 2.3D && hasLineOfSight(p)) {
            swing(InteractionHand.MAIN_HAND);
            // danno variabile: spesso poco, ogni tanto moltissimo
            float danno = random.nextInt(10) < 3 ? 10.0F + random.nextInt(11) : 1.0F + random.nextInt(4);
            p.hurt(damageSources().mobAttack(this), danno);
            pausaAttacco = 15 + random.nextInt(25);
        }
    }

    @Override
    public boolean removeWhenFarAway(double d) { return false; }

    @Override
    public boolean shouldBeSaved() { return false; }
}
