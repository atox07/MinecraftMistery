package it.mcmistery.client;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;

/** Esce dal mondo in modo pulito (salvando) e mostra il finto crash. */
public class CrashHandler {
    volatile boolean richiesto;

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !richiesto) return;
        richiesto = false;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) return;
        mc.theWorld.sendQuittingDisconnectingPacket();
        mc.loadWorld((WorldClient) null);
        mc.displayGuiScreen(new GuiFakeCrash());
    }
}
