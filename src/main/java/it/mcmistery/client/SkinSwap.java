package it.mcmistery.client;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderPlayerEvent;

/** Durante il disegno del giocatore, sostituisce la sua skin con quella distrutta. */
public class SkinSwap {
    static final Set<Integer> ids = Collections.newSetFromMap(new ConcurrentHashMap<Integer, Boolean>());

    private static final ResourceLocation ORIGINE = new ResourceLocation("mcmistery:textures/entity/steve_rotto.png");
    private ResourceLocation rotta;
    private Field campo;
    private ResourceLocation salvata;

    private ResourceLocation texture() {
        if (rotta == null) {
            try {
                BufferedImage img = ImageIO.read(Minecraft.getMinecraft().getResourceManager()
                        .getResource(ORIGINE).getInputStream());
                // il modello dei giocatori in 1.7.10 usa 64x32: tengo la parte alta
                BufferedImage meta = img.getHeight() > 32 ? img.getSubimage(0, 0, 64, 32) : img;
                BufferedImage copia = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
                copia.getGraphics().drawImage(meta, 0, 0, null);
                rotta = Minecraft.getMinecraft().getTextureManager()
                        .getDynamicTextureLocation("mcmistery_steve_rotto", new DynamicTexture(copia));
            } catch (Exception e) {
                rotta = ORIGINE;
            }
        }
        return rotta;
    }

    /** Trova il campo privato della skin confrontandolo con getLocationSkin(). */
    private Field trova(AbstractClientPlayer p) {
        if (campo != null) return campo;
        ResourceLocation attuale = p.getLocationSkin();
        for (Field f : AbstractClientPlayer.class.getDeclaredFields()) {
            if (f.getType() != ResourceLocation.class || java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
            try {
                f.setAccessible(true);
                if (attuale != null && f.get(p) == attuale) {
                    campo = f;
                    return f;
                }
            } catch (Exception e) {
                // prova il prossimo
            }
        }
        return null;
    }

    @SubscribeEvent
    public void prima(RenderPlayerEvent.Pre event) {
        if (!ids.contains(event.entityPlayer.getEntityId()) || !(event.entityPlayer instanceof AbstractClientPlayer)) return;
        AbstractClientPlayer p = (AbstractClientPlayer) event.entityPlayer;
        Field f = trova(p);
        if (f == null) return;
        try {
            salvata = (ResourceLocation) f.get(p);
            f.set(p, texture());
        } catch (Exception e) {
            salvata = null;
        }
    }

    @SubscribeEvent
    public void dopo(RenderPlayerEvent.Post event) {
        if (salvata == null || !(event.entityPlayer instanceof AbstractClientPlayer) || campo == null) return;
        try {
            campo.set(event.entityPlayer, salvata);
        } catch (Exception e) {
            // niente
        }
        salvata = null;
    }
}
