package it.mcmistery.client;

import it.mcmistery.EntityIntruder;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

public class RenderIntruder extends RenderBiped {
    private static final ResourceLocation SKIN =
            new ResourceLocation("mcmistery:textures/entity/intruder.png");

    public RenderIntruder() {
        super(new ModelBiped(0.0F, 0.0F, 64, 64), 0.5F);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityLiving entity) {
        return SKIN;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float parziale) {
        float s = ((EntityIntruder) e).getScala() * 0.9375F; // come i giocatori
        GL11.glScalef(s, s, s);
    }
}
