package it.mcmistery;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** 14.5.7.1.20.9.22.5 = N.E.G.A.T.I.V.E. Resta finche' non esci dal mondo. */
public class EntityNegative extends PathfinderMob {
    private static final String[] NUMERI = {"14", "5", "7", "1", "20", "9", "22", "5"};
    private static final String[] FRASI = {
        "You must pay for what you have done.", "You can't undo it.", "Everything turns.",
        "There is no light on your side.", "Count the letters."};

    private int prossimaFrase = 600;

    public EntityNegative(EntityType<? extends EntityNegative> type, Level level) {
        super(type, level);
        setMaxUpStep(1.0F);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
    }

    /** Il nome muta ogni volta, entro i 16 caratteri di un gamertag. */
    private String nome() {
        int inizio = random.nextInt(NUMERI.length);
        int passo = random.nextBoolean() ? 1 : NUMERI.length - 1;
        String s = NUMERI[inizio];
        for (int i = 1; i < NUMERI.length; i++) {
            String n = NUMERI[(inizio + i * passo) % NUMERI.length];
            if (s.length() + n.length() + 1 > 16) break;
            s += "." + n;
        }
        return s;
    }

    private void scrivi(String testo) {
        Util.tell(level(), Component.literal("<" + nome() + "> " + testo));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        Player p = level().getNearestPlayer(getX(), getY(), getZ(), -1.0D, false);
        if (p == null) {
            discard();
            return;
        }
        if (tickCount % 40 == 1) {
            for (Player o : level().players()) {
                if (o instanceof ServerPlayer sp) Net.send(sp, new Net.Crash(3));
            }
        }
        getLookControl().setLookAt(p, 30.0F, 30.0F);
        double d = distanceTo(p);
        if (d > 40) {
            setPos(p.getX() + 6, p.getY() + 1, p.getZ() + 6);
        } else if (tickCount % 15 == 0) {
            // corre: vicino a te o in giro
            double x = d > 10 ? p.getX() : getX() + random.nextInt(21) - 10;
            double z = d > 10 ? p.getZ() : getZ() + random.nextInt(21) - 10;
            getNavigation().moveTo(x, d > 10 ? p.getBoundingBox().minY : getY(), z, Util.v(Util.CORSA));
        }
        uccidi();
        if (tickCount == 40) scrivi(FRASI[0]);
        if (--prossimaFrase <= 0) {
            scrivi(FRASI[random.nextInt(FRASI.length)]);
            prossimaFrase = 500 + random.nextInt(900);
        }
    }

    private void uccidi() {
        List<Mob> vicini = level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(0.5D, 0.2D, 0.5D));
        for (Mob e : vicini) {
            // le altre creature mistery sono risparmiate
            if (e == this || e.getClass().getName().startsWith("it.mcmistery")) continue;
            e.hurt(damageSources().mobAttack(this), 10000.0F);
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
