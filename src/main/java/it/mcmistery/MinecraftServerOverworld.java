package it.mcmistery;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;

/** Accesso comodo al mondo principale (dimensione 0) dal server. */
public class MinecraftServerOverworld {
    public static World get() {
        return MinecraftServer.getServer().worldServerForDimension(0);
    }
}
