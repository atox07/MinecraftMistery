package it.mcmistery;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public class ItemRedSteveEgg extends ItemMisteryEgg {
    public ItemRedSteveEgg() {
        super(false);
        setUnlocalizedName("mcmistery.uovoRedSteve");
    }

    /** Costruisce subito la casetta con Red Steve, a 45-70 blocchi da te. */
    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z,
            int side, float hitX, float hitY, float hitZ) {
        if (!world.isRemote && player instanceof EntityPlayerMP) {
            RedSteveEvents.costruisciCasetta((EntityPlayerMP) player);
            if (!player.capabilities.isCreativeMode) stack.stackSize--;
        }
        return true;
    }
}
