package it.mcmistery.client;

import java.awt.image.BufferedImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

/** Due teste grandi al centro e due piccole ai lati, spalle allargate. */
public class ModelWither4 extends ModelBase {
    private final ModelRenderer spalle, costole, coda;
    private final ModelRenderer[] teste = new ModelRenderer[4];
    private ResourceLocation facciaRossa, facciaClassica;

    public ModelWither4() {
        textureWidth = 64;
        textureHeight = 64;
        spalle = new ModelRenderer(this, 0, 16);
        spalle.addBox(-10.0F, 3.9F, -0.5F, 20, 3, 3);

        costole = new ModelRenderer(this).setTextureSize(64, 64);
        costole.setRotationPoint(-2.0F, 6.9F, -0.5F);
        costole.setTextureOffset(0, 22).addBox(0.0F, 0.0F, 0.0F, 3, 10, 3);
        costole.setTextureOffset(24, 22).addBox(-4.0F, 1.5F, 0.5F, 11, 2, 2);
        costole.setTextureOffset(24, 22).addBox(-4.0F, 4.0F, 0.5F, 11, 2, 2);
        costole.setTextureOffset(24, 22).addBox(-4.0F, 6.5F, 0.5F, 11, 2, 2);

        coda = new ModelRenderer(this, 12, 22);
        coda.addBox(0.0F, 0.0F, 0.0F, 3, 6, 3);

        for (int i = 0; i < 4; i++) {
            if (i == 1 || i == 2) {
                teste[i] = new ModelRenderer(this, 0, 0).setTextureSize(32, 16);
                teste[i].addBox(-4.0F, -4.0F, -4.0F, 8, 8, 8, -0.35F);
            } else {
                teste[i] = new ModelRenderer(this, 0, 0).setTextureSize(24, 12);
                teste[i].addBox(-3.0F, -3.0F, -3.0F, 6, 6, 6, 0.6F);
            }
        }
        // Misure prese dall'immagine di riferimento
        teste[0].setRotationPoint(-12.0F, 2.5F, 0.0F);
        teste[1].setRotationPoint(-4.0F, 0.5F, -0.5F);
        teste[2].setRotationPoint(4.0F, 0.5F, -0.5F);
        teste[3].setRotationPoint(12.0F, 2.5F, 0.0F);
        teste[1].rotateAngleZ = -0.17F; // le teste centrali sono inclinate
        teste[2].rotateAngleZ = 0.17F;
    }

    /** Disegna la faccia (occhi e bocca) sul davanti di un cubo nero. */
    private ResourceLocation faccia(String nome, int lato, int rigaOcchi, int colOcchio, int rigaBocca, int colore) {
        BufferedImage img = new BufferedImage(lato * 4, lato * 2, BufferedImage.TYPE_INT_ARGB);
        java.util.Random r = new java.util.Random(lato);
        for (int x = 0; x < lato * 4; x++) {
            for (int y = 0; y < lato * 2; y++) {
                int g = 16 + r.nextInt(20);
                if (y == lato + 1) g += 14; // fascia piu' chiara sulla fronte
                img.setRGB(x, y, 0xFF000000 | g << 16 | g << 8 | g);
            }
        }
        for (int i = 0; i < 2; i++) {
            img.setRGB(lato + colOcchio + i, lato + rigaOcchi, colore);
            img.setRGB(lato * 2 - colOcchio - 1 - i, lato + rigaOcchi, colore);
        }
        for (int x = lato / 2 - 2; x < lato / 2 + 2; x++) {
            img.setRGB(lato + x, lato + rigaBocca, 0xFF7C7C7C);
        }
        return Minecraft.getMinecraft().getTextureManager()
                .getDynamicTextureLocation("mcmistery_" + nome, new DynamicTexture(img));
    }

    @Override
    public void render(Entity e, float limb, float amount, float age, float yaw, float pitch, float scala) {
        for (ModelRenderer t : teste) {
            t.rotateAngleY = yaw / 57.29578F;
            t.rotateAngleX = pitch / 57.29578F;
        }
        float onda = MathHelper.cos(age * 0.1F);
        costole.rotateAngleX = (0.065F + 0.05F * onda) * (float) Math.PI;
        coda.setRotationPoint(-2.0F, 6.9F + MathHelper.cos(costole.rotateAngleX) * 10.0F,
                -0.5F + MathHelper.sin(costole.rotateAngleX) * 10.0F);
        coda.rotateAngleX = (0.265F + 0.1F * onda) * (float) Math.PI;

        spalle.render(scala);
        costole.render(scala);
        coda.render(scala);

        // le teste usano texture proprie, quindi vanno disegnate dopo il corpo
        if (facciaRossa == null) {
            facciaRossa = faccia("testa_rossa", 8, 4, 1, 6, 0xFFB01010);
            facciaClassica = faccia("testa_classica", 6, 2, 0, 4, 0xFF8C8C8C);
        }
        Minecraft.getMinecraft().getTextureManager().bindTexture(facciaRossa);
        teste[1].render(scala);
        teste[2].render(scala);
        Minecraft.getMinecraft().getTextureManager().bindTexture(facciaClassica);
        teste[0].render(scala);
        teste[3].render(scala);
    }
}
