package it.mcmistery.client;

import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import it.mcmistery.CommonProxy;
import it.mcmistery.EntityWhiteEnderman;

public class ClientProxy extends CommonProxy {
    private final GrabHandler handler = new GrabHandler();

    @Override
    public void init() {
        RenderingRegistry.registerEntityRenderingHandler(EntityWhiteEnderman.class, new RenderWhiteEnderman());
        FMLCommonHandler.instance().bus().register(handler);
    }

    @Override
    public void grab(int entityId, int ticks) {
        handler.entityId = entityId;
        handler.ticks = ticks;
    }
}
