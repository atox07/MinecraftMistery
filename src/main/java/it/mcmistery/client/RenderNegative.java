package it.mcmistery.client;

import java.awt.image.BufferedImage;
import java.io.IOException;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;

/** Skin di Steve invertita. */
public class RenderNegative extends RenderBiped {
    private static final ResourceLocation STEVE = new ResourceLocation("textures/entity/steve.png");
    private ResourceLocation invertita;

    public RenderNegative() {
        super(new ModelBiped(0.0F), 0.5F);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityLiving entity) {
        // con il mondo in negativo l'intero schermo viene invertito: usando
        // Steve normale, lui risulta in negativo come tutto il resto
        if (NegativeOverlay.attivo) return STEVE;
        if (invertita == null) {
            try {
                Minecraft mc = Minecraft.getMinecraft();
                BufferedImage img = ImageIO.read(mc.getResourceManager().getResource(STEVE).getInputStream());
                BufferedImage out = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_ARGB);
                for (int x = 0; x < img.getWidth(); x++) {
                    for (int y = 0; y < img.getHeight(); y++) {
                        int c = img.getRGB(x, y);
                        out.setRGB(x, y, c & 0xFF000000 | ~c & 0xFFFFFF);
                    }
                }
                invertita = mc.getTextureManager().getDynamicTextureLocation("mcmistery_negative",
                        new DynamicTexture(out));
            } catch (IOException e) {
                return STEVE;
            }
        }
        return invertita;
    }
}
