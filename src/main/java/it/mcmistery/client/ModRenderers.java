package it.mcmistery.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import it.mcmistery.EntityBloodCreeper;
import it.mcmistery.EntityError;
import it.mcmistery.EntityGhostCreeper;
import it.mcmistery.EntityRedSteve;
import it.mcmistery.EntityWhiteEnderman;
import it.mcmistery.EntityWither4;
import it.mcmistery.McMistery;
import java.io.InputStream;
import java.util.Random;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.CreeperModel;
import net.minecraft.client.model.EndermanModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

/** Tutti i renderer della mod e le texture generate al volo. */
public final class ModRenderers {
    private ModRenderers() {}

    public static ResourceLocation tex(String nome) {
        return new ResourceLocation(McMistery.MODID, "textures/entity/" + nome + ".png");
    }

    static ResourceLocation dinamica(String nome, NativeImage img) {
        return Minecraft.getInstance().getTextureManager().register(nome, new DynamicTexture(img));
    }

    static NativeImage leggi(ResourceLocation loc) throws java.io.IOException {
        try (InputStream in = Minecraft.getInstance().getResourceManager().getResourceOrThrow(loc).open()) {
            return NativeImage.read(in);
        }
    }

    /** RGB -> ABGR opaco (il formato dei pixel di NativeImage). */
    static int abgr(int rgb) {
        return 0xFF000000 | ((rgb & 0xFF) << 16) | (rgb & 0xFF00) | ((rgb >> 16) & 0xFF);
    }

    // ------------------------------------------------------------------ umanoidi

    /** Modello che puo' tenere ferme le gambe e le braccia (Red Steve statua/cacciatore). */
    public static class LimbModel<T extends Mob> extends HumanoidModel<T> {
        private final Predicate<T> ferma;

        public LimbModel(ModelPart root, Predicate<T> ferma) {
            super(root);
            this.ferma = ferma;
        }

        @Override
        public void setupAnim(T e, float limb, float amount, float age, float yaw, float pitch) {
            if (ferma != null && ferma.test(e)) {
                limb = 0.0F;
                amount = 0.0F;
            }
            super.setupAnim(e, limb, amount, age, yaw, pitch);
        }
    }

    public static class Humanoid<T extends Mob> extends HumanoidMobRenderer<T, HumanoidModel<T>> {
        private final Function<T, ResourceLocation> tex;
        private final ToDoubleFunction<T> scala;

        public Humanoid(EntityRendererProvider.Context ctx, Function<T, ResourceLocation> tex,
                ToDoubleFunction<T> scala, Predicate<T> ferma) {
            super(ctx, new LimbModel<T>(ctx.bakeLayer(ModelLayers.PLAYER), ferma), 0.5F);
            this.tex = tex;
            this.scala = scala;
        }

        @Override
        public ResourceLocation getTextureLocation(T e) {
            return tex.apply(e);
        }

        @Override
        protected void scale(T e, PoseStack ps, float partial) {
            if (scala != null) {
                float s = (float) scala.applyAsDouble(e);
                ps.scale(s, s, s);
            }
        }

        @Override
        public void render(T e, float yaw, float partial, PoseStack ps, MultiBufferSource buf, int light) {
            model.crouching = e.isShiftKeyDown();
            super.render(e, yaw, partial, ps, buf, light);
        }
    }

    // ------------------------------------------------------------------ texture generate

    private static ResourceLocation nero;

    /** Skin completamente nera (il cappello resta trasparente). */
    public static ResourceLocation nero() {
        if (nero == null) {
            NativeImage img = new NativeImage(64, 64, true);
            for (int x = 0; x < 64; x++) {
                for (int y = 0; y < 64; y++) img.setPixelRGBA(x, y, (x >= 32 && y < 16) ? 0 : 0xFF000000);
            }
            nero = dinamica("mcmistery_null", img);
        }
        return nero;
    }

    private static final int[] COLORI = {0xFF1030, 0x1010E0, 0xFF10FF, 0x20FF30, 0x20FFFF, 0xFFFF20, 0x700080};
    private static final ResourceLocation[] fotogrammi = new ResourceLocation[6];

    /** Skin corrotta a strisce colorate, che cambia di continuo. */
    public static ResourceLocation errore(EntityError e) {
        int n = (e.tickCount / 5) % fotogrammi.length;
        if (fotogrammi[n] == null) {
            NativeImage img = new NativeImage(64, 64, true);
            Random r = new Random(n * 31L + 7);
            for (int x = 0; x < 64; x++) {
                for (int y = 0; y < 64; y++) img.setPixelRGBA(x, y, (x >= 32 && y < 16) ? 0 : abgr(0x700080));
            }
            for (int i = 0; i < 260; i++) {
                int c = abgr(COLORI[r.nextInt(COLORI.length)]);
                boolean largo = r.nextBoolean();
                int x = r.nextInt(64), y = r.nextInt(64);
                int w = largo ? 2 + r.nextInt(7) : 1, h = largo ? 1 : 2 + r.nextInt(5);
                for (int dx = 0; dx < w; dx++) {
                    for (int dy = 0; dy < h; dy++) {
                        int px = x + dx, py = y + dy;
                        if (px >= 64 || py >= 64 || (px >= 32 && py < 16)) continue; // strato del cappello
                        img.setPixelRGBA(px, py, c);
                    }
                }
            }
            fotogrammi[n] = dinamica("mcmistery_error" + n, img);
        }
        return fotogrammi[n];
    }

    private static ResourceLocation negativa;

    /** Skin di Steve invertita; con il mondo in negativo si usa quella normale (viene invertita dallo schermo). */
    public static ResourceLocation negativo() {
        ResourceLocation steve = DefaultPlayerSkin.getDefaultSkin();
        if (ClientHooks.negativo) return steve;
        if (negativa == null) {
            try (NativeImage in = leggi(steve)) {
                NativeImage out = new NativeImage(in.getWidth(), in.getHeight(), true);
                for (int x = 0; x < in.getWidth(); x++) {
                    for (int y = 0; y < in.getHeight(); y++) {
                        int c = in.getPixelRGBA(x, y);
                        out.setPixelRGBA(x, y, (c & 0xFF000000) | (~c & 0x00FFFFFF));
                    }
                }
                negativa = dinamica("mcmistery_negative", out);
            } catch (Exception e) {
                return steve;
            }
        }
        return negativa;
    }

    // ------------------------------------------------------------------ enderman bianco

    private static ResourceLocation corpoBianco, occhiVerdi;

    private static ResourceLocation ricolora(String file, boolean verde) {
        ResourceLocation origine = new ResourceLocation("textures/entity/enderman/" + file + ".png");
        try (NativeImage in = leggi(origine)) {
            NativeImage out = new NativeImage(in.getWidth(), in.getHeight(), true);
            for (int x = 0; x < in.getWidth(); x++) {
                for (int y = 0; y < in.getHeight(); y++) {
                    int c = in.getPixelRGBA(x, y);
                    int alpha = c & 0xFF000000;
                    if (verde) {
                        // la texture degli occhi e' nera ovunque tranne sugli occhi: solo quelli diventano verdi
                        // (ABGR: verde 0x00E640 -> 0x40E600)
                        out.setPixelRGBA(x, y, (c & 0x00FFFFFF) != 0 ? alpha | 0x0040E600 : c);
                    } else {
                        out.setPixelRGBA(x, y, alpha | (~c & 0x00FFFFFF));
                    }
                }
            }
            return dinamica("mcmistery_" + file, out);
        } catch (Exception e) {
            return origine;
        }
    }

    public static class WhiteEndermanRenderer extends MobRenderer<EntityWhiteEnderman, EndermanModel<EntityWhiteEnderman>> {
        public WhiteEndermanRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new EndermanModel<EntityWhiteEnderman>(ctx.bakeLayer(ModelLayers.ENDERMAN)), 0.5F);
            addLayer(new Occhi(this));
        }

        @Override
        public ResourceLocation getTextureLocation(EntityWhiteEnderman e) {
            if (corpoBianco == null) corpoBianco = ricolora("enderman", false);
            return corpoBianco;
        }
    }

    static class Occhi extends EyesLayer<EntityWhiteEnderman, EndermanModel<EntityWhiteEnderman>> {
        Occhi(RenderLayerParent<EntityWhiteEnderman, EndermanModel<EntityWhiteEnderman>> p) {
            super(p);
        }

        @Override
        public RenderType renderType() {
            if (occhiVerdi == null) occhiVerdi = ricolora("enderman_eyes", true);
            return RenderType.eyes(occhiVerdi);
        }
    }

    // ------------------------------------------------------------------ creeper di sangue

    public static class BloodCreeperRenderer extends MobRenderer<EntityBloodCreeper, CreeperModel<EntityBloodCreeper>> {
        public BloodCreeperRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new CreeperModel<EntityBloodCreeper>(ctx.bakeLayer(ModelLayers.CREEPER)), 0.5F);
        }

        @Override
        public ResourceLocation getTextureLocation(EntityBloodCreeper e) {
            return tex("bloodcreeper");
        }
    }

    // ------------------------------------------------------------------ creeper fantasma

    public static class GhostCreeperRenderer extends MobRenderer<EntityGhostCreeper, CreeperModel<EntityGhostCreeper>> {
        public GhostCreeperRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new CreeperModel<EntityGhostCreeper>(ctx.bakeLayer(ModelLayers.CREEPER)), 0.0F); // senza ombra
        }

        @Override
        public ResourceLocation getTextureLocation(EntityGhostCreeper e) {
            return tex("ghost_creeper");
        }

        /** Rispetta la trasparenza della skin. */
        @Override
        protected RenderType getRenderType(EntityGhostCreeper e, boolean visibile, boolean trasparente, boolean bagliore) {
            return RenderType.entityTranslucent(getTextureLocation(e));
        }
    }

    // ------------------------------------------------------------------ wither a 4 teste

    private static final ResourceLocation WITHER = new ResourceLocation("textures/entity/wither/wither.png");
    private static final ResourceLocation WITHER_INVULN = new ResourceLocation("textures/entity/wither/wither_invulnerable.png");
    private static ResourceLocation witherNormale, witherInvuln;

    /** Disegna la faccia (occhi e bocca) sul davanti di un cubo nero, dentro la texture del Wither. */
    private static void faccia(NativeImage img, int ox, int lato, int rigaOcchi, int colOcchio, int rigaBocca, int colore) {
        Random r = new Random(lato);
        for (int x = 0; x < lato * 4; x++) {
            for (int y = 0; y < lato * 2; y++) {
                int g = 16 + r.nextInt(20);
                if (y == lato + 1) g += 14; // fascia piu' chiara sulla fronte
                img.setPixelRGBA(ox + x, y, abgr(g << 16 | g << 8 | g));
            }
        }
        for (int i = 0; i < 2; i++) {
            img.setPixelRGBA(ox + lato + colOcchio + i, lato + rigaOcchi, abgr(colore));
            img.setPixelRGBA(ox + lato * 2 - colOcchio - 1 - i, lato + rigaOcchi, abgr(colore));
        }
        for (int x = lato / 2 - 2; x < lato / 2 + 2; x++) {
            img.setPixelRGBA(ox + lato + x, lato + rigaBocca, abgr(0x7C7C7C));
        }
    }

    private static ResourceLocation wither(ResourceLocation base, String nome) {
        try (NativeImage in = leggi(base)) {
            NativeImage out = new NativeImage(in.getWidth(), in.getHeight(), true);
            out.copyFrom(in);
            faccia(out, 0, 8, 4, 1, 6, 0xB01010);   // teste centrali: occhi rossi
            faccia(out, 32, 6, 2, 0, 4, 0x8C8C8C);  // teste esterne: occhi chiari
            return dinamica(nome, out);
        } catch (Exception e) {
            return base;
        }
    }

    public static class Wither4Renderer extends MobRenderer<EntityWither4, Wither4Model> {
        public Wither4Renderer(EntityRendererProvider.Context ctx) {
            super(ctx, new Wither4Model(ctx.bakeLayer(ClientSetup.WITHER4)), 1.0F);
        }

        @Override
        public ResourceLocation getTextureLocation(EntityWither4 e) {
            int t = e.getInvulnerableTicks();
            if (t <= 0 || (t <= 80 && t / 5 % 2 == 1)) {
                if (witherNormale == null) witherNormale = wither(WITHER, "mcmistery_wither4");
                return witherNormale;
            }
            if (witherInvuln == null) witherInvuln = wither(WITHER_INVULN, "mcmistery_wither4_inv");
            return witherInvuln;
        }

        @Override
        protected void scale(EntityWither4 e, PoseStack ps, float partial) {
            float s = 2.0F;
            int t = e.getInvulnerableTicks();
            if (t > 0) s -= (t - partial) / 220.0F * 0.5F;
            ps.scale(s, s, s);
        }
    }

    static boolean freezeRedSteve(EntityRedSteve e) {
        return e.getModo() != 2;
    }

    static ResourceLocation skinDi(AbstractClientPlayer p) {
        return p.getSkinTextureLocation();
    }
}
