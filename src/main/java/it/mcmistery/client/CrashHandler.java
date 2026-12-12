package it.mcmistery.client;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;

/** Esce dal mondo in modo pulito (salvando) e mostra il finto crash. */
public class CrashHandler {
    volatile int richiesto = -1;

    private static net.minecraft.client.gui.GuiScreen kick(int tipo) {
        String motivo = tipo == 5 ? "I HAVE COME"
                : "OPERATION REDCUBE IS CURRENTLY IN PROGRESS. ENTITYM458 MUST BE ALONE FOR THIS.";
        return new net.minecraft.client.gui.GuiDisconnected(new net.minecraft.client.gui.GuiMainMenu(),
                "disconnect.lost", new net.minecraft.util.ChatComponentText(
                        "You were kicked by GREENCUBE\nReason: " + motivo));
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || richiesto < 0) return;
        int tipo = richiesto;
        richiesto = -1;
        if (tipo == 11) {
            Minecraft.getMinecraft().guiAchievement.func_146256_a(it.mcmistery.McMistery.ACH_RUN);
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) return;
        if (tipo == 2 || tipo == 10) {
            mc.displayGuiScreen(new GuiGlitch(tipo == 10 ? 100 : 0)); // 10 = glitch breve, poi si torna a giocare
            return;
        }
        mc.theWorld.sendQuittingDisconnectingPacket();
        mc.loadWorld((WorldClient) null);
        mc.displayGuiScreen(tipo == 4 ? new GuiBlack() : tipo >= 5 ? kick(tipo) : new GuiFakeCrash(tipo));
    }
}
