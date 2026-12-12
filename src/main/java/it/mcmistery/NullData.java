package it.mcmistery;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

/** Ricorda (salvato nel mondo) le trappole e i villaggi gia' alterati. */
public class NullData extends WorldSavedData {
    private static final String NOME = "mcmistery_null";
    public final Set<String> trappole = new HashSet<String>();
    public final Set<String> villaggi = new HashSet<String>();
    public final Set<String> liberati = new HashSet<String>();

    public NullData(String nome) {
        super(nome);
    }

    public static NullData get(World w) {
        NullData d = (NullData) w.perWorldStorage.loadData(NullData.class, NOME);
        if (d == null) {
            d = new NullData(NOME);
            w.perWorldStorage.setData(NOME, d);
        }
        return d;
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        leggi(trappole, nbt.getString("trappole"));
        leggi(villaggi, nbt.getString("villaggi"));
        leggi(liberati, nbt.getString("liberati"));
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        nbt.setString("trappole", scrivi(trappole));
        nbt.setString("villaggi", scrivi(villaggi));
        nbt.setString("liberati", scrivi(liberati));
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
