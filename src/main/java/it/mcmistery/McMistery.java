package it.mcmistery;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.item.Item;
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

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        uovo = new ItemMisteryEgg().setCreativeTab(TAB);
        GameRegistry.registerItem(uovo, "uovo_enderman_bianco");

        network = NetworkRegistry.INSTANCE.newSimpleChannel(MODID);
        network.registerMessage(PacketGrab.Handler.class, PacketGrab.class, 0, Side.CLIENT);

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
        proxy.init();
    }
}
