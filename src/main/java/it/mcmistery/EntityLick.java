package it.mcmistery;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

/** Lick: ti insegue finche' non ti uccide. Ha moltissima vita. */
public class EntityLick extends EntityCreature {
    private int pausaAttacco = 30;

    public EntityLick(World world) {
        super(world);
        setSize(0.6F, 1.8F);
        stepHeight = 1.0F;
        tasks.addTask(0, new EntityAISwimming(this));
    }

    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(1000.0D);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(1.0D);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(64.0D);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(1.0D);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        updateArmSwingProgress();
        if (worldObj.isRemote) return;
        if (getHealth() < getMaxHealth()) heal(0.05F); // quasi niente lo scalfisce
        EntityPlayer p = worldObj.getClosestVulnerablePlayerToEntity(this, 64.0D);
        if (p == null) {
            if (ticksExisted > 400) setDead();
            return;
        }
        getLookHelper().setLookPositionWithEntity(p, 40.0F, 40.0F);
        double d = getDistanceToEntity(p);
        if (d > 40) {
            setPosition(p.posX + (rand.nextBoolean() ? 6 : -6), p.posY + 1, p.posZ + 6);
        } else if (ticksExisted % 8 == 0) {
            getNavigator().tryMoveToEntityLiving(p, 0.36D); // circa 5.5 blocchi al secondo
        }
        if (pausaAttacco > 0) pausaAttacco--;
        if (pausaAttacco == 0 && d < 2.3D && canEntityBeSeen(p)) {
            swingItem();
            // danno variabile: spesso poco, ogni tanto moltissimo
            float danno = rand.nextInt(10) < 3 ? 10.0F + rand.nextInt(11) : 1.0F + rand.nextInt(4);
            p.attackEntityFrom(DamageSource.causeMobDamage(this), danno);
            pausaAttacco = 15 + rand.nextInt(25);
        }
    }

    @Override
    public boolean writeToNBTOptional(NBTTagCompound nbt) {
        return false;
    }
}
