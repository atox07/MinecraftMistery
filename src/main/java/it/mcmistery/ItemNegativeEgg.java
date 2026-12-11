package it.mcmistery;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Facing;
import net.minecraft.world.World;

public class ItemNegativeEgg extends ItemMisteryEgg {
    public ItemNegativeEgg() {
        super(false);
        setUnlocalizedName("mcmistery.uovoNegative");
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z,
            int side, float hitX, float hitY, float hitZ) {
        if (!world.isRemote) {
            EntityNegative n = new EntityNegative(world);
            n.setPosition(x + Facing.offsetsXForSide[side] + 0.5D, y + Facing.offsetsYForSide[side],
                    z + Facing.offsetsZForSide[side] + 0.5D);
            world.spawnEntityInWorld(n);
            if (!player.capabilities.isCreativeMode) stack.stackSize--;
        }
        return true;
    }
}
