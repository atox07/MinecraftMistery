package it.mcmistery;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** ERROR: si avvicina a colpi di teletrasporto. Se lo vedi, scappa. */
public class EntityError extends EntityLiving {
    private int vita;

    public EntityError(World world) {
        super(world);
        setSize(0.6F, 1.8F);
        isImmuneToFire = true;
    }

    @Override
    protected void updateEntityActionState() {}

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (worldObj.isRemote) return;
        EntityPlayer p = worldObj.getClosestVulnerablePlayerToEntity(this, 80.0D);
        // dopo 45 secondi, o se sei abbastanza lontano, sei salvo
        if (++vita > 900 || (p == null && vita > 100)) {
            effetto();
            setDead();
            return;
        }
        if (p == null) return;
        float yaw = (float) (Math.atan2(p.posZ - posZ, p.posX - posX) * 180.0D / Math.PI) - 90.0F;
        rotationYaw = rotationYawHead = renderYawOffset = yaw;

        if (getDistanceToEntity(p) < 2.5F && p instanceof EntityPlayerMP) {
            ErrorEvents.preso((EntityPlayerMP) p);
            setDead();
            return;
        }
        if (vita % 25 == 0) teletrasportaVerso(p);
    }

    private void teletrasportaVerso(EntityPlayer p) {
        double distanza = getDistanceToEntity(p);
        double nuova = distanza < 6 ? 1.5D : distanza * 0.65D;
        double base = Math.atan2(posZ - p.posZ, posX - p.posX);
        for (int i = 0; i < 12; i++) {
            double ang = base + (rand.nextDouble() - 0.5D) * 1.2D;
            int x = MathHelper.floor_double(p.posX + Math.cos(ang) * nuova);
            int z = MathHelper.floor_double(p.posZ + Math.sin(ang) * nuova);
            int py = MathHelper.floor_double(p.boundingBox.minY);
            for (int y = py + 4; y >= py - 4; y--) {
                if (World.doesBlockHaveSolidTopSurface(worldObj, x, y - 1, z)
                        && worldObj.isAirBlock(x, y, z) && worldObj.isAirBlock(x, y + 1, z)) {
                    effetto();
                    setPositionAndUpdate(x + 0.5D, y, z + 0.5D);
                    worldObj.playSoundAtEntity(this, "mob.endermen.portal", 1.5F, 0.3F + rand.nextFloat() * 1.7F);
                    return;
                }
            }
        }
    }

    private void effetto() {
        ((WorldServer) worldObj).func_147487_a("witchMagic", posX, posY + 1.0D, posZ, 40, 0.3D, 0.8D, 0.3D, 0.1D);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source == DamageSource.outOfWorld) setDead();
        return false;
    }

    @Override
    public boolean writeToNBTOptional(NBTTagCompound nbt) {
        return false;
    }
}
