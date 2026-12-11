package it.mcmistery;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Facing;
import net.minecraft.world.World;

public class ItemIntruderEgg extends ItemMisteryEgg {
    public ItemIntruderEgg() {
        super(false);
        setUnlocalizedName("mcmistery.uovoIntruder");
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z,
            int side, float hitX, float hitY, float hitZ) {
        if (!world.isRemote) {
            // con Shift compare la versione gigante
            IntruderEvents.entra(world, x + Facing.offsetsXForSide[side] + 0.5D,
                    y + Facing.offsetsYForSide[side], z + Facing.offsetsZForSide[side] + 0.5D, player.isSneaking());
            if (!player.capabilities.isCreativeMode) stack.stackSize--;
        }
        return true;
    }
}
