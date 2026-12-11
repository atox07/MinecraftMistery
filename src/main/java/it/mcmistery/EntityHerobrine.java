package it.mcmistery;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** Herobrine: lontano, immobile, lascia tracce e svanisce se ti avvicini a meno di 5 blocchi. */
public class EntityHerobrine extends EntityLiving {
    private int vita;
    private int prossimaTraccia = 100;

    public EntityHerobrine(World world) {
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
        EntityPlayer p = worldObj.getClosestPlayerToEntity(this, 80.0D);
        if (p != null) {
            float yaw = (float) (Math.atan2(p.posZ - posZ, p.posX - posX) * 180.0D / Math.PI) - 90.0F;
            rotationYaw = rotationYawHead = renderYawOffset = yaw;
        }
        if (++vita > 1800 || (p != null && p.getDistanceToEntity(this) < 5.0F)) {
            svanisci();
            return;
        }
        if (--prossimaTraccia <= 0) {
            prossimaTraccia = 200 + rand.nextInt(300);
            traccia();
        }
    }

    private void svanisci() {
        ((WorldServer) worldObj).func_147487_a("largesmoke", posX, posY + 1.0D, posZ, 60, 0.3D, 0.8D, 0.3D, 0.02D);
        worldObj.playSoundAtEntity(this, "mob.endermen.portal", 1.0F, 0.5F);
        setDead();
    }

    private void traccia() {
        if (!worldObj.getGameRules().getGameRuleBooleanValue("mobGriefing")) return;
        int x = MathHelper.floor_double(posX), z = MathHelper.floor_double(posZ);
        switch (rand.nextInt(3)) {
            case 0: tunnel(x, z); break;
            case 1: piramide(x + rand.nextInt(11) - 5, z + rand.nextInt(11) - 5); break;
            default: senzaFoglie(x >> 4, z >> 4); break;
        }
    }

    private boolean scavabile(Block b) {
        return b != Blocks.bedrock && !b.getMaterial().isLiquid();
    }

    /** Pozzo 2x2 e poi un lungo tunnel 2x2. */
    private void tunnel(int x, int z) {
        int cima = worldObj.getTopSolidOrLiquidBlock(x, z);
        int y = Math.max(8, cima - 3);
        int dx = 0, dz = 0;
        switch (rand.nextInt(4)) {
            case 0: dx = 1; break;
            case 1: dx = -1; break;
            case 2: dz = 1; break;
            default: dz = -1; break;
        }
        for (int h = y; h <= cima + 1; h++) { // l'entrata
            scava(x, h, z);
        }
        int lunghezza = 24 + rand.nextInt(25);
        for (int i = 1; i <= lunghezza; i++) {
            int tx = x + dx * i, tz = z + dz * i;
            if (!worldObj.blockExists(tx, y, tz)) return;
            if (worldObj.getBlock(tx, y, tz).getMaterial().isLiquid()) return; // si ferma davanti all'acqua e alla lava
            scava(tx, y, tz);
        }
    }

    private void scava(int x, int y, int z) {
        for (int a = 0; a < 2; a++) {
            for (int b = 0; b < 2; b++) {
                for (int h = 0; h < 2; h++) {
                    int yy = y + h;
                    if (scavabile(worldObj.getBlock(x + a, yy, z + b))) {
                        worldObj.setBlockToAir(x + a, yy, z + b);
                    }
                }
            }
        }
    }

    /** Piramide di sabbia a gradoni. */
    private void piramide(int x, int z) {
        int base = worldObj.getTopSolidOrLiquidBlock(x, z);
        if (worldObj.getBlock(x, base - 1, z).getMaterial().isLiquid()) return;
        int raggio = 3;
        for (int livello = 0; raggio >= 0; livello++, raggio--) {
            for (int a = -raggio; a <= raggio; a++) {
                for (int b = -raggio; b <= raggio; b++) {
                    if (worldObj.isAirBlock(x + a, base + livello, z + b)) {
                        worldObj.setBlock(x + a, base + livello, z + b, Blocks.sand);
                    }
                }
            }
        }
    }

    /** In un intero chunk gli alberi restano senza foglie. */
    private void senzaFoglie(int cx, int cz) {
        for (int a = 0; a < 16; a++) {
            for (int b = 0; b < 16; b++) {
                for (int y = 55; y < 140; y++) {
                    int bx = cx * 16 + a, bz = cz * 16 + b;
                    Block bl = worldObj.getBlock(bx, y, bz);
                    if (bl == Blocks.leaves || bl == Blocks.leaves2) worldObj.setBlockToAir(bx, y, bz);
                }
            }
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (!worldObj.isRemote && source != DamageSource.outOfWorld && !isDead) svanisci();
        return false;
    }

    @Override
    public boolean writeToNBTOptional(NBTTagCompound nbt) {
        return false;
    }
}
