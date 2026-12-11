package it.mcmistery;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.event.ServerChatEvent;

public class FrostEvents {
    private static final int PROBABILITA = 3600; // 1 su N al secondo, circa 1 ora
    private final Random rand = new Random();

    private static List<EntityFrostGirl> presenti(World w) {
        List<EntityFrostGirl> lista = new ArrayList<EntityFrostGirl>();
        for (Object o : w.loadedEntityList) {
            if (o instanceof EntityFrostGirl) lista.add((EntityFrostGirl) o);
        }
        return lista;
    }

    @SubscribeEvent
    public void onChat(ServerChatEvent event) {
        for (EntityFrostGirl f : presenti(event.player.worldObj)) {
            f.ascolta(event.message);
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP p = (EntityPlayerMP) event.player;
        if (p.ticksExisted % 20 != 0 || p.dimension != 0 || !p.isEntityAlive()
                || p.getEntityData().getInteger("mcmisteryTunnel") == 2
                || rand.nextInt(PROBABILITA) != 0 || !presenti(p.worldObj).isEmpty()) return;
        double rad = Math.toRadians(p.rotationYaw);
        int x = MathHelper.floor_double(p.posX - Math.sin(rad) * 6);
        int z = MathHelper.floor_double(p.posZ + Math.cos(rad) * 6);
        int base = MathHelper.floor_double(p.boundingBox.minY);
        for (int y = base + 3; y >= base - 3; y--) {
            if (World.doesBlockHaveSolidTopSurface(p.worldObj, x, y - 1, z)
                    && p.worldObj.isAirBlock(x, y, z) && p.worldObj.isAirBlock(x, y + 1, z)) {
                entra(p.worldObj, x + 0.5D, y, z + 0.5D);
                return;
            }
        }
    }

    static void entra(World w, double x, double y, double z) {
        // mezzanotte, senza cambiare il numero del giorno
        w.setWorldTime(w.getWorldTime() - w.getWorldTime() % 24000L + 18000L);
        EntityFrostGirl f = new EntityFrostGirl(w);
        f.setPosition(x, y, z);
        w.spawnEntityInWorld(f);
        for (Object o : w.playerEntities) {
            ((EntityPlayer) o).addChatMessage(new ChatComponentText("\u00a7eFrostGirl joined the game"));
        }
    }
}
