package it.mcmistery.client;

import it.mcmistery.Impostazioni;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Custom Mode: elenco delle creature, ognuna con interruttore e slider 1-20. */
public class PersonalizzaScreen extends Screen {
    private final Screen indietro, creaMondo;
    private final Map<String, Integer> livelli = new LinkedHashMap<String, Integer>();
    private final Map<String, Boolean> attive = new LinkedHashMap<String, Boolean>();
    private Elenco elenco;

    public PersonalizzaScreen(Screen indietro, Screen creaMondo) {
        super(Component.translatable("mcmistery.menu.custom_title"));
        this.indietro = indietro;
        this.creaMondo = creaMondo;
        for (String id : Impostazioni.VOCI.keySet()) {
            livelli.put(id, Impostazioni.STANDARD);
            attive.put(id, true);
        }
    }

    @Override
    protected void init() {
        elenco = new Elenco();
        addWidget(elenco);
        int y = height - 26;
        addRenderableWidget(Button.builder(Component.translatable("mcmistery.menu.back"), b -> onClose())
                .bounds(width / 2 - 154, y, 100, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("mcmistery.menu.reset"), b -> {
            livelli.replaceAll((k, v) -> Impostazioni.STANDARD);
            attive.replaceAll((k, v) -> true);
            rebuildWidgets();
        }).bounds(width / 2 - 50, y, 100, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("mcmistery.menu.continue"), b -> {
            Map<String, Integer> scelte = new LinkedHashMap<String, Integer>();
            livelli.forEach((k, v) -> scelte.put(k, attive.get(k) ? v : 0));
            Impostazioni.inArrivo = scelte;
            minecraft.setScreen(creaMondo);
        }).bounds(width / 2 + 54, y, 100, 20).build());
    }

    @Override
    public void onClose() {
        minecraft.setScreen(indietro);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        elenco.render(g, mouseX, mouseY, partial);
        g.drawCenteredString(font, title, width / 2, 12, 0xFFFFFF);
        super.render(g, mouseX, mouseY, partial);
    }

    private class Elenco extends ContainerObjectSelectionList<Riga> {
        Elenco() {
            super(PersonalizzaScreen.this.minecraft, PersonalizzaScreen.this.width, PersonalizzaScreen.this.height,
                    32, PersonalizzaScreen.this.height - 34, 24);
            Impostazioni.VOCI.keySet().forEach(id -> addEntry(new Riga(id)));
        }

        @Override
        public int getRowWidth() {
            return 310;
        }

        @Override
        protected int getScrollbarPosition() {
            return width / 2 + 165;
        }
    }

    private class Riga extends ContainerObjectSelectionList.Entry<Riga> {
        private final Component nome;
        private final Button interruttore;
        private final Cursore cursore;

        Riga(String id) {
            this.nome = Component.translatable("mcmistery.nome." + id);
            this.cursore = new Cursore(id);
            this.cursore.active = attive.get(id);
            this.interruttore = Button.builder(stato(attive.get(id)), b -> {
                boolean si = !attive.get(id);
                attive.put(id, si);
                cursore.active = si;
                b.setMessage(stato(si));
            }).bounds(0, 0, 44, 20).build();
        }

        @Override
        public void render(GuiGraphics g, int index, int top, int left, int w, int h, int mouseX, int mouseY,
                boolean sopra, float partial) {
            g.drawString(font, nome, left, top + 6, cursore.active ? 0xFFFFFF : 0x777777);
            interruttore.setX(left + 112);
            interruttore.setY(top);
            interruttore.render(g, mouseX, mouseY, partial);
            cursore.setX(left + 160);
            cursore.setY(top);
            cursore.render(g, mouseX, mouseY, partial);
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return new ArrayList<GuiEventListener>(List.of(interruttore, cursore));
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return new ArrayList<NarratableEntry>(List.of(interruttore, cursore));
        }
    }

    private static Component stato(boolean si) {
        return Component.literal(si ? "\u00a7aON" : "\u00a7cOFF");
    }

    private class Cursore extends AbstractSliderButton {
        private final String id;

        Cursore(String id) {
            super(0, 0, 146, 20, Component.empty(), (livelli.get(id) - 1) / 19.0D);
            this.id = id;
            updateMessage();
        }

        private int livello() {
            return 1 + (int) Math.round(value * 19.0D);
        }

        @Override
        protected void updateMessage() {
            if (id == null) return;
            int l = livello();
            setMessage(Component.translatable(l == Impostazioni.STANDARD
                    ? "mcmistery.menu.level_standard" : "mcmistery.menu.level", l));
        }

        @Override
        protected void applyValue() {
            livelli.put(id, livello());
        }
    }
}
