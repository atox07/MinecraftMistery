package it.mcmistery;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

/** Fantoccio del regista: fissa il giocatore. Le azioni le decide M458Events. */
public class EntityM458 extends EntityLiving {
    public EntityM458(World world) {
        super(world);
        setSize(0.6F, 1.8F);
        isImmuneToFire = true;
        noClip = false;
    }

    @Override
    protected void updateEntityActionState() {}

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (worldObj.isRemote) return;
        EntityPlayer p = worldObj.getClosestPlayerToEntity(this, 64.0D);
        if (p == null) {
            if (ticksExisted > 200) setDead();
            return;
        }
        double dx = p.posX - posX, dz = p.posZ - posZ;
        rotationYaw = rotationYawHead = renderYawOffset = (float) (Math.atan2(dz, dx) * 180.0D / Math.PI) - 90.0F;
        double dy = (p.posY + p.getEyeHeight()) - (posY + 1.6D);
        rotationPitch = (float) -(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * 180.0D / Math.PI);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean writeToNBTOptional(NBTTagCompound nbt) {
        return false;
    }
}
