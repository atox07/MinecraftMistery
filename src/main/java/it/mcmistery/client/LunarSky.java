package it.mcmistery.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import it.mcmistery.McMistery;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/** Lunar al posto della luna: stessa posizione e stesso percorso, quella vanilla sparisce. */
@Mod.EventBusSubscriber(modid = McMistery.MODID, value = Dist.CLIENT)
public class LunarSky {
    private static final ResourceLocation TEX =
            new ResourceLocation(McMistery.MODID, "textures/environment/lunar.png");
    /** Meta' lato a distanza 100: la luna vanilla visibile e' circa 5, Lunar e' il doppio. */
    private static final float GRANDEZZA = 10.0F;
    private static final ResourceLocation LUNA =
            new ResourceLocation("textures/environment/moon_phases.png");

    private static final ResourceLocation TEX_SOLE =
            new ResourceLocation(McMistery.MODID, "textures/environment/redsun.png");
    private static final ResourceLocation SOLE =
            new ResourceLocation("textures/environment/sun.png");
    /** Il doppio del sole vanilla visibile (circa 7,5 di meta' lato). */
    private static final float GRANDEZZA_SOLE = 15.0F;

    private static volatile boolean lunar, redSun;

    /** Sul thread di rendering. La texture sostituita diventa vuota. */
    static void imposta(boolean l, boolean r) {
        if (l != lunar) texture(LUNA, l, 128, 64);
        if (r != redSun) texture(SOLE, r, 32, 32);
        lunar = l;
        redSun = r;
    }

    private static void texture(ResourceLocation loc, boolean vuota, int w, int h) {
        Minecraft.getInstance().getTextureManager().register(loc,
                vuota ? new DynamicTexture(new NativeImage(w, h, true)) : new SimpleTexture(loc));
    }

    @SubscribeEvent
    public static void uscita(ClientPlayerNetworkEvent.LoggingOut e) {
        imposta(false, false);
    }

    @SubscribeEvent
    public static void cielo(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
        // la luna sta sotto (-100), il sole sopra (+100); l'immagine va capovolta di conseguenza
        if (lunar) disegna(e, TEX, GRANDEZZA, -1.0F);
        if (redSun) disegna(e, TEX_SOLE, GRANDEZZA_SOLE, 1.0F);
    }

    private static void disegna(RenderLevelStageEvent e, ResourceLocation tex, float s, float lato) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.dimension() != Level.OVERWORLD) return;

        PoseStack ps = e.getPoseStack();
        ps.pushPose();
        // le stesse rotazioni che il gioco usa per sole e luna
        ps.mulPose(Axis.YP.rotationDegrees(-90.0F));
        ps.mulPose(Axis.XP.rotationDegrees(mc.level.getTimeOfDay(e.getPartialTick()) * 360.0F));
        Matrix4f m = ps.last().pose();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.setShaderTexture(0, tex);
        Tesselator t = Tesselator.getInstance();
        BufferBuilder b = t.getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        float y = 100.0F * lato, su = s * lato;
        b.vertex(m, -s, y, su).uv(0.0F, 0.0F).endVertex();
        b.vertex(m, -s, y, -su).uv(0.0F, 1.0F).endVertex();
        b.vertex(m, s, y, -su).uv(1.0F, 1.0F).endVertex();
        b.vertex(m, s, y, su).uv(1.0F, 0.0F).endVertex();
        t.end();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        ps.popPose();
    }
}
