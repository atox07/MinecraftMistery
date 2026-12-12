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
    static volatile int rosso; // tick trascorsi con lo schermo rosso (0 = spento)
    static final String[] RIGHE = {"I AM COMING CLOSER!", "PREPARE YOURSELF"};

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END && ticks > 0) ticks--;
        if (Minecraft.getMinecraft().theWorld == null) {
            ticks = 0;
            rosso = 0;
        }
        if (event.phase == TickEvent.Phase.END && rosso > 0) rosso++;
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post event) {
        if (rosso > 0 && event.type == RenderGameOverlayEvent.ElementType.ALL) {
            // sale piano fino a un rosso pesante, con qualche sfarfallio
            int alpha = Math.min(150, rosso * 150 / 200);
            if (rosso > 200 && (rosso / 7) % 5 == 0) alpha = Math.max(40, alpha - 70);
            net.minecraft.client.gui.Gui.drawRect(0, 0, event.resolution.getScaledWidth(),
                    event.resolution.getScaledHeight(), alpha << 24 | 0xC00000);
        }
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
