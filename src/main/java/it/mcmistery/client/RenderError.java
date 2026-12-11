package it.mcmistery.client;

import java.awt.Graphics2D;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;

/** Skin corrotta a strisce colorate, che cambia di continuo. */
public class RenderError extends RenderBiped {
    private static final int[] COLORI = {
        0xFF1030, 0x1010E0, 0xFF10FF, 0x20FF30, 0x20FFFF, 0xFFFF20, 0x700080};
    private final ResourceLocation[] fotogrammi = new ResourceLocation[6];

    public RenderError() {
        super(new ModelBiped(0.0F), 0.5F);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityLiving entity) {
        int n = (entity.ticksExisted / 5) % fotogrammi.length;
        if (fotogrammi[n] == null) {
            BufferedImage img = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
            Random r = new Random(n * 31L + 7);
            Graphics2D g = img.createGraphics();
            g.setColor(new Color(0x700080));
            g.fillRect(0, 0, 32, 32);
            g.fillRect(32, 16, 32, 16);
            for (int i = 0; i < 260; i++) {
                g.setColor(new Color(COLORI[r.nextInt(COLORI.length)]));
                boolean largo = r.nextBoolean();
                int x = r.nextInt(64);
                int y = r.nextInt(32);
                if (x >= 32 && y < 16) continue; // strato del cappello trasparente
                g.fillRect(x, y, largo ? 2 + r.nextInt(7) : 1, largo ? 1 : 2 + r.nextInt(5));
            }
            g.dispose();
            fotogrammi[n] = Minecraft.getMinecraft().getTextureManager()
                    .getDynamicTextureLocation("mcmistery_error" + n, new DynamicTexture(img));
        }
        return fotogrammi[n];
    }
}
