package it.mcmistery;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.phys.Vec3;

public class EntityWhiteEnderman extends Monster {
    private static final int DURATA = 100;      // 5 secondi
    private static final int INTERVALLO = 3;    // un teletrasporto ogni 3 tick...
    private static final int FINE_SALTI = 60;   // ...per i primi 3 secondi (20 salti)
    private static final int ALTEZZA_NUVOLE = 140;
    private static final UUID SCATTO_ID = UUID.fromString("7a1d3c52-9b0e-4f6a-8c21-5e4b9d2f1a77");
    // stesso scatto dell'Enderman vanilla quando insegue
    private static final AttributeModifier SCATTO = new AttributeModifier(SCATTO_ID, "Scatto Enderman Bianco",
            0.15D, AttributeModifier.Operation.ADDITION);

    private ServerPlayer vittima;
    private double ancoraX, ancoraZ; // i salti restano vicini al punto della presa
    private int timer;
    private int cooldown;

    public EntityWhiteEnderman(EntityType<? extends EntityWhiteEnderman> type, Level level) {
        super(type, level);
        setMaxUpStep(1.0F);
    }

    /** Spawn naturale rarissimo: passa solo 1 tentativo su 10, mai nei funghi. */
    public static boolean puoiSpawnare(EntityType<EntityWhiteEnderman> t, ServerLevelAccessor l, MobSpawnType r,
            BlockPos pos, RandomSource rand) {
        boolean end = l.getLevel().dimension() == Level.END;
        // nell'End e' un po' meno raro, ma ne esiste al massimo uno tra tutti gli altri Enderman
        if (end && Util.present(l.getLevel(), EntityWhiteEnderman.class)) return false;
        return Impostazioni.caso(rand.nextDouble(), l.getLevel().getServer(), "enderman_bianco", end ? 4 : 10) && !l.getBiome(pos).is(Biomes.MUSHROOM_FIELDS)
                && Monster.checkMonsterSpawnRules(t, l, r, pos, rand);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new GrabGoal(this));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<Player>(this, Player.class, true));
    }

    /** Invece di colpire, afferra. */
    static class GrabGoal extends MeleeAttackGoal {
        private final EntityWhiteEnderman e;

        GrabGoal(EntityWhiteEnderman e) {
            super(e, 1.0D, false);
            this.e = e;
        }

        @Override
        protected void checkAndPerformAttack(LivingEntity target, double distSqr) {
            if (distSqr < 6.25D) e.afferra(target);
        }
    }

    void afferra(LivingEntity target) {
        if (vittima == null && cooldown == 0 && target instanceof ServerPlayer p
                && p.isAlive() && !p.getAbilities().instabuild) {
            vittima = p;
            timer = 0;
            ancoraX = getX();
            ancoraZ = getZ();
            p.stopRiding();
            p.closeContainer();
            Net.send(p, new Net.Grab(getId(), DURATA));
            playSound(SoundEvents.ENDERMAN_SCREAM, 1.0F, 0.6F);
        }
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public void aiStep() {
        if (!level().isClientSide) {
            AttributeInstance velocita = getAttribute(Attributes.MOVEMENT_SPEED);
            if (velocita != null) {
                velocita.removeModifier(SCATTO_ID);
                if (getTarget() != null && vittima == null) velocita.addTransientModifier(SCATTO);
            }
        }
        super.aiStep();
        if (level().isClientSide) {
            for (int i = 0; i < 2; i++) {
                level().addParticle(ParticleTypes.HAPPY_VILLAGER, getX() + (random.nextDouble() - 0.5D),
                        getY() + random.nextDouble() * getBbHeight(), getZ() + (random.nextDouble() - 0.5D), 0, 0, 0);
            }
            return;
        }
        if (cooldown > 0) cooldown--;
        if (vittima == null) return;

        if (!isAlive() || !vittima.isAlive() || vittima.isRemoved() || vittima.getAbilities().instabuild) {
            lascia();
            return;
        }
        timer++;
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        fallDistance = 0;
        vittima.fallDistance = 0;

        if (timer >= DURATA) {
            lanciaDalCielo();
            return;
        }
        if (timer % INTERVALLO == 0 && timer <= FINE_SALTI) teletrasportoACaso();
        trattieni();
    }

    /**
     * Tiene la vittima davanti a se' e le gira la visuale verso la sua faccia, con un leggero
     * tremolio che aumenta col passare del tempo. La rotazione la decide il server a ogni tick
     * (il client non la tocca), cosi' non ci sono scatti.
     */
    private void trattieni() {
        float rad = getYRot() * (float) Math.PI / 180.0F;
        double x = getX() - Mth.sin(rad) * 0.9D;
        double y = getY() + 0.5D;
        double z = getZ() + Mth.cos(rad) * 0.9D;

        double dx = getX() - x;
        double dz = getZ() - z;
        double dy = (getY() + getEyeHeight()) - (y + vittima.getEyeHeight());
        float yaw = (float) (Math.atan2(dz, dx) * 180.0D / Math.PI) - 90.0F;
        float pitch = (float) -(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * 180.0D / Math.PI);

        float tremolio = 0.6F + 2.4F * timer / DURATA;
        yaw += (random.nextFloat() - 0.5F) * tremolio;
        pitch += (random.nextFloat() - 0.5F) * tremolio;

        vittima.setDeltaMovement(Vec3.ZERO);
        Util.tp(vittima, x, y, z, yaw, pitch);
    }

    /**
     * Salta a caso entro 32 blocchi dal punto della presa (non dal punto attuale, altrimenti
     * si allontana troppo e sparisce dalla vista). Il client riceve subito la sua nuova posizione,
     * prima di quella del giocatore, cosi' lui e' sempre li' davanti a te.
     */
    private void teletrasportoACaso() {
        for (int tentativo = 0; tentativo < 16; tentativo++) {
            int x = Mth.floor(ancoraX) + random.nextInt(65) - 32;
            int z = Mth.floor(ancoraZ) + random.nextInt(65) - 32;
            level().getChunk(x >> 4, z >> 4);
            int y = Util.height(level(), x, z);
            if (y > level().getMinBuildHeight() && y < level().getMaxBuildHeight() - 5) {
                moveTo(x + 0.5D, y, z + 0.5D, getYRot(), getXRot());
                getNavigation().stop();
                if (vittima != null) vittima.connection.send(new ClientboundTeleportEntityPacket(this));
                Util.snd(this, "entity.enderman.teleport", 1.0F, 1.0F);
                return;
            }
        }
    }

    private void lanciaDalCielo() {
        ServerPlayer p = vittima;
        // cerca un punto sulla terraferma, cosi' l'acqua non salva il giocatore
        for (int i = 0; i < 10; i++) {
            teletrasportoACaso();
            if (!Util.liquid(level(), Mth.floor(getX()), Mth.floor(getY()) - 1, Mth.floor(getZ()))) break;
        }
        double y = Math.max(ALTEZZA_NUVOLE, getY() + 70);
        lascia();
        Util.tp(p, getX(), y, getZ());
        p.fallDistance = 0;
        Util.snd(p, "entity.enderman.teleport", 1.0F, 0.5F);
    }

    private void lascia() {
        if (vittima != null) Net.send(vittima, new Net.Grab(getId(), 0));
        vittima = null;
        cooldown = 200;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.DROWN)) return false;
        return super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide) lascia();
        super.die(source);
    }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.ENDERMAN_AMBIENT; }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.ENDERMAN_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.ENDERMAN_DEATH; }
}
