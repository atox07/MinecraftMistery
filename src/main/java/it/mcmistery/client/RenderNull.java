package it.mcmistery.client;

import java.awt.image.BufferedImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;

public class RenderNull extends RenderBiped {
    private ResourceLocation nero;

    public RenderNull() {
        super(new ModelBiped(), 0.5F);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityLiving entity) {
        if (nero == null) {
            BufferedImage img = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
            // lascia trasparente il secondo strato della testa
            for (int x = 0; x < 64; x++) {
                for (int y = 0; y < 32; y++) {
                    if (x < 32 || y >= 16) img.setRGB(x, y, 0xFF000000);
                }
            }
            nero = Minecraft.getMinecraft().getTextureManager()
                    .getDynamicTextureLocation("mcmistery_null", new DynamicTexture(img));
        }
        return nero;
    }
}
