package it.mcmistery;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public class ItemE303Egg extends ItemMisteryEgg {
    public ItemE303Egg() {
        super(false);
        setUnlocalizedName("mcmistery.uovoE303");
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z,
            int side, float hitX, float hitY, float hitZ) {
        if (!world.isRemote && player instanceof EntityPlayerMP) {
            if (E303Events.spawna((EntityPlayerMP) player) && !player.capabilities.isCreativeMode) {
                stack.stackSize--;
            }
        }
        return true;
    }
}
