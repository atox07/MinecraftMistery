package it.mcmistery;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.util.Arrays;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public class BloodEvents {
    private static final double LIMITE = 1000000.0D;

    /** Morte che ignora armature e creativa, con l'avvertimento. */
    private static class MorteDiSangue extends DamageSource {
        MorteDiSangue() {
            super("mcmistery.sangue");
            setDamageBypassesArmor();
            setDamageAllowedInCreativeMode();
            setDamageIsAbsolute();
        }

        @Override
        public IChatComponent func_151519_b(EntityLivingBase morto) {
            return new ChatComponentText("\u00a74" + morto.getCommandSenderName()
                    + " was slain by the Blood Creeper. Do not try to cross the 1,000,000 block limit again."
                    + " Other measures will stop you. I will not be there next time.");
        }
    }

    private static NBTTagCompound dati(EntityPlayer p) {
        NBTTagCompound salvati = p.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        p.getEntityData().setTag(EntityPlayer.PERSISTED_NBT_TAG, salvati);
        return salvati;
    }

    static void uccidi(EntityPlayerMP p, boolean naturale) {
        if (naturale) dati(p).setBoolean("sangueUsato", true);
        dati(p).setBoolean("sangueRitorno", true);
        Arrays.fill(p.inventory.mainInventory, null);
        Arrays.fill(p.inventory.armorInventory, null);
        p.inventory.setItemStack(null);
        p.inventoryContainer.detectAndSendChanges();
        p.hurtResistantTime = 0;
        p.attackEntityFrom(new MorteDiSangue(), Float.MAX_VALUE);
    }

    @SubscribeEvent
    public void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP p = (EntityPlayerMP) event.player;
        if (p.ticksExisted % 20 != 0 || p.dimension != 0 || !p.isEntityAlive()
                || dati(p).getBoolean("sangueUsato")
                || Math.max(Math.abs(p.posX), Math.abs(p.posZ)) <= LIMITE) return;
        World w = p.worldObj;
        for (Object o : w.loadedEntityList) {
            if (o instanceof EntityBloodCreeper) return;
        }
        double rad = Math.toRadians(p.rotationYaw);
        EntityBloodCreeper c = new EntityBloodCreeper(w);
        c.setPosition(p.posX - MathHelper.sin((float) rad) * 2.0D, p.boundingBox.minY,
                p.posZ + MathHelper.cos((float) rad) * 2.0D);
        c.naturale = true;
        c.punta(p);
        w.spawnEntityInWorld(c);
    }

    /** Dopo la morte si rinasce al centro del mondo. */
    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.player instanceof EntityPlayerMP) || !dati(event.player).getBoolean("sangueRitorno")) return;
        EntityPlayerMP p = (EntityPlayerMP) event.player;
        dati(p).setBoolean("sangueRitorno", false);
        if (p.dimension != 0) return;
        p.worldObj.getChunkFromBlockCoords(0, 0);
        int y = Math.max(p.worldObj.getTopSolidOrLiquidBlock(0, 0), 64);
        p.setPositionAndUpdate(0.5D, y + 0.5D, 0.5D);
    }
}
