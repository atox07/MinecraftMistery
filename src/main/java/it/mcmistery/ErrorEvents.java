package it.mcmistery;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = McMistery.MODID)
public class ErrorEvents {
    private static final int PRIMA_VOLTA = 7200; // 1 su N al secondo: circa 2 ore
    private static final int DOPO = 900;         // poi circa ogni 15 minuti
    private static final Random rand = new Random();

    static void preso(ServerPlayer p) {
        CompoundTag d = Util.persisted(p);
        if (d.getInt("errorTimer") == 0) {
            d.putInt("errorTimer", 120); // 6 secondi di glitch
            Net.send(p, new Net.Crash(2));
            // jumpscare: urla di ghast e di enderman
            Util.snd(p, "entity.ghast.scream", 3.0F, 0.5F);
            Util.snd(p, "entity.ghast.warn", 3.0F, 0.6F);
            Util.snd(p, "entity.enderman.scream", 2.0F, 0.4F);
        }
    }

    static void appari(ServerPlayer p) {
        Level w = p.level();
        double rad = Math.toRadians(p.getYRot());
        for (int i = 0; i < 20; i++) {
            int dist = 30 - i;
            int x = Mth.floor(p.getX() - Math.sin(rad) * dist);
            int z = Mth.floor(p.getZ() + Math.cos(rad) * dist);
            if (!Util.loaded(w, x, z)) continue;
            int y = Util.height(w, x, z);
            if (y <= w.getMinBuildHeight() || Math.abs(y - p.getY()) > 12) continue;
            EntityError e = McMistery.ERROR.get().create(w);
            if (e == null) return;
            e.setPos(x + 0.5D, y, z + 0.5D);
            w.addFreshEntity(e);
            Util.persisted(p).putBoolean("errorVisto", true);
            return;
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        if (!p.isAlive()) return;
        CompoundTag d = Util.persisted(p);
        int timer = d.getInt("errorTimer");
        if (timer > 0) {
            d.putInt("errorTimer", timer - 1);
            if (timer == 1) {
                ripristina(p);
                punisci(p);
            } else {
                glitch(p, timer);
            }
            return;
        }
        if (p.tickCount % 20 != 0 || p.level().dimension() != Level.OVERWORLD || p.getAbilities().instabuild
                || p.getPersistentData().getInt("mcmisteryTunnel") == 2) return;
        if (Impostazioni.caso(rand.nextDouble(), p.server, "error", d.getBoolean("errorVisto") ? DOPO : PRIMA_VOLTA)) appari(p);
    }

    // ---------- glitch del mondo (solo per il giocatore colpito, niente viene davvero modificato) ----------

    private static final Block[] GLITCH = {
        Blocks.STONE, Blocks.DIRT, Blocks.GRASS_BLOCK, Blocks.SAND, Blocks.GRAVEL, Blocks.NETHERRACK,
        Blocks.OBSIDIAN, Blocks.GLASS, Blocks.GLOWSTONE, Blocks.BEDROCK, Blocks.DIAMOND_ORE, Blocks.TNT,
        Blocks.MAGMA_BLOCK, Blocks.REDSTONE_BLOCK, Blocks.EMERALD_BLOCK, Blocks.MYCELIUM, Blocks.SOUL_SAND,
        Blocks.END_STONE, Blocks.PURPLE_WOOL, Blocks.LIME_WOOL, Blocks.BLACK_WOOL, Blocks.BOOKSHELF};
    private static final Map<UUID, List<BlockPos>> mutati = new HashMap<UUID, List<BlockPos>>();

    /** Ogni 2 tick cambia a caso alcuni blocchi vicini; ogni 4 alterna giorno e notte. */
    private static void glitch(ServerPlayer p, int timer) {
        ServerLevel w = p.serverLevel();
        if (timer % 2 == 0) {
            List<BlockPos> lista = mutati.computeIfAbsent(p.getUUID(), k -> new ArrayList<BlockPos>());
            for (int i = 0; i < 12; i++) {
                BlockPos pos = p.blockPosition().offset(rand.nextInt(17) - 8, rand.nextInt(9) - 4, rand.nextInt(17) - 8);
                BlockState reale = w.getBlockState(pos);
                if (reale.isAir() || reale.hasBlockEntity()) continue;
                p.connection.send(new ClientboundBlockUpdatePacket(pos, GLITCH[rand.nextInt(GLITCH.length)].defaultBlockState()));
                lista.add(pos.immutable());
            }
        }
        if (timer % 4 == 0) {
            p.connection.send(new ClientboundSetTimePacket(w.getGameTime(), (timer / 4) % 2 == 0 ? 6000L : 18000L, true));
        }
    }

    /** Rimette ai blocchi e all'ora il loro vero valore. */
    private static void ripristina(ServerPlayer p) {
        ServerLevel w = p.serverLevel();
        List<BlockPos> lista = mutati.remove(p.getUUID());
        if (lista != null) {
            for (BlockPos pos : lista) p.connection.send(new ClientboundBlockUpdatePacket(w, pos));
        }
        p.connection.send(new ClientboundSetTimePacket(w.getGameTime(), w.getDayTime(),
                w.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)));
    }

    /** Inventario cancellato, teletrasporto lontano e finto errore. */
    private static void punisci(ServerPlayer p) {
        Util.svuotaInventario(p);
        Level w = p.level();
        if (w.dimension() == Level.OVERWORLD) {
            p.stopRiding();
            Util.teletrasportaLontano(p, rand);
        }
        Net.send(p, new Net.Crash(1));
    }
}
