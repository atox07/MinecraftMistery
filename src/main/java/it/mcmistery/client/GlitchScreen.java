package it.mcmistery.client;

import it.mcmistery.Util;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import org.lwjgl.glfw.GLFW;

/** Schermo che impazzisce, sempre di piu', con suoni distorti. */
public class GlitchScreen extends Screen {
    private static final String[] SUONI = {
        "block.note_block.harp", "block.note_block.bass", "entity.item.break", "entity.enderman.teleport",
        "entity.enderman.stare", "block.fire.extinguish", "entity.ghast.scream"};
    private final Random rand = new Random();
    private int eta;
    private final int durata; // 0 = senza fine

    public GlitchScreen(int durata) {
        super(Component.empty());
        this.durata = durata;
    }

    @Override
    public void tick() {
        eta++;
        if (durata > 0 && eta > durata) {
            minecraft.setScreen(null);
            return;
        }
        int quanti = 1 + eta / 40;
        for (int i = 0; i < quanti; i++) {
            SoundEvent s = Util.sound(SUONI[rand.nextInt(SUONI.length)]);
            if (s != null) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(s, 0.5F + rand.nextFloat() * 1.5F, 1.0F));
        }
        // la visuale scatta
        if (minecraft.player != null && eta % 3 == 0) {
            minecraft.player.setYRot(minecraft.player.getYRot() + rand.nextInt(31) - 15);
            minecraft.player.setXRot(minecraft.player.getXRot() + rand.nextInt(11) - 5);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        GLFW.glfwSetInputMode(Minecraft.getInstance().getWindow().getWindow(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_HIDDEN);
        int strisce = 8 + eta;
        for (int i = 0; i < strisce; i++) {
            int colore = (0x80 + rand.nextInt(0x70)) << 24 | rand.nextInt(0x1000000);
            int x = rand.nextInt(width);
            int y = rand.nextInt(height);
            g.fill(x, y, x + 10 + rand.nextInt(Math.max(1, width / 2)), y + 1 + rand.nextInt(12), colore);
        }
        for (int i = 0; i < eta / 10; i++) {
            g.drawString(font, "\u00a7kERROR\u00a7r ERROR [2]", rand.nextInt(width), rand.nextInt(height),
                    rand.nextInt(0x1000000));
        }
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        return true;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        GLFW.glfwSetInputMode(Minecraft.getInstance().getWindow().getWindow(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);
    }
}
