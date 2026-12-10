package it.mcmistery;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.village.Village;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.event.world.BlockEvent;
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

    private static final int TRAPPOLA = 1500;   // circa 25 minuti

    private final Random rand = new Random();
    /** Giocatori a cui NULL sta scrivendo in chat: tick trascorsi. */
    private final Map<UUID, Integer> spam = new HashMap<UUID, Integer>();

    // Stato salvato sul giocatore: 1 = al rientro va nel tunnel, 2 = e' nel tunnel
    private static final String STATO = "mcmisteryTunnel";
    private final Map<UUID, Integer> attesa = new HashMap<UUID, Integer>();

    static void crash(EntityPlayerMP p) {
        if (p.getEntityData().getInteger(STATO) == 0) p.getEntityData().setInteger(STATO, 1);
        McMistery.network.sendTo(new PacketCrash(), p);
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player.getEntityData().getInteger(STATO) != 0) {
            attesa.put(event.player.getUniqueID(), 20);
        }
    }

    private void spostaDopoLogin(EntityPlayerMP p) {
        Integer t = attesa.get(p.getUniqueID());
        if (t == null) return;
        if (t > 0) {
            attesa.put(p.getUniqueID(), t - 1);
            return;
        }
        attesa.remove(p.getUniqueID());
        if (p.dimension != 0) return;
        NBTTagCompound dati = p.getEntityData();
        p.mountEntity(null);
        p.fallDistance = 0;
        if (dati.getInteger(STATO) == 1) {
            dati.setDouble("mcmisteryX", p.posX);
            dati.setDouble("mcmisteryY", p.boundingBox.minY);
            dati.setDouble("mcmisteryZ", p.posZ);
            dati.setInteger(STATO, 2);
            tunnel(p);
        } else {
            dati.setInteger(STATO, 0);
            p.setPositionAndUpdate(dati.getDouble("mcmisteryX"), dati.getDouble("mcmisteryY") + 0.1D,
                    dati.getDouble("mcmisteryZ"));
        }
    }

    /** Tunnel alto 2 e largo 1 appena sopra la bedrock, col cartello in fondo. */
    private void tunnel(EntityPlayerMP p) {
        World w = p.worldObj;
        int x = MathHelper.floor_double(p.posX);
        int z = MathHelper.floor_double(p.posZ);
        int y = 6;
        int lungo = 48;
        for (int dz = -1; dz <= lungo; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 2; dy++) {
                    boolean aria = dx == 0 && dy >= 0 && dy <= 1 && dz >= 0 && dz < lungo;
                    w.setBlock(x + dx, y + dy, z + dz, aria ? Blocks.air : Blocks.stone, 0, 2);
                }
            }
        }
        // poca luce, per vedere dove si va
        for (int dz = 6; dz < lungo - 4; dz += 12) {
            w.setBlock(x, y, z + dz, Blocks.redstone_torch, 5, 3);
        }
        w.setBlock(x, y + 1, z + lungo - 1, Blocks.wall_sign, 2, 3);
        TileEntity te = w.getTileEntity(x, y + 1, z + lungo - 1);
        if (te instanceof TileEntitySign) {
            String[] testo = {"Hj\u00e4lp, Null \u00e4r", "h\u00e4r.", "Ber\u00e4tta f\u00f6r", "alla om mig"};
            System.arraycopy(testo, 0, ((TileEntitySign) te).signText, 0, 4);
            te.markDirty();
            w.markBlockForUpdate(x, y + 1, z + lungo - 1);
        }
        p.rotationYaw = 0;
        p.rotationPitch = 0;
        p.setPositionAndUpdate(x + 0.5D, y, z + 0.5D);
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP p = (EntityPlayerMP) event.player;
        World w = p.worldObj;
        spostaDopoLogin(p);
        scriviInChat(p);
        if (p.getEntityData().getInteger(STATO) == 2) return; // nel tunnel c'e' solo silenzio
        if (p.ticksExisted % 20 != 0 || w.provider.dimensionId != 0 || !p.isEntityAlive()) return;

        // Zona senza luce: vicino ai blocchi neri non si vede piu'
        int px = MathHelper.floor_double(p.posX);
        int py = MathHelper.floor_double(p.boundingBox.minY);
        int pz = MathHelper.floor_double(p.posZ);
        if (w.getBlock(px, py - 1, pz) == McMistery.bloccoNullo) {
            p.addPotionEffect(new PotionEffect(Potion.blindness.id, 60, 0, true));
        }

        if (p.ticksExisted % 200 == 0) alteraVillaggio(p);
        if (rand.nextInt(TRAPPOLA) == 0) trappola(p);
        if (rand.nextInt(APPARIZIONE) == 0) appari(p);
        if (rand.nextInt(TRACCIA) == 0) traccia(p);
        if (rand.nextInt(ZONA_NERA) == 0) zonaNera(p);
    }

    private void appari(EntityPlayerMP p) {
        World w = p.worldObj;
        EntityNull n = new EntityNull(w);
        if (rand.nextInt(10) < 4) { // 4 apparizioni su 10 sono un jumpscare
            n.jumpscare(p);
            w.spawnEntityInWorld(n);
            return;
        }
        for (int i = 0; i < 20; i++) {
            // ai margini della visuale, tra 28 e 48 blocchi
            double rad = Math.toRadians(p.rotationYaw + rand.nextInt(121) - 60);
            double dist = 10 + rand.nextInt(39);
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
        macchia(w, MathHelper.floor_double(p.posX + Math.cos(ang) * 32),
                MathHelper.floor_double(p.posZ + Math.sin(ang) * 32));
    }

    private void macchia(World w, int cx, int cz) {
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

    /** La prima volta che ti avvicini a un villaggio, compaiono macchie nere. */
    private void alteraVillaggio(EntityPlayerMP p) {
        World w = p.worldObj;
        Village v = w.villageCollectionObj.findNearestVillage(MathHelper.floor_double(p.posX),
                MathHelper.floor_double(p.posY), MathHelper.floor_double(p.posZ), 64);
        if (v == null) return;
        ChunkCoordinates c = v.getCenter();
        NullData data = NullData.get(w);
        for (String s : data.villaggi) {
            String[] xz = s.split(",");
            double dx = c.posX - Integer.parseInt(xz[0]);
            double dz = c.posZ - Integer.parseInt(xz[1]);
            if (dx * dx + dz * dz < 96 * 96) return;
        }
        for (int i = 0; i < 6; i++) {
            double ang = rand.nextDouble() * Math.PI * 2;
            int r = 6 + rand.nextInt(19);
            macchia(w, c.posX + (int) (Math.cos(ang) * r), c.posZ + (int) (Math.sin(ang) * r));
        }
        data.villaggi.add(c.posX + "," + c.posZ);
        data.markDirty();
    }

    /** Torcia o cartello che compare davanti al giocatore: se lo rompe, parte lo spam. */
    private void trappola(EntityPlayerMP p) {
        World w = p.worldObj;
        double rad = Math.toRadians(p.rotationYaw);
        int x = MathHelper.floor_double(p.posX - Math.sin(rad) * 3);
        int z = MathHelper.floor_double(p.posZ + Math.cos(rad) * 3);
        int base = MathHelper.floor_double(p.boundingBox.minY);
        for (int y = base + 2; y >= base - 3; y--) {
            if (!w.isAirBlock(x, y, z) || !World.doesBlockHaveSolidTopSurface(w, x, y - 1, z)) continue;
            if (rand.nextBoolean()) {
                w.setBlock(x, y, z, Blocks.redstone_torch, 5, 3);
            } else {
                int meta = MathHelper.floor_double((p.rotationYaw + 180.0F) * 16.0F / 360.0F + 0.5D) & 15;
                w.setBlock(x, y, z, Blocks.standing_sign, meta, 3);
                TileEntity te = w.getTileEntity(x, y, z);
                if (te instanceof TileEntitySign) {
                    ((TileEntitySign) te).signText[1] = "null";
                    te.markDirty();
                    w.markBlockForUpdate(x, y, z);
                }
            }
            NullData data = NullData.get(w);
            data.trappole.add(x + "," + y + "," + z);
            data.markDirty();
            return;
        }
    }

    @SubscribeEvent
    public void onBreak(BlockEvent.BreakEvent event) {
        World w = event.world;
        if (w.isRemote || !(event.getPlayer() instanceof EntityPlayerMP)) return;
        if (event.block != Blocks.redstone_torch && event.block != Blocks.standing_sign) return;
        NullData data = NullData.get(w);
        if (data.trappole.remove(event.x + "," + event.y + "," + event.z)) {
            data.markDirty();
            UUID id = event.getPlayer().getUniqueID();
            if (!spam.containsKey(id)) spam.put(id, 0);
        }
    }

    /** Un "null", poi sempre piu' spesso, poi spam e finto crash. */
    private void scriviInChat(EntityPlayerMP p) {
        Integer t = spam.get(p.getUniqueID());
        if (t == null) return;
        int tick = t + 1;
        boolean scrivi = tick == 40 || tick == 100 || tick == 140 || tick == 165 || tick == 180
                || (tick > 190 && tick <= 220 && tick % 3 == 0) || tick > 220;
        if (scrivi) {
            int righe = tick > 220 ? 4 : 1;
            for (int i = 0; i < righe; i++) {
                p.addChatMessage(new ChatComponentText("<null> " + (tick > 220 ? "null null null null null" : "null")));
            }
        }
        if (tick >= 280) {
            spam.remove(p.getUniqueID());
            crash(p);
        } else {
            spam.put(p.getUniqueID(), tick);
        }
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        spam.remove(event.player.getUniqueID());
        attesa.remove(event.player.getUniqueID());
    }

    private boolean naturale(Block b) {
        Material m = b.getMaterial();
        return b == Blocks.grass || b == Blocks.dirt || b == Blocks.stone
                || (m == Material.sand && b.isOpaqueCube());
    }
}
