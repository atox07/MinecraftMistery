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
    public void crash(int tipo) {
        if (tipo == 3) NegativeOverlay.attivo = true;
        else if (tipo == 7) MessageOverlay.ticks = 160;
        else if (tipo == 8) MessageOverlay.rosso = 1;
        else if (tipo == 9) MessageOverlay.rosso = 0;
        else crashHandler.richiesto = tipo;
    }

    @Override
    public void skin(int entityId, boolean attiva) {
        if (attiva) SkinSwap.ids.add(entityId);
        else SkinSwap.ids.remove(entityId);
    }

    @Override
    public void init() {
        RenderingRegistry.registerEntityRenderingHandler(it.mcmistery.EntityRedSteve.class, new RenderRedSteve());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new SkinSwap());
        RenderingRegistry.registerEntityRenderingHandler(it.mcmistery.EntityM458.class, new RenderM458());
        MessageOverlay messaggio = new MessageOverlay();
        FMLCommonHandler.instance().bus().register(messaggio);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(messaggio);
        RenderingRegistry.registerEntityRenderingHandler(it.mcmistery.EntityLick.class, new RenderLick());
        RenderingRegistry.registerEntityRenderingHandler(it.mcmistery.EntityE303.class, new RenderE303());
        RenderingRegistry.registerEntityRenderingHandler(it.mcmistery.EntityHerobrine.class, new RenderHerobrine());
        RenderingRegistry.registerEntityRenderingHandler(it.mcmistery.EntityBloodCreeper.class, new RenderBloodCreeper());
        RenderingRegistry.registerEntityRenderingHandler(it.mcmistery.EntityNegative.class, new RenderNegative());
        NegativeOverlay negativo = new NegativeOverlay();
        FMLCommonHandler.instance().bus().register(negativo);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(negativo);
        RenderingRegistry.registerEntityRenderingHandler(it.mcmistery.EntityFrostGirl.class, new RenderFrostGirl());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new BigMoon());
        RenderingRegistry.registerEntityRenderingHandler(it.mcmistery.EntityError.class, new RenderError());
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
