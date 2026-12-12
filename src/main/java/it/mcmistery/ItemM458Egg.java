package it.mcmistery;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public class ItemM458Egg extends ItemMisteryEgg {
    public ItemM458Egg() {
        super(false);
        setUnlocalizedName("mcmistery.uovoM458");
    }

    /** Fa partire l'intera sequenza (kick compreso). */
    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z,
            int side, float hitX, float hitY, float hitZ) {
        if (!world.isRemote && player instanceof EntityPlayerMP) {
            if (player.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG).getInteger("m458") == 0) {
                M458Events.inizia((EntityPlayerMP) player);
                if (!player.capabilities.isCreativeMode) stack.stackSize--;
            }
        }
        return true;
    }
}
