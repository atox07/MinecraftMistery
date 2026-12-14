package it.mcmistery.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import it.mcmistery.EntityFrostGirl;
import it.mcmistery.McMistery;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.FrameType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.GenericDirtMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

@Mod.EventBusSubscriber(modid = McMistery.MODID, value = Dist.CLIENT)
public class ClientEvents {

    // ------------------------------------------------------------ tick

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();

        // scritta, schermo rosso, negativo
        if (mc.level == null) {
            ClientHooks.messaggioTicks = 0;
            ClientHooks.rosso = 0;
            ClientHooks.negativo = false;
            ClientHooks.grabTicks = 0;
            ClientHooks.lag = 0;
            ClientHooks.skinRotte.clear();
        }
        if (ClientHooks.messaggioTicks > 0) ClientHooks.messaggioTicks--;
        if (ClientHooks.rosso > 0) ClientHooks.rosso++;
        ClientHooks.negEta = ClientHooks.negativo ? Math.min(200, ClientHooks.negEta + 1) : 0;

        richieste(mc);
        afferrato(mc);
        lagtity(mc);
    }

    private static void lagtity(Minecraft mc) {
        if (mc.level == null || mc.player == null) return;
        LagScreen attuale = mc.screen instanceof LagScreen l ? l : null;
        if (ClientHooks.lag == 0) {
            // se la sequenza del colpo e' partita, la si lascia finire
            if (attuale != null && !attuale.inSequenza()) mc.setScreen(null);
            return;
        }
        if (!mc.player.isAlive()) return;
        if (attuale == null) {
            attuale = new LagScreen();
            mc.setScreen(attuale);
        }
        if (ClientHooks.lag == 2) attuale.colpito();
    }

    private static Screen kick(int tipo) {
        String motivo = tipo == 5 ? "I HAVE COME"
                : "OPERATION REDCUBE IS CURRENTLY IN PROGRESS. ENTITYM458 MUST BE ALONE FOR THIS.";
        return new DisconnectedScreen(new TitleScreen(), Component.translatable("disconnect.lost"),
                Component.literal("You were kicked by GREENCUBE\nReason: " + motivo));
    }

    /** Finto crash: esce dal mondo in modo pulito (salvando) e mostra la schermata. */
    private static void richieste(Minecraft mc) {
        int tipo = ClientHooks.richiesto;
        if (tipo < 0) return;
        ClientHooks.richiesto = -1;
        if (tipo == 11) {
            Advancement adv = Advancement.Builder.advancement()
                    .display(Items.LEATHER_BOOTS, Component.translatable("advancements.mcmistery.run.title"),
                            Component.translatable("advancements.mcmistery.run.description"), null,
                            FrameType.TASK, true, false, false)
                    .build(new ResourceLocation(McMistery.MODID, "run_toast"));
            mc.getToasts().addToast(new AdvancementToast(adv));
            return;
        }
        if (mc.level == null) return;
        if (tipo == 2 || tipo == 10) {
            mc.setScreen(new GlitchScreen(tipo == 10 ? 100 : 0)); // 10 = glitch breve, poi si torna a giocare
            return;
        }
        boolean locale = mc.isLocalServer();
        mc.level.disconnect();
        if (locale) mc.clearLevel(new GenericDirtMessageScreen(Component.translatable("menu.savingLevel")));
        else mc.clearLevel();
        mc.setScreen(tipo == 4 ? new BlackScreen() : tipo >= 5 ? kick(tipo) : new FakeCrashScreen(tipo));
    }

    /** Enderman bianco: schermata vuota e visuale bloccata sul suo volto. */
    private static void afferrato(Minecraft mc) {
        if (ClientHooks.grabTicks <= 0 || mc.player == null || mc.screen instanceof DeathScreen || !mc.player.isAlive()) {
            ClientHooks.grabTicks = 0;
            if (mc.screen instanceof GrabbedScreen) mc.setScreen(null);
            return;
        }
        ClientHooks.grabTicks--;
        if (!(mc.screen instanceof GrabbedScreen)) mc.setScreen(new GrabbedScreen());

        // la visuale la gira il server (vedi EntityWhiteEnderman.trattieni): qui non si tocca
    }

    // ------------------------------------------------------------ skin distrutta (Red Steve)

    private static final ResourceLocation SKIN_ROTTA = new ResourceLocation(McMistery.MODID, "textures/entity/steve_rotto.png");
    static EntityRendererProvider.Context contesto;
    private static PlayerRenderer rottoLargo, rottoSottile;
    private static boolean inCorso;

    /** Stesso renderer del giocatore, ma con la skin distrutta. */
    private static class SkinRotta extends PlayerRenderer {
        SkinRotta(EntityRendererProvider.Context ctx, boolean sottile) {
            super(ctx, sottile);
        }

        @Override
        public ResourceLocation getTextureLocation(AbstractClientPlayer p) {
            return SKIN_ROTTA;
        }
    }

    /** I giocatori con la skin distrutta vengono disegnati da un renderer nostro al posto di quello normale. */
    @SubscribeEvent
    public static void primaDelGiocatore(RenderPlayerEvent.Pre event) {
        if (inCorso || contesto == null || !(event.getEntity() instanceof AbstractClientPlayer p)
                || !ClientHooks.skinRotte.contains(p.getId())) return;
        boolean sottile = "slim".equals(p.getModelName());
        if (sottile && rottoSottile == null) rottoSottile = new SkinRotta(contesto, true);
        if (!sottile && rottoLargo == null) rottoLargo = new SkinRotta(contesto, false);
        PlayerRenderer r = sottile ? rottoSottile : rottoLargo;
        event.setCanceled(true);
        inCorso = true; // il nostro renderer rilancia lo stesso evento: non rientrare
        try {
            float yaw = Mth.lerp(event.getPartialTick(), p.yRotO, p.getYRot());
            r.render(p, yaw, event.getPartialTick(), event.getPoseStack(), event.getMultiBufferSource(),
                    event.getPackedLight());
        } finally {
            inCorso = false;
        }
    }

    // ------------------------------------------------------------ luna gigante (FrostGirl)

    private static final ResourceLocation LUNA = new ResourceLocation("textures/environment/moon_phases.png");

    /** Finche' FrostGirl e' nel mondo, disegna una luna 3 volte piu' grande sopra quella vera. */
    @SubscribeEvent
    public static void luna(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.dimension() != Level.OVERWORLD) return;
        boolean presente = false;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof EntityFrostGirl) {
                presente = true;
                break;
            }
        }
        if (!presente) return;

        float pt = event.getPartialTick();
        PoseStack ps = event.getPoseStack();
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(-90.0F));
        ps.mulPose(Axis.XP.rotationDegrees(mc.level.getTimeOfDay(pt) * 360.0F));
        Matrix4f m = ps.last().pose();

        float s = 60.0F, d = 100.0F; // la luna vera ha s = 20
        int fase = mc.level.getMoonPhase();
        int l = fase % 4, i1 = fase / 4 % 2;
        float u0 = l / 4.0F, v0 = i1 / 2.0F, u1 = (l + 1) / 4.0F, v1 = (i1 + 1) / 2.0F;

        FogRenderer.setupNoFog();
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, LUNA);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F - mc.level.getRainLevel(pt));
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        b.vertex(m, -s, -d, s).uv(u1, v1).endVertex();
        b.vertex(m, s, -d, s).uv(u0, v1).endVertex();
        b.vertex(m, s, -d, -s).uv(u0, v0).endVertex();
        b.vertex(m, -s, -d, -s).uv(u1, v0).endVertex();
        BufferUploader.drawWithShader(b.end());
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        ps.popPose();
    }
}
