package it.mcmistery;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** NULL: osserva da lontano e sparisce se ti avvicini. */
public class EntityNull extends EntityLiving {
    private int vita;
    private int conto;
    private EntityPlayerMP bersaglio;

    public EntityNull(World world) {
        super(world);
        setSize(0.6F, 1.8F);
        isImmuneToFire = true;
    }

    /** Si piazza davanti al giocatore e dopo un secondo fa il finto crash. */
    public void jumpscare(EntityPlayerMP p) {
        float rad = p.rotationYaw * (float) Math.PI / 180.0F;
        setPosition(p.posX - MathHelper.sin(rad) * 1.3D, p.boundingBox.minY, p.posZ + MathHelper.cos(rad) * 1.3D);
        bersaglio = p;
        conto = 20;
        guarda(p);
    }

    private void guarda(EntityPlayer p) {
        float yaw = (float) (Math.atan2(p.posZ - posZ, p.posX - posX) * 180.0D / Math.PI) - 90.0F;
        rotationYaw = rotationYawHead = renderYawOffset = yaw;
    }

    @Override
    protected void updateEntityActionState() {}

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (worldObj.isRemote) return;
        if (bersaglio != null) {
            guarda(bersaglio);
            motionY = 0;
            if (--conto <= 0) {
                if (bersaglio.isEntityAlive()) McMistery.network.sendTo(new PacketCrash(), bersaglio);
                setDead();
            }
            return;
        }
        EntityPlayer p = worldObj.getClosestPlayerToEntity(this, 64.0D);
        if (p != null) guarda(p);
        if (++vita > 1200 || (p != null && p.getDistanceToEntity(this) < 16.0F)) svanisci();
    }

    private void svanisci() {
        ((WorldServer) worldObj).func_147487_a("largesmoke", posX, posY + 1.0D, posZ, 60, 0.3D, 0.8D, 0.3D, 0.02D);
        worldObj.playSoundAtEntity(this, "mob.endermen.portal", 1.0F, 0.5F);
        setDead();
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (!worldObj.isRemote && bersaglio == null && !isDead) svanisci();
        return false;
    }

    /** Non viene salvato nel mondo. */
    @Override
    public boolean writeToNBTOptional(NBTTagCompound nbt) {
        return false;
    }
}
