package it.mcmistery;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.util.Random;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public class HeroEvents {
    private static final int PROBABILITA = 10800; // 1 su N al secondo, circa 3 ore
    private static final Random rand = new Random();   // FIX: aggiunto static

    @SubscribeEvent
    public void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP p = (EntityPlayerMP) event.player;
        World w = p.worldObj;
        if (p.ticksExisted % 20 != 0 || p.dimension != 0 || !p.isEntityAlive()
                || p.getEntityData().getInteger("mcmisteryTunnel") == 2
                || rand.nextInt(PROBABILITA) != 0) return;
        for (Object o : w.loadedEntityList) {
            if (o instanceof EntityHerobrine) return;
        }
        spawna(p);
    }

    static boolean spawna(EntityPlayerMP p) {
        World w = p.worldObj;
        for (int i = 0; i < 25; i++) {
            double rad = Math.toRadians(p.rotationYaw + rand.nextInt(101) - 50);
            double dist = 45 + rand.nextInt(26);
            int x = MathHelper.floor_double(p.posX - Math.sin(rad) * dist);
            int z = MathHelper.floor_double(p.posZ + Math.cos(rad) * dist);
            if (!w.blockExists(x, 64, z)) continue;
            int y = w.getTopSolidOrLiquidBlock(x, z);
            if (y <= 0 || w.getBlock(x, y - 1, z).getMaterial().isLiquid()) continue;
            EntityHerobrine h = new EntityHerobrine(w);
            h.setPosition(x + 0.5D, y, z + 0.5D);
            if (h.canEntityBeSeen(p)) {
                w.spawnEntityInWorld(h);
                return true;
            }
        }
        return false;
    }
}
