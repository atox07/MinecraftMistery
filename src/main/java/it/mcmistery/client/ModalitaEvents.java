package it.mcmistery.client;

import it.mcmistery.Impostazioni;
import it.mcmistery.McMistery;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Mette la scelta della modalita' davanti alla schermata "Crea nuovo mondo". */
@Mod.EventBusSubscriber(modid = McMistery.MODID, value = Dist.CLIENT)
public class ModalitaEvents {
    /** La schermata per cui si e' gia' scelto (ci si torna dopo le regole di gioco, ecc.). */
    private static Screen giaVista;

    @SubscribeEvent
    public static void onOpen(ScreenEvent.Opening event) {
        Screen s = event.getNewScreen();
        if (s instanceof TitleScreen || s instanceof SelectWorldScreen) {
            Impostazioni.inArrivo = null; // creazione annullata
            giaVista = null;
        } else if (s instanceof CreateWorldScreen && s != giaVista) {
            giaVista = s;
            event.setNewScreen(new ModalitaScreen(s));
        }
    }
}
