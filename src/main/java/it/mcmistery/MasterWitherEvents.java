package it.mcmistery;

import java.util.Random;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Master Wither si sta formando: va evocato e ucciso prima che scada il tempo. */
@Mod.EventBusSubscriber(modid = McMistery.MODID)
public class MasterWitherEvents {
    private static final int MINIMO = 7200;       // secondi di gioco prima che possa arrivare l'avviso (2 ore)
    private static final int PROBABILITA = 7200;  // poi 1 su N al secondo (in media altre 2 ore)
    private static final int TEMPO = 10800;       // secondi per ucciderlo (3 ore di gioco)
    private static final int PROMEMORIA = 1800;   // ultimo avviso a 30 minuti dalla fine
    private static final int EFFETTO = 600;       // effetto Wither, circa ogni 10 minuti
    private static final Random rand = new Random();

    // salvati sul giocatore
    private static final String GIOCATO = "mwGiocato", RESTANTE = "mwRestante";

    private static void scrivi(ServerPlayer p, String chiave, ChatFormatting colore) {
        p.sendSystemMessage(Component.translatable(chiave).withStyle(colore));
    }

    private static void avvisa(ServerPlayer p) {
        Util.persisted(p).putInt(RESTANTE, TEMPO);
        scrivi(p, "mcmistery.wither.avviso", ChatFormatting.DARK_RED);
        Util.snd(p, "entity.wither.spawn", 1.0F, 0.5F);
        ItemStack mappa = mappa(p.serverLevel());
        if (!p.getInventory().add(mappa)) p.drop(mappa, false);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        if (p.tickCount % 20 != 0 || !p.isAlive() || p.isSpectator() || p.getAbilities().instabuild) return;
        CompoundTag d = Util.persisted(p);
        int restante = d.getInt(RESTANTE);
        if (!Impostazioni.attiva(p.server, "wither4")) {
            if (restante > 0) d.putInt(RESTANTE, 0);
            return;
        }
        if (restante == 0) {
            int giocato = Math.min(MINIMO, d.getInt(GIOCATO) + 1);
            d.putInt(GIOCATO, giocato);
            if (giocato >= MINIMO && Impostazioni.caso(rand.nextDouble(), p.server, "wither4", PROBABILITA)) avvisa(p);
            return;
        }
        if (--restante <= 0) {
            d.putInt(RESTANTE, 0);
            d.putInt(GIOCATO, 0);
            Util.uccidi(p, "masterwither");
            return;
        }
        d.putInt(RESTANTE, restante);
        if (restante == PROMEMORIA) scrivi(p, "mcmistery.wither.promemoria", ChatFormatting.DARK_RED);
        if (rand.nextInt(EFFETTO) == 0) p.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 0));
    }

    /** Ucciso il Wither a 4 teste: la maledizione finisce per tutti i giocatori presenti. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof EntityWither4 w) || w.level().isClientSide || w.getServer() == null) return;
        for (ServerPlayer p : w.getServer().getPlayerList().getPlayers()) {
            CompoundTag d = Util.persisted(p);
            if (d.getInt(RESTANTE) <= 0) continue;
            d.putInt(RESTANTE, 0);
            d.putInt(GIOCATO, 0);
            p.removeEffect(MobEffects.WITHER);
            scrivi(p, "mcmistery.wither.salvo", ChatFormatting.GREEN);
        }
    }

    /** Comando di prova: fa arrivare subito l'avviso. */
    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("wither")
                .requires(s -> s.hasPermission(2))
                .executes(c -> {
                    avvisa(c.getSource().getPlayerOrException());
                    return 1;
                }));
    }

    // ---------- la mappa col disegno del totem ----------

    private static ItemStack mappa(ServerLevel w) {
        MapItemSavedData dati = MapItemSavedData.createFresh(0, 0, (byte) 0, false, false, Level.OVERWORLD);
        riempi(dati, 0, 0, 128, 128, MapColor.SAND);
        // riga in alto: 4 teschi wither
        for (int i = 0; i < 4; i++) {
            int x = 16 + i * 24;
            riempi(dati, x + 2, 30, 20, 20, MapColor.COLOR_GRAY);
            riempi(dati, x + 5, 37, 5, 4, MapColor.COLOR_BLACK);
            riempi(dati, x + 14, 37, 5, 4, MapColor.COLOR_BLACK);
            riempi(dati, x + 7, 44, 10, 2, MapColor.COLOR_BLACK);
        }
        // 4 blocchi di sabbia delle anime in fila, e sotto 2 al centro
        for (int i = 0; i < 4; i++) sabbia(dati, 16 + i * 24, 52);
        sabbia(dati, 40, 76);
        sabbia(dati, 64, 76);

        int id = w.getFreeMapId();
        w.setMapData(MapItem.makeKey(id), dati.locked());
        ItemStack mappa = new ItemStack(Items.FILLED_MAP);
        mappa.getOrCreateTag().putInt("map", id);
        mappa.setHoverName(Component.translatable("mcmistery.wither.mappa"));
        return mappa;
    }

    private static void sabbia(MapItemSavedData d, int x, int y) {
        riempi(d, x, y, 24, 24, MapColor.COLOR_BLACK); // bordo
        riempi(d, x + 1, y + 1, 22, 22, MapColor.COLOR_BROWN);
        Random r = new Random(x * 31L + y);
        for (int i = 0; i < 14; i++) riempi(d, x + 2 + r.nextInt(18), y + 2 + r.nextInt(18), 2, 2, MapColor.PODZOL);
    }

    private static void riempi(MapItemSavedData d, int x0, int y0, int larghezza, int altezza, MapColor colore) {
        for (int x = x0; x < x0 + larghezza; x++) {
            for (int y = y0; y < y0 + altezza; y++) d.colors[x + y * 128] = colore.getPackedId(MapColor.Brightness.NORMAL);
        }
    }
}
