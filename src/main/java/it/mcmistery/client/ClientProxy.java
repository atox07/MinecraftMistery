package it.mcmistery.client;

import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import it.mcmistery.CommonProxy;
import it.mcmistery.EntityNull;
import it.mcmistery.EntityWhiteEnderman;

public class ClientProxy extends CommonProxy {
    private final GrabHandler handler = new GrabHandler();

    private final CrashHandler crashHandler = new CrashHandler();

    @Override
    public void crash() {
        crashHandler.richiesto = true;
    }

    @Override
    public void init() {
        RenderingRegistry.registerEntityRenderingHandler(it.mcmistery.EntityIntruder.class, new RenderIntruder());
        RenderingRegistry.registerEntityRenderingHandler(it.mcmistery.EntityWither4.class, new RenderWither4());
        RenderingRegistry.registerEntityRenderingHandler(EntityNull.class, new RenderNull());
        FMLCommonHandler.instance().bus().register(crashHandler);
        RenderingRegistry.registerEntityRenderingHandler(EntityWhiteEnderman.class, new RenderWhiteEnderman());
        FMLCommonHandler.instance().bus().register(handler);
    }

    @Override
    public void grab(int entityId, int ticks) {
        handler.entityId = entityId;
        handler.ticks = ticks;
    }
}
