package it.mcmistery;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingDeathEvent;

/**
 * Stati salvati sul giocatore:
 * rsNether (1 = portale gia' creato), rsCasa (0 = nessuna, 1 = casetta creata, 2 = finita),
 * rsPendente (1 = al prossimo respawn parte la skin distrutta), rsSkin (1 = skin distrutta).
 */
public class RedSteveEvents {
    private static final Random rand = new Random();
    private static final int PROBABILITA = 14400; // casetta: 1 su N al secondo, circa 4 ore

    private final Map<UUID, Integer> dentro = new HashMap<UUID, Integer>();

    private static NBTTagCompound dati(EntityPlayer p) {
        NBTTagCompound s = p.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        p.getEntityData().setTag(EntityPlayer.PERSISTED_NBT_TAG, s);
        return s;
    }

    // ---------- 1. secondo portale nel Nether ----------

    @SubscribeEvent
    public void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.toDim != -1 || dati(event.player).getInteger("rsNether") == 1) return;
        dati(event.player).setInteger("rsNether", 1);
        portaleGemello(event.player);
        // la casetta di cobblestone compare sempre, a 20 blocchi, nel Nether
        if (dati(event.player).getInteger("rsCasa") == 0 && event.player instanceof EntityPlayerMP) {
            costruisciCasetta((EntityPlayerMP) event.player, 20, false);
        }
    }

    private void portaleGemello(EntityPlayer p) {
        World w = p.worldObj;
        int dir = rand.nextBoolean() ? 1 : -1;
        int fx = MathHelper.floor_double(p.posX) + dir * (6 + rand.nextInt(3)) - 1;
        int fz = MathHelper.floor_double(p.posZ);
        int fy = MathHelper.floor_double(p.boundingBox.minY) - 1; // blocco su cui si cammina
        // spazio libero attorno e pavimento
        for (int x = fx - 1; x <= fx + 4; x++) {
            for (int z = fz - 1; z <= fz + 1; z++) {
                if (w.isAirBlock(x, fy, z) || w.getBlock(x, fy, z).getMaterial().isLiquid()) {
                    w.setBlock(x, fy, z, Blocks.netherrack, 0, 2);
                }
                for (int y = fy + 1; y <= fy + 5; y++) w.setBlock(x, y, z, Blocks.air, 0, 2);
            }
        }
        // cornice di ossidiana e portale acceso
        for (int x = 0; x < 4; x++) {
            for (int y = 0; y < 5; y++) {
                boolean bordo = x == 0 || x == 3 || y == 0 || y == 4;
                if (bordo) w.setBlock(fx + x, fy + y, fz, Blocks.obsidian, 0, 2);
            }
        }
        for (int x = 1; x <= 2; x++) {
            for (int y = 1; y <= 3; y++) w.setBlock(fx + x, fy + y, fz, Blocks.portal, 1, 2);
        }
    }

    // ---------- 2. casetta ----------

    @SubscribeEvent
    public void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP p = (EntityPlayerMP) event.player;
        NBTTagCompound d = dati(p);
        World w = p.worldObj;

        // la skin distrutta viene ripetuta spesso a tutti, per chi entra dopo
        if (d.getInteger("rsSkin") == 1 && p.ticksExisted % 100 == 0) {
            McMistery.network.sendToAll(new PacketSkin(p.getEntityId(), true));
        }
        if (d.getInteger("rsSkin") == 1 && p.ticksExisted % 40 == 0
                && NullData.get(MinecraftServerOverworld.get()).liberati.remove(p.getCommandSenderName())) {
            d.setInteger("rsSkin", 0); // l'inquilino e' stato ucciso
            NullData.get(MinecraftServerOverworld.get()).markDirty();
            McMistery.network.sendToAll(new PacketSkin(p.getEntityId(), false));
        }

        if (!p.isEntityAlive()) return;
        if (d.getInteger("rsCasa") == 1 && p.dimension == d.getInteger("rsDim") && p.ticksExisted % 5 == 0) {
            controllaCasetta(p, d);
        }
    }

    /** Casetta di cobblestone 5x5 a 45-70 blocchi, con la porta rivolta verso di te. */
    static void costruisciCasetta(EntityPlayerMP p) {
        costruisciCasetta(p, 0, false);
    }

    /** Primo punto con pavimento solido e due blocchi d'aria, cercando vicino alla quota del giocatore. */
    private static int pavimento(World w, int x, int z, int quota) {
        for (int y = Math.min(120, quota + 8); y > Math.max(2, quota - 12); y--) {
            Block sotto = w.getBlock(x, y - 1, z);
            if (sotto.isOpaqueCube() && !sotto.getMaterial().isLiquid()
                    && w.isAirBlock(x, y, z) && w.isAirBlock(x, y + 1, z)) return y;
        }
        return -1;
    }

    /** distanza 0 = a caso tra 45 e 70 blocchi; davanti = nella direzione in cui guardi. */
    static void costruisciCasetta(EntityPlayerMP p, int distanza, boolean davanti) {
        World w = p.worldObj;
        if (!w.getGameRules().getGameRuleBooleanValue("mobGriefing")) return;
        for (int i = 0; i < 20; i++) {
            double ang = davanti ? Math.toRadians(p.rotationYaw + 90.0D + rand.nextInt(41) - 20)
                    : rand.nextDouble() * Math.PI * 2;
            int dist = distanza > 0 ? distanza : 45 + rand.nextInt(26);
            int cx = MathHelper.floor_double(p.posX + Math.cos(ang) * dist);
            int cz = MathHelper.floor_double(p.posZ + Math.sin(ang) * dist);
            if (!w.blockExists(cx, 64, cz)) continue;
            int base = pavimento(w, cx, cz, MathHelper.floor_double(p.boundingBox.minY));
            if (base < 0 && p.dimension == 0) base = w.getTopSolidOrLiquidBlock(cx, cz);
            if (base <= 1 || w.getBlock(cx, base - 1, cz).getMaterial().isLiquid()) continue;
            // direzione della porta verso il giocatore: 0=+x 1=+z 2=-x 3=-z
            double dx = p.posX - cx, dz = p.posZ - cz;
            int dir = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? 0 : 2) : (dz > 0 ? 1 : 3);
            int[] v = {dir == 0 ? 1 : dir == 2 ? -1 : 0, dir == 1 ? 1 : dir == 3 ? -1 : 0};

            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    w.setBlock(cx + x, base - 1, cz + z, Blocks.cobblestone, 0, 2);
                    for (int y = 0; y < 4; y++) {
                        boolean muro = Math.abs(x) == 2 || Math.abs(z) == 2;
                        boolean tetto = y == 3;
                        w.setBlock(cx + x, base + y, cz + z, muro || tetto ? Blocks.cobblestone : Blocks.air, 0, 2);
                    }
                }
            }
            // porta: due blocchi liberi al centro del muro rivolto verso di te
            for (int y = 0; y < 2; y++) w.setBlock(cx + v[0] * 2, base + y, cz + v[1] * 2, Blocks.air, 0, 2);
            // arredamento come in una vera casa: u = lato "destro" della stanza
            int ux = v[1] != 0 ? 1 : 0, uz = v[0] != 0 ? 1 : 0;
            int fronte = v[0] == 1 ? 5 : v[0] == -1 ? 4 : v[1] == 1 ? 3 : 2; // verso la porta
            int cassaX = cx - v[0] + ux, cassaZ = cz - v[1] + uz;
            w.setBlock(cassaX, base, cassaZ, Blocks.chest, fronte, 3);
            if (w.getTileEntity(cassaX, base, cassaZ) instanceof TileEntityChest) {
                riempi((TileEntityChest) w.getTileEntity(cassaX, base, cassaZ));
            }
            w.setBlock(cx - v[0], base, cz - v[1], Blocks.furnace, fronte, 3);
            w.setBlock(cx - v[0] - ux, base, cz - v[1] - uz, Blocks.crafting_table, 0, 3);
            // letto lungo la parete, con la testata verso la porta
            int letto = v[0] == 1 ? 3 : v[0] == -1 ? 1 : v[1] == 1 ? 0 : 2;
            w.setBlock(cx + ux, base, cz + uz, Blocks.bed, letto, 3);
            w.setBlock(cx + ux + v[0], base, cz + uz + v[1], Blocks.bed, letto | 8, 3);

            EntityRedSteve rs = new EntityRedSteve(w);
            rs.setPosition(cx + 0.5D - v[0] * 0.0D, base, cz + 0.5D);
            rs.setModo(0);
            w.spawnEntityInWorld(rs);

            NBTTagCompound d = dati(p);
            d.setInteger("rsCasa", 1);
            d.setInteger("rsDim", p.dimension);
            d.setInteger("rsX", cx);
            d.setInteger("rsY", base);
            d.setInteger("rsZ", cz);
            d.setInteger("rsDir", dir);
            return;
        }
    }

    private static void riempi(TileEntityChest c) {
        ItemStack[] roba = {
            danneggiato(new ItemStack(Items.stone_pickaxe), 0.8F),
            danneggiato(new ItemStack(Items.wooden_axe), 0.7F),
            danneggiato(new ItemStack(Items.iron_shovel), 0.6F),
            danneggiato(new ItemStack(Items.wooden_sword), 0.9F),
            new ItemStack(Blocks.log, 6 + rand.nextInt(10)),
            new ItemStack(Blocks.cobblestone, 20 + rand.nextInt(40)),
            new ItemStack(Items.coal, 3 + rand.nextInt(8)),
            new ItemStack(Blocks.torch, 4 + rand.nextInt(8)),
            new ItemStack(Items.iron_ingot, 1 + rand.nextInt(4)),
            new ItemStack(Items.bread, 1 + rand.nextInt(3)),
            new ItemStack(Items.stick, 4 + rand.nextInt(12)),
            new ItemStack(Items.wheat_seeds, 2 + rand.nextInt(8))};
        for (ItemStack s : roba) {
            if (rand.nextInt(4) != 0) c.setInventorySlotContents(rand.nextInt(c.getSizeInventory()), s);
        }
    }

    private static ItemStack danneggiato(ItemStack s, float quanto) {
        s.setItemDamage((int) (s.getMaxDamage() * quanto * (0.7F + rand.nextFloat() * 0.3F)));
        return s;
    }

    /** Per giocatore: {fase, contatore, tick con la cassa aperta}. */
    private final Map<UUID, int[]> stati = new HashMap<UUID, int[]>();

    /**
     * Dentro la casetta: 0 aspetta che apri la cassa, 1 la sta guardando, 2 conta 5 secondi dopo
     * che l'hai chiusa, poi compare l'achievement "Run" e (3) la trappola scatta quando ti giri
     * verso la porta, o comunque dopo 15 secondi.
     */
    private void controllaCasetta(EntityPlayerMP p, NBTTagCompound d) {
        int cx = d.getInteger("rsX"), cy = d.getInteger("rsY"), cz = d.getInteger("rsZ"), dir = d.getInteger("rsDir");
        boolean interno = Math.abs(p.posX - (cx + 0.5D)) < 1.6D && Math.abs(p.posZ - (cz + 0.5D)) < 1.6D
                && p.posY >= cy - 0.5D && p.posY < cy + 2.5D;
        if (!interno) {
            stati.remove(p.getUniqueID());
            return;
        }
        int[] st = stati.get(p.getUniqueID());
        if (st == null) {
            st = new int[3];
            stati.put(p.getUniqueID(), st);
        }
        boolean cassaAperta = p.openContainer != null && p.openContainer != p.inventoryContainer;
        if (st[0] == 0) {
            if (cassaAperta) st[2]++;
            if (st[2] >= 8) st[0] = 1; // l'hai guardata per circa 2 secondi
        } else if (st[0] == 1) {
            if (!cassaAperta) {
                st[0] = 2;
                st[1] = 0;
            }
        } else if (st[0] == 2) {
            if (cassaAperta) {
                st[0] = 1;
            } else if (++st[1] >= 20) { // 20 controlli ogni 5 tick = 5 secondi
                p.triggerAchievement(McMistery.ACH_RUN);
                McMistery.network.sendTo(new PacketCrash(11), p); // mostra il riquadro in alto, anche se gia' ottenuto
                st[0] = 3;
                st[1] = 0;
            }
        } else {
            double[] v = {dir == 0 ? 1 : dir == 2 ? -1 : 0, dir == 1 ? 1 : dir == 3 ? -1 : 0};
            double rad = Math.toRadians(p.rotationYaw);
            double lx = -Math.sin(rad), lz = Math.cos(rad); // dove guarda il giocatore
            if (++st[1] < 60 && lx * v[0] + lz * v[1] < 0.6D) return;
            stati.remove(p.getUniqueID());
            d.setInteger("rsCasa", 2);

            World w = p.worldObj;
            EntityRedSteve rs = new EntityRedSteve(w);
            rs.setPosition(cx + 0.5D + v[0] * 5.0D, cy, cz + 0.5D + v[1] * 5.0D);
            rs.setModo(1);
            w.spawnEntityInWorld(rs);
            w.playSoundAtEntity(p, "mob.endermen.stare", 2.0F, 0.5F);
        }
    }

    // ---------- 3. la presa, la skin e l'inquilino ----------

    private static class Presa extends DamageSource {
        Presa() {
            super("mcmistery.redsteve");
            setDamageBypassesArmor();
            setDamageAllowedInCreativeMode();
            setDamageIsAbsolute();
        }

        @Override
        public net.minecraft.util.IChatComponent func_151519_b(EntityLivingBase morto) {
            return new net.minecraft.util.ChatComponentText("\u00a74" + morto.getCommandSenderName()
                    + " was taken by Red Steve");
        }
    }

    /** Chiamato dal cacciatore quando ti attraversa. */
    static void preso(EntityPlayerMP p) {
        dati(p).setInteger("rsPendente", 1);
        p.hurtResistantTime = 0;
        p.attackEntityFrom(new Presa(), Float.MAX_VALUE);
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP p = (EntityPlayerMP) event.player;
        NBTTagCompound d = dati(p);
        if (d.getInteger("rsPendente") != 1) return;
        d.setInteger("rsPendente", 0);
        d.setInteger("rsSkin", 1);
        McMistery.network.sendToAll(new PacketSkin(p.getEntityId(), true));

        // l'inquilino si installa dove vivevi
        World w = p.worldObj;
        ChunkCoordinates casa = p.getBedLocation(0);
        if (casa == null) casa = w.getSpawnPoint();
        int y = w.getTopSolidOrLiquidBlock(casa.posX, casa.posZ);
        EntityRedSteve rs = new EntityRedSteve(w);
        rs.setPosition(casa.posX + 2.5D, y, casa.posZ + 0.5D);
        rs.setModo(2);
        rs.setCasa(casa.posX, y, casa.posZ, p.getCommandSenderName());
        w.spawnEntityInWorld(rs);
    }

    /** Se muori ancora, la tua skin torna normale. */
    @SubscribeEvent
    public void onDeath(LivingDeathEvent event) {
        if (!(event.entityLiving instanceof EntityPlayerMP)) return;
        EntityPlayerMP p = (EntityPlayerMP) event.entityLiving;
        if (dati(p).getInteger("rsSkin") == 1) {
            dati(p).setInteger("rsSkin", 0);
            McMistery.network.sendToAll(new PacketSkin(p.getEntityId(), false));
        }
    }
}
