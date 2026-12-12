package it.mcmistery.client;

import java.util.Random;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Mouse;

/** Schermo che impazzisce, sempre di piu', con suoni distorti. */
public class GuiGlitch extends GuiScreen {
    private static final String[] SUONI = {
        "note.harp", "note.bassattack", "random.break", "mob.endermen.portal",
        "mob.endermen.stare", "random.fizz", "mob.ghast.scream"};
    private final Random rand = new Random();
    private int eta;
    private final int durata; // 0 = senza fine

    public GuiGlitch() {
        this(0);
    }

    public GuiGlitch(int durata) {
        this.durata = durata;
    }

    @Override
    public void updateScreen() {
        eta++;
        if (durata > 0 && eta > durata) {
            mc.displayGuiScreen(null);
            return;
        }
        int quanti = 1 + eta / 40;
        for (int i = 0; i < quanti; i++) {
            mc.getSoundHandler().playSound(PositionedSoundRecord.func_147674_a(
                    new ResourceLocation(SUONI[rand.nextInt(SUONI.length)]), 0.5F + rand.nextFloat() * 1.5F));
        }
        // la visuale scatta
        if (mc.thePlayer != null && eta % 3 == 0) {
            mc.thePlayer.rotationYaw += rand.nextInt(31) - 15;
            mc.thePlayer.rotationPitch += rand.nextInt(11) - 5;
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        if (!Mouse.isGrabbed()) Mouse.setGrabbed(true);
        int strisce = 8 + eta;
        for (int i = 0; i < strisce; i++) {
            int colore = (0x80 + rand.nextInt(0x70)) << 24 | rand.nextInt(0x1000000);
            int x = rand.nextInt(width);
            int y = rand.nextInt(height);
            drawRect(x, y, x + 10 + rand.nextInt(width / 2), y + 1 + rand.nextInt(12), colore);
        }
        for (int i = 0; i < eta / 10; i++) {
            drawString(fontRendererObj, "\u00a7kERROR\u00a7r ERROR [2]", rand.nextInt(width), rand.nextInt(height),
                    rand.nextInt(0x1000000));
        }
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
