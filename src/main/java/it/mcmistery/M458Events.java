package it.mcmistery;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityLargeFireball;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/**
 * Stati salvati sul giocatore ("m458"):
 * 0 = niente, 1 = dopo il primo kick, 2 = dopo il secondo kick,
 * 3 = ucciso nella scena B (al respawn parte la C), 4 = finito per sempre.
 */
public class M458Events {
    private static final Random rand = new Random();
    private static final int PROBABILITA = 50000; // 1 su N al secondo, circa 14 ore

    private static final String[] RIGHE = {
        "ETERNAL DAMNATION WILL COME UPON YOU!",
        "I AM ALL POWERFUL!",
        "FEAR ME 303! YOU AND YOUR HUMAN FRIENDS SHALL PERISH!",
        "YOU CANNOT COME ANY CLOSER!",
        "YOU WILL DIE!",
        "YOU AND ALL YOUR FRIENDS WILL DIE!!!!"};

    private static class Morte extends DamageSource {
        Morte() {
            super("mcmistery.greencube");
            setDamageBypassesArmor();
            setDamageAllowedInCreativeMode();
            setDamageIsAbsolute();
        }

        @Override
        public IChatComponent func_151519_b(EntityLivingBase morto) {
            return new ChatComponentText("\u00a74" + morto.getCommandSenderName() + " was erased by GREENCUBE");
        }
    }

    private static class Scena {
        final int tipo; // 1 = A, 2 = B, 3 = C
        int t;
        EntityM458 e;
        final List<int[]> modificati = new ArrayList<int[]>(); // blocchi finti da rimettere a posto

        Scena(int tipo) {
            this.tipo = tipo;
        }
    }

    private final Map<UUID, Scena> scene = new HashMap<UUID, Scena>();

    private static NBTTagCompound dati(EntityPlayer p) {
        NBTTagCompound s = p.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        p.getEntityData().setTag(EntityPlayer.PERSISTED_NBT_TAG, s);
        return s;
    }

    /** Inizio di tutto: il primo kick. */
    static void inizia(EntityPlayerMP p) {
        dati(p).setInteger("m458", 1);
        McMistery.network.sendTo(new PacketCrash(5), p);
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Scena s = scene.remove(event.player.getUniqueID());
        if (s != null && s.e != null) s.e.setDead();
        if (s != null && event.player instanceof EntityPlayerMP) ripristina((EntityPlayerMP) event.player, s);
    }

    @SubscribeEvent
    public void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP p = (EntityPlayerMP) event.player;
        if (!p.isEntityAlive() || p.dimension != 0) return;
        int stato = dati(p).getInteger("m458");
        Scena s = scene.get(p.getUniqueID());

        if (s == null) {
            if (stato == 0) {
                if (p.ticksExisted % 20 == 0 && rand.nextInt(PROBABILITA) == 0
                        && p.getEntityData().getInteger("mcmisteryTunnel") != 2) inizia(p);
            } else if (stato >= 1 && stato <= 3 && p.ticksExisted > 60) {
                scene.put(p.getUniqueID(), new Scena(stato));
            }
            return;
        }
        s.t++;
        if (s.tipo == 1) scenaA(p, s);
        else if (s.tipo == 2) scenaB(p, s);
        else scenaC(p, s);
    }

    // ---------- utilita' ----------

    private static void chat(EntityPlayerMP p, String testo) {
        p.addChatMessage(new ChatComponentText("<GREENCUBE> " + testo));
    }

    /** Compare a un blocco davanti a te con un suono da jumpscare. */
    private static void davanti(EntityPlayerMP p, Scena s, double distanza) {
        World w = p.worldObj;
        if (s.e == null || s.e.isDead) {
            s.e = new EntityM458(w);
            w.spawnEntityInWorld(s.e);
        }
        double rad = Math.toRadians(p.rotationYaw);
        double x = p.posX - Math.sin(rad) * distanza;
        double z = p.posZ + Math.cos(rad) * distanza;
        s.e.setPositionAndUpdate(x, p.boundingBox.minY, z);
        w.playSoundAtEntity(p, "mob.ghast.scream", 2.0F, 0.5F);
        w.playSoundAtEntity(p, "mob.endermen.scream", 2.0F, 0.4F);
        w.playSoundAtEntity(p, "random.explode", 1.5F, 0.5F);
    }

    /** Finge di costruire: piazza blocchi rossi vicino a lui, che poi vengono rimessi com'erano. */
    private static void costruisci(EntityPlayerMP p, Scena s) {
        World w = p.worldObj;
        if (s.e == null || s.e.isDead || s.modificati.size() >= 90
                || !w.getGameRules().getGameRuleBooleanValue("mobGriefing")) return;
        int x = MathHelper.floor_double(s.e.posX) + rand.nextInt(9) - 4;
        int z = MathHelper.floor_double(s.e.posZ) + rand.nextInt(9) - 4;
        int y = w.getTopSolidOrLiquidBlock(x, z);
        if (!w.isAirBlock(x, y, z) || !w.blockExists(x, y, z)) return;
        s.modificati.add(new int[] {x, y, z, Block.getIdFromBlock(Blocks.air), 0});
        w.setBlock(x, y, z, rand.nextInt(3) == 0 ? Blocks.redstone_block : Blocks.wool, 14, 3);
        s.e.swingItem();
        w.playSoundAtEntity(s.e, "dig.stone", 1.0F, 0.8F);
    }

    private static void ripristina(EntityPlayerMP p, Scena s) {
        for (int i = s.modificati.size() - 1; i >= 0; i--) {
            int[] b = s.modificati.get(i);
            p.worldObj.setBlock(b[0], b[1], b[2], Block.getBlockById(b[3]), b[4], 3);
        }
        s.modificati.clear();
    }

    private static void via(Scena s) {
        if (s.e != null) {
            s.e.setDead();
            s.e = null;
        }
    }

    private static void esplodi(EntityPlayerMP p, double raggio, float forza) {
        World w = p.worldObj;
        double x = p.posX + (rand.nextDouble() - 0.5D) * 2 * raggio;
        double z = p.posZ + (rand.nextDouble() - 0.5D) * 2 * raggio;
        boolean danni = w.getGameRules().getGameRuleBooleanValue("mobGriefing");
        w.createExplosion(null, x, p.posY + rand.nextInt(3), z, forza, danni);
    }

    private static void fireball(EntityPlayerMP p, Scena s) {
        if (s.e == null) return;
        double dx = p.posX - s.e.posX, dy = p.posY + 1 - (s.e.posY + 1.5D), dz = p.posZ - s.e.posZ;
        EntityLargeFireball f = new EntityLargeFireball(p.worldObj, s.e, dx, dy, dz);
        f.posX = s.e.posX + dx * 0.1D;
        f.posY = s.e.posY + 1.5D;
        f.posZ = s.e.posZ + dz * 0.1D;
        p.worldObj.spawnEntityInWorld(f);
        p.worldObj.playSoundAtEntity(s.e, "mob.ghast.fireball", 2.0F, 0.6F);
    }

    // ---------- scene ----------

    /** A: dopo il primo kick. Compare, scrive, poi secondo kick. */
    private void scenaA(EntityPlayerMP p, Scena s) {
        if (s.t == 500) davanti(p, s, 1.2D);
        if (s.t == 640) chat(p, "I am here to restore order. I am the one who will stop this.");
        if (s.t == 800) {
            via(s);
            dati(p).setInteger("m458", 2);
            scene.remove(p.getUniqueID());
            McMistery.network.sendTo(new PacketCrash(6), p);
        }
    }

    private static final int ATTESA = 3600; // 3 minuti prima che si arrabbi

    /**
     * B: dopo il secondo kick. Prima finge di costruire con lo schermo rosso e glitch,
     * poi si arrabbia: frasi, apparizioni, fireball ed esplosioni, e ti uccide.
     */
    private void scenaB(EntityPlayerMP p, Scena s) {
        int t = s.t;
        if (t < ATTESA) {
            if (t == 60) {
                davanti(p, s, 6.0D);
                McMistery.network.sendTo(new PacketCrash(8), p); // schermo rosso
            }
            if (t == 150) chat(p, "This game must end.");
            if (t == 400) chat(p, "Remember 303 is over, this is a new era.");
            if (t >= 90 && t <= 1400 && t % 8 == 0) costruisci(p, s);
            if (t == 1100) McMistery.network.sendTo(new PacketCrash(10), p); // glitch
            if (t == 1500) {
                ripristina(p, s);
                McMistery.network.sendTo(new PacketCrash(9), p); // fine del rosso
                via(s);
            }
            return;
        }
        t -= ATTESA;
        if (t >= 100 && (t - 100) % 100 == 0 && (t - 100) / 100 < RIGHE.length) chat(p, RIGHE[(t - 100) / 100]);
        if (t == 150 || t == 330 || t == 480 || t == 620 || t == 740) davanti(p, s, 1.0D + rand.nextInt(3));
        if (t >= 200 && t % 60 == 0 && t < 800) fireball(p, s);
        if (t >= 250 && t % 90 == 0 && t < 800) esplodi(p, 6.0D, 3.0F);
        if (t == 820) {
            dati(p).setInteger("m458", 3);
            esplodi(p, 0.5D, 5.0F);
            p.hurtResistantTime = 0;
            p.attackEntityFrom(new Morte(), Float.MAX_VALUE);
            via(s);
            scene.remove(p.getUniqueID());
        }
    }

    /** C: al respawn. Testo a schermo, sparisce, poi ti uccide per sempre. */
    private void scenaC(EntityPlayerMP p, Scena s) {
        int t = s.t;
        if (t == 100) {
            davanti(p, s, 1.0D);
            McMistery.network.sendTo(new PacketCrash(7), p);
        }
        if (t == 260) via(s);
        if (t == 400) davanti(p, s, 1.5D);
        if (t > 400 && t % 40 == 0 && t < 560) esplodi(p, 7.0D, 4.0F);
        if (t == 560) {
            dati(p).setInteger("m458", 4); // non tornera' piu'
            esplodi(p, 0.5D, 6.0F);
            p.hurtResistantTime = 0;
            p.attackEntityFrom(new Morte(), Float.MAX_VALUE);
            via(s);
            scene.remove(p.getUniqueID());
        }
    }
}
