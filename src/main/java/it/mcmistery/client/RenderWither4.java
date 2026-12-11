package it.mcmistery.client;

import it.mcmistery.EntityWither4;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

public class RenderWither4 extends RenderLiving {
    private static final ResourceLocation NORMALE =
            new ResourceLocation("textures/entity/wither/wither.png");
    private static final ResourceLocation INVULNERABILE =
            new ResourceLocation("textures/entity/wither/wither_invulnerable.png");

    public RenderWither4() {
        super(new ModelWither4(), 1.0F);
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float parziale) {
        BossStatus.setBossStatus((EntityWither4) e, true);
        super.doRender(e, x, y, z, yaw, parziale);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        int t = ((EntityWither4) e).func_82212_n();
        return t > 0 && (t > 80 || t / 5 % 2 != 1) ? INVULNERABILE : NORMALE;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float parziale) {
        int t = ((EntityWither4) e).func_82212_n();
        float s = 2.0F;
        if (t > 0) s -= (t - parziale) / 220.0F * 0.5F;
        GL11.glScalef(s, s, s);
    }

}
