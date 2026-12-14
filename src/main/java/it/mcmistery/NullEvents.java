package it.mcmistery;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneWallTorchBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = McMistery.MODID)
public class NullEvents {
    // Probabilita' al secondo: 1 su N (in media)
    private static final int APPARIZIONE = 1200; // circa 20 minuti
    private static final int TRACCIA = 900;      // circa 15 minuti
    private static final int ZONA_NERA = 1500;   // circa 25 minuti
    private static final int TRAPPOLA = 1500;    // circa 25 minuti

    private static final String[][] CARTELLI = {
        {"", "null", "", ""},
        {"", "null", "null", ""},
        {"HELP", "I am trapped", "he keeps me here", "- Herobrine"},
        {"do not look", "he erased me", "", "- Herobrine"},
        {"free me", "", "", "- H"},
    };

    private static final Random rand = new Random();
    /** Giocatori a cui NULL sta scrivendo in chat: tick trascorsi. */
    private static final Map<UUID, Integer> spam = new HashMap<UUID, Integer>();
    // Stato salvato sul giocatore: 1 = al rientro va nel tunnel, 2 = e' nel tunnel
    private static final String STATO = "mcmisteryTunnel";
    private static final Map<UUID, Integer> attesa = new HashMap<UUID, Integer>();

    static void crash(ServerPlayer p) {
        if (p.getPersistentData().getInt(STATO) == 0) p.getPersistentData().putInt(STATO, 1);
        Net.send(p, new Net.Crash(0));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity().getPersistentData().getInt(STATO) != 0) {
            attesa.put(event.getEntity().getUUID(), 20);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        spam.remove(event.getEntity().getUUID());
        attesa.remove(event.getEntity().getUUID());
    }

    private static void spostaDopoLogin(ServerPlayer p) {
        Integer t = attesa.get(p.getUUID());
        if (t == null) return;
        if (t > 0) {
            attesa.put(p.getUUID(), t - 1);
            return;
        }
        attesa.remove(p.getUUID());
        if (p.level().dimension() != Level.OVERWORLD) return;
        CompoundTag dati = p.getPersistentData();
        p.stopRiding();
        p.fallDistance = 0;
        if (dati.getInt(STATO) == 1) {
            dati.putDouble("mcmisteryX", p.getX());
            dati.putDouble("mcmisteryY", p.getBoundingBox().minY);
            dati.putDouble("mcmisteryZ", p.getZ());
            dati.putInt(STATO, 2);
            tunnel(p);
        } else {
            dati.putInt(STATO, 0);
            Util.tp(p, dati.getDouble("mcmisteryX"), dati.getDouble("mcmisteryY") + 0.1D, dati.getDouble("mcmisteryZ"));
        }
    }

    /** Tunnel alto 2 e largo 1 appena sopra la bedrock, col cartello in fondo. */
    private static void tunnel(ServerPlayer p) {
        Level w = p.level();
        int x = Mth.floor(p.getX());
        int z = Mth.floor(p.getZ());
        int y = w.getMinBuildHeight() + 6;
        int lungo = 48;
        for (int dz = -1; dz <= lungo; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 2; dy++) {
                    boolean aria = dx == 0 && dy >= 0 && dy <= 1 && dz >= 0 && dz < lungo;
                    w.setBlock(new BlockPos(x + dx, y + dy, z + dz),
                            aria ? Blocks.AIR.defaultBlockState() : Blocks.STONE.defaultBlockState(), 2);
                }
            }
        }
        // poca luce, per vedere dove si va
        for (int dz = 6; dz < lungo - 4; dz += 12) {
            w.setBlock(new BlockPos(x, y, z + dz), Blocks.REDSTONE_TORCH.defaultBlockState(), 3);
        }
        BlockPos cartello = new BlockPos(x, y + 1, z + lungo - 1);
        w.setBlock(cartello, Blocks.OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, Direction.NORTH), 3);
        Util.setSign(w, cartello, "Hj\u00e4lp, Null \u00e4r", "h\u00e4r.", "Ber\u00e4tta f\u00f6r", "alla om mig");
        Util.tp(p, x + 0.5D, y, z + 0.5D, 0.0F, 0.0F);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        Level w = p.level();
        spostaDopoLogin(p);
        scriviInChat(p);
        if (p.getPersistentData().getInt(STATO) == 2) return; // nel tunnel c'e' solo silenzio
        if (p.tickCount % 20 != 0 || w.dimension() != Level.OVERWORLD || !p.isAlive()) return;

        // Zona senza luce: vicino ai blocchi neri non si vede piu'
        BlockPos sotto = new BlockPos(Mth.floor(p.getX()), Mth.floor(p.getBoundingBox().minY) - 1, Mth.floor(p.getZ()));
        if (w.getBlockState(sotto).is(McMistery.BLOCCO_NULLO.get())) {
            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0, true, false));
        }

        if (!Impostazioni.attiva(p.server, "null")) return;
        if (p.tickCount % 200 == 0) alteraVillaggio(p);
        if (Impostazioni.caso(rand.nextDouble(), p.server, "null", TRAPPOLA)) trappola(p);
        if (Impostazioni.caso(rand.nextDouble(), p.server, "null", APPARIZIONE)) appari(p);
        if (Impostazioni.caso(rand.nextDouble(), p.server, "null", TRACCIA)) traccia(p);
        if (Impostazioni.caso(rand.nextDouble(), p.server, "null", ZONA_NERA)) zonaNera(p);
    }

    private static void appari(ServerPlayer p) {
        Level w = p.level();
        EntityNull n = McMistery.NULL.get().create(w);
        if (n == null) return;
        if (rand.nextInt(10) < 4) { // 4 apparizioni su 10 sono un jumpscare
            n.jumpscare(p);
            w.addFreshEntity(n);
            return;
        }
        for (int i = 0; i < 20; i++) {
            // ai margini della visuale, tra 10 e 48 blocchi
            double rad = Math.toRadians(p.getYRot() + rand.nextInt(121) - 60);
            double dist = 10 + rand.nextInt(39);
            int x = Mth.floor(p.getX() - Math.sin(rad) * dist);
            int z = Mth.floor(p.getZ() + Math.cos(rad) * dist);
            if (!Util.loaded(w, x, z)) continue;
            int y = Util.height(w, x, z);
            if (y <= w.getMinBuildHeight() || Util.liquid(w, x, y - 1, z)) continue;
            n.setPos(x + 0.5D, y, z + 0.5D);
            if (n.hasLineOfSight(p)) {
                w.addFreshEntity(n);
                return;
            }
        }
    }

    private static void traccia(ServerPlayer p) {
        Level w = p.level();
        boolean torcia = rand.nextBoolean();
        for (int i = 0; i < 200; i++) {
            int x = Mth.floor(p.getX()) + rand.nextInt(49) - 24;
            int z = Mth.floor(p.getZ()) + rand.nextInt(49) - 24;
            int y = Mth.floor(p.getY()) + rand.nextInt(9) - 3;
            BlockPos pos = new BlockPos(x, y, z);
            if (!Util.loaded(w, x, z) || p.distanceToSqr(x, y, z) < 64) continue;
            if (torcia) {
                if (!w.getBlockState(pos).is(BlockTags.LOGS)) continue;
                Direction d = Direction.from2DDataValue(rand.nextInt(4));
                BlockPos t = pos.relative(d);
                if (w.isEmptyBlock(t)) {
                    w.setBlock(t, Blocks.REDSTONE_WALL_TORCH.defaultBlockState().setValue(RedstoneWallTorchBlock.FACING, d), 3);
                    return;
                }
            } else if (w.isEmptyBlock(pos) && naturale(w.getBlockState(pos.below()))) {
                w.setBlock(pos, Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, rand.nextInt(16)), 3);
                Util.setSign(w, pos, CARTELLI[rand.nextInt(CARTELLI.length)]);
                return;
            }
        }
    }

    /** Macchia nera nel terreno: sostituisce solo blocchi naturali. */
    private static void zonaNera(ServerPlayer p) {
        double ang = rand.nextDouble() * Math.PI * 2;
        macchia(p.level(), Mth.floor(p.getX() + Math.cos(ang) * 32), Mth.floor(p.getZ() + Math.sin(ang) * 32));
    }

    private static void macchia(Level w, int cx, int cz) {
        // chiazza irregolare di raggio circa 4-6 blocchi (prima era circa 2)
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -7; dz <= 7; dz++) {
                if (dx * dx + dz * dz > 18 + rand.nextInt(20) || !Util.loaded(w, cx + dx, cz + dz)) continue;
                int y = Util.height(w, cx + dx, cz + dz) - 1;
                BlockPos pos = new BlockPos(cx + dx, y, cz + dz);
                if (y > w.getMinBuildHeight() && naturale(w.getBlockState(pos))) {
                    w.setBlock(pos, McMistery.BLOCCO_NULLO.get().defaultBlockState(), 3);
                }
            }
        }
    }

    /** La prima volta che ti avvicini a un villaggio, compaiono macchie nere. */
    private static void alteraVillaggio(ServerPlayer p) {
        if (!(p.level() instanceof ServerLevel w)) return;
        Optional<BlockPos> centro = w.getPoiManager().findClosest(h -> h.is(PoiTypes.MEETING), p.blockPosition(), 64,
                PoiManager.Occupancy.ANY);
        if (centro.isEmpty()) return;
        BlockPos c = centro.get();
        NullData data = NullData.get(w.getServer());
        for (String s : data.villaggi) {
            String[] xz = s.split(",");
            double dx = c.getX() - Integer.parseInt(xz[0]);
            double dz = c.getZ() - Integer.parseInt(xz[1]);
            if (dx * dx + dz * dz < 96 * 96) return;
        }
        for (int i = 0; i < 6; i++) {
            double ang = rand.nextDouble() * Math.PI * 2;
            int r = 6 + rand.nextInt(19);
            macchia(w, c.getX() + (int) (Math.cos(ang) * r), c.getZ() + (int) (Math.sin(ang) * r));
        }
        data.villaggi.add(c.getX() + "," + c.getZ());
        data.setDirty();
    }

    /** Torcia o cartello che compare davanti al giocatore: se lo rompe, parte lo spam. */
    private static void trappola(ServerPlayer p) {
        Level w = p.level();
        double rad = Math.toRadians(p.getYRot());
        int x = Mth.floor(p.getX() - Math.sin(rad) * 3);
        int z = Mth.floor(p.getZ() + Math.cos(rad) * 3);
        int base = Mth.floor(p.getBoundingBox().minY);
        for (int y = base + 2; y >= base - 3; y--) {
            if (!Util.air(w, x, y, z) || !Util.solidTop(w, x, y - 1, z)) continue;
            BlockPos pos = new BlockPos(x, y, z);
            if (rand.nextBoolean()) {
                w.setBlock(pos, Blocks.REDSTONE_TORCH.defaultBlockState(), 3);
            } else {
                int rot = Mth.floor((p.getYRot() + 180.0F) * 16.0F / 360.0F + 0.5D) & 15;
                w.setBlock(pos, Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, rot), 3);
                Util.setSign(w, pos, "", "null", "", "");
            }
            NullData data = NullData.get(p.getServer());
            data.trappole.add(x + "," + y + "," + z);
            data.setDirty();
            return;
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel w) || !(event.getPlayer() instanceof ServerPlayer)) return;
        BlockState s = event.getState();
        if (!s.is(Blocks.REDSTONE_TORCH) && !(s.getBlock() instanceof StandingSignBlock)) return;
        BlockPos pos = event.getPos();
        NullData data = NullData.get(w.getServer());
        if (data.trappole.remove(pos.getX() + "," + pos.getY() + "," + pos.getZ())) {
            data.setDirty();
            UUID id = event.getPlayer().getUUID();
            if (!spam.containsKey(id)) spam.put(id, 0);
        }
    }

    /** Un "null", poi sempre piu' spesso, poi spam e finto crash. */
    private static void scriviInChat(ServerPlayer p) {
        Integer t = spam.get(p.getUUID());
        if (t == null) return;
        int tick = t + 1;
        boolean scrivi = tick == 40 || tick == 100 || tick == 140 || tick == 165 || tick == 180
                || (tick > 190 && tick <= 220 && tick % 3 == 0) || tick > 220;
        if (scrivi) {
            int righe = tick > 220 ? 4 : 1;
            for (int i = 0; i < righe; i++) {
                p.sendSystemMessage(Component.literal("<null> " + (tick > 220 ? "null null null null null" : "null")));
            }
        }
        if (tick >= 280) {
            spam.remove(p.getUUID());
            crash(p);
        } else {
            spam.put(p.getUUID(), tick);
        }
    }

    private static boolean naturale(BlockState b) {
        return b.is(Blocks.GRASS_BLOCK) || b.is(Blocks.DIRT) || b.is(Blocks.STONE)
                || b.is(Blocks.SAND) || b.is(Blocks.RED_SAND);
    }
}
