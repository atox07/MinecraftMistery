package it.mcmistery;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

public class LickEvents {
    private static final Random rand = new Random();
    private static final int SEGNO = 1200;       // un segno circa ogni 20 minuti
    private static final int CROCE = 4;          // 1 segno su 4 e' una croce, gli altri una L
    private static final int APPARE = 6;         // 1 segno su 6 e' seguito dalla sua comparsa

    private final Map<UUID, Integer> arrivo = new HashMap<UUID, Integer>();

    private static boolean libero(EntityPlayerMP p) {
        return p.dimension == 0 && p.isEntityAlive() && !p.capabilities.isCreativeMode
                && p.getEntityData().getInteger("mcmisteryTunnel") != 2;
    }

    @SubscribeEvent
    public void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP p = (EntityPlayerMP) event.player;
        if (p.ticksExisted % 20 != 0 || !libero(p)) return;
        Integer t = arrivo.get(p.getUniqueID());
        if (t != null) {
            if (t <= 1) {
                arrivo.remove(p.getUniqueID());
                appariDietro(p);
            } else {
                arrivo.put(p.getUniqueID(), t - 1);
            }
            return;
        }
        if (rand.nextInt(SEGNO) != 0) return;
        segno(p, rand.nextInt(CROCE) == 0);
        cartelliVuoti(p);
        if (rand.nextInt(APPARE) == 0 && !presente(p.worldObj)) {
            arrivo.put(p.getUniqueID(), 20 + rand.nextInt(40)); // da 20 a 60 secondi dopo
        }
    }

    private boolean presente(World w) {
        for (Object o : w.loadedEntityList) {
            if (o instanceof EntityLick) return true;
        }
        return false;
    }

    /** L o croce di blocchi bianchi sul terreno. */
    static void segno(EntityPlayerMP p, boolean croce) {
        World w = p.worldObj;
        if (!w.getGameRules().getGameRuleBooleanValue("mobGriefing")) return;
        double ang = rand.nextDouble() * Math.PI * 2;
        int cx = MathHelper.floor_double(p.posX + Math.cos(ang) * (14 + rand.nextInt(16)));
        int cz = MathHelper.floor_double(p.posZ + Math.sin(ang) * (14 + rand.nextInt(16)));
        int rot = rand.nextInt(4);
        for (int i = 0; i < 7; i++) piazza(w, cx, cz, 0, i, rot);
        if (croce) {
            for (int j = -2; j <= 2; j++) if (j != 0) piazza(w, cx, cz, j, 2, rot);
        } else {
            for (int j = 1; j <= 3; j++) piazza(w, cx, cz, j, 0, rot);
        }
    }

    private static void piazza(World w, int cx, int cz, int u, int v, int rot) {
        int x = cx, z = cz;
        switch (rot) {
            case 0: x += u; z += v; break;
            case 1: x += v; z -= u; break;
            case 2: x -= u; z -= v; break;
            default: x -= v; z += u; break;
        }
        if (!w.blockExists(x, 64, z)) return;
        int y = w.getTopSolidOrLiquidBlock(x, z) - 1;
        Block b = w.getBlock(x, y, z);
        if (y > 0 && !b.getMaterial().isLiquid() && b.isOpaqueCube()) w.setBlock(x, y, z, Blocks.wool, 0, 3);
    }

    /** Qualche cartello senza scritte. */
    private void cartelliVuoti(EntityPlayerMP p) {
        World w = p.worldObj;
        if (!w.getGameRules().getGameRuleBooleanValue("mobGriefing") || rand.nextBoolean()) return;
        for (int n = 1 + rand.nextInt(3); n > 0; n--) {
            for (int i = 0; i < 20; i++) {
                int x = MathHelper.floor_double(p.posX) + rand.nextInt(25) - 12;
                int z = MathHelper.floor_double(p.posZ) + rand.nextInt(25) - 12;
                if (!w.blockExists(x, 64, z)) continue;
                int y = w.getTopSolidOrLiquidBlock(x, z);
                if (w.isAirBlock(x, y, z) && w.getBlock(x, y - 1, z).isOpaqueCube()) {
                    w.setBlock(x, y, z, Blocks.standing_sign, rand.nextInt(16), 3);
                    break;
                }
            }
        }
    }

    static boolean appariDietro(EntityPlayerMP p) {
        World w = p.worldObj;
        double rad = Math.toRadians(p.rotationYaw);
        for (int dist = 6; dist >= 3; dist--) {
            int x = MathHelper.floor_double(p.posX + Math.sin(rad) * dist);
            int z = MathHelper.floor_double(p.posZ - Math.cos(rad) * dist);
            int base = MathHelper.floor_double(p.boundingBox.minY);
            for (int y = base + 3; y >= base - 3; y--) {
                if (World.doesBlockHaveSolidTopSurface(w, x, y - 1, z) && w.isAirBlock(x, y, z)
                        && w.isAirBlock(x, y + 1, z)) {
                    EntityLick l = new EntityLick(w);
                    l.setPosition(x + 0.5D, y, z + 0.5D);
                    w.spawnEntityInWorld(l);
                    l.setHealth(l.getMaxHealth());
                    return true;
                }
            }
        }
        return false;
    }

    /** Il colpo mortale di Lick non uccide: schermo nero, esci, e al rientro sei lontano e senza nulla. */
    @SubscribeEvent
    public void onHurt(LivingHurtEvent event) {
        if (!(event.entityLiving instanceof EntityPlayerMP) || !(event.source.getEntity() instanceof EntityLick)) return;
        EntityPlayerMP p = (EntityPlayerMP) event.entityLiving;
        if (p.getHealth() > event.ammount) return;
        event.setCanceled(true);
        event.source.getEntity().setDead();

        Arrays.fill(p.inventory.mainInventory, null);
        Arrays.fill(p.inventory.armorInventory, null);
        p.inventory.setItemStack(null);
        p.inventoryContainer.detectAndSendChanges();
        World w = p.worldObj;
        p.mountEntity(null);
        for (int i = 0; i < 10; i++) {
            double ang = rand.nextDouble() * Math.PI * 2;
            int dist = 1000 + rand.nextInt(2000);
            int x = MathHelper.floor_double(p.posX + Math.cos(ang) * dist);
            int z = MathHelper.floor_double(p.posZ + Math.sin(ang) * dist);
            w.getChunkFromBlockCoords(x, z);
            int y = w.getTopSolidOrLiquidBlock(x, z);
            if ((y > 0 && !w.getBlock(x, y - 1, z).getMaterial().isLiquid()) || i == 9) {
                p.fallDistance = 0;
                p.setPositionAndUpdate(x + 0.5D, Math.max(y, 64) + 0.5D, z + 0.5D);
                break;
            }
        }
        p.setHealth(p.getMaxHealth());
        p.getFoodStats().addStats(20, 1.0F);
        p.hurtResistantTime = 200;
        McMistery.network.sendTo(new PacketCrash(4), p);
    }
}
