package it.mcmistery;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.projectile.EntityWitherSkull;
import net.minecraft.init.Items;
import net.minecraft.world.World;

/** Wither a 4 teste: come il Wither, con vita doppia e piu' teschi. */
public class EntityWither4 extends EntityWither {
    public EntityWither4(World world) {
        super(world);
        setSize(1.8F, 4.0F);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(600.0D);
    }

    @Override
    protected void updateAITasks() {
        super.updateAITasks();
        // func_82212_n = tick di invulnerabilita' iniziale
        if (func_82212_n() > 0 || ticksExisted % 25 != 0) return;
        EntityLivingBase t = getAttackTarget();
        if (t == null || !t.isEntityAlive() || !canEntityBeSeen(t)) return;

        // Una raffica in piu' da una delle due teste esterne, a turno
        double lato = (ticksExisted / 25) % 2 == 0 ? 1.6D : -1.6D;
        double rad = renderYawOffset * Math.PI / 180.0D;
        double x = posX + Math.cos(rad) * lato;
        double y = posY + 2.6D;
        double z = posZ + Math.sin(rad) * lato;
        EntityWitherSkull s = new EntityWitherSkull(worldObj, this,
                t.posX - x, t.posY + t.getEyeHeight() * 0.5D - y, t.posZ - z);
        if (rand.nextInt(8) == 0) s.setInvulnerable(true); // teschio blu
        s.posX = x;
        s.posY = y;
        s.posZ = z;
        worldObj.playAuxSFXAtEntity(null, 1014, (int) posX, (int) posY, (int) posZ, 0);
        worldObj.spawnEntityInWorld(s);
    }

    @Override
    protected void dropFewItems(boolean hitByPlayer, int looting) {
        dropItem(Items.nether_star, 2);
    }
}
