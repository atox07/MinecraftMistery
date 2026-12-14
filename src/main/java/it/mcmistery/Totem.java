package it.mcmistery;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Totem: fila di 4 blocchi di sabbia delle anime, sotto 1 o 2 blocchi al centro, sopra 4 teschi wither.
 * I teschi vengono piazzati dalla mod, cosi' il Wither normale non nasce dopo il terzo.
 */
@Mod.EventBusSubscriber(modid = McMistery.MODID)
public class Totem {
    @SubscribeEvent
    public static void onClick(PlayerInteractEvent.RightClickBlock event) {
        Level w = event.getLevel();
        if (w.isClientSide || event.getHand() != InteractionHand.MAIN_HAND) return;
        ItemStack mano = event.getItemStack();
        if (!mano.is(Items.WITHER_SKELETON_SKULL) || !Impostazioni.attiva(w.getServer(), "wither4")) return;
        Direction f = event.getFace();
        if (f == null || f == Direction.DOWN) return;
        BlockPos p = event.getPos().relative(f);
        if (!w.isEmptyBlock(p)) return;
        int x = p.getX(), y = p.getY(), z = p.getZ();

        for (int asse = 0; asse < 2; asse++) {
            int ax = asse == 0 ? 1 : 0, az = 1 - ax;
            for (int i = 0; i < 4; i++) {
                int sx = x - ax * i, sz = z - az * i;
                if (!base(w, sx, y - 1, sz, ax, az)) continue;

                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
                w.setBlock(p, Blocks.WITHER_SKELETON_SKULL.defaultBlockState().setValue(SkullBlock.ROTATION, 0), 3);
                if (!event.getEntity().getAbilities().instabuild) mano.shrink(1);
                for (int k = 0; k < 4; k++) {
                    if (!teschio(w, sx + ax * k, y, sz + az * k)) return;
                }
                evoca(w, sx, y, sz, ax, az);
                return;
            }
        }
    }

    private static boolean sabbia(Level w, int x, int y, int z) {
        return w.getBlockState(new BlockPos(x, y, z)).is(BlockTags.WITHER_SUMMON_BASE_BLOCKS);
    }

    private static boolean base(Level w, int x, int y, int z, int ax, int az) {
        for (int k = 0; k < 4; k++) {
            if (!sabbia(w, x + ax * k, y, z + az * k)) return false;
        }
        return sabbia(w, x + ax, y - 1, z + az) || sabbia(w, x + ax * 2, y - 1, z + az * 2);
    }

    private static boolean teschio(Level w, int x, int y, int z) {
        BlockState s = w.getBlockState(new BlockPos(x, y, z));
        return s.is(Blocks.WITHER_SKELETON_SKULL) || s.is(Blocks.WITHER_SKELETON_WALL_SKULL);
    }

    private static void evoca(Level w, int x, int y, int z, int ax, int az) {
        for (int k = 0; k < 4; k++) {
            w.setBlock(new BlockPos(x + ax * k, y, z + az * k), Blocks.AIR.defaultBlockState(), 2);
            w.setBlock(new BlockPos(x + ax * k, y - 1, z + az * k), Blocks.AIR.defaultBlockState(), 2);
        }
        for (int k = 1; k <= 2; k++) {
            if (sabbia(w, x + ax * k, y - 2, z + az * k)) {
                w.setBlock(new BlockPos(x + ax * k, y - 2, z + az * k), Blocks.AIR.defaultBlockState(), 2);
            }
        }
        EntityWither4 boss = McMistery.WITHER4.get().create(w);
        if (boss == null) return;
        boss.moveTo(x + ax * 1.5D + 0.5D, y - 1.45D, z + az * 1.5D + 0.5D, ax == 1 ? 0 : 90, 0);
        boss.yBodyRot = boss.getYRot();
        boss.makeInvulnerable();
        w.addFreshEntity(boss);
    }
}
