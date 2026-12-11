package it.mcmistery;

import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.item.EntityEnderPearl;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntityCommandBlock;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

public class EntityIntruder extends EntityCreature {
    private static final int SCALA = 20; // indice del DataWatcher
    private static final String[] FRASI = {
        "I see you.", "I'm hungry.", "This prison won't hold me.", "Why do you keep walking?",
        "I can hear you thinking.", "Your world tastes good."};
    private static final String[] VICINO = {
        "Closer.", "You were here before.", "Don't wake up.", "Let me in.", "It's already too late."};

    private int resto = 160;  // tick che restano nella fase attuale
    private boolean inMovimento;
    private int pausaAssorbimento;
    private int prossimaFrase = 200;
    private int pausaVicino;
    private int vita;
    private float scalaApplicata = 1.0F;
    /** false = armato di spada di diamante, ti insegue e ti colpisce; true = mangia blocchi e cresce. */
    private boolean gigante;
    private int pausaAttacco = 100; // all'inizio non colpisce subito
    private int fuga;
    private int shift;          // tick rimasti di comportamento "shift"
    private boolean shiftRapido; // su e giu' a ripetizione, come fanno i giocatori
    private int distratto;      // tick in cui guarda altrove
    private double guardaX, guardaY, guardaZ;
    private int attesaMorso = 10;

    public EntityIntruder(World world) {
        super(world);
        setSize(0.6F, 1.8F);
        stepHeight = 0.6F;
        getNavigator().setAvoidsWater(true);
        tasks.addTask(0, new EntityAISwimming(this));
    }

    /** Va chiamato subito dopo la creazione. */
    public void configura(boolean gigante) {
        this.gigante = gigante;
        if (!gigante) {
            setCurrentItemOrArmor(0, new ItemStack(Items.diamond_sword));
            getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(40.0D);
            setHealth(40.0F);
        }
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(SCALA, Float.valueOf(1.0F));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.25D);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32.0D);
    }

    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    public float getScala() {
        return dataWatcher.getWatchableObjectFloat(SCALA);
    }

    private void setScala(float s) {
        dataWatcher.updateObject(SCALA, Float.valueOf(Math.max(1.0F, Math.min(4.0F, s))));
    }

    private void aggiornaDimensioni() {
        float s = getScala();
        if (s != scalaApplicata) {
            scalaApplicata = s;
            setSize(0.6F * s, 1.8F * s);
            setPosition(posX, posY, posZ);
        }
    }

    @Override
    public float getEyeHeight() {
        return height * 0.9F;
    }

    @Override
    public void onLivingUpdate() {
        aggiornaDimensioni();
        super.onLivingUpdate();
        updateArmSwingProgress(); // anima il braccio, anche sul client
        if (worldObj.isRemote || isDead) return;

        if (++vita > 6000) { // dopo 5 minuti se ne va
            esci();
            return;
        }
        if (ticksExisted % 20 == 0 && rilevato()) {
            glitch();
            return;
        }
        EntityPlayer p = worldObj.getClosestPlayerToEntity(this, 64.0D);
        muovi(p);
        if (p != null) {
            comportati();
            if (distratto > 0) getLookHelper().setLookPosition(guardaX, guardaY, guardaZ, 40.0F, 40.0F);
            else getLookHelper().setLookPositionWithEntity(p, 30.0F, 30.0F);
            if (!inMovimento && distratto == 0) {
                float yaw = (float) (Math.atan2(p.posZ - posZ, p.posX - posX) * 180.0D / Math.PI) - 90.0F;
                rotationYaw = renderYawOffset = yaw;
            }
        }
        if (!gigante) colpisci(p);
        if (pausaAssorbimento > 0) pausaAssorbimento--;
        else if (gigante && !inMovimento && --attesaMorso <= 0) {
            assorbi();
            attesaMorso = 4 + rand.nextInt(17); // ritmo irregolare
        }

        if (pausaVicino > 0) pausaVicino--;
        if (p != null && pausaVicino == 0 && p.getDistanceToEntity(this) < 5.0F) {
            scrivi(VICINO[rand.nextInt(VICINO.length)]);
            pausaVicino = 300;
        }
        if (--prossimaFrase <= 0) {
            scrivi(FRASI[rand.nextInt(FRASI.length)]);
            prossimaFrase = 600 + rand.nextInt(900);
        }
        if (ticksExisted % 10 == 0) allucinazioni();
    }

    /** Gesti improvvisi: shift, pugni a vuoto, saltelli e occhiate altrove. */
    private void comportati() {
        if (shift == 0 && rand.nextInt(120) == 0) {
            shiftRapido = rand.nextBoolean();
            shift = shiftRapido ? 12 + rand.nextInt(25) : 20 + rand.nextInt(60);
        }
        if (shift > 0) shift--;
        setSneaking(shift > 0 && (!shiftRapido || (shift / 3) % 2 == 0));

        if (rand.nextInt(200) == 0) swingItem();
        if (onGround && rand.nextInt(300) == 0) getJumpHelper().setJumping();

        if (distratto > 0) distratto--;
        else if (rand.nextInt(250) == 0) {
            distratto = 10 + rand.nextInt(25);
            guardaX = posX + rand.nextInt(11) - 5;
            guardaY = posY + rand.nextInt(5) - 1;
            guardaZ = posZ + rand.nextInt(11) - 5;
        }
    }

    /** Con la spada: se sei a portata ti colpisce, anche mentre e' fermo. */
    private void colpisci(EntityPlayer p) {
        if (pausaAttacco > 0) pausaAttacco--;
        if (p == null || pausaAttacco > 0 || p.capabilities.isCreativeMode || p.getDistanceToEntity(this) > 2.6F
                || !canEntityBeSeen(p) || worldObj.difficultySetting.getDifficultyId() == 0) return;
        if (rand.nextInt(25) != 0) return; // solo ogni tanto, a caso
        swingItem();
        if (rand.nextInt(10) < 7) { // a volte fa solo il gesto
            p.attackEntityFrom(DamageSource.causeMobDamage(this), 7.0F); // come una spada di diamante
        }
        // un tocco e si allontana
        pausaAttacco = 100 + rand.nextInt(300);
        fuga = 40 + rand.nextInt(60);
    }

    /** Circa 80% fermo, 20% in movimento tra 0.5 e 5 blocchi al secondo. */
    private void muovi(EntityPlayer p) {
        if (fuga > 0 && p != null) {
            fuga--;
            inMovimento = true;
            if (fuga % 10 == 0) {
                double dx = posX - p.posX, dz = posZ - p.posZ;
                double l = Math.max(0.1D, Math.sqrt(dx * dx + dz * dz));
                getNavigator().tryMoveToXYZ(posX + dx / l * 12, posY, posZ + dz / l * 12,
                        Math.sqrt((2.0D + rand.nextDouble() * 3.0D) / 43.0D));
            }
            return;
        }
        if (--resto <= 0) {
            inMovimento = !inMovimento;
            resto = inMovimento ? 40 + rand.nextInt(41) : 160 + rand.nextInt(161);
            if (!inMovimento) getNavigator().clearPathEntity();
        }
        if (inMovimento && resto % 20 == 0) {
            double x = posX + rand.nextInt(17) - 8, y = posY, z = posZ + rand.nextInt(17) - 8;
            if (p != null && (!gigante || p.getDistanceToEntity(this) > 8.0F)) {
                x = p.posX;
                y = p.boundingBox.minY;
                z = p.posZ;
            }
            double blocchiAlSecondo = 0.5D + rand.nextDouble() * 4.5D;
            // con attributo 1.0, la velocita' reale e' circa 43 * v * v
            getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(1.0D);
            getNavigator().tryMoveToXYZ(x, y, z, Math.sqrt(blocchiAlSecondo / 43.0D));
        }
    }

    /** Mangia un oggetto o un blocco alla volta nel raggio di 5 blocchi, mai sotto i piedi. */
    private void assorbi() {
        List<?> oggetti = worldObj.getEntitiesWithinAABB(EntityItem.class, boundingBox.expand(5, 5, 5));
        for (Object o : oggetti) {
            EntityItem item = (EntityItem) o;
            if (item.isDead) continue;
            swingItem();
            setScala(getScala() + valore(item.getEntityItem().getItem()));
            item.setDead();
            return;
        }
        if (!worldObj.getGameRules().getGameRuleBooleanValue("mobGriefing")) return;
        int cx = MathHelper.floor_double(posX);
        int cy = MathHelper.floor_double(boundingBox.minY + 0.1D);
        int cz = MathHelper.floor_double(posZ);
        int bx = 0, by = 0, bz = 0;
        int migliore = Integer.MAX_VALUE;
        for (int x = -5; x <= 5; x++) {
            for (int y = 0; y <= 5; y++) {
                for (int z = -5; z <= 5; z++) {
                    int d = x * x + y * y + z * z;
                    if (d > 25 || d >= migliore) continue;
                    Block b = worldObj.getBlock(cx + x, cy + y, cz + z);
                    if (b.getMaterial().isLiquid() || b == Blocks.air || b == Blocks.obsidian
                            || b == Blocks.bedrock || b == Blocks.command_block
                            || b.getBlockHardness(worldObj, cx + x, cy + y, cz + z) < 0) continue;
                    migliore = d;
                    bx = cx + x;
                    by = cy + y;
                    bz = cz + z;
                }
            }
        }
        if (migliore == Integer.MAX_VALUE) return;
        Block b = worldObj.getBlock(bx, by, bz);
        // si gira verso il blocco e lo colpisce
        guardaX = bx + 0.5D;
        guardaY = by + 0.5D;
        guardaZ = bz + 0.5D;
        distratto = 8;
        swingItem();
        worldObj.playAuxSFX(2001, bx, by, bz,
                Block.getIdFromBlock(b) + (worldObj.getBlockMetadata(bx, by, bz) << 12));
        worldObj.setBlockToAir(bx, by, bz);
        setScala(getScala() + valore(Item.getItemFromBlock(b)));
    }

    private float valore(Item i) {
        if (i == Items.diamond || i == Items.emerald || i == Items.nether_star
                || i == Item.getItemFromBlock(Blocks.diamond_block)
                || i == Item.getItemFromBlock(Blocks.diamond_ore)
                || i == Item.getItemFromBlock(Blocks.emerald_block)
                || i == Item.getItemFromBlock(Blocks.emerald_ore)
                || i == Item.getItemFromBlock(Blocks.beacon)) return 1.5F;
        if (i == Items.gold_ingot || i == Items.iron_ingot
                || i == Item.getItemFromBlock(Blocks.gold_ore)
                || i == Item.getItemFromBlock(Blocks.gold_block)
                || i == Item.getItemFromBlock(Blocks.iron_block)
                || i == Item.getItemFromBlock(Blocks.lapis_ore)) return 0.3F;
        return 0.05F;
    }

    private void allucinazioni() {
        for (Object o : worldObj.playerEntities) {
            EntityPlayerMP p = (EntityPlayerMP) o;
            if (p.getDistanceToEntity(this) > 20.0F || !p.canEntityBeSeen(this)) continue;
            if (p.inventory.armorItemInSlot(3) != null && p.inventory.armorItemInSlot(3).getItem()
                    == Item.getItemFromBlock(Blocks.pumpkin)) continue;
            Vec3 sguardo = p.getLook(1.0F).normalize();
            Vec3 verso = Vec3.createVectorHelper(posX - p.posX,
                    boundingBox.minY + height * 0.7D - p.posY - p.getEyeHeight(), posZ - p.posZ).normalize();
            if (sguardo.dotProduct(verso) < 0.96D) continue;
            p.addPotionEffect(new PotionEffect(Potion.confusion.id, 140, 0));
            p.addPotionEffect(new PotionEffect(Potion.blindness.id, 50, 0));
            if (rand.nextInt(6) == 0) {
                worldObj.playSoundAtEntity(p, rand.nextBoolean() ? "ambient.cave.cave" : "mob.endermen.stare",
                        0.7F, 0.5F);
            }
        }
    }

    /** Giocatore in creativa nel mondo, o command block alimentato entro 16 blocchi. */
    private boolean rilevato() {
        for (Object o : worldObj.playerEntities) {
            if (((EntityPlayer) o).capabilities.isCreativeMode) return true;
        }
        for (Object o : worldObj.loadedTileEntityList) {
            if (o instanceof TileEntityCommandBlock) {
                TileEntityCommandBlock t = (TileEntityCommandBlock) o;
                if (getDistanceSq(t.xCoord, t.yCoord, t.zCoord) < 256
                        && worldObj.isBlockIndirectlyGettingPowered(t.xCoord, t.yCoord, t.zCoord)) return true;
            }
        }
        return false;
    }

    private void glitch() {
        worldObj.playSoundAtEntity(this, "random.break", 2.0F, 0.1F);
        worldObj.playSoundAtEntity(this, "mob.endermen.portal", 2.0F, 2.0F);
        annuncia("\u00a7c<TheIntruder> ERR_0x00 :: \u00a7kXXXXXXXX\u00a7r\u00a7c :: OBSERVER_DETECTED");
        esci();
    }

    private void esci() {
        ((WorldServer) worldObj).func_147487_a("largesmoke", posX, posY + height / 2, posZ, 60,
                0.4D, height / 3, 0.4D, 0.02D);
        annuncia("\u00a7eTheIntruder left the game");
        setDead();
    }

    private void scrivi(String testo) {
        annuncia("<TheIntruder> " + testo);
    }

    private void annuncia(String testo) {
        for (Object o : worldObj.playerEntities) {
            ((EntityPlayer) o).addChatMessage(new ChatComponentText(testo));
        }
    }

    /** Solo la Ender Pearl ha effetto: riporta l'altezza normale. */
    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source == DamageSource.outOfWorld) return super.attackEntityFrom(source, amount);
        if (!worldObj.isRemote && source.getSourceOfDamage() instanceof EntityEnderPearl) {
            setScala(1.0F);
            pausaAssorbimento = 1200;
            worldObj.playSoundAtEntity(this, "mob.endermen.hit", 1.5F, 0.5F);
            scrivi("NO.");
        }
        return false;
    }

    @Override
    public boolean writeToNBTOptional(NBTTagCompound nbt) {
        return false;
    }
}
