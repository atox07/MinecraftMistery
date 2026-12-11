package it.mcmistery;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

/** Compare, sibila per un secondo e mezzo ed elimina il suo bersaglio. */
public class EntityBloodCreeper extends EntityLiving {
    private int miccia = 30;
    private EntityPlayerMP bersaglio;
    /** true solo per l'apparizione al milione di blocchi (una volta per giocatore). */
    boolean naturale;

    public EntityBloodCreeper(World world) {
        super(world);
        setSize(0.6F, 1.7F);
        isImmuneToFire = true;
    }

    void punta(EntityPlayerMP p) {
        bersaglio = p;
    }

    @Override
    protected void updateEntityActionState() {}

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (worldObj.isRemote) return;
        if (bersaglio == null) {
            EntityPlayer p = worldObj.getClosestPlayerToEntity(this, 64.0D);
            if (p instanceof EntityPlayerMP) bersaglio = (EntityPlayerMP) p;
            return;
        }
        if (!bersaglio.isEntityAlive() || !worldObj.playerEntities.contains(bersaglio)) {
            setDead();
            return;
        }
        float yaw = (float) (Math.atan2(bersaglio.posZ - posZ, bersaglio.posX - posX) * 180.0D / Math.PI) - 90.0F;
        rotationYaw = rotationYawHead = renderYawOffset = yaw;
        if (miccia == 30) worldObj.playSoundAtEntity(this, "creeper.primed", 2.0F, 0.5F);
        if (--miccia <= 0) {
            BloodEvents.uccidi(bersaglio, naturale);
            boolean danni = worldObj.getGameRules().getGameRuleBooleanValue("mobGriefing");
            worldObj.createExplosion(this, posX, posY + 1.0D, posZ, 4.0F, danni);
            setDead();
        }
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
