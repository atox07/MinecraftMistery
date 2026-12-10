package it.mcmistery.client;

import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Mouse;

public class GuiGrabbed extends GuiScreen {
    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        if (!Mouse.isGrabbed()) Mouse.setGrabbed(true); // nasconde il cursore
        drawGradientRect(0, 0, width, height / 3, 0xDD000000, 0x00000000);
        drawGradientRect(0, height * 2 / 3, width, height, 0x00000000, 0xDD000000);
    }

    @Override
    protected void keyTyped(char c, int key) {}

    @Override
    public void onGuiClosed() {
        Mouse.setGrabbed(false);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
