package it.mcmistery.client;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;

public class GuiFakeCrash extends GuiScreen {
    private static final String[] RIGHE = {
        "---- Minecraft Crash Report ----",
        "",
        "java.lang.NullPointerException: null",
        "    at null.null(null:null)",
        "    at null.null(null:null)",
        "    at null.null(null:null)",
        "",
        "null",
    };

    private final String[] righe;

    public GuiFakeCrash(int tipo) {
        righe = tipo == 0 ? RIGHE : new String[] {
            "Client error",
            "The game broke! [java.lang.ArrayIndexOutOfBoundsException: 2]"};
    }

    @Override
    @SuppressWarnings("unchecked")
    public void initGui() {
        buttonList.clear();
        buttonList.add(new GuiButton(0, width / 2 - 100, height - 40, "null"));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        mc.displayGuiScreen(new GuiMainMenu());
    }

    @Override
    protected void keyTyped(char c, int key) {}

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawRect(0, 0, width, height, 0xFF000000);
        for (int i = 0; i < righe.length; i++) {
            drawString(fontRendererObj, righe[i], 20, 20 + i * 12, 0xFFFFFF);
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
