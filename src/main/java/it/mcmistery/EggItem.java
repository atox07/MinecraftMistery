package it.mcmistery;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/** Uovo con un'azione qualsiasi: spawna una creatura o fa partire un evento. */
public class EggItem extends Item {
    public interface Use {
        InteractionResult use(UseOnContext ctx);
    }

    private final int primario, secondario;
    private final Use use;

    public EggItem(int primario, int secondario, Use use) {
        super(new Item.Properties());
        this.primario = primario;
        this.secondario = secondario;
        this.use = use;
    }

    /** Colore dei due strati dell'icona (tint 0 = base, tint 1 = macchie). */
    public int color(int tint) {
        return tint == 0 ? primario : secondario;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (ctx.getLevel().isClientSide) return InteractionResult.SUCCESS;
        return use.use(ctx);
    }
}
