package it.mcmistery;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Facing;
import net.minecraft.world.World;

public class ItemBloodEgg extends ItemMisteryEgg {
    public ItemBloodEgg() {
        super(false);
        setUnlocalizedName("mcmistery.uovoSangue");
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z,
            int side, float hitX, float hitY, float hitZ) {
        if (!world.isRemote) {
            EntityBloodCreeper c = new EntityBloodCreeper(world);
            c.setPosition(x + Facing.offsetsXForSide[side] + 0.5D, y + Facing.offsetsYForSide[side],
                    z + Facing.offsetsZForSide[side] + 0.5D);
            world.spawnEntityInWorld(c);
            if (!player.capabilities.isCreativeMode) stack.stackSize--;
        }
        return true;
    }
}
