package it.mcmistery.client;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGameOver;
import net.minecraft.entity.Entity;

public class GrabHandler {
    volatile int entityId;
    volatile int ticks;

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) ticks = 0;

        if (ticks <= 0 || mc.thePlayer == null || mc.currentScreen instanceof GuiGameOver
                || !mc.thePlayer.isEntityAlive()) {
            ticks = 0;
            if (mc.currentScreen instanceof GuiGrabbed) mc.displayGuiScreen(null);
            return;
        }
        ticks--;
        // La schermata vuota assorbe mouse e tastiera: niente inventario, hotbar o movimento
        if (!(mc.currentScreen instanceof GuiGrabbed)) mc.displayGuiScreen(new GuiGrabbed());

        // Visuale bloccata sul volto dell'Enderman
        Entity e = mc.theWorld.getEntityByID(entityId);
        if (e != null) {
            double dx = e.posX - mc.thePlayer.posX;
            double dz = e.posZ - mc.thePlayer.posZ;
            double dy = (e.boundingBox.minY + 2.55D) - mc.thePlayer.posY;
            double dist = Math.sqrt(dx * dx + dz * dz);
            mc.thePlayer.rotationYaw = (float) (Math.atan2(dz, dx) * 180.0D / Math.PI) - 90.0F;
            mc.thePlayer.rotationPitch = (float) -(Math.atan2(dy, dist) * 180.0D / Math.PI);
        }
    }
}
