package it.mcmistery;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/** Spawn raro: 5 secondi di battito cardiaco, poi compare davanti a te. */
public class IntruderEvents {
    private static final int PROBABILITA = 2400; // 1 su N al secondo, circa 40 minuti

    private final Random rand = new Random();
    private final Map<UUID, Integer> battito = new HashMap<UUID, Integer>();

    @SubscribeEvent
    public void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP p = (EntityPlayerMP) event.player;
        World w = p.worldObj;
        Integer t = battito.get(p.getUniqueID());
        if (w.provider.dimensionId != 0 || !p.isEntityAlive() || p.capabilities.isCreativeMode) {
            battito.remove(p.getUniqueID());
            return;
        }
        if (t == null) {
            if (p.ticksExisted % 20 == 0 && rand.nextInt(PROBABILITA) == 0 && !presente(w)) {
                battito.put(p.getUniqueID(), 0);
            }
            return;
        }
        // doppio colpo "tu-tum" ogni secondo
        if (t % 20 == 0) w.playSoundAtEntity(p, "note.bd", 2.0F, 0.5F);
        if (t % 20 == 5) w.playSoundAtEntity(p, "note.bd", 1.4F, 0.6F);
        if (t < 100) {
            battito.put(p.getUniqueID(), t + 1);
            return;
        }
        battito.remove(p.getUniqueID());
        appari(p);
    }

    private boolean presente(World w) {
        for (Object o : w.loadedEntityList) {
            if (o instanceof EntityIntruder) return true;
        }
        return false;
    }

    private void appari(EntityPlayerMP p) {
        World w = p.worldObj;
        double rad = Math.toRadians(p.rotationYaw);
        for (int dist = 6; dist >= 2; dist--) {
            int x = MathHelper.floor_double(p.posX - Math.sin(rad) * dist);
            int z = MathHelper.floor_double(p.posZ + Math.cos(rad) * dist);
            int base = MathHelper.floor_double(p.boundingBox.minY);
            for (int y = base + 2; y >= base - 3; y--) {
                if (World.doesBlockHaveSolidTopSurface(w, x, y - 1, z) && w.isAirBlock(x, y, z)
                        && w.isAirBlock(x, y + 1, z)) {
                    entra(w, x + 0.5D, y, z + 0.5D);
                    return;
                }
            }
        }
    }

    static void entra(World w, double x, double y, double z) {
        EntityIntruder e = new EntityIntruder(w);
        e.setPosition(x, y, z);
        w.spawnEntityInWorld(e);
        for (Object o : w.playerEntities) {
            ((EntityPlayer) o).addChatMessage(new ChatComponentText("\u00a7eTheIntruder joined the game"));
        }
    }
}
