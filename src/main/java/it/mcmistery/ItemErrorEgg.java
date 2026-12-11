package it.mcmistery;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Facing;
import net.minecraft.world.World;

public class ItemErrorEgg extends ItemMisteryEgg {
    public ItemErrorEgg() {
        super(false);
        setUnlocalizedName("mcmistery.uovoError");
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z,
            int side, float hitX, float hitY, float hitZ) {
        if (!world.isRemote) {
            EntityError e = new EntityError(world);
            e.setPosition(x + Facing.offsetsXForSide[side] + 0.5D, y + Facing.offsetsYForSide[side],
                    z + Facing.offsetsZForSide[side] + 0.5D);
            world.spawnEntityInWorld(e);
            if (!player.capabilities.isCreativeMode) stack.stackSize--;
        }
        return true;
    }
}
