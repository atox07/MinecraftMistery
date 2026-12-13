package it.mcmistery;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Ricorda (salvato nel mondo) le trappole e i villaggi gia' alterati, e chi e' stato "liberato". */
public class NullData extends SavedData {
    private static final String NOME = "mcmistery_null";
    public final Set<String> trappole = new HashSet<String>();
    public final Set<String> villaggi = new HashSet<String>();
    public final Set<String> liberati = new HashSet<String>();

    public static NullData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(NullData::load, NullData::new, NOME);
    }

    public static NullData load(CompoundTag nbt) {
        NullData d = new NullData();
        leggi(d.trappole, nbt.getString("trappole"));
        leggi(d.villaggi, nbt.getString("villaggi"));
        leggi(d.liberati, nbt.getString("liberati"));
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag nbt) {
        nbt.putString("trappole", scrivi(trappole));
        nbt.putString("villaggi", scrivi(villaggi));
        nbt.putString("liberati", scrivi(liberati));
        return nbt;
    }

    private static void leggi(Set<String> set, String s) {
        set.clear();
        for (String v : s.split(";")) {
            if (v.length() > 0) set.add(v);
        }
    }

    private static String scrivi(Set<String> set) {
        StringBuilder b = new StringBuilder();
        for (String v : set) b.append(v).append(';');
        return b.toString();
    }
}
