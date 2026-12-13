package it.mcmistery.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Schermata vuota che assorbe mouse e tastiera mentre l'Enderman ti tiene. */
public class GrabbedScreen extends Screen {
    public GrabbedScreen() {
        super(Component.empty());
    }

    private static void cursore(int modo) {
        GLFW.glfwSetInputMode(Minecraft.getInstance().getWindow().getWindow(), GLFW.GLFW_CURSOR, modo);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        cursore(GLFW.GLFW_CURSOR_HIDDEN);
        g.fillGradient(0, 0, width, height / 3, 0xDD000000, 0x00000000);
        g.fillGradient(0, height * 2 / 3, width, height, 0x00000000, 0xDD000000);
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
        cursore(GLFW.GLFW_CURSOR_NORMAL);
    }
}
