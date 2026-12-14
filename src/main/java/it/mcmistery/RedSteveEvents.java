package it.mcmistery;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Stati salvati sul giocatore:
 * rsNether (1 = portale gia' creato), rsCasa (0 = nessuna, 1 = casetta creata, 2 = finita),
 * rsPendente (1 = al prossimo respawn parte la skin distrutta), rsSkin (1 = skin distrutta).
 */
@Mod.EventBusSubscriber(modid = McMistery.MODID)
public class RedSteveEvents {
    private static final Random rand = new Random();
    private static final Direction[] DIREZIONI = {Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH};

    /** Per giocatore: {fase, contatore, tick con la cassa aperta}. */
    private static final Map<UUID, int[]> stati = new HashMap<UUID, int[]>();

    // ---------- 1. secondo portale nel Nether ----------

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getTo() != Level.NETHER || !(event.getEntity() instanceof ServerPlayer p)) return;
        CompoundTag d = Util.persisted(p);
        if (d.getInt("rsNether") == 1 || !Impostazioni.attiva(p.server, "redsteve")) return;
        d.putInt("rsNether", 1);
        portaleGemello(p);
        // la casetta di cobblestone compare sempre, a 20 blocchi, nel Nether
        if (d.getInt("rsCasa") == 0) costruisciCasetta(p, 20, false);
    }

    private static boolean portale(Level w, BlockPos p) {
        return w.getBlockState(p).is(Blocks.NETHER_PORTAL);
    }

    /**
     * La prima volta che entri nel Nether il portale d'arrivo si sdoppia: accanto compare
     * un portale identico (stessa forma e stesso asse), a un blocco di distanza.
     */
    private static void portaleGemello(ServerPlayer p) {
        Level w = p.level();
        BlockPos c = p.blockPosition();
        BlockPos start = null;
        for (BlockPos q : BlockPos.betweenClosed(c.offset(-6, -4, -6), c.offset(6, 4, 6))) {
            if (portale(w, q)) {
                start = q.immutable();
                break;
            }
        }
        if (start == null) return;
        Direction.Axis asse = w.getBlockState(start).getValue(NetherPortalBlock.AXIS);
        Direction lato = asse == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
        Direction fondo = asse == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;

        // dimensioni dell'apertura (rettangolare)
        int sMin = 0, sMax = 0, yMin = 0, yMax = 0;
        while (portale(w, start.relative(lato, sMin - 1))) sMin--;
        while (portale(w, start.relative(lato, sMax + 1))) sMax++;
        while (portale(w, start.offset(0, yMin - 1, 0))) yMin--;
        while (portale(w, start.offset(0, yMax + 1, 0))) yMax++;
        int spostamento = (sMax - sMin + 1) + 3;

        BlockState ossidiana = Blocks.OBSIDIAN.defaultBlockState();
        BlockState aria = Blocks.AIR.defaultBlockState();
        for (int ds = sMin - 1; ds <= sMax + 1; ds++) {
            for (int dy = yMin - 1; dy <= yMax + 1; dy++) {
                BlockPos g = start.relative(lato, ds + spostamento).above(dy);
                boolean interno = ds >= sMin && ds <= sMax && dy >= yMin && dy <= yMax;
                if (!interno) {
                    w.setBlock(g, ossidiana, 3);
                    continue;
                }
                // spazio libero davanti e dietro, e un pavimento dove manca
                for (int d = -1; d <= 1; d++) w.setBlock(g.relative(fondo, d), aria, 2);
                if (dy == yMin) {
                    for (int d = -1; d <= 1; d += 2) {
                        BlockPos terra = g.relative(fondo, d).below();
                        if (!w.getBlockState(terra).isSolidRender(w, terra)) {
                            w.setBlock(terra, Blocks.NETHERRACK.defaultBlockState(), 2);
                        }
                    }
                }
            }
        }
        BlockState portaleStato = Blocks.NETHER_PORTAL.defaultBlockState().setValue(NetherPortalBlock.AXIS, asse);
        for (int ds = sMin; ds <= sMax; ds++) {
            for (int dy = yMin; dy <= yMax; dy++) {
                w.setBlock(start.relative(lato, ds + spostamento).above(dy), portaleStato, 18);
            }
        }
    }

    // ---------- 2. casetta ----------

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        CompoundTag d = Util.persisted(p);

        // la skin distrutta viene ripetuta spesso a tutti, per chi entra dopo
        if (d.getInt("rsSkin") == 1 && p.tickCount % 100 == 0) {
            Net.sendAll(new Net.Skin(p.getId(), true));
        }
        if (d.getInt("rsSkin") == 1 && p.tickCount % 40 == 0 && p.getServer() != null) {
            NullData data = NullData.get(p.getServer());
            if (data.liberati.remove(p.getGameProfile().getName())) { // l'inquilino e' stato ucciso
                d.putInt("rsSkin", 0);
                data.setDirty();
                Net.sendAll(new Net.Skin(p.getId(), false));
            }
        }

        if (!p.isAlive()) return;
        if (d.getInt("rsCasa") == 1 && p.level().dimension().location().toString().equals(d.getString("rsDim"))
                && p.tickCount % 5 == 0) {
            controllaCasetta(p, d);
        }
    }

    /** Primo punto con pavimento solido e due blocchi d'aria, cercando vicino alla quota del giocatore. */
    private static int pavimento(Level w, int x, int z, int quota) {
        for (int y = Math.min(120, quota + 8); y > Math.max(w.getMinBuildHeight() + 2, quota - 12); y--) {
            if (Util.solidTop(w, x, y - 1, z) && !Util.liquid(w, x, y - 1, z)
                    && Util.air(w, x, y, z) && Util.air(w, x, y + 1, z)) return y;
        }
        return -1;
    }

    /** distanza 0 = a caso tra 45 e 70 blocchi; davanti = nella direzione in cui guardi. */
    static void costruisciCasetta(ServerPlayer p, int distanza, boolean davanti) {
        Level w = p.level();
        if (!Util.griefing(w)) return;
        for (int i = 0; i < 20; i++) {
            double ang = davanti ? Math.toRadians(p.getYRot() + 90.0D + rand.nextInt(41) - 20)
                    : rand.nextDouble() * Math.PI * 2;
            int dist = distanza > 0 ? distanza : 45 + rand.nextInt(26);
            int cx = Mth.floor(p.getX() + Math.cos(ang) * dist);
            int cz = Mth.floor(p.getZ() + Math.sin(ang) * dist);
            if (!Util.loaded(w, cx, cz)) continue;
            int base = pavimento(w, cx, cz, Mth.floor(p.getBoundingBox().minY));
            if (base < 0 && w.dimension() == Level.OVERWORLD) base = Util.height(w, cx, cz);
            if (base <= w.getMinBuildHeight() + 1 || Util.liquid(w, cx, base - 1, cz)) continue;
            // direzione della porta verso il giocatore: 0=+x 1=+z 2=-x 3=-z
            double dx = p.getX() - cx, dz = p.getZ() - cz;
            int dir = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? 0 : 2) : (dz > 0 ? 1 : 3);
            Direction porta = DIREZIONI[dir];
            int v0 = porta.getStepX(), v1 = porta.getStepZ();

            BlockState cobble = Blocks.COBBLESTONE.defaultBlockState();
            BlockState aria = Blocks.AIR.defaultBlockState();
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    w.setBlock(new BlockPos(cx + x, base - 1, cz + z), cobble, 2);
                    for (int y = 0; y < 4; y++) {
                        boolean muro = Math.abs(x) == 2 || Math.abs(z) == 2;
                        boolean tetto = y == 3;
                        w.setBlock(new BlockPos(cx + x, base + y, cz + z), muro || tetto ? cobble : aria, 2);
                    }
                }
            }
            // porta: due blocchi liberi al centro del muro rivolto verso di te
            for (int y = 0; y < 2; y++) w.setBlock(new BlockPos(cx + v0 * 2, base + y, cz + v1 * 2), aria, 2);
            // arredamento come in una vera casa: u = lato "destro" della stanza
            int ux = v1 != 0 ? 1 : 0, uz = v0 != 0 ? 1 : 0;
            BlockPos cassaPos = new BlockPos(cx - v0 + ux, base, cz - v1 + uz);
            w.setBlock(cassaPos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, porta), 3);
            BlockEntity be = w.getBlockEntity(cassaPos);
            if (be instanceof ChestBlockEntity cassa) riempi(cassa);
            w.setBlock(new BlockPos(cx - v0, base, cz - v1),
                    Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, porta), 3);
            w.setBlock(new BlockPos(cx - v0 - ux, base, cz - v1 - uz), Blocks.CRAFTING_TABLE.defaultBlockState(), 3);
            // letto lungo la parete, con la testata verso la porta
            BlockPos piedi = new BlockPos(cx + ux, base, cz + uz);
            BlockState letto = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, porta);
            w.setBlock(piedi, letto.setValue(BedBlock.PART, BedPart.FOOT), 10);
            w.setBlock(piedi.relative(porta), letto.setValue(BedBlock.PART, BedPart.HEAD), 10);

            EntityRedSteve rs = McMistery.REDSTEVE.get().create(w);
            if (rs == null) return;
            rs.setPos(cx + 0.5D, base, cz + 0.5D);
            rs.setModo(0);
            w.addFreshEntity(rs);

            CompoundTag d = Util.persisted(p);
            d.putInt("rsCasa", 1);
            d.putString("rsDim", w.dimension().location().toString());
            d.putInt("rsX", cx);
            d.putInt("rsY", base);
            d.putInt("rsZ", cz);
            d.putInt("rsDir", dir);
            return;
        }
    }

    private static void riempi(ChestBlockEntity c) {
        ItemStack[] roba = {
            danneggiato(new ItemStack(Items.STONE_PICKAXE), 0.8F),
            danneggiato(new ItemStack(Items.WOODEN_AXE), 0.7F),
            danneggiato(new ItemStack(Items.IRON_SHOVEL), 0.6F),
            danneggiato(new ItemStack(Items.WOODEN_SWORD), 0.9F),
            new ItemStack(Items.OAK_LOG, 6 + rand.nextInt(10)),
            new ItemStack(Items.COBBLESTONE, 20 + rand.nextInt(40)),
            new ItemStack(Items.COAL, 3 + rand.nextInt(8)),
            new ItemStack(Items.TORCH, 4 + rand.nextInt(8)),
            new ItemStack(Items.IRON_INGOT, 1 + rand.nextInt(4)),
            new ItemStack(Items.BREAD, 1 + rand.nextInt(3)),
            new ItemStack(Items.STICK, 4 + rand.nextInt(12)),
            new ItemStack(Items.WHEAT_SEEDS, 2 + rand.nextInt(8))};
        for (ItemStack s : roba) {
            if (rand.nextInt(4) != 0) c.setItem(rand.nextInt(c.getContainerSize()), s);
        }
    }

    private static ItemStack danneggiato(ItemStack s, float quanto) {
        s.setDamageValue((int) (s.getMaxDamage() * quanto * (0.7F + rand.nextFloat() * 0.3F)));
        return s;
    }

    /**
     * Dentro la casetta: 0 aspetta che apri la cassa, 1 la sta guardando, 2 conta 5 secondi dopo
     * che l'hai chiusa, poi compare l'achievement "Run" e (3) la trappola scatta quando ti giri
     * verso la porta, o comunque dopo 15 secondi.
     */
    private static void controllaCasetta(ServerPlayer p, CompoundTag d) {
        int cx = d.getInt("rsX"), cy = d.getInt("rsY"), cz = d.getInt("rsZ"), dir = d.getInt("rsDir");
        boolean interno = Math.abs(p.getX() - (cx + 0.5D)) < 1.6D && Math.abs(p.getZ() - (cz + 0.5D)) < 1.6D
                && p.getY() >= cy - 0.5D && p.getY() < cy + 2.5D;
        if (!interno) {
            stati.remove(p.getUUID());
            return;
        }
        int[] st = stati.get(p.getUUID());
        if (st == null) {
            st = new int[3];
            stati.put(p.getUUID(), st);
        }
        boolean cassaAperta = p.containerMenu != null && p.containerMenu != p.inventoryMenu;
        if (st[0] == 0) {
            if (cassaAperta) st[2]++;
            if (st[2] >= 8) st[0] = 1; // l'hai guardata per circa 2 secondi
        } else if (st[0] == 1) {
            if (!cassaAperta) {
                st[0] = 2;
                st[1] = 0;
            }
        } else if (st[0] == 2) {
            if (cassaAperta) {
                st[0] = 1;
            } else if (++st[1] >= 20) { // 20 controlli ogni 5 tick = 5 secondi
                assegnaRun(p);
                Net.send(p, new Net.Crash(11)); // mostra il riquadro in alto, anche se gia' ottenuto
                st[0] = 3;
                st[1] = 0;
            }
        } else {
            Direction porta = DIREZIONI[dir];
            double rad = Math.toRadians(p.getYRot());
            double lx = -Math.sin(rad), lz = Math.cos(rad); // dove guarda il giocatore
            if (++st[1] < 60 && lx * porta.getStepX() + lz * porta.getStepZ() < 0.6D) return;
            stati.remove(p.getUUID());
            d.putInt("rsCasa", 2);

            Level w = p.level();
            EntityRedSteve rs = McMistery.REDSTEVE.get().create(w);
            if (rs == null) return;
            rs.setPos(cx + 0.5D + porta.getStepX() * 5.0D, cy, cz + 0.5D + porta.getStepZ() * 5.0D);
            rs.setModo(1);
            w.addFreshEntity(rs);
            Util.snd(p, "entity.enderman.stare", 2.0F, 0.5F);
        }
    }

    private static void assegnaRun(ServerPlayer p) {
        if (p.getServer() == null) return;
        Advancement adv = p.getServer().getAdvancements().getAdvancement(new ResourceLocation(McMistery.MODID, "run"));
        if (adv != null) p.getAdvancements().award(adv, "run");
    }

    // ---------- 3. la presa, la skin e l'inquilino ----------

    /** Chiamato dal cacciatore quando ti attraversa. */
    static void preso(ServerPlayer p) {
        Util.persisted(p).putInt("rsPendente", 1);
        Util.uccidi(p, "redsteve");
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        CompoundTag d = Util.persisted(p);
        if (d.getInt("rsPendente") != 1) return;
        d.putInt("rsPendente", 0);
        d.putInt("rsSkin", 1);
        Net.sendAll(new Net.Skin(p.getId(), true));

        // l'inquilino si installa dove vivevi
        Level w = p.level();
        BlockPos casa = p.getRespawnPosition();
        if (casa == null) casa = w.getSharedSpawnPos();
        w.getChunk(casa.getX() >> 4, casa.getZ() >> 4);
        int y = Util.height(w, casa.getX(), casa.getZ());
        EntityRedSteve rs = McMistery.REDSTEVE.get().create(w);
        if (rs == null) return;
        rs.setPos(casa.getX() + 2.5D, y, casa.getZ() + 0.5D);
        rs.setModo(2);
        rs.setCasa(casa.getX(), y, casa.getZ(), p.getGameProfile().getName());
        w.addFreshEntity(rs);
    }

    /** Se muori ancora, la tua skin torna normale. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        CompoundTag d = Util.persisted(p);
        if (d.getInt("rsSkin") == 1) {
            d.putInt("rsSkin", 0);
            Net.sendAll(new Net.Skin(p.getId(), false));
        }
    }
}
