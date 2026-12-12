package it.mcmistery.client;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import org.lwjgl.opengl.GL11;

/** Inverte i colori del mondo, a poco a poco, finche' non esci. */
public class NegativeOverlay {
    static volatile boolean attivo;
    private int eta;

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (Minecraft.getMinecraft().theWorld == null) attivo = false;
        eta = attivo ? Math.min(200, eta + 1) : 0;
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Pre event) {
        if (eta == 0 || event.type != RenderGameOverlayEvent.ElementType.ALL) return;
        float k = eta / 200.0F; // 10 secondi per diventare completamente negativo
        // in questo punto la proiezione e' ancora quella 3D: passo a quella 2D dello schermo
        Minecraft.getMinecraft().entityRenderer.setupOverlayRendering();
        double w = event.resolution.getScaledWidth_double();
        double h = event.resolution.getScaledHeight_double();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDepthMask(false);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_ONE_MINUS_DST_COLOR, GL11.GL_ONE_MINUS_SRC_COLOR);
        GL11.glColor4f(k, k, k, 1.0F);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.addVertex(0, h, 0);
        t.addVertex(w, h, 0);
        t.addVertex(w, 0, 0);
        t.addVertex(0, 0, 0);
        t.draw();
        GL11.glPopAttrib();
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }
}
