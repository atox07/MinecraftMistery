package it.mcmistery.client;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import it.mcmistery.EntityFrostGirl;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import org.lwjgl.opengl.GL11;

/** Finche' FrostGirl e' nel mondo, disegna una luna 3 volte piu' grande sopra quella vera. */
public class BigMoon {
    private static final ResourceLocation LUNA = new ResourceLocation("textures/environment/moon_phases.png");

    @SubscribeEvent
    public void onRender(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.theWorld.provider.dimensionId != 0) return;
        boolean presente = false;
        for (Object o : mc.theWorld.loadedEntityList) {
            if (o instanceof EntityFrostGirl) {
                presente = true;
                break;
            }
        }
        if (!presente) return;

        double d = mc.gameSettings.renderDistanceChunks * 16 * 1.4D;
        double s = 60.0D * d / 100.0D;
        int fase = mc.theWorld.getMoonPhase();
        double u0 = (fase % 4) / 4.0D, u1 = u0 + 0.25D;
        double v0 = (fase / 4 % 2) / 2.0D, v1 = v0 + 0.5D;

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glPushMatrix();
        GL11.glDisable(GL11.GL_FOG);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glDepthMask(false);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glRotatef(-90.0F, 0.0F, 1.0F, 0.0F);
        GL11.glRotatef(mc.theWorld.getCelestialAngle(event.partialTicks) * 360.0F, 1.0F, 0.0F, 0.0F);
        mc.getTextureManager().bindTexture(LUNA);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.addVertexWithUV(-s, -d, s, u1, v1);
        t.addVertexWithUV(s, -d, s, u0, v1);
        t.addVertexWithUV(s, -d, -s, u0, v0);
        t.addVertexWithUV(-s, -d, -s, u1, v0);
        t.draw();
        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }
}
