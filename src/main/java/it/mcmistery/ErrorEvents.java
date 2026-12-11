package it.mcmistery;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.util.Arrays;
import java.util.Random;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public class ErrorEvents {
    private static final int PRIMA_VOLTA = 7200; // 1 su N al secondo: circa 2 ore
    private static final int DOPO = 900;         // poi circa ogni 15 minuti

    private final Random rand = new Random();

    /** Dati che restano anche dopo la morte e il rientro. */
    private static NBTTagCompound dati(EntityPlayer p) {
        NBTTagCompound tutto = p.getEntityData();
        NBTTagCompound salvati = tutto.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        tutto.setTag(EntityPlayer.PERSISTED_NBT_TAG, salvati);
        return salvati;
    }

    static void preso(EntityPlayerMP p) {
        if (dati(p).getInteger("errorTimer") == 0) {
            dati(p).setInteger("errorTimer", 120); // 6 secondi di glitch
            McMistery.network.sendTo(new PacketCrash(2), p);
        }
    }

    static void appari(EntityPlayerMP p) {
        World w = p.worldObj;
        double rad = Math.toRadians(p.rotationYaw);
        for (int i = 0; i < 20; i++) {
            int dist = 30 - i;
            int x = MathHelper.floor_double(p.posX - Math.sin(rad) * dist);
            int z = MathHelper.floor_double(p.posZ + Math.cos(rad) * dist);
            if (!w.blockExists(x, 64, z)) continue;
            int y = w.getTopSolidOrLiquidBlock(x, z);
            if (y <= 0 || Math.abs(y - p.posY) > 12) continue;
            EntityError e = new EntityError(w);
            e.setPosition(x + 0.5D, y, z + 0.5D);
            w.spawnEntityInWorld(e);
            dati(p).setBoolean("errorVisto", true);
            return;
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP p = (EntityPlayerMP) event.player;
        if (!p.isEntityAlive()) return;
        int timer = dati(p).getInteger("errorTimer");
        if (timer > 0) {
            dati(p).setInteger("errorTimer", timer - 1);
            if (timer == 1) punisci(p);
            return;
        }
        if (p.ticksExisted % 20 != 0 || p.dimension != 0 || p.capabilities.isCreativeMode
                || p.getEntityData().getInteger("mcmisteryTunnel") == 2) return;
        if (rand.nextInt(dati(p).getBoolean("errorVisto") ? DOPO : PRIMA_VOLTA) == 0) appari(p);
    }

    /** Inventario cancellato, teletrasporto lontano e finto errore. */
    private void punisci(EntityPlayerMP p) {
        Arrays.fill(p.inventory.mainInventory, null);
        Arrays.fill(p.inventory.armorInventory, null);
        p.inventory.setItemStack(null);
        p.inventory.markDirty();
        p.inventoryContainer.detectAndSendChanges();

        World w = p.worldObj;
        if (p.dimension == 0) {
            p.mountEntity(null);
            for (int i = 0; i < 10; i++) {
                double ang = rand.nextDouble() * Math.PI * 2;
                int dist = 1000 + rand.nextInt(2000);
                int x = MathHelper.floor_double(p.posX + Math.cos(ang) * dist);
                int z = MathHelper.floor_double(p.posZ + Math.sin(ang) * dist);
                w.getChunkFromBlockCoords(x, z);
                int y = w.getTopSolidOrLiquidBlock(x, z);
                boolean terra = y > 0 && !w.getBlock(x, y - 1, z).getMaterial().isLiquid();
                if (terra || i == 9) {
                    p.fallDistance = 0;
                    p.setPositionAndUpdate(x + 0.5D, Math.max(y, 64) + 0.5D, z + 0.5D);
                    break;
                }
            }
        }
        McMistery.network.sendTo(new PacketCrash(1), p);
    }
}
