package it.mcmistery;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.stats.Achievement;
import net.minecraft.world.biome.BiomeGenBase;

@Mod(modid = McMistery.MODID, name = "Minecraft Mistery", version = "1.0.0")
public class McMistery {
    public static final String MODID = "mcmistery";
    public static SimpleNetworkWrapper network;

    @Mod.Instance(MODID)
    public static McMistery instance;

    @SidedProxy(clientSide = "it.mcmistery.client.ClientProxy", serverSide = "it.mcmistery.CommonProxy")
    public static CommonProxy proxy;

    public static final CreativeTabs TAB = new CreativeTabs(MODID) {
        @Override
        public Item getTabIconItem() {
            return uovo;
        }
    };
    public static Item uovo;
    public static Achievement ACH_RUN;
    public static Item uovoNull;
    public static Block bloccoNullo;

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        ACH_RUN = new Achievement("achievement.mcmistery.run", "mcmistery.run", 0, 0, Items.leather_boots, null);
        ACH_RUN.initIndependentStat().registerStat();
        uovo = new ItemMisteryEgg(false).setCreativeTab(TAB);
        GameRegistry.registerItem(uovo, "uovo_enderman_bianco");

        network = NetworkRegistry.INSTANCE.newSimpleChannel(MODID);
        network.registerMessage(PacketGrab.Handler.class, PacketGrab.class, 0, Side.CLIENT);
        network.registerMessage(PacketSkin.Handler.class, PacketSkin.class, 2, Side.CLIENT);

        EntityRegistry.registerGlobalEntityID(EntityWhiteEnderman.class, MODID + ".EndermanBianco",
                EntityRegistry.findGlobalUniqueEntityId());
        EntityRegistry.registerModEntity(EntityWhiteEnderman.class, "EndermanBianco", 0, this, 80, 3, true);

        // Raro: peso 1 (l'enderman normale ha 10)
        for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) {
            if (biome != null && biome != BiomeGenBase.hell && biome != BiomeGenBase.sky
                    && biome != BiomeGenBase.mushroomIsland && biome != BiomeGenBase.mushroomIslandShore) {
                EntityRegistry.addSpawn(EntityWhiteEnderman.class, 1, 1, 1, EnumCreatureType.monster, biome);
            }
        }
        uovoNull = new ItemMisteryEgg(true).setCreativeTab(TAB);
        GameRegistry.registerItem(uovoNull, "uovo_null");
        bloccoNullo = new BlockNull().setCreativeTab(TAB);
        GameRegistry.registerBlock(bloccoNullo, "blocco_nullo");
        EntityRegistry.registerModEntity(EntityNull.class, "Null", 1, this, 80, 3, true);
        network.registerMessage(PacketCrash.Handler.class, PacketCrash.class, 1, Side.CLIENT);
        NullEvents eventi = new NullEvents();
        FMLCommonHandler.instance().bus().register(eventi);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(eventi);
        Item uovoWither = new ItemWitherEgg().setCreativeTab(TAB);
        GameRegistry.registerItem(uovoWither, "uovo_wither4");
        EntityRegistry.registerModEntity(EntityWither4.class, "Wither4", 2, this, 80, 3, true);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new Totem());
        Item uovoIntruder = new ItemIntruderEgg().setCreativeTab(TAB);
        GameRegistry.registerItem(uovoIntruder, "uovo_intruder");
        EntityRegistry.registerModEntity(EntityIntruder.class, "TheIntruder", 3, this, 80, 3, true);
        FMLCommonHandler.instance().bus().register(new IntruderEvents());
        Item uovoError = new ItemErrorEgg().setCreativeTab(TAB);
        GameRegistry.registerItem(uovoError, "uovo_error");
        EntityRegistry.registerModEntity(EntityError.class, "Error", 4, this, 96, 3, true);
        FMLCommonHandler.instance().bus().register(new ErrorEvents());
        Item uovoFrost = new ItemFrostEgg().setCreativeTab(TAB);
        GameRegistry.registerItem(uovoFrost, "uovo_frostgirl");
        EntityRegistry.registerModEntity(EntityFrostGirl.class, "FrostGirl", 5, this, 160, 3, true);
        FrostEvents frost = new FrostEvents();
        FMLCommonHandler.instance().bus().register(frost);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(frost);
        Item uovoNegative = new ItemNegativeEgg().setCreativeTab(TAB);
        GameRegistry.registerItem(uovoNegative, "uovo_negative");
        EntityRegistry.registerModEntity(EntityNegative.class, "Negative", 6, this, 96, 3, true);
        FMLCommonHandler.instance().bus().register(new NegativeEvents());
        Item uovoSangue = new ItemBloodEgg().setCreativeTab(TAB);
        GameRegistry.registerItem(uovoSangue, "uovo_sangue");
        EntityRegistry.registerModEntity(EntityBloodCreeper.class, "BloodCreeper", 7, this, 80, 3, true);
        FMLCommonHandler.instance().bus().register(new BloodEvents());
        Item uovoHero = new ItemHeroEgg().setCreativeTab(TAB);
        GameRegistry.registerItem(uovoHero, "uovo_herobrine");
        EntityRegistry.registerModEntity(EntityHerobrine.class, "Herobrine", 8, this, 96, 3, true);
        FMLCommonHandler.instance().bus().register(new HeroEvents());
        Item uovo303 = new ItemE303Egg().setCreativeTab(TAB);
        GameRegistry.registerItem(uovo303, "uovo_entity303");
        EntityRegistry.registerModEntity(EntityE303.class, "Entity303", 9, this, 96, 3, true);
        FMLCommonHandler.instance().bus().register(new E303Events());
        Item uovoLick = new ItemLickEgg().setCreativeTab(TAB);
        GameRegistry.registerItem(uovoLick, "uovo_lick");
        EntityRegistry.registerModEntity(EntityLick.class, "Lick", 10, this, 96, 3, true);
        LickEvents lick = new LickEvents();
        FMLCommonHandler.instance().bus().register(lick);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(lick);
        Item uovoM458 = new ItemM458Egg().setCreativeTab(TAB);
        GameRegistry.registerItem(uovoM458, "uovo_m458");
        EntityRegistry.registerModEntity(EntityM458.class, "EntityM458", 11, this, 96, 3, true);
        FMLCommonHandler.instance().bus().register(new M458Events());
        Item uovoRed = new ItemRedSteveEgg().setCreativeTab(TAB);
        GameRegistry.registerItem(uovoRed, "uovo_redsteve");
        EntityRegistry.registerModEntity(EntityRedSteve.class, "RedSteve", 12, this, 96, 3, true);
        RedSteveEvents rs = new RedSteveEvents();
        FMLCommonHandler.instance().bus().register(rs);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(rs);
        proxy.init();
    }
}
