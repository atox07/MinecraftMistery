package it.mcmistery;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public class ItemHeroEgg extends ItemMisteryEgg {
    public ItemHeroEgg() {
        super(false);
        setUnlocalizedName("mcmistery.uovoHerobrine");
    }

    /** Compare lontano, come nel gioco normale. */
    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z,
            int side, float hitX, float hitY, float hitZ) {
        if (!world.isRemote && player instanceof EntityPlayerMP) {
            if (HeroEvents.spawna((EntityPlayerMP) player) && !player.capabilities.isCreativeMode) {
                stack.stackSize--;
            }
        }
        return true;
    }
}
