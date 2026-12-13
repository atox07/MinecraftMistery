package it.mcmistery.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

/** Schermo nero per qualche secondo, poi il menu principale. */
public class BlackScreen extends Screen {
    private int eta;

    public BlackScreen() {
        super(Component.empty());
    }

    @Override
    public void tick() {
        if (++eta > 80) minecraft.setScreen(new TitleScreen());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0xFF000000);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        return true;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
