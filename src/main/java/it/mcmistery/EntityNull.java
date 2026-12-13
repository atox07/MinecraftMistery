package it.mcmistery;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** NULL: osserva da lontano e sparisce se ti avvicini. */
public class EntityNull extends Mob {
    private int vita;
    private int conto;
    private ServerPlayer bersaglio;

    public EntityNull(EntityType<? extends EntityNull> type, Level level) {
        super(type, level);
    }

    /** Si piazza davanti al giocatore e dopo un secondo fa il finto crash. */
    public void jumpscare(ServerPlayer p) {
        float rad = p.getYRot() * (float) Math.PI / 180.0F;
        setPos(p.getX() - Mth.sin(rad) * 1.3D, p.getBoundingBox().minY, p.getZ() + Mth.cos(rad) * 1.3D);
        bersaglio = p;
        conto = 20;
        Util.face(this, p);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        if (bersaglio != null) {
            Util.face(this, bersaglio);
            if (--conto <= 0) {
                if (bersaglio.isAlive()) NullEvents.crash(bersaglio);
                discard();
            }
            return;
        }
        Player p = level().getNearestPlayer(this, 64.0D);
        if (p != null) Util.face(this, p);
        if (++vita > 1200 || (p != null && p.distanceTo(this) < 3.0F)) svanisci();
    }

    private void svanisci() {
        Util.smoke(level(), getX(), getY() + 1.0D, getZ(), 60, 0.3D, 0.8D, 0.3D, 0.02D);
        Util.snd(this, "entity.enderman.teleport", 1.0F, 0.5F);
        discard();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && bersaglio == null && !isRemoved()) svanisci();
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double d) { return false; }

    /** Non viene salvato nel mondo. */
    @Override
    public boolean shouldBeSaved() { return false; }
}
