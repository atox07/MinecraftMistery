package it.mcmistery.client;

import it.mcmistery.EntityRedSteve;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;

public class RenderRedSteve extends RenderBiped {
    private static final ResourceLocation SKIN =
            new ResourceLocation("mcmistery:textures/entity/redsteve.png");

    public RenderRedSteve() {
        super(new ModelBiped(0.0F, 0.0F, 64, 64), 0.5F);
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float parziale) {
        if (((EntityRedSteve) e).getModo() != 2) {
            // fermo e senza muovere le gambe, anche mentre scivola verso di te
            e.limbSwingAmount = 0.0F;
            e.prevLimbSwingAmount = 0.0F;
        }
        super.doRender(e, x, y, z, yaw, parziale);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityLiving entity) {
        return SKIN;
    }
}
