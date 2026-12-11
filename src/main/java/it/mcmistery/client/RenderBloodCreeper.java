package it.mcmistery.client;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Random;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelCreeper;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

/** Usa bloodcreeper.png se presente, altrimenti aggiunge vene rosse al creeper vanilla. */
public class RenderBloodCreeper extends RenderLiving {
    private static final ResourceLocation SKIN =
            new ResourceLocation("mcmistery:textures/entity/bloodcreeper.png");
    private static final ResourceLocation VANILLA = new ResourceLocation("textures/entity/creeper/creeper.png");
    private ResourceLocation scelta;

    public RenderBloodCreeper() {
        super(new ModelCreeper(), 0.5F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        if (scelta == null) scelta = prepara();
        return scelta;
    }

    private ResourceLocation prepara() {
        Minecraft mc = Minecraft.getMinecraft();
        try {
            mc.getResourceManager().getResource(SKIN).getInputStream().close();
            return SKIN;
        } catch (IOException assente) {
            // nessuna skin personalizzata: la genero
        }
        try {
            BufferedImage in = ImageIO.read(mc.getResourceManager().getResource(VANILLA).getInputStream());
            int w = in.getWidth(), h = in.getHeight();
            BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            out.getGraphics().drawImage(in, 0, 0, null);
            Random r = new Random(666);
            for (int vena = 0; vena < w * h / 90; vena++) {
                int x = r.nextInt(w), y = r.nextInt(h);
                int rosso = 0x500000 + (r.nextInt(0x40) << 16);
                for (int passo = 0; passo < 9; passo++) {
                    // non copre i pixel trasparenti ne' il nero di occhi e bocca
                    int c = out.getRGB(x, y);
                    if ((c >>> 24) > 0 && (c >> 8 & 0xFF) > 40) out.setRGB(x, y, 0xFF000000 | rosso);
                    if (r.nextInt(3) == 0) x = Math.max(0, Math.min(w - 1, x + (r.nextBoolean() ? 1 : -1)));
                    else y = Math.min(h - 1, y + 1);
                }
            }
            return mc.getTextureManager().getDynamicTextureLocation("mcmistery_sangue", new DynamicTexture(out));
        } catch (IOException e) {
            return VANILLA;
        }
    }
}
