package it.mcmistery;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Compare, sibila per un secondo e mezzo ed elimina il suo bersaglio. */
public class EntityBloodCreeper extends Mob {
    private int miccia = 30;
    private ServerPlayer bersaglio;
    /** true solo per l'apparizione al milione di blocchi (una volta per giocatore). */
    boolean naturale;

    public EntityBloodCreeper(EntityType<? extends EntityBloodCreeper> type, Level level) {
        super(type, level);
    }

    void punta(ServerPlayer p) {
        bersaglio = p;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        if (bersaglio == null) {
            Player p = level().getNearestPlayer(this, 64.0D);
            if (p instanceof ServerPlayer sp) bersaglio = sp;
            return;
        }
        if (!bersaglio.isAlive() || bersaglio.isRemoved()) {
            discard();
            return;
        }
        Util.face(this, bersaglio);
        if (miccia == 30) Util.snd(this, "entity.creeper.primed", 2.0F, 0.5F);
        if (--miccia <= 0) {
            BloodEvents.uccidi(bersaglio, naturale);
            level().explode(this, getX(), getY() + 1.0D, getZ(), 4.0F, Level.ExplosionInteraction.MOB);
            discard();
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) { return false; }

    @Override
    public boolean removeWhenFarAway(double d) { return false; }

    @Override
    public boolean shouldBeSaved() { return false; }
}
