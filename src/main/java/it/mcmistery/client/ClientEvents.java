package it.mcmistery.client;

import com.mojang.authlib.minecraft.MinecraftProfileTexture;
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
import java.lang.reflect.Field;
import java.util.Map;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.FrameType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.GenericDirtMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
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
        }
        if (ClientHooks.messaggioTicks > 0) ClientHooks.messaggioTicks--;
        if (ClientHooks.rosso > 0) ClientHooks.rosso++;
        ClientHooks.negEta = ClientHooks.negativo ? Math.min(200, ClientHooks.negEta + 1) : 0;

        richieste(mc);
        afferrato(mc);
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

        Entity e = mc.level == null ? null : mc.level.getEntity(ClientHooks.grabId);
        if (e != null) {
            double dx = e.getX() - mc.player.getX();
            double dz = e.getZ() - mc.player.getZ();
            double dy = (e.getBoundingBox().minY + 2.55D) - mc.player.getEyeY();
            double dist = Math.sqrt(dx * dx + dz * dz);
            mc.player.setYRot((float) (Math.atan2(dz, dx) * 180.0D / Math.PI) - 90.0F);
            mc.player.setXRot((float) -(Math.atan2(dy, dist) * 180.0D / Math.PI));
        }
    }

    // ------------------------------------------------------------ skin distrutta (Red Steve)

    private static final ResourceLocation SKIN_ROTTA = new ResourceLocation(McMistery.MODID, "textures/entity/steve_rotto.png");
    private static Field campoTexture;
    private static boolean campoFallito;
    private static ResourceLocation salvata;
    private static PlayerInfo infoCorrente;

    @SuppressWarnings("unchecked")
    private static Map<MinecraftProfileTexture.Type, ResourceLocation> mappa(PlayerInfo info) {
        if (campoFallito) return null;
        try {
            if (campoTexture == null) campoTexture = ObfuscationReflectionHelper.findField(PlayerInfo.class, "textureLocations");
            return (Map<MinecraftProfileTexture.Type, ResourceLocation>) campoTexture.get(info);
        } catch (Throwable t) {
            campoFallito = true; // se il campo non si trova la skin rotta e' semplicemente disattivata
            return null;
        }
    }

    @SubscribeEvent
    public static void primaDelGiocatore(RenderPlayerEvent.Pre event) {
        Player p = event.getEntity();
        salvata = null;
        infoCorrente = null;
        if (!ClientHooks.skinRotte.contains(p.getId()) || Minecraft.getInstance().getConnection() == null) return;
        PlayerInfo info = Minecraft.getInstance().getConnection().getPlayerInfo(p.getUUID());
        if (info == null) return;
        salvata = info.getSkinLocation(); // forza il caricamento delle texture originali
        Map<MinecraftProfileTexture.Type, ResourceLocation> m = mappa(info);
        if (m == null) {
            salvata = null;
            return;
        }
        infoCorrente = info;
        m.put(MinecraftProfileTexture.Type.SKIN, SKIN_ROTTA);
    }

    @SubscribeEvent
    public static void dopoIlGiocatore(RenderPlayerEvent.Post event) {
        if (salvata == null || infoCorrente == null) return;
        Map<MinecraftProfileTexture.Type, ResourceLocation> m = mappa(infoCorrente);
        if (m != null) m.put(MinecraftProfileTexture.Type.SKIN, salvata);
        salvata = null;
        infoCorrente = null;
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
