package it.mcmistery;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public class ItemLickEgg extends ItemMisteryEgg {
    public ItemLickEgg() {
        super(false);
        setUnlocalizedName("mcmistery.uovoLick");
    }

    /** Compare dietro di te. Con Shift lascia invece solo una L (o una croce) sul terreno. */
    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z,
            int side, float hitX, float hitY, float hitZ) {
        if (!world.isRemote && player instanceof EntityPlayerMP) {
            if (player.isSneaking()) {
                LickEvents.segno((EntityPlayerMP) player, world.rand.nextBoolean());
            } else if (LickEvents.appariDietro((EntityPlayerMP) player) && !player.capabilities.isCreativeMode) {
                stack.stackSize--;
            }
        }
        return true;
    }
}
