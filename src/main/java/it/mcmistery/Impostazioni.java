package it.mcmistery;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Livello di ogni creatura, salvato nel mondo: 0 = disabilitata, 1-20, 6 = standard (la mod originale).
 */
public class Impostazioni extends SavedData {
    private static final String NOME = "mcmistery_impostazioni";
    public static final int STANDARD = 6, MASSIMO = 20;

    /** id -> nome mostrato nel menu. L'id delle creature e' quello di registro. */
    public static final Map<String, String> VOCI = new LinkedHashMap<String, String>();
    static {
        VOCI.put("enderman_bianco", "Enderman Bianco");
        VOCI.put("null", "Null");
        VOCI.put("herobrine", "Herobrine");
        VOCI.put("entity303", "Entity 303");
        VOCI.put("error", "ERROR");
        VOCI.put("intruder", "The Intruder");
        VOCI.put("frostgirl", "FrostGirl");
        VOCI.put("negative", "Negative");
        VOCI.put("lick", "Lick");
        VOCI.put("lagtity", "Lagtity");
        VOCI.put("redsteve", "Red Steve");
        VOCI.put("entity_m458", "M458 (GreenCube)");
        VOCI.put("blood_creeper", "Blood Creeper");
        VOCI.put("ghost_creeper", "Ghost Creeper");
        VOCI.put("wither4", "Wither a 4 teste");
        VOCI.put("lunar", "Lunar");
        VOCI.put("redsun", "Red Sun");
    }

    /** Scelte fatte nel menu di creazione, in attesa che il nuovo mondo parta. */
    public static volatile Map<String, Integer> inArrivo;

    private final Map<String, Integer> livelli = new HashMap<String, Integer>();

    public static Impostazioni get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(Impostazioni::load, Impostazioni::new, NOME);
    }

    public static Impostazioni load(CompoundTag nbt) {
        Impostazioni d = new Impostazioni();
        for (String k : nbt.getAllKeys()) d.livelli.put(k, nbt.getInt(k));
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag nbt) {
        livelli.forEach(nbt::putInt);
        return nbt;
    }

    public void imposta(String id, int livello) {
        livelli.put(id, Math.max(0, Math.min(MASSIMO, livello)));
        setDirty();
    }

    public static int livello(MinecraftServer server, String id) {
        return server == null ? STANDARD : get(server).livelli.getOrDefault(id, STANDARD);
    }

    public static boolean attiva(MinecraftServer server, String id) {
        return livello(server, id) > 0;
    }

    /** Quante volte piu' spesso rispetto allo standard: 1 -> 1/6, 6 -> 1, 20 -> 10. */
    public static double frequenza(MinecraftServer server, String id) {
        int l = livello(server, id);
        return l <= STANDARD ? l / (double) STANDARD : 1.0D + (l - STANDARD) * 9.0D / 14.0D;
    }

    /** Moltiplicatore di danno e resistenza: 1 -> 0.5, 6 -> 1, 20 -> 3. */
    public static float forza(MinecraftServer server, String id) {
        int l = Math.max(1, livello(server, id));
        return l <= STANDARD ? 0.4F + 0.1F * l : 1.0F + (l - STANDARD) / 7.0F;
    }

    /** 0 fino al livello standard, poi sale fino a 1 al livello 20. */
    public static double extra(MinecraftServer server, String id) {
        return Math.max(0, livello(server, id) - STANDARD) / 14.0D;
    }

    /** Tiro di probabilita' "1 su n", corretto col livello. "tiro" e' un numero a caso tra 0 e 1. */
    public static boolean caso(double tiro, MinecraftServer server, String id, int n) {
        return tiro < frequenza(server, id) / n;
    }
}
