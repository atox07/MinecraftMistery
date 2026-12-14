package it.mcmistery;

import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Creeper fantasma: immortale, attraversa tutto, ti passa dentro, toglie mezzo cuore e sparisce. */
public class EntityGhostCreeper extends Mob {
    private static final ResourceLocation LAMENTO = new ResourceLocation("entity.ghast.hurt");
    private static final double BLOCCHI_AL_SECONDO = 8.0D; // piu' veloce di un giocatore che corre e salta

    private int vita;

    public EntityGhostCreeper(EntityType<? extends EntityGhostCreeper> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide || isRemoved()) return;
        vita++;
        Player p = level().getNearestPlayer(getX(), getY(), getZ(), 64.0D, EntitySelector.NO_CREATIVE_OR_SPECTATOR);
        if (p == null || vita > 1200) { // nessuno da inseguire, o e' passato un minuto
            if (p != null || vita > 100) discard();
            return;
        }
        setDeltaMovement(Vec3.ZERO);
        Util.faceFull(this, p);
        if (vita % 16 == 1) Util.snd(this, LAMENTO.toString(), 0.6F, 1.7F);
        if (vita < 15) return; // un attimo per vederlo uscire dall'esplosione

        Vec3 verso = p.position().subtract(position());
        double passo = BLOCCHI_AL_SECONDO / 20.0D
                * (1.0D + 0.25D * Impostazioni.extra(level().getServer(), "ghost_creeper"));
        if (verso.length() <= Math.max(0.8D, passo)) {
            p.invulnerableTime = 0;
            p.hurt(new DamageSource(Util.source(level(), "fantasma").typeHolder(), this), 1.0F); // mezzo cuore
            discard();
            return;
        }
        Vec3 nuovo = position().add(verso.normalize().scale(passo));
        setPos(nuovo.x, nuovo.y, nuovo.z);
    }

    /** Qualunque sia il motivo per cui sparisce, il lamento si interrompe. */
    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide) {
            for (Player o : level().players()) {
                if (o instanceof ServerPlayer sp) {
                    sp.connection.send(new ClientboundStopSoundPacket(LAMENTO, SoundSource.HOSTILE));
                }
            }
        }
        super.remove(reason);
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
