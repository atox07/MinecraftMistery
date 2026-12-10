package it.mcmistery;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Facing;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

public class ItemMisteryEgg extends Item {
    @SideOnly(Side.CLIENT)
    private IIcon overlay;

    private final boolean isNull;

    public ItemMisteryEgg(boolean isNull) {
        this.isNull = isNull;
        setUnlocalizedName(isNull ? "mcmistery.uovoNull" : "mcmistery.uovoEndermanBianco");
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z,
            int side, float hitX, float hitY, float hitZ) {
        if (!world.isRemote && isNull) {
            EntityNull n = new EntityNull(world);
            n.setPosition(x + Facing.offsetsXForSide[side] + 0.5D, y + Facing.offsetsYForSide[side],
                    z + Facing.offsetsZForSide[side] + 0.5D);
            // accovacciato: prova subito il jumpscare
            if (player.isSneaking()) n.jumpscare((net.minecraft.entity.player.EntityPlayerMP) player);
            world.spawnEntityInWorld(n);
        } else if (!world.isRemote) {
            EntityWhiteEnderman e = new EntityWhiteEnderman(world);
            e.setLocationAndAngles(x + Facing.offsetsXForSide[side] + 0.5D, y + Facing.offsetsYForSide[side],
                    z + Facing.offsetsZForSide[side] + 0.5D, world.rand.nextFloat() * 360.0F, 0);
            e.onSpawnWithEgg(null);
            e.func_110163_bv(); // non despawna
            world.spawnEntityInWorld(e);
            if (!player.capabilities.isCreativeMode) stack.stackSize--;
        }
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister register) {
        itemIcon = register.registerIcon("spawn_egg");
        overlay = register.registerIcon("spawn_egg_overlay");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamageForRenderPass(int damage, int pass) {
        return pass > 0 ? overlay : itemIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack stack, int pass) {
        if (isNull) return pass == 0 ? 0x111111 : 0xFF0000;
        return pass == 0 ? 0xFFFFFF : 0x00E640;
    }
}
