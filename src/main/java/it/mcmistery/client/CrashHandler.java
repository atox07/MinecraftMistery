package it.mcmistery.client;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;

/** Esce dal mondo in modo pulito (salvando) e mostra il finto crash. */
public class CrashHandler {
    volatile int richiesto = -1;

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || richiesto < 0) return;
        int tipo = richiesto;
        richiesto = -1;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) return;
        if (tipo == 2) {
            mc.displayGuiScreen(new GuiGlitch());
            return;
        }
        mc.theWorld.sendQuittingDisconnectingPacket();
        mc.loadWorld((WorldClient) null);
        mc.displayGuiScreen(new GuiFakeCrash(tipo));
    }
}
