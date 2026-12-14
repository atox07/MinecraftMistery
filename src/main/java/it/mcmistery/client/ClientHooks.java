package it.mcmistery.client;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Stato lato client, riempito dai packet. Tutto il resto lo legge da qui. */
public final class ClientHooks {
    private ClientHooks() {}

    /** Richiesta di finto crash/kick/glitch, eseguita al prossimo tick del client. */
    static volatile int richiesto = -1;
    static volatile boolean negativo;
    static volatile int negEta;
    static volatile int messaggioTicks;
    /** Tick trascorsi con lo schermo rosso (0 = spento). */
    static volatile int rosso;
    static volatile int grabId;
    static volatile int grabTicks;
    /** Lagtity: 0 = niente, 1 = bloccato a guardarlo, 2 = colpito. */
    static volatile int lag;
    static final Set<Integer> skinRotte = ConcurrentHashMap.newKeySet();

    public static void crash(int tipo) {
        if (tipo == 13) lag = 1;
        else if (tipo == 14) lag = 2;
        else if (tipo == 15) lag = 0;
        else if (tipo == 3) negativo = true;
        else if (tipo == 12) negativo = false;
        else if (tipo == 7) messaggioTicks = 160;
        else if (tipo == 8) rosso = 1;
        else if (tipo == 9) rosso = 0;
        else richiesto = tipo;
    }

    public static void skin(int entityId, boolean attiva) {
        if (attiva) skinRotte.add(entityId);
        else skinRotte.remove(entityId);
    }

    public static void cielo(boolean lunar, boolean redSun) {
        LunarSky.imposta(lunar, redSun);
    }

    public static void grab(int entityId, int ticks) {
        grabId = entityId;
        grabTicks = ticks;
    }
}
