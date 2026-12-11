package it.mcmistery.client;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

public class RenderFrostGirl extends RenderBiped {
    private static final ResourceLocation SKIN =
            new ResourceLocation("mcmistery:textures/entity/frostgirl.png");

    public RenderFrostGirl() {
        super(new ModelBiped(0.0F, 0.0F, 64, 32), 0.5F);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityLiving entity) {
        return SKIN;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float parziale) {
        GL11.glScalef(0.9375F, 0.9375F, 0.9375F);
    }
}
