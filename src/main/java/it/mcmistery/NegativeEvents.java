package it.mcmistery;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public class NegativeEvents {
    private static final int PROBABILITA = 10800; // 1 su N al secondo, circa 3 ore
    private final Random rand = new Random();
    private final Map<UUID, Integer> preludio = new HashMap<UUID, Integer>();

    @SubscribeEvent
    public void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP p = (EntityPlayerMP) event.player;
        World w = p.worldObj;
        if (p.dimension != 0 || !p.isEntityAlive() || p.getEntityData().getInteger("mcmisteryTunnel") == 2) {
            preludio.remove(p.getUniqueID());
            return;
        }
        Integer t = preludio.get(p.getUniqueID());
        if (t == null) {
            if (p.ticksExisted % 20 == 0 && rand.nextInt(PROBABILITA) == 0 && !presente(w)) {
                preludio.put(p.getUniqueID(), 0);
            }
            return;
        }
        // portale acuto e distorto per 6 secondi
        if (t % 10 == 0) w.playSoundAtEntity(p, "portal.trigger", 0.6F, 2.0F);
        if (t % 7 == 0) w.playSoundAtEntity(p, "portal.portal", 1.0F, 1.8F + rand.nextFloat() * 0.2F);
        if (t == 60) {
            p.addChatMessage(new ChatComponentText("<14.5.7.1.20.9.22> You must pay for what you have done."));
        }
        if (t < 120) {
            preludio.put(p.getUniqueID(), t + 1);
            return;
        }
        preludio.remove(p.getUniqueID());
        double rad = Math.toRadians(p.rotationYaw);
        int x = MathHelper.floor_double(p.posX - Math.sin(rad) * 6);
        int z = MathHelper.floor_double(p.posZ + Math.cos(rad) * 6);
        int base = MathHelper.floor_double(p.boundingBox.minY);
        double y = base;
        for (int k = base + 3; k >= base - 3; k--) {
            if (World.doesBlockHaveSolidTopSurface(w, x, k - 1, z) && w.isAirBlock(x, k, z)) {
                y = k;
                break;
            }
        }
        EntityNegative n = new EntityNegative(w);
        n.setPosition(x + 0.5D, y, z + 0.5D);
        w.spawnEntityInWorld(n);
    }

    private boolean presente(World w) {
        for (Object o : w.loadedEntityList) {
            if (o instanceof EntityNegative) return true;
        }
        return false;
    }
}
