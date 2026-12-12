package it.mcmistery.client;

import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;

/** Schermo nero per qualche secondo, poi il menu principale. */
public class GuiBlack extends GuiScreen {
    private int eta;

    @Override
    public void updateScreen() {
        if (++eta > 80) mc.displayGuiScreen(new GuiMainMenu());
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawRect(0, 0, width, height, 0xFF000000);
    }

    @Override
    protected void keyTyped(char c, int key) {}
}
