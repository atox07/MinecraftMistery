package it.mcmistery;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 1 creeper su 4 e' debole: quando muore, dopo 3 secondi il terreno esplode ed esce il fantasma. */
@Mod.EventBusSubscriber(modid = McMistery.MODID)
public class GhostEvents {
    private static final String DEBOLE = "mcmisteryFantasma";
    private static final int ATTESA = 60; // 3 secondi

    private static class Scoppio {
        ResourceKey<Level> mondo;
        double x, y, z;
        int tick = ATTESA;
    }

    private static final List<Scoppio> scoppi = new ArrayList<Scoppio>();

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || event.loadedFromDisk()
                || !(event.getEntity() instanceof Creeper c) || c.getType() != EntityType.CREEPER) return;
        MinecraftServer server = event.getLevel().getServer();
        if (!Impostazioni.caso(c.getRandom().nextDouble(), server, "ghost_creeper", 4)) return;
        c.getPersistentData().putBoolean(DEBOLE, true);
        c.getAttribute(Attributes.MAX_HEALTH).setBaseValue(4.0D); // un colpo di spada di legno
        c.setHealth(4.0F);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Creeper c) || c.level().isClientSide
                || !c.getPersistentData().getBoolean(DEBOLE)) return;
        Scoppio s = new Scoppio();
        s.mondo = c.level().dimension();
        s.x = c.getX();
        s.y = c.getY();
        s.z = c.getZ();
        scoppi.add(s);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        for (Iterator<Scoppio> i = scoppi.iterator(); i.hasNext();) {
            Scoppio s = i.next();
            if (--s.tick > 0) continue;
            i.remove();
            ServerLevel w = event.getServer().getLevel(s.mondo);
            if (w == null) continue;
            w.explode(null, s.x, s.y, s.z, 3.0F, Level.ExplosionInteraction.MOB); // come un creeper
            EntityGhostCreeper g = McMistery.GHOST_CREEPER.get().create(w);
            if (g == null) continue;
            g.setPos(s.x, s.y, s.z);
            w.addFreshEntity(g);
        }
    }

    @SubscribeEvent
    public static void onStop(ServerStoppingEvent event) {
        scoppi.clear();
    }
}
