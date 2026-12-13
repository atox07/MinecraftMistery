package it.mcmistery;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class EntityFrostGirl extends PathfinderMob {
    private static final String[] FLIRT = {
        "hey you <3", "I was looking for you.", "Do you like the moon? I made it bigger for us.",
        "Are you cold? Come closer.", "You're cute when you're mining.", "Can I stay with you tonight?",
        "Don't look at other mobs like that.", "Hold my hand? Oh right... blocks."};
    private static final String[] RISPOSTE = {
        "Don't worry, you're cute.", "Aww, you're adorable.", "Say that again, I like your voice.",
        "It's okay, I still like you <3", "You're sweet. Really sweet.", "Hehe, whatever you say, cutie."};
    private static final String ADDIO = "Goodbye for now... maybe.";

    private int prossimoFlirt = 60;
    private int shift;
    private int ritardo;
    private String risposta;
    private boolean congela; // dopo aver detto il suo nome
    private int fine = 7200; // dopo 6 minuti se ne va comunque

    public EntityFrostGirl(EntityType<? extends EntityFrostGirl> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
    }

    /** Chiamato quando un giocatore scrive in chat. */
    public void ascolta(String messaggio) {
        if (congela || risposta != null) return;
        String m = messaggio.toLowerCase().replaceAll("[^a-z]", "");
        boolean nome = m.contains("cometichiami") || (m.contains("nam") || m.contains("nme"))
                && (m.contains("you") || m.contains("yo") || m.contains("ur") || m.contains("wh") || m.contains("wat"));
        risposta = nome ? "My name is mraz <3" : RISPOSTE[random.nextInt(RISPOSTE.length)];
        ritardo = 30 + random.nextInt(30);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide || isRemoved()) return;

        if (--fine <= 0) {
            esci();
            return;
        }
        if (risposta != null && --ritardo <= 0) {
            scrivi(risposta);
            if (risposta.startsWith("My name")) {
                congela = true;
                fine = 1200 + random.nextInt(3600); // da 1 a 4 minuti
                setShiftKeyDown(false);
                getNavigation().stop();
            }
            risposta = null;
        }
        Player p = level().getNearestPlayer(this, 96.0D);
        if (congela) {
            vaga();
            if (tickCount % 5 == 0) congelaAttorno();
        } else if (p != null) {
            segui(p);
            if (--prossimoFlirt <= 0 && risposta == null) {
                scrivi(FLIRT[random.nextInt(FLIRT.length)]);
                prossimoFlirt = 300 + random.nextInt(400);
            }
        }
    }

    private void segui(Player p) {
        getLookControl().setLookAt(p, 30.0F, 30.0F);
        double d = distanceTo(p);
        if (p.isSprinting() || d > 8) {
            // corri? smette di shiftare e ti corre addosso
            shift = 0;
            setShiftKeyDown(false);
            if (tickCount % 10 == 0) getNavigation().moveTo(p, Util.v(Util.CORSA));
            if (d > 40) setPos(p.getX() + 2, p.getY(), p.getZ() + 2);
            return;
        }
        if (shift == 0 && random.nextInt(60) == 0) shift = 20 + random.nextInt(50);
        if (shift > 0) shift--;
        setShiftKeyDown((shift > 0 && (shift / 4) % 2 == 0) || p.isShiftKeyDown());
        if (d < 2.0D) getNavigation().stop();
        else if (tickCount % 10 == 0) getNavigation().moveTo(p, Util.v(Util.CORSA));
    }

    private void vaga() {
        if (getNavigation().isDone() && tickCount % 20 == 0) {
            getNavigation().moveTo(getX() + random.nextInt(31) - 15, getY(), getZ() + random.nextInt(31) - 15, Util.v(Util.CORSA));
        }
    }

    /** Acqua in ghiaccio, lava in ossidiana, neve sul terreno. */
    private void congelaAttorno() {
        if (!Util.griefing(level())) return;
        for (int i = 0; i < 20; i++) {
            BlockPos pos = new BlockPos(Mth.floor(getX()) + random.nextInt(13) - 6,
                    Mth.floor(getY()) + random.nextInt(7) - 3, Mth.floor(getZ()) + random.nextInt(13) - 6);
            BlockState b = level().getBlockState(pos);
            if (b.is(Blocks.WATER) && b.getFluidState().isSource()) {
                level().setBlockAndUpdate(pos, Blocks.ICE.defaultBlockState());
            } else if (b.is(Blocks.LAVA) && b.getFluidState().isSource()) {
                level().setBlockAndUpdate(pos, Blocks.OBSIDIAN.defaultBlockState());
            } else if (b.isAir() && Blocks.SNOW.defaultBlockState().canSurvive(level(), pos)) {
                level().setBlockAndUpdate(pos, Blocks.SNOW.defaultBlockState());
            }
        }
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1, getZ(), 15, 1.0D, 1.0D, 1.0D, 0.02D);
        }
    }

    private void esci() {
        scrivi(ADDIO);
        Util.tell(level(), "\u00a7eFrostGirl left the game");
        discard();
    }

    private void scrivi(String s) {
        Util.tell(level(), "<FrostGirl> " + s);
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
