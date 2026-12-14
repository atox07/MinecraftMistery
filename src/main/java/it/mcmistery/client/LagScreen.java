package it.mcmistery.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.GenericDirtMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

/** Blocca mouse e tastiera; al colpo: nero, bianco, scacchiera, poi fuori dal mondo. */
public class LagScreen extends Screen {
    private int eta = -1; // -1 = stai ancora guardando Lagtity

    public LagScreen() {
        super(Component.empty());
    }

    void colpito() {
        if (eta < 0) eta = 0;
    }

    boolean inSequenza() {
        return eta >= 0;
    }

    @Override
    public void tick() {
        if (eta < 0 || ++eta < 80 || minecraft.level == null) return;
        boolean locale = minecraft.isLocalServer();
        minecraft.level.disconnect();
        if (locale) minecraft.clearLevel(new GenericDirtMessageScreen(Component.translatable("menu.savingLevel")));
        else minecraft.clearLevel();
        minecraft.setScreen(new TitleScreen());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (eta < 0) return;
        if (eta < 20) g.fill(0, 0, width, height, 0xFF000000);
        else if (eta < 40) g.fill(0, 0, width, height, 0xFFFFFFFF);
        else {
            int q = Math.max(8, height / 10);
            for (int x = 0; x * q < width; x++) {
                for (int y = 0; y * q < height; y++) {
                    g.fill(x * q, y * q, (x + 1) * q, (y + 1) * q, (x + y) % 2 == 0 ? 0xFF000000 : 0xFFFFFFFF);
                }
            }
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
}
