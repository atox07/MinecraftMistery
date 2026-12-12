package it.mcmistery;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.IChatComponent;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/**
 * Red Steve. Tre modi:
 * 0 = statua nella casetta (sparisce se ti avvicini),
 * 1 = cacciatore: fermo, poi ti attraversa e ti uccide,
 * 2 = inquilino: vive dove vivevi tu, taglia legna e riempie le tue casse.
 */
public class EntityRedSteve extends EntityCreature {
    public static final int MODO = 20;

    private static class Presa extends DamageSource {
        Presa() {
            super("mcmistery.redsteve");
            setDamageBypassesArmor();
            setDamageAllowedInCreativeMode();
            setDamageIsAbsolute();
        }

        @Override
        public IChatComponent func_151519_b(EntityLivingBase morto) {
            return new ChatComponentText("\u00a74" + morto.getCommandSenderName() + " was taken by Red Steve");
        }
    }

    private int tempo;
    private int casaX, casaY, casaZ;
    private String proprietario = "";
    private final List<ItemStack> zaino = new ArrayList<ItemStack>();
    private int obiettivoX, obiettivoY, obiettivoZ;
    private boolean haObiettivo;

    public EntityRedSteve(World world) {
        super(world);
        setSize(0.6F, 1.8F);
        stepHeight = 1.0F;
        tasks.addTask(0, new EntityAISwimming(this));
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(MODO, Integer.valueOf(0));
    }

    public int getModo() {
        return dataWatcher.getWatchableObjectInt(MODO);
    }

    public void setModo(int modo) {
        dataWatcher.updateObject(MODO, Integer.valueOf(modo));
        noClip = modo == 1;
        if (modo == 2) {
            setCurrentItemOrArmor(0, new ItemStack(Items.stone_axe));
            getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(40.0D); // doppia vita
            setHealth(40.0F);
            func_110163_bv(); // non despawna
        }
    }

    public void setCasa(int x, int y, int z, String proprietario) {
        casaX = x;
        casaY = y;
        casaZ = z;
        this.proprietario = proprietario;
    }

    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(1.0D);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(48.0D);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        updateArmSwingProgress();
        if (worldObj.isRemote) return;
        tempo++;
        int modo = getModo();
        if (modo == 0) statua();
        else if (modo == 1) cacciatore();
        else inquilino();
    }

    private void guarda(EntityPlayer p) {
        double dx = p.posX - posX, dz = p.posZ - posZ;
        rotationYaw = rotationYawHead = renderYawOffset = (float) (Math.atan2(dz, dx) * 180.0D / Math.PI) - 90.0F;
        double dy = (p.posY + p.getEyeHeight()) - (posY + 1.6D);
        rotationPitch = (float) -(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * 180.0D / Math.PI);
    }

    // ---- modo 0 ----
    private void statua() {
        EntityPlayer p = worldObj.getClosestPlayerToEntity(this, 64.0D);
        if (p != null) guarda(p);
        if ((p != null && p.getDistanceToEntity(this) < 8.0F) || tempo > 36000) fumo();
    }

    private void fumo() {
        ((WorldServer) worldObj).func_147487_a("largesmoke", posX, posY + 1.0D, posZ, 50, 0.3D, 0.8D, 0.3D, 0.02D);
        setDead();
    }

    // ---- modo 1 ----
    private void cacciatore() {
        EntityPlayer p = worldObj.getClosestPlayerToEntity(this, 64.0D);
        if (p == null || !(p instanceof EntityPlayerMP)) {
            if (tempo > 200) setDead();
            return;
        }
        motionY = 0;
        guarda(p);
        if (tempo < 80) return; // prima resta fermo a guardarti
        double dx = p.posX - posX, dy = p.posY - posY, dz = p.posZ - posZ;
        double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (d < 0.9D) {
            RedSteveEvents.preso((EntityPlayerMP) p);
            setDead();
            return;
        }
        double passo = 0.16D; // circa 3 blocchi al secondo, passa attraverso tutto
        setPosition(posX + dx / d * passo, posY + dy / d * passo, posZ + dz / d * passo);
    }

    // ---- modo 2 ----
    private void inquilino() {
        if (casaX == 0 && casaY == 0 && casaZ == 0) return;
        if (!zaino.isEmpty()) {
            TileEntityChest cassa = cassaVicina();
            if (cassa != null) {
                if (getDistanceSq(cassa.xCoord + 0.5D, cassa.yCoord, cassa.zCoord + 0.5D) < 6.0D) {
                    swingItem();
                    deposita(cassa);
                } else if (tempo % 20 == 0) {
                    getNavigator().tryMoveToXYZ(cassa.xCoord + 0.5D, cassa.yCoord, cassa.zCoord + 0.5D, 0.23D);
                }
            } else {
                zaino.clear(); // nessuna cassa: butta via
            }
            return;
        }
        if (tempo % 40 == 0 && !haObiettivo) cercaLegna();
        if (haObiettivo) {
            if (getDistanceSq(obiettivoX + 0.5D, obiettivoY + 0.5D, obiettivoZ + 0.5D) < 9.0D) {
                Block b = worldObj.getBlock(obiettivoX, obiettivoY, obiettivoZ);
                if (b == Blocks.log || b == Blocks.log2) {
                    swingItem();
                    zaino.add(new ItemStack(Item.getItemFromBlock(b), 1, worldObj.getBlockMetadata(
                            obiettivoX, obiettivoY, obiettivoZ) & 3));
                    worldObj.playAuxSFX(2001, obiettivoX, obiettivoY, obiettivoZ, Block.getIdFromBlock(b));
                    worldObj.setBlockToAir(obiettivoX, obiettivoY, obiettivoZ);
                }
                haObiettivo = false;
            } else if (tempo % 20 == 0) {
                getNavigator().tryMoveToXYZ(obiettivoX + 0.5D, obiettivoY, obiettivoZ + 0.5D, 0.23D);
            }
        } else if (getNavigator().noPath() && tempo % 60 == 0) {
            getNavigator().tryMoveToXYZ(casaX + rand.nextInt(21) - 10, casaY, casaZ + rand.nextInt(21) - 10, 0.2D);
        }
        if (tempo % 100 == 0) {
            // come un giocatore: ogni tanto guarda in giro
            rotationYawHead = rotationYaw = rand.nextInt(360);
        }
    }

    private void cercaLegna() {
        if (!worldObj.getGameRules().getGameRuleBooleanValue("mobGriefing")) return;
        int bx = MathHelper.floor_double(posX), by = MathHelper.floor_double(posY), bz = MathHelper.floor_double(posZ);
        int migliore = Integer.MAX_VALUE;
        for (int x = -10; x <= 10; x++) {
            for (int y = -3; y <= 8; y++) {
                for (int z = -10; z <= 10; z++) {
                    Block b = worldObj.getBlock(bx + x, by + y, bz + z);
                    if ((b == Blocks.log || b == Blocks.log2) && x * x + y * y + z * z < migliore) {
                        migliore = x * x + y * y + z * z;
                        obiettivoX = bx + x;
                        obiettivoY = by + y;
                        obiettivoZ = bz + z;
                        haObiettivo = true;
                    }
                }
            }
        }
    }

    private TileEntityChest cassaVicina() {
        TileEntityChest migliore = null;
        double dist = 24 * 24;
        for (Object o : worldObj.loadedTileEntityList) {
            if (!(o instanceof TileEntityChest)) continue;
            TileEntity t = (TileEntity) o;
            double d = (t.xCoord - casaX) * (double) (t.xCoord - casaX) + (t.zCoord - casaZ) * (double) (t.zCoord - casaZ);
            if (d < dist) {
                dist = d;
                migliore = (TileEntityChest) o;
            }
        }
        return migliore;
    }

    private void deposita(IInventory cassa) {
        while (!zaino.isEmpty()) {
            ItemStack s = zaino.remove(0);
            boolean messo = false;
            for (int i = 0; i < cassa.getSizeInventory() && !messo; i++) {
                ItemStack presente = cassa.getStackInSlot(i);
                if (presente == null) {
                    cassa.setInventorySlotContents(i, s);
                    messo = true;
                } else if (presente.isItemEqual(s) && presente.stackSize + s.stackSize <= presente.getMaxStackSize()) {
                    presente.stackSize += s.stackSize;
                    messo = true;
                }
            }
        }
        cassa.markDirty();
    }

    // ---- danno e salvataggio ----
    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        int modo = getModo();
        if (modo == 2 || source == DamageSource.outOfWorld) return super.attackEntityFrom(source, amount);
        return false; // statua e cacciatore non si possono colpire
    }

    @Override
    public void onDeath(DamageSource source) {
        super.onDeath(source);
        if (!worldObj.isRemote && getModo() == 2 && proprietario.length() > 0) {
            NullData d = NullData.get(MinecraftServerOverworld.get());
            d.liberati.add(proprietario);
            d.markDirty();
        }
    }

    @Override
    public boolean writeToNBTOptional(NBTTagCompound nbt) {
        if (getModo() != 2) return false; // solo l'inquilino resta nel mondo
        return super.writeToNBTOptional(nbt);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setInteger("rsModo", getModo());
        nbt.setIntArray("rsCasa", new int[] {casaX, casaY, casaZ});
        nbt.setString("rsProp", proprietario);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        setModo(nbt.getInteger("rsModo"));
        int[] c = nbt.getIntArray("rsCasa");
        if (c.length == 3) {
            casaX = c[0];
            casaY = c[1];
            casaZ = c[2];
        }
        proprietario = nbt.getString("rsProp");
    }
}
