package it.mcmistery;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Facing;
import net.minecraft.world.World;

public class ItemWitherEgg extends ItemMisteryEgg {
    public ItemWitherEgg() {
        super(false);
        setUnlocalizedName("mcmistery.uovoWither4");
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z,
            int side, float hitX, float hitY, float hitZ) {
        if (!world.isRemote) {
            EntityWither4 e = new EntityWither4(world);
            e.setLocationAndAngles(x + Facing.offsetsXForSide[side] + 0.5D, y + Facing.offsetsYForSide[side],
                    z + Facing.offsetsZForSide[side] + 0.5D, 0, 0);
            e.func_82206_m();
            world.spawnEntityInWorld(e);
            if (!player.capabilities.isCreativeMode) stack.stackSize--;
        }
        return true;
    }
}
