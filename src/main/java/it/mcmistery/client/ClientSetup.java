package it.mcmistery.client;

import it.mcmistery.EggItem;
import it.mcmistery.EntityIntruder;
import it.mcmistery.McMistery;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = McMistery.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    public static final ModelLayerLocation WITHER4 =
            new ModelLayerLocation(new ResourceLocation(McMistery.MODID, "wither4"), "main");

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(WITHER4, Wither4Model::createBodyLayer);
    }

    @SubscribeEvent
    public static void contesto(EntityRenderersEvent.AddLayers e) {
        ClientEvents.contesto = e.getContext();
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(McMistery.ENDERMAN_BIANCO.get(), ModRenderers.WhiteEndermanRenderer::new);
        e.registerEntityRenderer(McMistery.WITHER4.get(), ModRenderers.Wither4Renderer::new);
        e.registerEntityRenderer(McMistery.GHOST_CREEPER.get(), ModRenderers.GhostCreeperRenderer::new);
        e.registerEntityRenderer(McMistery.BLOOD_CREEPER.get(), ModRenderers.BloodCreeperRenderer::new);

        e.registerEntityRenderer(McMistery.NULL.get(),
                c -> new ModRenderers.Humanoid<it.mcmistery.EntityNull>(c, x -> ModRenderers.nero(), null, null));
        e.registerEntityRenderer(McMistery.ERROR.get(),
                c -> new ModRenderers.Humanoid<it.mcmistery.EntityError>(c, ModRenderers::errore, null, null));
        e.registerEntityRenderer(McMistery.NEGATIVE.get(),
                c -> new ModRenderers.Humanoid<it.mcmistery.EntityNegative>(c, x -> ModRenderers.negativo(), null, null));
        e.registerEntityRenderer(McMistery.INTRUDER.get(),
                c -> new ModRenderers.Humanoid<EntityIntruder>(c, x -> ModRenderers.tex("intruder"),
                        x -> x.getScala() * 0.9375D, null));
        e.registerEntityRenderer(McMistery.FROSTGIRL.get(),
                c -> new ModRenderers.Humanoid<it.mcmistery.EntityFrostGirl>(c, x -> ModRenderers.tex("frostgirl"),
                        x -> 0.9375D, null));
        e.registerEntityRenderer(McMistery.HEROBRINE.get(),
                c -> new ModRenderers.Humanoid<it.mcmistery.EntityHerobrine>(c, x -> ModRenderers.tex("herobrine"), null, null));
        e.registerEntityRenderer(McMistery.ENTITY303.get(),
                c -> new ModRenderers.Humanoid<it.mcmistery.EntityE303>(c, x -> ModRenderers.tex("entity303"), null, null));
        e.registerEntityRenderer(McMistery.LAGTITY.get(),
                c -> new ModRenderers.Humanoid<it.mcmistery.EntityLagtity>(c, x -> ModRenderers.tex("lagtity"), null, null));
        e.registerEntityRenderer(McMistery.LICK.get(),
                c -> new ModRenderers.Humanoid<it.mcmistery.EntityLick>(c, x -> ModRenderers.tex("lick"), null, null));
        e.registerEntityRenderer(McMistery.ENTITY_M458.get(),
                c -> new ModRenderers.Humanoid<it.mcmistery.EntityM458>(c, x -> ModRenderers.tex("m458"), null, null));
        e.registerEntityRenderer(McMistery.REDSTEVE.get(),
                c -> new ModRenderers.Humanoid<it.mcmistery.EntityRedSteve>(c, x -> ModRenderers.tex("redsteve"), null,
                        ModRenderers::freezeRedSteve));
    }

    @SubscribeEvent
    public static void colori(RegisterColorHandlersEvent.Item e) {
        for (RegistryObject<Item> o : McMistery.ITEMS.getEntries()) {
            Item i = o.get();
            if (i instanceof EggItem egg) e.register((stack, tint) -> egg.color(tint), egg);
        }
    }

    @SubscribeEvent
    public static void overlays(RegisterGuiOverlaysEvent e) {
        e.registerBelowAll("mcmistery_negativo", ClientSetup::negativo);
        e.registerAboveAll("mcmistery_messaggi", ClientSetup::messaggi);
    }

    /** Inverte i colori del mondo, a poco a poco, finche' non esci. */
    private static void negativo(ForgeGui gui, GuiGraphics g, float partial, int w, int h) {
        if (ClientHooks.negEta == 0) return;
        float k = ClientHooks.negEta / 200.0F; // 10 secondi per diventare completamente negativo
        com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionColorShader);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.blendFunc(
                com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR);
        com.mojang.blaze3d.vertex.Tesselator t = com.mojang.blaze3d.vertex.Tesselator.getInstance();
        com.mojang.blaze3d.vertex.BufferBuilder b = t.getBuilder();
        org.joml.Matrix4f m = g.pose().last().pose();
        b.begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR);
        b.vertex(m, 0, h, 0).color(k, k, k, 1.0F).endVertex();
        b.vertex(m, w, h, 0).color(k, k, k, 1.0F).endVertex();
        b.vertex(m, w, 0, 0).color(k, k, k, 1.0F).endVertex();
        b.vertex(m, 0, 0, 0).color(k, k, k, 1.0F).endVertex();
        t.end();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
    }

    /** Schermo rosso e scritta rossa gigante al centro dello schermo. */
    private static void messaggi(ForgeGui gui, GuiGraphics g, float partial, int w, int h) {
        int rosso = ClientHooks.rosso;
        if (rosso > 0) {
            // sale piano fino a un rosso pesante, con qualche sfarfallio
            int alpha = Math.min(150, rosso * 150 / 200);
            if (rosso > 200 && (rosso / 7) % 5 == 0) alpha = Math.max(40, alpha - 70);
            g.fill(0, 0, w, h, alpha << 24 | 0xC00000);
        }
        if (ClientHooks.messaggioTicks <= 0) return;
        Font f = Minecraft.getInstance().font;
        String[] righe = {"I AM COMING CLOSER!", "PREPARE YOURSELF"};
        float scala = 3.0F;
        g.pose().pushPose();
        g.pose().scale(scala, scala, 1.0F);
        for (int i = 0; i < righe.length; i++) {
            int x = (int) ((w / scala - f.width(righe[i])) / 2);
            int y = (int) (h / scala / 2 - 12 + i * 14);
            g.drawString(f, righe[i], x, y, 0xFF1010, true);
        }
        g.pose().popPose();
    }
}
