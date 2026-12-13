package it.mcmistery;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.CommandBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.Vec3;

public class EntityIntruder extends PathfinderMob {
    private static final EntityDataAccessor<Float> SCALA =
            SynchedEntityData.defineId(EntityIntruder.class, EntityDataSerializers.FLOAT);
    private static final String[] FRASI = {
        "I see you.", "I'm hungry.", "This prison won't hold me.", "Why do you keep walking?",
        "I can hear you thinking.", "Your world tastes good."};
    private static final String[] VICINO = {
        "Closer.", "You were here before.", "Don't wake up.", "Let me in.", "It's already too late."};

    private int resto = 160;  // tick che restano nella fase attuale
    private boolean inMovimento;
    private int pausaAssorbimento;
    private int prossimaFrase = 200;
    private int pausaVicino;
    private int vita;
    /** false = armato di spada di diamante, ti insegue e ti colpisce; true = mangia blocchi e cresce. */
    private boolean gigante;
    private int pausaAttacco = 100; // all'inizio non colpisce subito
    private int fuga;
    private int shift;           // tick rimasti di comportamento "shift"
    private boolean shiftRapido; // su e giu' a ripetizione, come fanno i giocatori
    private int distratto;       // tick in cui guarda altrove
    private double guardaX, guardaY, guardaZ;
    private int attesaMorso = 10;

    public EntityIntruder(EntityType<? extends EntityIntruder> type, Level level) {
        super(type, level);
        setMaxUpStep(0.6F);
        setPathfindingMalus(BlockPathTypes.WATER, -1.0F);
    }

    /** Va chiamato subito dopo la creazione. */
    public void configura(boolean gigante) {
        this.gigante = gigante;
        if (!gigante) {
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_SWORD));
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(40.0D);
            setHealth(40.0F);
        }
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SCALA, 1.0F);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
    }

    public float getScala() {
        return entityData.get(SCALA);
    }

    private void setScala(float s) {
        entityData.set(SCALA, Math.max(1.0F, Math.min(4.0F, s)));
    }

    @Override
    public void onSyncedDataUpdated(net.minecraft.network.syncher.EntityDataAccessor<?> key) {
        if (SCALA.equals(key)) refreshDimensions();
        super.onSyncedDataUpdated(key);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return super.getDimensions(pose).scale(getScala());
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions dim) {
        return dim.height * 0.9F;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide || isRemoved()) return;

        if (++vita > 6000) { // dopo 5 minuti se ne va
            esci();
            return;
        }
        if (tickCount % 20 == 0 && rilevato()) {
            glitch();
            return;
        }
        Player p = level().getNearestPlayer(this, 64.0D);
        muovi(p);
        if (p != null) {
            comportati();
            if (distratto > 0) getLookControl().setLookAt(guardaX, guardaY, guardaZ, 40.0F, 40.0F);
            else getLookControl().setLookAt(p, 30.0F, 30.0F);
            if (!inMovimento && distratto == 0) {
                float yaw = (float) (Math.atan2(p.getZ() - getZ(), p.getX() - getX()) * 180.0D / Math.PI) - 90.0F;
                setYRot(yaw);
                setYBodyRot(yaw);
            }
        }
        if (!gigante) colpisci(p);
        if (pausaAssorbimento > 0) pausaAssorbimento--;
        else if (gigante && !inMovimento && --attesaMorso <= 0) {
            assorbi();
            attesaMorso = 4 + random.nextInt(17); // ritmo irregolare
        }

        if (pausaVicino > 0) pausaVicino--;
        if (p != null && pausaVicino == 0 && p.distanceTo(this) < 5.0F) {
            scrivi(VICINO[random.nextInt(VICINO.length)]);
            pausaVicino = 300;
        }
        if (--prossimaFrase <= 0) {
            scrivi(FRASI[random.nextInt(FRASI.length)]);
            prossimaFrase = 600 + random.nextInt(900);
        }
        if (tickCount % 10 == 0) allucinazioni();
    }

    /** Gesti improvvisi: shift, pugni a vuoto, saltelli e occhiate altrove. */
    private void comportati() {
        if (shift == 0 && random.nextInt(120) == 0) {
            shiftRapido = random.nextBoolean();
            shift = shiftRapido ? 12 + random.nextInt(25) : 20 + random.nextInt(60);
        }
        if (shift > 0) shift--;
        setShiftKeyDown(shift > 0 && (!shiftRapido || (shift / 3) % 2 == 0));

        if (random.nextInt(200) == 0) swing(InteractionHand.MAIN_HAND);
        if (onGround() && random.nextInt(300) == 0) getJumpControl().jump();

        if (distratto > 0) distratto--;
        else if (random.nextInt(250) == 0) {
            distratto = 10 + random.nextInt(25);
            guardaX = getX() + random.nextInt(11) - 5;
            guardaY = getY() + random.nextInt(5) - 1;
            guardaZ = getZ() + random.nextInt(11) - 5;
        }
    }

    /** Con la spada: se sei a portata ti colpisce, anche mentre e' fermo. */
    private void colpisci(Player p) {
        if (pausaAttacco > 0) pausaAttacco--;
        if (p == null || pausaAttacco > 0 || p.getAbilities().instabuild || p.distanceTo(this) > 2.6F
                || !hasLineOfSight(p) || level().getDifficulty() == Difficulty.PEACEFUL) return;
        if (random.nextInt(25) != 0) return; // solo ogni tanto, a caso
        swing(InteractionHand.MAIN_HAND);
        if (random.nextInt(10) < 7) { // a volte fa solo il gesto
            p.hurt(damageSources().mobAttack(this), 7.0F); // come una spada di diamante
        }
        // un tocco e si allontana
        pausaAttacco = 100 + random.nextInt(300);
        fuga = 40 + random.nextInt(60);
    }

    /** Circa 80% fermo, 20% in movimento tra 0.5 e 5 blocchi al secondo. */
    private void muovi(Player p) {
        if (fuga > 0 && p != null) {
            fuga--;
            inMovimento = true;
            if (fuga % 10 == 0) {
                double dx = getX() - p.getX(), dz = getZ() - p.getZ();
                double l = Math.max(0.1D, Math.sqrt(dx * dx + dz * dz));
                getNavigation().moveTo(getX() + dx / l * 12, getY(), getZ() + dz / l * 12,
                        Util.v(2.0D + random.nextDouble() * 3.0D));
            }
            return;
        }
        if (--resto <= 0) {
            inMovimento = !inMovimento;
            resto = inMovimento ? 40 + random.nextInt(41) : 160 + random.nextInt(161);
            if (!inMovimento) getNavigation().stop();
        }
        if (inMovimento && resto % 20 == 0) {
            double x = getX() + random.nextInt(17) - 8, y = getY(), z = getZ() + random.nextInt(17) - 8;
            if (p != null && (!gigante || p.distanceTo(this) > 8.0F)) {
                x = p.getX();
                y = p.getBoundingBox().minY;
                z = p.getZ();
            }
            getNavigation().moveTo(x, y, z, Util.v(0.5D + random.nextDouble() * 4.5D));
        }
    }

    /** Mangia un oggetto o un blocco alla volta nel raggio di 5 blocchi, mai sotto i piedi. */
    private void assorbi() {
        List<ItemEntity> oggetti = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(5, 5, 5));
        for (ItemEntity item : oggetti) {
            if (item.isRemoved()) continue;
            swing(InteractionHand.MAIN_HAND);
            setScala(getScala() + valore(item.getItem().getItem()));
            item.discard();
            return;
        }
        if (!Util.griefing(level())) return;
        int cx = Mth.floor(getX());
        int cy = Mth.floor(getBoundingBox().minY + 0.1D);
        int cz = Mth.floor(getZ());
        BlockPos migliorePos = null;
        int migliore = Integer.MAX_VALUE;
        for (int x = -5; x <= 5; x++) {
            for (int y = 0; y <= 5; y++) {
                for (int z = -5; z <= 5; z++) {
                    int d = x * x + y * y + z * z;
                    if (d > 25 || d >= migliore) continue;
                    BlockPos pos = new BlockPos(cx + x, cy + y, cz + z);
                    BlockState b = level().getBlockState(pos);
                    if (b.isAir() || !b.getFluidState().isEmpty() || b.is(Blocks.OBSIDIAN) || b.is(Blocks.BEDROCK)
                            || b.is(Blocks.COMMAND_BLOCK) || b.getDestroySpeed(level(), pos) < 0) continue;
                    migliore = d;
                    migliorePos = pos;
                }
            }
        }
        if (migliorePos == null) return;
        BlockState b = level().getBlockState(migliorePos);
        // si gira verso il blocco e lo colpisce
        guardaX = migliorePos.getX() + 0.5D;
        guardaY = migliorePos.getY() + 0.5D;
        guardaZ = migliorePos.getZ() + 0.5D;
        distratto = 8;
        swing(InteractionHand.MAIN_HAND);
        level().levelEvent(2001, migliorePos, Block.getId(b));
        level().removeBlock(migliorePos, false);
        setScala(getScala() + valore(b.getBlock().asItem()));
    }

    private float valore(Item i) {
        if (i == Items.DIAMOND || i == Items.EMERALD || i == Items.NETHER_STAR
                || i == Items.DIAMOND_BLOCK || i == Items.DIAMOND_ORE || i == Items.DEEPSLATE_DIAMOND_ORE
                || i == Items.EMERALD_BLOCK || i == Items.EMERALD_ORE || i == Items.DEEPSLATE_EMERALD_ORE
                || i == Items.BEACON) return 1.5F;
        if (i == Items.GOLD_INGOT || i == Items.IRON_INGOT || i == Items.GOLD_ORE || i == Items.GOLD_BLOCK
                || i == Items.IRON_BLOCK || i == Items.LAPIS_ORE || i == Items.DEEPSLATE_LAPIS_ORE
                || i == Items.DEEPSLATE_GOLD_ORE) return 0.3F;
        return 0.05F;
    }

    private void allucinazioni() {
        for (Player p : level().players()) {
            if (!(p instanceof ServerPlayer) || p.distanceTo(this) > 20.0F || !p.hasLineOfSight(this)) continue;
            if (p.getItemBySlot(EquipmentSlot.HEAD).is(Items.CARVED_PUMPKIN)) continue;
            Vec3 sguardo = p.getViewVector(1.0F).normalize();
            Vec3 verso = new Vec3(getX() - p.getX(), getBoundingBox().minY + getBbHeight() * 0.7D - p.getY() - p.getEyeHeight(),
                    getZ() - p.getZ()).normalize();
            if (sguardo.dot(verso) < 0.96D) continue;
            p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 140, 0));
            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0));
            if (random.nextInt(6) == 0) {
                Util.snd(p, random.nextBoolean() ? "ambient.cave" : "entity.enderman.stare", 0.7F, 0.5F);
            }
        }
    }

    /** Giocatore in creativa nel mondo, o command block alimentato entro 16 blocchi. */
    private boolean rilevato() {
        for (Player o : level().players()) {
            if (o.getAbilities().instabuild) return true;
        }
        int cx = Mth.floor(getX()) >> 4, cz = Mth.floor(getZ()) >> 4;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                LevelChunk c = level().getChunkSource().getChunkNow(cx + dx, cz + dz);
                if (c == null) continue;
                for (BlockEntity be : c.getBlockEntities().values()) {
                    if (be instanceof CommandBlockEntity
                            && distanceToSqr(be.getBlockPos().getX() + 0.5D, be.getBlockPos().getY() + 0.5D,
                                    be.getBlockPos().getZ() + 0.5D) < 256
                            && level().hasNeighborSignal(be.getBlockPos())) return true;
                }
            }
        }
        return false;
    }

    private void glitch() {
        Util.snd(this, "entity.item.break", 2.0F, 0.1F);
        Util.snd(this, "entity.enderman.teleport", 2.0F, 2.0F);
        annuncia("\u00a7c<TheIntruder> ERR_0x00 :: \u00a7kXXXXXXXX\u00a7r\u00a7c :: OBSERVER_DETECTED");
        esci();
    }

    private void esci() {
        Util.smoke(level(), getX(), getY() + getBbHeight() / 2, getZ(), 60, 0.4D, getBbHeight() / 3, 0.4D, 0.02D);
        annuncia("\u00a7eTheIntruder left the game");
        discard();
    }

    private void scrivi(String testo) {
        annuncia("<TheIntruder> " + testo);
    }

    private void annuncia(String testo) {
        Util.tell(level(), testo);
    }

    /** Solo la Ender Pearl ha effetto: riporta l'altezza normale. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.FELL_OUT_OF_WORLD) || source.is(DamageTypes.GENERIC_KILL)) return super.hurt(source, amount);
        if (!level().isClientSide && source.getDirectEntity() instanceof ThrownEnderpearl) {
            setScala(1.0F);
            pausaAssorbimento = 1200;
            Util.snd(this, "entity.enderman.hurt", 1.5F, 0.5F);
            scrivi("NO.");
        }
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double d) { return false; }

    @Override
    public boolean shouldBeSaved() { return false; }
}
