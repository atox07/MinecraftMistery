package it.mcmistery;

import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public class EntityWhiteEnderman extends EntityMob {
    private static final int DURATA = 100;      // 5 secondi
    private static final int INTERVALLO = 9;    // 10 teletrasporti prima di quello finale
    private static final int ALTEZZA_NUVOLE = 140;

    // Stesso scatto dell'Enderman vanilla quando insegue
    private static final AttributeModifier SCATTO = new AttributeModifier(
            java.util.UUID.fromString("7a1d3c52-9b0e-4f6a-8c21-5e4b9d2f1a77"),
            "Scatto Enderman Bianco", 6.2D, 0).setSaved(false);

    private EntityPlayerMP vittima;
    private int timer;
    private int cooldown;

    public EntityWhiteEnderman(World world) {
        super(world);
        setSize(0.6F, 2.9F);
        stepHeight = 1.0F;
        isImmuneToFire = true; // fuoco e lava; l'acqua non gli fa nulla
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(60.0D);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.3D);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32.0D);
    }

    /** Spawn naturale rarissimo: passa solo 1 tentativo su 10. */
    @Override
    public boolean getCanSpawnHere() {
        return rand.nextInt(10) == 0 && super.getCanSpawnHere();
    }

    @Override
    public boolean isPushedByWater() {
        return false;
    }

    /** Attacca a vista, senza bisogno di essere guardato. */
    @Override
    protected Entity findPlayerToAttack() {
        EntityPlayer p = worldObj.getClosestVulnerablePlayerToEntity(this, 32.0D);
        return p != null && canEntityBeSeen(p) ? p : null;
    }

    @Override
    protected void attackEntity(Entity target, float distance) {
        if (vittima == null && cooldown == 0 && distance < 2.5F && target instanceof EntityPlayerMP) {
            EntityPlayerMP p = (EntityPlayerMP) target;
            if (p.isEntityAlive() && !p.capabilities.isCreativeMode) {
                vittima = p;
                timer = 0;
                p.mountEntity(null);
                p.closeScreen();
                McMistery.network.sendTo(new PacketGrab(getEntityId(), DURATA), p);
                playSound("mob.endermen.scream", 1.0F, 0.6F);
            }
        }
    }

    @Override
    public void onLivingUpdate() {
        if (!worldObj.isRemote) {
            IAttributeInstance velocita = getEntityAttribute(SharedMonsterAttributes.movementSpeed);
            velocita.removeModifier(SCATTO);
            if (entityToAttack != null && vittima == null) velocita.applyModifier(SCATTO);
        }
        super.onLivingUpdate();
        if (worldObj.isRemote) {
            for (int i = 0; i < 2; i++) {
                worldObj.spawnParticle("happyVillager", posX + (rand.nextDouble() - 0.5D),
                        posY + rand.nextDouble() * height, posZ + (rand.nextDouble() - 0.5D), 0, 0, 0);
            }
            return;
        }
        if (cooldown > 0) cooldown--;
        if (vittima == null) return;

        if (!isEntityAlive() || !vittima.isEntityAlive() || !worldObj.playerEntities.contains(vittima)
                || vittima.capabilities.isCreativeMode) {
            lascia();
            return;
        }

        timer++;
        getNavigator().clearPathEntity();
        motionX = motionY = motionZ = 0;
        fallDistance = 0;
        vittima.fallDistance = 0;

        if (timer >= DURATA) {
            lanciaDalCielo();
            return;
        }
        if (timer % INTERVALLO == 0 && timer <= INTERVALLO * 10) {
            teletrasportoACaso();
        }
        trattieni();
    }

    /** Tiene la vittima davanti a sé. */
    private void trattieni() {
        float rad = rotationYaw * (float) Math.PI / 180.0F;
        double x = posX - MathHelper.sin(rad) * 0.9D;
        double z = posZ + MathHelper.cos(rad) * 0.9D;
        vittima.motionX = vittima.motionY = vittima.motionZ = 0;
        vittima.setPositionAndUpdate(x, posY + 0.5D, z);
    }

    private void teletrasportoACaso() {
        for (int tentativo = 0; tentativo < 16; tentativo++) {
            int x = MathHelper.floor_double(posX) + rand.nextInt(65) - 32;
            int z = MathHelper.floor_double(posZ) + rand.nextInt(65) - 32;
            worldObj.getChunkFromBlockCoords(x, z);
            int y = worldObj.getTopSolidOrLiquidBlock(x, z);
            if (y > 0 && y < 250) {
                setPositionAndUpdate(x + 0.5D, y, z + 0.5D);
                worldObj.playSoundAtEntity(this, "mob.endermen.portal", 1.0F, 1.0F);
                return;
            }
        }
    }

    private void lanciaDalCielo() {
        EntityPlayerMP p = vittima;
        // cerca un punto sulla terraferma, cosi' l'acqua non salva il giocatore
        for (int i = 0; i < 10; i++) {
            teletrasportoACaso();
            if (!worldObj.getBlock(MathHelper.floor_double(posX), MathHelper.floor_double(posY) - 1,
                    MathHelper.floor_double(posZ)).getMaterial().isLiquid()) break;
        }
        double y = Math.max(ALTEZZA_NUVOLE, posY + 70);
        lascia();
        p.setPositionAndUpdate(posX, y, posZ);
        p.fallDistance = 0;
        worldObj.playSoundAtEntity(p, "mob.endermen.portal", 1.0F, 0.5F);
    }

    private void lascia() {
        if (vittima != null) {
            McMistery.network.sendTo(new PacketGrab(getEntityId(), 0), vittima);
        }
        vittima = null;
        cooldown = 200;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source == DamageSource.drown) return false;
        return super.attackEntityFrom(source, amount);
    }

    @Override
    public void onDeath(DamageSource source) {
        if (!worldObj.isRemote) lascia();
        super.onDeath(source);
    }

    @Override
    protected String getLivingSound() { return "mob.endermen.idle"; }

    @Override
    protected String getHurtSound() { return "mob.endermen.hit"; }

    @Override
    protected String getDeathSound() { return "mob.endermen.death"; }
}
