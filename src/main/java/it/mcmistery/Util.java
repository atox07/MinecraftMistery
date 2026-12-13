package it.mcmistery;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.Direction;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraftforge.registries.ForgeRegistries;

/** Funzioni di appoggio usate un po' ovunque. */
public final class Util {
    private Util() {}

    /** Chiave NBT che sopravvive a morte e rientro (come PERSISTED_NBT_TAG di Forge). */
    public static final String PERSISTED = "PlayerPersisted";

    public static CompoundTag persisted(Player p) {
        CompoundTag all = p.getPersistentData();
        if (!all.contains(PERSISTED, 10)) all.put(PERSISTED, new CompoundTag());
        return all.getCompound(PERSISTED);
    }

    // ---- suoni (per nome, cosi' non dipendo da Holder o SoundEvent) ----

    public static SoundEvent sound(String id) {
        return ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(id));
    }

    public static void snd(Entity e, String id, float vol, float pitch) {
        snd(e.level(), e.getX(), e.getY(), e.getZ(), id, vol, pitch);
    }

    public static void snd(Level l, double x, double y, double z, String id, float vol, float pitch) {
        SoundEvent s = sound(id);
        if (s != null) l.playSound(null, x, y, z, s, SoundSource.HOSTILE, vol, pitch);
    }

    // ---- chat ----

    public static void tell(Level l, String testo) {
        tell(l, Component.literal(testo));
    }

    public static void tell(Level l, Component c) {
        for (Player p : l.players()) p.sendSystemMessage(c);
    }

    // ---- movimento ----

    /** Equivalente di setPositionAndUpdate per un giocatore. */
    public static void tp(ServerPlayer p, double x, double y, double z) {
        p.connection.teleport(x, y, z, p.getYRot(), p.getXRot());
    }

    public static void tp(ServerPlayer p, double x, double y, double z, float yaw, float pitch) {
        p.connection.teleport(x, y, z, yaw, pitch);
    }

    /** Velocita' di un giocatore che corre, in blocchi al secondo. */
    public static final double CORSA = 5.6D;

    /**
     * Moltiplicatore per la navigazione (attributo di movimento 1.0) che da' circa "bps" blocchi
     * al secondo. Nei mob la velocita' conta due volte (Mob.setSpeed la usa anche come
     * avanzamento), quindi i blocchi al secondo crescono col quadrato: bps = 44 * m * m.
     */
    public static double v(double bps) {
        return Math.sqrt(bps / 44.0D);
    }

    public static void face(Mob m, Entity t) {
        float yaw = (float) (Math.atan2(t.getZ() - m.getZ(), t.getX() - m.getX()) * 180.0D / Math.PI) - 90.0F;
        m.setYRot(yaw);
        m.setYHeadRot(yaw);
        m.setYBodyRot(yaw);
    }

    /** Come face(), ma guarda anche in alto o in basso. */
    public static void faceFull(Mob m, Player p) {
        face(m, p);
        double dx = p.getX() - m.getX(), dz = p.getZ() - m.getZ();
        double dy = (p.getY() + p.getEyeHeight()) - (m.getY() + 1.6D);
        m.setXRot((float) -(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * 180.0D / Math.PI));
    }

    // ---- mondo ----

    /** Primo blocco libero sopra il terreno (acqua compresa, foglie escluse). */
    public static int height(Level l, int x, int z) {
        return l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    public static boolean loaded(Level l, int x, int z) {
        return l.hasChunk(x >> 4, z >> 4);
    }

    public static boolean air(Level l, int x, int y, int z) {
        return l.isEmptyBlock(new BlockPos(x, y, z));
    }

    /** Il blocco in (x, y, z) ha la faccia superiore solida (ci si puo' stare sopra). */
    public static boolean solidTop(Level l, int x, int y, int z) {
        BlockPos p = new BlockPos(x, y, z);
        return l.getBlockState(p).isFaceSturdy(l, p, Direction.UP);
    }

    public static BlockState state(Level l, int x, int y, int z) {
        return l.getBlockState(new BlockPos(x, y, z));
    }

    public static boolean liquid(Level l, int x, int y, int z) {
        return !state(l, x, y, z).getFluidState().isEmpty();
    }

    public static boolean griefing(Level l) {
        return l.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
    }

    public static void smoke(Level l, double x, double y, double z, int n, double dx, double dy, double dz, double speed) {
        if (l instanceof ServerLevel sl) {
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, x, y, z, n, dx, dy, dz, speed);
        }
    }

    /** Tutte le entita' di una classe nel mondo (solo lato server). */
    public static <T extends Entity> List<T> all(Level l, Class<T> c) {
        List<T> r = new ArrayList<T>();
        if (l instanceof ServerLevel sl) {
            for (Entity e : sl.getAllEntities()) {
                if (c.isInstance(e)) r.add(c.cast(e));
            }
        }
        return r;
    }

    public static boolean present(Level l, Class<? extends Entity> c) {
        return !all(l, c).isEmpty();
    }

    // ---- danno ----

    public static DamageSource source(Level l, String nome) {
        Registry<DamageType> reg = l.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
        ResourceKey<DamageType> k = ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(McMistery.MODID, nome));
        return new DamageSource(reg.getHolderOrThrow(k));
    }

    /** Uccisione "definitiva": ignora armature, effetti e creativa. */
    public static void uccidi(ServerPlayer p, String tipoDanno) {
        p.invulnerableTime = 0;
        p.hurt(source(p.level(), tipoDanno), Float.MAX_VALUE);
    }

    public static void svuotaInventario(ServerPlayer p) {
        p.getInventory().clearContent();
        p.containerMenu.setCarried(ItemStack.EMPTY);
        p.inventoryMenu.broadcastChanges();
        p.containerMenu.broadcastChanges();
    }

    // ---- cartelli ----

    public static void setSign(Level l, BlockPos pos, String... righe) {
        BlockEntity be = l.getBlockEntity(pos);
        if (be instanceof SignBlockEntity sign) {
            SignText t = new SignText();
            for (int i = 0; i < 4 && i < righe.length; i++) {
                t = t.setMessage(i, Component.literal(righe[i]));
            }
            sign.setText(t, true);
            sign.setChanged();
            BlockState st = l.getBlockState(pos);
            l.sendBlockUpdated(pos, st, st, 3);
        }
    }

    /** Porta il giocatore a 1000-3000 blocchi di distanza, su terraferma se possibile. */
    public static void teletrasportaLontano(ServerPlayer p, java.util.Random rand) {
        Level w = p.level();
        for (int i = 0; i < 10; i++) {
            double ang = rand.nextDouble() * Math.PI * 2;
            int dist = 1000 + rand.nextInt(2000);
            int x = (int) Math.floor(p.getX() + Math.cos(ang) * dist);
            int z = (int) Math.floor(p.getZ() + Math.sin(ang) * dist);
            w.getChunk(x >> 4, z >> 4);
            int y = height(w, x, z);
            boolean terra = y > w.getMinBuildHeight() && !liquid(w, x, y - 1, z);
            if (terra || i == 9) {
                p.fallDistance = 0;
                tp(p, x + 0.5D, Math.max(y, 64) + 0.5D, z + 0.5D);
                break;
            }
        }
    }

    /** Fulmine solo scenico (il danno, se serve, lo fa il codice): niente fuoco e niente danni da solo. */
    public static void fulmine(Level l, double x, double y, double z) {
        net.minecraft.world.entity.LightningBolt b = net.minecraft.world.entity.EntityType.LIGHTNING_BOLT.create(l);
        if (b == null) return;
        b.moveTo(x, y, z);
        b.setVisualOnly(true);
        l.addFreshEntity(b);
    }
}
