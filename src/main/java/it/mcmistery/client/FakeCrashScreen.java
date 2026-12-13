package it.mcmistery.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

public class FakeCrashScreen extends Screen {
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

    public FakeCrashScreen(int tipo) {
        super(Component.empty());
        righe = tipo == 0 ? RIGHE : new String[] {
            "Client error",
            "The game broke! [java.lang.ArrayIndexOutOfBoundsException: 2]"};
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("null"),
                b -> minecraft.setScreen(new TitleScreen())).bounds(width / 2 - 100, height - 40, 200, 20).build());
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0xFF000000);
        for (int i = 0; i < righe.length; i++) {
            g.drawString(font, righe[i], 20, 20 + i * 12, 0xFFFFFF);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }
}
