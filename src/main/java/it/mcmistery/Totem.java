package it.mcmistery;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntitySkull;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

/**
 * Totem: fila di 4 soul sand, sotto 1 o 2 blocchi al centro, sopra 4 teschi wither.
 * I teschi vengono piazzati dalla mod, cosi' il Wither normale non nasce dopo il terzo.
 */
public class Totem {
    @SubscribeEvent
    public void onClick(PlayerInteractEvent event) {
        World w = event.world;
        if (w.isRemote || event.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK) return;
        ItemStack mano = event.entityPlayer.getCurrentEquippedItem();
        if (mano == null || mano.getItem() != Items.skull || mano.getItemDamage() != 1) return;
        ForgeDirection f = ForgeDirection.getOrientation(event.face);
        int x = event.x + f.offsetX, y = event.y + f.offsetY, z = event.z + f.offsetZ;
        if (f == ForgeDirection.DOWN || !w.isAirBlock(x, y, z)) return;

        for (int asse = 0; asse < 2; asse++) {
            int ax = asse == 0 ? 1 : 0, az = 1 - ax;
            for (int i = 0; i < 4; i++) {
                int sx = x - ax * i, sz = z - az * i;
                if (!base(w, sx, y - 1, sz, ax, az)) continue;

                event.setCanceled(true);
                w.setBlock(x, y, z, Blocks.skull, 1, 3);
                TileEntity te = w.getTileEntity(x, y, z);
                if (te instanceof TileEntitySkull) {
                    ((TileEntitySkull) te).func_152107_a(1);
                    w.markBlockForUpdate(x, y, z);
                }
                if (!event.entityPlayer.capabilities.isCreativeMode) {
                    mano.stackSize--;
                    if (mano.stackSize <= 0) {
                        event.entityPlayer.inventory.mainInventory[event.entityPlayer.inventory.currentItem] = null;
                    }
                }
                for (int k = 0; k < 4; k++) {
                    if (!teschio(w, sx + ax * k, y, sz + az * k)) return;
                }
                evoca(w, sx, y, sz, ax, az);
                return;
            }
        }
    }

    private boolean base(World w, int x, int y, int z, int ax, int az) {
        for (int k = 0; k < 4; k++) {
            if (w.getBlock(x + ax * k, y, z + az * k) != Blocks.soul_sand) return false;
        }
        return w.getBlock(x + ax, y - 1, z + az) == Blocks.soul_sand
                || w.getBlock(x + ax * 2, y - 1, z + az * 2) == Blocks.soul_sand;
    }

    private boolean teschio(World w, int x, int y, int z) {
        if (w.getBlock(x, y, z) != Blocks.skull) return false;
        TileEntity te = w.getTileEntity(x, y, z);
        return te instanceof TileEntitySkull && ((TileEntitySkull) te).func_145904_a() == 1;
    }

    private void evoca(World w, int x, int y, int z, int ax, int az) {
        for (int k = 0; k < 4; k++) {
            w.setBlockToAir(x + ax * k, y, z + az * k);
            w.setBlockToAir(x + ax * k, y - 1, z + az * k);
        }
        for (int k = 1; k <= 2; k++) {
            if (w.getBlock(x + ax * k, y - 2, z + az * k) == Blocks.soul_sand) {
                w.setBlockToAir(x + ax * k, y - 2, z + az * k);
            }
        }
        EntityWither4 boss = new EntityWither4(w);
        boss.setLocationAndAngles(x + ax * 1.5D + 0.5D, y - 1.45D, z + az * 1.5D + 0.5D, ax == 1 ? 0 : 90, 0);
        boss.renderYawOffset = boss.rotationYaw;
        boss.func_82206_m();
        w.spawnEntityInWorld(boss);
    }
}
