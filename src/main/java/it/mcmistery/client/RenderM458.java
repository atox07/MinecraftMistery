package it.mcmistery.client;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;

public class RenderM458 extends RenderBiped {
    private static final ResourceLocation SKIN =
            new ResourceLocation("mcmistery:textures/entity/m458.png");

    public RenderM458() {
        super(new ModelBiped(0.0F, 0.0F, 64, 64), 0.5F);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityLiving entity) {
        return SKIN;
    }
}
