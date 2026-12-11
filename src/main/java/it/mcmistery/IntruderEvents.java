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
    private static final int MIN_SECONDI = 1800; // ogni 30-40 minuti, a caso
    private static final int MAX_SECONDI = 2400;

    private final Random rand = new Random();
    private final Map<UUID, Integer> battito = new HashMap<UUID, Integer>();
    private final Map<UUID, Integer> attesa = new HashMap<UUID, Integer>();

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
            if (p.ticksExisted % 20 != 0) return;
            Integer secondi = attesa.get(p.getUniqueID());
            if (secondi == null) secondi = MIN_SECONDI + rand.nextInt(MAX_SECONDI - MIN_SECONDI + 1);
            if (--secondi > 0) {
                attesa.put(p.getUniqueID(), secondi);
            } else if (!presente(w)) {
                attesa.put(p.getUniqueID(), MIN_SECONDI + rand.nextInt(MAX_SECONDI - MIN_SECONDI + 1));
                battito.put(p.getUniqueID(), 0);
            } else {
                attesa.put(p.getUniqueID(), 60);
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
                    entra(w, x + 0.5D, y, z + 0.5D, rand.nextInt(6) == 0); // 1 volta su 6 e' gigante
                    return;
                }
            }
        }
    }

    static void entra(World w, double x, double y, double z, boolean gigante) {
        EntityIntruder e = new EntityIntruder(w);
        e.configura(gigante);
        e.setPosition(x, y, z);
        w.spawnEntityInWorld(e);
        for (Object o : w.playerEntities) {
            ((EntityPlayer) o).addChatMessage(new ChatComponentText("\u00a7eTheIntruder joined the game"));
        }
    }
}
