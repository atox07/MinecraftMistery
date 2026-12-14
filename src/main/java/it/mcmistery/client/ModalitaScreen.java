package it.mcmistery.client;

import it.mcmistery.Impostazioni;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;

/** Prima di creare un mondo: Standard o Custom. */
public class ModalitaScreen extends Screen {
    private final Screen creaMondo;

    public ModalitaScreen(Screen creaMondo) {
        super(Component.literal("McMistery: scegli la modalit\u00e0"));
        this.creaMondo = creaMondo;
    }

    @Override
    protected void init() {
        int x = width / 2 - 100, y = height / 2 - 34;
        addRenderableWidget(Button.builder(Component.literal("Standard Mode"), b -> {
            Impostazioni.inArrivo = null;
            minecraft.setScreen(creaMondo);
        }).bounds(x, y, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Custom Mode"),
                b -> minecraft.setScreen(new PersonalizzaScreen(this, creaMondo))).bounds(x, y + 24, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Indietro"), b -> onClose())
                .bounds(x, y + 58, 200, 20).build());
    }

    @Override
    public void onClose() {
        minecraft.setScreen(new SelectWorldScreen(new TitleScreen()));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        g.drawCenteredString(font, title, width / 2, height / 2 - 64, 0xFFFFFF);
        super.render(g, mouseX, mouseY, partial);
    }
}
