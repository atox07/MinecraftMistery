package it.mcmistery;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

/**
 * Red Steve. Tre modi:
 * 0 = statua nella casetta (sparisce se ti avvicini),
 * 1 = cacciatore: fermo, poi ti attraversa e ti uccide,
 * 2 = inquilino: vive dove vivevi tu, taglia legna e riempie le tue casse.
 */
public class EntityRedSteve extends PathfinderMob {
    private static final EntityDataAccessor<Integer> MODO =
            SynchedEntityData.defineId(EntityRedSteve.class, EntityDataSerializers.INT);

    private int tempo;
    private int casaX, casaY, casaZ;
    private String proprietario = "";
    private final List<ItemStack> zaino = new ArrayList<ItemStack>();
    private BlockPos obiettivo;

    public EntityRedSteve(EntityType<? extends EntityRedSteve> type, Level level) {
        super(type, level);
        setMaxUpStep(1.0F);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(MODO, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
    }

    public int getModo() {
        return entityData.get(MODO);
    }

    public void setModo(int modo) {
        entityData.set(MODO, modo);
        noPhysics = modo == 1;
        setNoGravity(modo == 1);
        if (modo == 2) {
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_AXE));
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(40.0D); // doppia vita
            setHealth(40.0F);
            setPersistenceRequired();
        }
    }

    public void setCasa(int x, int y, int z, String proprietario) {
        casaX = x;
        casaY = y;
        casaZ = z;
        this.proprietario = proprietario;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        tempo++;
        int modo = getModo();
        if (modo == 0) statua();
        else if (modo == 1) cacciatore();
        else inquilino();
    }

    // ---- modo 0 ----
    private void statua() {
        Player p = level().getNearestPlayer(this, 64.0D);
        if (p != null) Util.faceFull(this, p);
        if ((p != null && p.distanceTo(this) < 4.0F) || tempo > 36000) fumo();
    }

    private void fumo() {
        Util.smoke(level(), getX(), getY() + 1.0D, getZ(), 50, 0.3D, 0.8D, 0.3D, 0.02D);
        discard();
    }

    // ---- modo 1 ----
    private void cacciatore() {
        Player p = level().getNearestPlayer(this, 64.0D);
        if (!(p instanceof ServerPlayer sp)) {
            if (tempo > 200) discard();
            return;
        }
        setDeltaMovement(Vec3.ZERO);
        Util.faceFull(this, p);
        if (tempo < 80) return; // prima resta fermo a guardarti
        double dx = p.getX() - getX(), dy = p.getY() - getY(), dz = p.getZ() - getZ();
        double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (d < 0.9D) {
            RedSteveEvents.preso(sp);
            discard();
            return;
        }
        double passo = Util.CORSA / 20.0D * (1.0D + 0.5D * Impostazioni.extra(level().getServer(), "redsteve")); // veloce come un giocatore che corre, passa attraverso tutto
        setPos(getX() + dx / d * passo, getY() + dy / d * passo, getZ() + dz / d * passo);
    }

    // ---- modo 2 ----
    private void inquilino() {
        if (casaX == 0 && casaY == 0 && casaZ == 0) return;
        if (!zaino.isEmpty()) {
            ChestBlockEntity cassa = cassaVicina();
            if (cassa != null) {
                BlockPos c = cassa.getBlockPos();
                if (distanceToSqr(c.getX() + 0.5D, c.getY(), c.getZ() + 0.5D) < 6.0D) {
                    swing(InteractionHand.MAIN_HAND);
                    deposita(cassa);
                } else if (tempo % 20 == 0) {
                    getNavigation().moveTo(c.getX() + 0.5D, c.getY(), c.getZ() + 0.5D, Util.v(Util.CORSA));
                }
            } else {
                zaino.clear(); // nessuna cassa: butta via
            }
            return;
        }
        if (tempo % 40 == 0 && obiettivo == null) cercaLegna();
        if (obiettivo != null) {
            if (distanceToSqr(obiettivo.getX() + 0.5D, obiettivo.getY() + 0.5D, obiettivo.getZ() + 0.5D) < 9.0D) {
                BlockState b = level().getBlockState(obiettivo);
                if (b.is(BlockTags.LOGS)) {
                    swing(InteractionHand.MAIN_HAND);
                    zaino.add(new ItemStack(b.getBlock().asItem()));
                    level().levelEvent(2001, obiettivo, net.minecraft.world.level.block.Block.getId(b));
                    level().removeBlock(obiettivo, false);
                }
                obiettivo = null;
            } else if (tempo % 20 == 0) {
                getNavigation().moveTo(obiettivo.getX() + 0.5D, obiettivo.getY(), obiettivo.getZ() + 0.5D, Util.v(Util.CORSA));
            }
        } else if (getNavigation().isDone() && tempo % 60 == 0) {
            getNavigation().moveTo(casaX + random.nextInt(21) - 10, casaY, casaZ + random.nextInt(21) - 10, Util.v(Util.CORSA));
        }
        if (tempo % 100 == 0) {
            // come un giocatore: ogni tanto guarda in giro
            float yaw = random.nextInt(360);
            setYRot(yaw);
            setYHeadRot(yaw);
        }
    }

    private void cercaLegna() {
        if (!Util.griefing(level())) return;
        int bx = Mth.floor(getX()), by = Mth.floor(getY()), bz = Mth.floor(getZ());
        int migliore = Integer.MAX_VALUE;
        for (int x = -10; x <= 10; x++) {
            for (int y = -3; y <= 8; y++) {
                for (int z = -10; z <= 10; z++) {
                    BlockPos pos = new BlockPos(bx + x, by + y, bz + z);
                    if (level().getBlockState(pos).is(BlockTags.LOGS) && x * x + y * y + z * z < migliore) {
                        migliore = x * x + y * y + z * z;
                        obiettivo = pos;
                    }
                }
            }
        }
    }

    private ChestBlockEntity cassaVicina() {
        ChestBlockEntity migliore = null;
        double dist = 24 * 24;
        for (int cx = (casaX - 24) >> 4; cx <= (casaX + 24) >> 4; cx++) {
            for (int cz = (casaZ - 24) >> 4; cz <= (casaZ + 24) >> 4; cz++) {
                LevelChunk chunk = level().getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                for (BlockEntity t : chunk.getBlockEntities().values()) {
                    if (!(t instanceof ChestBlockEntity)) continue;
                    BlockPos q = t.getBlockPos();
                    double d = (q.getX() - casaX) * (double) (q.getX() - casaX) + (q.getZ() - casaZ) * (double) (q.getZ() - casaZ);
                    if (d < dist) {
                        dist = d;
                        migliore = (ChestBlockEntity) t;
                    }
                }
            }
        }
        return migliore;
    }

    private void deposita(ChestBlockEntity cassa) {
        while (!zaino.isEmpty()) {
            ItemStack s = zaino.remove(0);
            boolean messo = false;
            for (int i = 0; i < cassa.getContainerSize() && !messo; i++) {
                ItemStack presente = cassa.getItem(i);
                if (presente.isEmpty()) {
                    cassa.setItem(i, s);
                    messo = true;
                } else if (ItemStack.isSameItemSameTags(presente, s)
                        && presente.getCount() + s.getCount() <= presente.getMaxStackSize()) {
                    presente.grow(s.getCount());
                    messo = true;
                }
            }
        }
        cassa.setChanged();
    }

    // ---- danno e salvataggio ----
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (getModo() == 2 || source.is(DamageTypes.FELL_OUT_OF_WORLD) || source.is(DamageTypes.GENERIC_KILL)) {
            return super.hurt(source, amount);
        }
        return false; // statua e cacciatore non si possono colpire
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide && getModo() == 2 && proprietario.length() > 0 && level().getServer() != null) {
            NullData d = NullData.get(level().getServer());
            d.liberati.add(proprietario);
            d.setDirty();
        }
    }

    @Override
    public boolean removeWhenFarAway(double d) { return getModo() != 2; }

    /** Solo l'inquilino resta nel mondo. */
    @Override
    public boolean shouldBeSaved() {
        return getModo() == 2 && super.shouldBeSaved();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag nbt) {
        super.addAdditionalSaveData(nbt);
        nbt.putInt("rsModo", getModo());
        nbt.putIntArray("rsCasa", new int[] {casaX, casaY, casaZ});
        nbt.putString("rsProp", proprietario);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag nbt) {
        super.readAdditionalSaveData(nbt);
        setModo(nbt.getInt("rsModo"));
        int[] c = nbt.getIntArray("rsCasa");
        if (c.length == 3) {
            casaX = c[0];
            casaY = c[1];
            casaZ = c[2];
        }
        proprietario = nbt.getString("rsProp");
    }
}
