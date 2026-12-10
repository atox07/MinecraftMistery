package it.mcmistery;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;

public class BlockNull extends Block {
    public BlockNull() {
        super(Material.rock);
        setBlockName("mcmistery.bloccoNullo");
        setBlockTextureName("mcmistery:blocco_nullo");
        setHardness(1.5F);
        setLightOpacity(255);
    }
}
