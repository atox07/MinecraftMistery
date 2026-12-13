package it.mcmistery;

import net.minecraft.nbt.Tag;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Fa sopravvivere alla morte i dati salvati sul giocatore (stati delle creature). */
@Mod.EventBusSubscriber(modid = McMistery.MODID)
public class Persist {
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        Tag vecchio = event.getOriginal().getPersistentData().get(Util.PERSISTED);
        if (vecchio != null) {
            event.getEntity().getPersistentData().put(Util.PERSISTED, vecchio.copy());
        }
    }
}
