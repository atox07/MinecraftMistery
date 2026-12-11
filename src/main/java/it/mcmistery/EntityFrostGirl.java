package it.mcmistery;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

public class EntityFrostGirl extends EntityCreature {
    private static final String[] FLIRT = {
        "hey you <3", "I was looking for you.", "Do you like the moon? I made it bigger for us.",
        "Are you cold? Come closer.", "You're cute when you're mining.", "Can I stay with you tonight?",
        "Don't look at other mobs like that.", "Hold my hand? Oh right... blocks."};
    private static final String[] RISPOSTE = {
        "Don't worry, you're cute.", "Aww, you're adorable.", "Say that again, I like your voice.",
        "It's okay, I still like you <3", "You're sweet. Really sweet.", "Hehe, whatever you say, cutie."};
    private static final String ADDIO = "Goodbye for now... maybe.";

    private int prossimoFlirt = 60;
    private int shift;
    private int ritardo;
    private String risposta;
    private boolean congela; // dopo aver detto il suo nome
    private int fine = 7200; // dopo 6 minuti se ne va comunque

    public EntityFrostGirl(World world) {
        super(world);
        setSize(0.6F, 1.8F);
        getNavigator().setAvoidsWater(false);
        tasks.addTask(0, new EntityAISwimming(this));
    }

    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(1.0D);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(40.0D);
    }

    /** Chiamato quando un giocatore scrive in chat. */
    public void ascolta(String messaggio) {
        if (congela || risposta != null) return;
        String m = messaggio.toLowerCase().replaceAll("[^a-z]", "");
        boolean nome = m.contains("cometichiami") || (m.contains("nam") || m.contains("nme"))
                && (m.contains("you") || m.contains("yo") || m.contains("ur") || m.contains("wh")
                        || m.contains("wat"));
        risposta = nome ? "My name is mraz <3" : RISPOSTE[rand.nextInt(RISPOSTE.length)];
        ritardo = 30 + rand.nextInt(30);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        updateArmSwingProgress();
        if (worldObj.isRemote || isDead) return;

        if (--fine <= 0) {
            esci();
            return;
        }
        if (risposta != null && --ritardo <= 0) {
            scrivi(risposta);
            if (risposta.startsWith("My name")) {
                congela = true;
                fine = 1200 + rand.nextInt(3600); // da 1 a 4 minuti
                setSneaking(false);
                getNavigator().clearPathEntity();
            }
            risposta = null;
        }
        EntityPlayer p = worldObj.getClosestPlayerToEntity(this, 96.0D);
        if (congela) {
            vaga();
            if (ticksExisted % 5 == 0) congelaAttorno();
        } else if (p != null) {
            segui(p);
            if (--prossimoFlirt <= 0 && risposta == null) {
                scrivi(FLIRT[rand.nextInt(FLIRT.length)]);
                prossimoFlirt = 300 + rand.nextInt(400);
            }
        }
    }

    private void segui(EntityPlayer p) {
        getLookHelper().setLookPositionWithEntity(p, 30.0F, 30.0F);
        double d = getDistanceToEntity(p);
        if (p.isSprinting() || d > 8) {
            // corri? smette di shiftare e ti corre addosso
            shift = 0;
            setSneaking(false);
            if (ticksExisted % 10 == 0) getNavigator().tryMoveToEntityLiving(p, 0.37D);
            if (d > 40) setPosition(p.posX + 2, p.posY, p.posZ + 2);
            return;
        }
        if (shift == 0 && rand.nextInt(60) == 0) shift = 20 + rand.nextInt(50);
        if (shift > 0) shift--;
        setSneaking(shift > 0 && (shift / 4) % 2 == 0 || p.isSneaking());
        if (d < 2.0D) getNavigator().clearPathEntity();
        else if (ticksExisted % 10 == 0) getNavigator().tryMoveToEntityLiving(p, 0.23D);
    }

    private void vaga() {
        if (getNavigator().noPath() && ticksExisted % 20 == 0) {
            getNavigator().tryMoveToXYZ(posX + rand.nextInt(31) - 15, posY, posZ + rand.nextInt(31) - 15, 0.25D);
        }
    }

    /** Acqua in ghiaccio, lava in ossidiana, neve sul terreno. */
    private void congelaAttorno() {
        if (!worldObj.getGameRules().getGameRuleBooleanValue("mobGriefing")) return;
        for (int i = 0; i < 20; i++) {
            int x = MathHelper.floor_double(posX) + rand.nextInt(13) - 6;
            int y = MathHelper.floor_double(posY) + rand.nextInt(7) - 3;
            int z = MathHelper.floor_double(posZ) + rand.nextInt(13) - 6;
            Block b = worldObj.getBlock(x, y, z);
            if (b.getMaterial() == Material.water && worldObj.getBlockMetadata(x, y, z) == 0) {
                worldObj.setBlock(x, y, z, Blocks.ice);
            } else if (b.getMaterial() == Material.lava && worldObj.getBlockMetadata(x, y, z) == 0) {
                worldObj.setBlock(x, y, z, Blocks.obsidian);
            } else if (worldObj.isAirBlock(x, y, z) && Blocks.snow_layer.canPlaceBlockAt(worldObj, x, y, z)) {
                worldObj.setBlock(x, y, z, Blocks.snow_layer);
            }
        }
        ((WorldServer) worldObj).func_147487_a("snowshovel", posX, posY + 1, posZ, 15, 1.0D, 1.0D, 1.0D, 0.02D);
    }

    private void esci() {
        scrivi(ADDIO);
        annuncia("\u00a7eFrostGirl left the game");
        setDead();
    }

    private void scrivi(String s) {
        annuncia("<FrostGirl> " + s);
    }

    private void annuncia(String s) {
        for (Object o : worldObj.playerEntities) {
            ((EntityPlayer) o).addChatMessage(new ChatComponentText(s));
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source == DamageSource.outOfWorld) setDead();
        return false;
    }

    @Override
    public boolean writeToNBTOptional(NBTTagCompound nbt) {
        return false;
    }
}
