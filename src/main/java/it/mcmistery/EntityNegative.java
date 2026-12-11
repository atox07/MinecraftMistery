package it.mcmistery;

import java.util.List;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

/** 14.5.7.1.20.9.22.5 = N.E.G.A.T.I.V.E. Resta finche' non esci dal mondo. */
public class EntityNegative extends EntityCreature {
    private static final String[] NUMERI = {"14", "5", "7", "1", "20", "9", "22", "5"};
    private static final String[] FRASI = {
        "You must pay for what you have done.", "You can't undo it.", "Everything turns.",
        "There is no light on your side.", "Count the letters."};

    private int prossimaFrase = 600;

    public EntityNegative(World world) {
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
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(1.0D);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(48.0D);
    }

    /** Il nome muta ogni volta, entro i 16 caratteri di un gamertag. */
    private String nome() {
        int inizio = rand.nextInt(NUMERI.length);
        int passo = rand.nextBoolean() ? 1 : NUMERI.length - 1;
        String s = NUMERI[inizio];
        for (int i = 1; i < NUMERI.length; i++) {
            String n = NUMERI[(inizio + i * passo) % NUMERI.length];
            if (s.length() + n.length() + 1 > 16) break;
            s += "." + n;
        }
        return s;
    }

    private void scrivi(String testo) {
        for (Object o : worldObj.playerEntities) {
            ((EntityPlayer) o).addChatMessage(new ChatComponentText("<" + nome() + "> " + testo));
        }
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (worldObj.isRemote) return;
        EntityPlayer p = worldObj.getClosestPlayerToEntity(this, -1.0D);
        if (p == null) {
            setDead();
            return;
        }
        if (ticksExisted % 40 == 1) {
            for (Object o : worldObj.playerEntities) {
                McMistery.network.sendTo(new PacketCrash(3), (EntityPlayerMP) o);
            }
        }
        getLookHelper().setLookPositionWithEntity(p, 30.0F, 30.0F);
        double d = getDistanceToEntity(p);
        if (d > 40) {
            setPosition(p.posX + 6, p.posY + 1, p.posZ + 6);
        } else if (ticksExisted % 15 == 0) {
            // corre: vicino a te o in giro
            double x = d > 10 ? p.posX : posX + rand.nextInt(21) - 10;
            double z = d > 10 ? p.posZ : posZ + rand.nextInt(21) - 10;
            getNavigator().tryMoveToXYZ(x, d > 10 ? p.boundingBox.minY : posY, z, 0.36D);
        }
        uccidi();
        if (ticksExisted == 40) scrivi(FRASI[0]);
        if (--prossimaFrase <= 0) {
            scrivi(FRASI[rand.nextInt(FRASI.length)]);
            prossimaFrase = 500 + rand.nextInt(900);
        }
    }

    private void uccidi() {
        List<?> vicini = worldObj.getEntitiesWithinAABB(EntityLiving.class, boundingBox.expand(0.5D, 0.2D, 0.5D));
        for (Object o : vicini) {
            EntityLiving e = (EntityLiving) o;
            // le altre creature mistery sono risparmiate
            if (e == this || e.getClass().getName().startsWith("it.mcmistery")) continue;
            e.attackEntityFrom(DamageSource.causeMobDamage(this), 10000.0F);
        }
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
