package it.mcmistery.client;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import org.lwjgl.opengl.GL11;

/** Scritta rossa gigante al centro dello schermo. */
public class MessageOverlay {
    static volatile int ticks;
    static final String[] RIGHE = {"I AM COMING CLOSER!", "PREPARE YOURSELF"};

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END && ticks > 0) ticks--;
        if (Minecraft.getMinecraft().theWorld == null) ticks = 0;
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post event) {
        if (ticks <= 0 || event.type != RenderGameOverlayEvent.ElementType.ALL) return;
        FontRenderer f = Minecraft.getMinecraft().fontRenderer;
        int w = event.resolution.getScaledWidth();
        int h = event.resolution.getScaledHeight();
        float scala = 3.0F;
        GL11.glPushMatrix();
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glScalef(scala, scala, 1.0F);
        for (int i = 0; i < RIGHE.length; i++) {
            int x = (int) ((w / scala - f.getStringWidth(RIGHE[i])) / 2);
            int y = (int) (h / scala / 2 - 12 + i * 14);
            f.drawStringWithShadow(RIGHE[i], x, y, 0xFF1010);
        }
        GL11.glPopMatrix();
    }
}
