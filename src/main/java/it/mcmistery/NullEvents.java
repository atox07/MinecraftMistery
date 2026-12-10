package it.mcmistery;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public class NullEvents {
    // Probabilita' al secondo: 1 su N (in media)
    private static final int APPARIZIONE = 1200; // circa 20 minuti
    private static final int TRACCIA = 900;      // circa 15 minuti
    private static final int ZONA_NERA = 2400;   // circa 40 minuti

    private static final String[][] CARTELLI = {
        {"", "null", "", ""},
        {"", "null", "null", ""},
        {"AIUTO", "sono bloccato", "lui mi tiene qui", "- Herobrine"},
        {"non guardarlo", "mi ha cancellato", "", "- Herobrine"},
        {"liberami", "", "", "- H"},
    };

    private final Random rand = new Random();

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP p = (EntityPlayerMP) event.player;
        World w = p.worldObj;
        if (p.ticksExisted % 20 != 0 || w.provider.dimensionId != 0 || !p.isEntityAlive()) return;

        // Zona senza luce: vicino ai blocchi neri non si vede piu'
        int px = MathHelper.floor_double(p.posX);
        int py = MathHelper.floor_double(p.boundingBox.minY);
        int pz = MathHelper.floor_double(p.posZ);
        if (w.getBlock(px, py - 1, pz) == McMistery.bloccoNullo) {
            p.addPotionEffect(new PotionEffect(Potion.blindness.id, 60, 0, true));
        }

        if (rand.nextInt(APPARIZIONE) == 0) appari(p);
        if (rand.nextInt(TRACCIA) == 0) traccia(p);
        if (rand.nextInt(ZONA_NERA) == 0) zonaNera(p);
    }

    private void appari(EntityPlayerMP p) {
        World w = p.worldObj;
        EntityNull n = new EntityNull(w);
        if (rand.nextInt(10) == 0) { // 1 apparizione su 10 e' un jumpscare
            n.jumpscare(p);
            w.spawnEntityInWorld(n);
            return;
        }
        for (int i = 0; i < 20; i++) {
            // ai margini della visuale, tra 28 e 48 blocchi
            double rad = Math.toRadians(p.rotationYaw + rand.nextInt(121) - 60);
            double dist = 28 + rand.nextInt(21);
            int x = MathHelper.floor_double(p.posX - Math.sin(rad) * dist);
            int z = MathHelper.floor_double(p.posZ + Math.cos(rad) * dist);
            if (!w.blockExists(x, 64, z)) continue;
            int y = w.getTopSolidOrLiquidBlock(x, z);
            if (y <= 0 || w.getBlock(x, y - 1, z).getMaterial().isLiquid()) continue;
            n.setPosition(x + 0.5D, y, z + 0.5D);
            if (n.canEntityBeSeen(p)) {
                w.spawnEntityInWorld(n);
                return;
            }
        }
    }

    private void traccia(EntityPlayerMP p) {
        World w = p.worldObj;
        boolean torcia = rand.nextBoolean();
        for (int i = 0; i < 200; i++) {
            int x = MathHelper.floor_double(p.posX) + rand.nextInt(49) - 24;
            int z = MathHelper.floor_double(p.posZ) + rand.nextInt(49) - 24;
            int y = MathHelper.floor_double(p.posY) + rand.nextInt(9) - 3;
            if (!w.blockExists(x, y, z) || p.getDistanceSq(x, y, z) < 64) continue;
            if (torcia) {
                Block b = w.getBlock(x, y, z);
                if (b != Blocks.log && b != Blocks.log2) continue;
                int[][] lati = {{1, 0, 1}, {-1, 0, 2}, {0, 1, 3}, {0, -1, 4}};
                int[] l = lati[rand.nextInt(4)];
                if (w.isAirBlock(x + l[0], y, z + l[1])) {
                    w.setBlock(x + l[0], y, z + l[1], Blocks.redstone_torch, l[2], 3);
                    return;
                }
            } else if (w.isAirBlock(x, y, z) && naturale(w.getBlock(x, y - 1, z))) {
                w.setBlock(x, y, z, Blocks.standing_sign, rand.nextInt(16), 3);
                TileEntity te = w.getTileEntity(x, y, z);
                if (te instanceof TileEntitySign) {
                    String[] testo = CARTELLI[rand.nextInt(CARTELLI.length)];
                    System.arraycopy(testo, 0, ((TileEntitySign) te).signText, 0, 4);
                    te.markDirty();
                    w.markBlockForUpdate(x, y, z);
                }
                return;
            }
        }
    }

    /** Macchia nera nel terreno: sostituisce solo blocchi naturali. */
    private void zonaNera(EntityPlayerMP p) {
        World w = p.worldObj;
        double ang = rand.nextDouble() * Math.PI * 2;
        int cx = MathHelper.floor_double(p.posX + Math.cos(ang) * 32);
        int cz = MathHelper.floor_double(p.posZ + Math.sin(ang) * 32);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (dx * dx + dz * dz > 5 + rand.nextInt(6) || !w.blockExists(cx + dx, 64, cz + dz)) continue;
                int y = w.getTopSolidOrLiquidBlock(cx + dx, cz + dz) - 1;
                if (y > 0 && naturale(w.getBlock(cx + dx, y, cz + dz))) {
                    w.setBlock(cx + dx, y, cz + dz, McMistery.bloccoNullo, 0, 3);
                }
            }
        }
    }

    private boolean naturale(Block b) {
        Material m = b.getMaterial();
        return b == Blocks.grass || b == Blocks.dirt || b == Blocks.stone
                || (m == Material.sand && b.isOpaqueCube());
    }
}
