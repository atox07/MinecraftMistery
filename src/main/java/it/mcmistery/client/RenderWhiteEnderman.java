package it.mcmistery.client;

import java.awt.image.BufferedImage;
import java.io.IOException;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelEnderman;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/** Crea le texture a partire da quelle vanilla: corpo invertito, occhi verdi. */
public class RenderWhiteEnderman extends RenderLiving {
    private ResourceLocation body;
    private ResourceLocation eyes;

    public RenderWhiteEnderman() {
        super(new ModelEnderman(), 0.5F);
        setRenderPassModel(new ModelEnderman());
    }

    private ResourceLocation recolor(String file, boolean green) {
        Minecraft mc = Minecraft.getMinecraft();
        ResourceLocation source = new ResourceLocation("textures/entity/enderman/" + file + ".png");
        try {
            BufferedImage in = ImageIO.read(mc.getResourceManager().getResource(source).getInputStream());
            BufferedImage out = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for (int x = 0; x < in.getWidth(); x++) {
                for (int y = 0; y < in.getHeight(); y++) {
                    int argb = in.getRGB(x, y);
                    int alpha = argb & 0xFF000000;
                    int rgb = green ? 0x00E640 : (~argb & 0x00FFFFFF);
                    out.setRGB(x, y, alpha | rgb);
                }
            }
            return mc.getTextureManager().getDynamicTextureLocation("mcmistery_" + file, new DynamicTexture(out));
        } catch (IOException e) {
            return source;
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        if (body == null) body = recolor("enderman", false);
        return body;
    }

    @Override
    protected int shouldRenderPass(EntityLivingBase entity, int pass, float partialTicks) {
        if (pass != 0) return -1;
        if (eyes == null) eyes = recolor("enderman_eyes", true);
        bindTexture(eyes);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_LIGHTING);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        return 1;
    }
}
