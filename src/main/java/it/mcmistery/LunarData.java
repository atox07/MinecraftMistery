package it.mcmistery;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Stato di Lunar, salvato nel mondo (il cielo e' lo stesso per tutti). */
public class LunarData extends SavedData {
    private static final String NOME = "mcmistery_lunar";
    public static final int ASSENTE = 0, IN_ATTESA = 1, IN_CIELO = 2;

    public int stato;
    public boolean giaVenuto;      // solo Red Sun: ha gia' fatto la prima comparsa
    public boolean vistoGiorno;    // dopo un giorno, alla notte successiva sparisce
    public final Set<UUID> bersagli = new HashSet<UUID>(); // chi deve ancora morire

    public static LunarData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(LunarData::load, LunarData::new, NOME);
    }

    /** Red Sun usa gli stessi dati, salvati a parte (vistoGiorno = ha visto la notte). */
    public static LunarData sole(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(LunarData::load, LunarData::new, "mcmistery_redsun");
    }

    public static LunarData load(CompoundTag nbt) {
        LunarData d = new LunarData();
        d.stato = nbt.getInt("stato");
        d.giaVenuto = nbt.getBoolean("giaVenuto");
        d.vistoGiorno = nbt.getBoolean("vistoGiorno");
        for (String s : nbt.getString("bersagli").split(";")) {
            if (s.length() > 0) d.bersagli.add(UUID.fromString(s));
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag nbt) {
        nbt.putInt("stato", stato);
        nbt.putBoolean("giaVenuto", giaVenuto);
        nbt.putBoolean("vistoGiorno", vistoGiorno);
        StringBuilder b = new StringBuilder();
        for (UUID u : bersagli) b.append(u).append(';');
        nbt.putString("bersagli", b.toString());
        return nbt;
    }
}
