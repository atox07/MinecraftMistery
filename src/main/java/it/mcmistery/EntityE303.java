package it.mcmistery;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.effect.EntityLightningBolt;   // FIX: era EntityLightningStrike
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.DamageSource;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** Entity 303: "Make a wish". Brucia il letto e a volte spara fulmini. */
public class EntityE303 extends EntityLiving {
    /** Fulmine solo scenico: il danno lo faccio io, cosi' il messaggio di morte e' il mio. */
    public static class Fulmine extends EntityLightningBolt {   // FIX: era EntityLightningStrike
        private int eta;

        public Fulmine(World w, double x, double y, double z) {
            super(w, x, y, z);
        }

        @Override
        public void onUpdate() {
            if (++eta > 10) setDead();
        }
    }

    private static class MorteDaFulmine extends DamageSource {
        MorteDaFulmine() {
            super("mcmistery.fulmine303");
            setDamageBypassesArmor();
        }

        @Override
        public IChatComponent func_151519_b(EntityLivingBase morto) {
            return new ChatComponentText("\u00a74" + morto.getCommandSenderName()
                    + " was killed by Entity 303 with lightning");
        }
    }

    private int tick;
    private final boolean fulmini;
    private EntityPlayerMP bersaglio;

    public EntityE303(World world) {
        super(world);
        setSize(0.6F, 1.8F);
        isImmuneToFire = true;
        fulmini = rand.nextInt(3) == 0; // a volte, non sempre
    }

    @Override
    protected void updateEntityActionState() {}

    private void scrivi(String testo) {
        for (Object o : worldObj.playerEntities) {
            ((EntityPlayer) o).addChatMessage(new ChatComponentText("<Entity303> " + testo));
        }
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (worldObj.isRemote) return;
        if (bersaglio == null || !bersaglio.isEntityAlive()) {
            EntityPlayer p = worldObj.getClosestPlayerToEntity(this, 80.0D);
            if (!(p instanceof EntityPlayerMP)) {
                if (++tick > 200) setDead();
                return;
            }
            bersaglio = (EntityPlayerMP) p;
        }
        float yaw = (float) (Math.atan2(bersaglio.posZ - posZ, bersaglio.posX - posX) * 180.0D / Math.PI) - 90.0F;
        rotationYaw = rotationYawHead = renderYawOffset = yaw;
        tick++;

        if (tick == 40) scrivi("Make a wish");
        if (tick == 100) cartello();
        if (tick == 160) scrivi("303");
        if (tick == 220) cartello();
        if (tick == 280) incendiaLetto();
        if (fulmini && tick > 340 && tick <= 540 && tick % 6 == 0) fulmine();
        if (tick > (fulmini ? 560 : 340)) {
            ((WorldServer) worldObj).func_147487_a("largesmoke", posX, posY + 1.0D, posZ, 60, 0.3D, 0.8D, 0.3D, 0.02D);
            setDead();
        }
    }

    /** Un cartello con la frase, vicino al giocatore. */
    private void cartello() {
        if (!worldObj.getGameRules().getGameRuleBooleanValue("mobGriefing")) return;
        for (int i = 0; i < 20; i++) {
            int x = MathHelper.floor_double(bersaglio.posX) + rand.nextInt(13) - 6;
            int z = MathHelper.floor_double(bersaglio.posZ) + rand.nextInt(13) - 6;
            int y = MathHelper.floor_double(bersaglio.posY) + 2;
            for (; y > MathHelper.floor_double(bersaglio.posY) - 4; y--) {
                if (worldObj.isAirBlock(x, y, z) && World.doesBlockHaveSolidTopSurface(worldObj, x, y - 1, z)) {
                    worldObj.setBlock(x, y, z, Blocks.standing_sign, rand.nextInt(16), 3);
                    TileEntity te = worldObj.getTileEntity(x, y, z);
                    if (te instanceof TileEntitySign) {
                        String[] t = rand.nextBoolean() ? new String[] {"", "Make a wish", "", ""}
                                : new String[] {"", "303", "", ""};
                        System.arraycopy(t, 0, ((TileEntitySign) te).signText, 0, 4);
                        te.markDirty();
                        worldObj.markBlockForUpdate(x, y, z);
                    }
                    return;
                }
            }
        }
    }

    /** Fa esplodere il letto in cui rinasci e gli da' fuoco. */
    private void incendiaLetto() {
        ChunkCoordinates letto = bersaglio.getBedLocation(0);
        if (letto == null) return;
        worldObj.getChunkFromBlockCoords(letto.posX, letto.posZ);
        boolean danni = worldObj.getGameRules().getGameRuleBooleanValue("mobGriefing");
        worldObj.createExplosion(this, letto.posX + 0.5D, letto.posY + 0.5D, letto.posZ + 0.5D, 4.0F, danni);
        if (!danni) return;
        for (int i = 0; i < 30; i++) {
            int x = letto.posX + rand.nextInt(9) - 4;
            int z = letto.posZ + rand.nextInt(9) - 4;
            int y = letto.posY + rand.nextInt(5) - 2;
            if (worldObj.isAirBlock(x, y, z) && !worldObj.isAirBlock(x, y - 1, z)) {
                worldObj.setBlock(x, y, z, Blocks.fire);
            }
        }
    }

    private void fulmine() {
        boolean diretto = rand.nextInt(3) == 0;
        double x = bersaglio.posX + (diretto ? 0 : rand.nextInt(13) - 6);
        double z = bersaglio.posZ + (diretto ? 0 : rand.nextInt(13) - 6);
        double y = diretto ? bersaglio.posY : worldObj.getTopSolidOrLiquidBlock((int) x, (int) z);
        worldObj.addWeatherEffect(new Fulmine(worldObj, x, y, z));
        if (diretto) {
            bersaglio.hurtResistantTime = 0;
            bersaglio.attackEntityFrom(new MorteDaFulmine(), 6.0F);
            bersaglio.setFire(6);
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
