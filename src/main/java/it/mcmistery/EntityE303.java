package it.mcmistery;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StandingSignBlock;

/** Entity 303: "Make a wish". Brucia il letto e a volte spara fulmini. */
public class EntityE303 extends Mob {
    private int tick;
    private boolean fulmini;
    private boolean aggressivo;
    private ServerPlayer bersaglio;

    public EntityE303(EntityType<? extends EntityE303> type, Level level) {
        super(type, level);
        fulmini = random.nextInt(3) == 0; // a volte, non sempre
    }

    /** Dal secondo ritorno in poi: piu' fulmini e un bombardamento di esplosioni. */
    public void setAggressivo() {
        aggressivo = true;
        fulmini = true;
    }

    private void scrivi(String testo) {
        Util.tell(level(), "<Entity303> " + testo);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        if (bersaglio == null || !bersaglio.isAlive()) {
            Player p = level().getNearestPlayer(this, 80.0D);
            if (!(p instanceof ServerPlayer sp)) {
                if (++tick > 200) discard();
                return;
            }
            bersaglio = sp;
        }
        Util.face(this, bersaglio);
        tick++;

        if (aggressivo && tick == 20) scrivi("You came back. Big mistake.");
        if (tick == 40) scrivi("Make a wish");
        if (tick == 100) cartello();
        if (tick == 160) scrivi("303");
        if (tick == 220) cartello();
        if (tick == 280) incendiaLetto();
        if (aggressivo) {
            if (tick > 120 && tick <= 680 && tick % 30 == 0) bombarda();
            if (tick > 200 && tick <= 680 && tick % 4 == 0) fulmine();
        } else if (fulmini && tick > 340 && tick <= 540 && tick % 6 == 0) {
            fulmine();
        }
        if (tick > (aggressivo ? 720 : fulmini ? 560 : 340)) {
            Util.smoke(level(), getX(), getY() + 1.0D, getZ(), 60, 0.3D, 0.8D, 0.3D, 0.02D);
            discard();
        }
    }

    /** Un cartello con la frase, vicino al giocatore. */
    private void cartello() {
        if (!Util.griefing(level())) return;
        for (int i = 0; i < 20; i++) {
            int x = Mth.floor(bersaglio.getX()) + random.nextInt(13) - 6;
            int z = Mth.floor(bersaglio.getZ()) + random.nextInt(13) - 6;
            int py = Mth.floor(bersaglio.getY());
            for (int y = py + 2; y > py - 4; y--) {
                if (Util.air(level(), x, y, z) && Util.solidTop(level(), x, y - 1, z)) {
                    BlockPos pos = new BlockPos(x, y, z);
                    level().setBlock(pos, Blocks.OAK_SIGN.defaultBlockState()
                            .setValue(StandingSignBlock.ROTATION, random.nextInt(16)), 3);
                    if (random.nextBoolean()) Util.setSign(level(), pos, "", "Make a wish", "", "");
                    else Util.setSign(level(), pos, "", "303", "", "");
                    return;
                }
            }
        }
    }

    /** Fa esplodere il letto in cui rinasci e gli da' fuoco. */
    private void incendiaLetto() {
        BlockPos letto = bersaglio.getRespawnPosition();
        if (letto == null || bersaglio.getRespawnDimension() != level().dimension()) return;
        level().getChunk(letto.getX() >> 4, letto.getZ() >> 4);
        level().explode(this, letto.getX() + 0.5D, letto.getY() + 0.5D, letto.getZ() + 0.5D, 4.0F,
                Level.ExplosionInteraction.MOB);
        if (!Util.griefing(level())) return;
        for (int i = 0; i < 30; i++) {
            BlockPos pos = letto.offset(random.nextInt(9) - 4, random.nextInt(5) - 2, random.nextInt(9) - 4);
            if (level().isEmptyBlock(pos) && !level().isEmptyBlock(pos.below())) {
                level().setBlockAndUpdate(pos, Blocks.FIRE.defaultBlockState());
            }
        }
    }

    /** Un'esplosione vicino a te, a distanza diversa ogni volta. */
    private void bombarda() {
        double ang = random.nextDouble() * Math.PI * 2;
        double d = 2 + random.nextInt(7);
        double x = bersaglio.getX() + Math.cos(ang) * d;
        double z = bersaglio.getZ() + Math.sin(ang) * d;
        level().explode(this, x, bersaglio.getY() + random.nextInt(3), z, 3.0F, Level.ExplosionInteraction.MOB);
    }

    private void fulmine() {
        boolean diretto = random.nextInt(3) == 0;
        double x = bersaglio.getX() + (diretto ? 0 : random.nextInt(13) - 6);
        double z = bersaglio.getZ() + (diretto ? 0 : random.nextInt(13) - 6);
        double y = diretto ? bersaglio.getY() : Util.height(level(), (int) Math.floor(x), (int) Math.floor(z));
        // fulmine solo scenico: il danno lo faccio io, cosi' il messaggio di morte e' il mio
        Util.fulmine(level(), x, y, z);
        if (diretto) {
            bersaglio.invulnerableTime = 0;
            bersaglio.hurt(Util.source(level(), "fulmine303"), 6.0F);
            bersaglio.setSecondsOnFire(6);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) { return false; }

    @Override
    public boolean removeWhenFarAway(double d) { return false; }

    @Override
    public boolean shouldBeSaved() { return false; }
}
