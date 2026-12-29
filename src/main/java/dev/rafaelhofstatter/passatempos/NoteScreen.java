package dev.rafaelhofstatter.passatempos;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

/** The gnome's note: his portrait, a short message and what came in the parcel. */
final class NoteScreen extends Screen {
    private static final int WIDTH = 224, HEIGHT = 126, INK = SeedScreens.Panel.INK;
    private static final int[] HATS = {0xff973e37, 0xff487145, 0xff3d5a94, 0xffa8741a};
    private final GnomeGift.Note note;

    NoteScreen(GnomeGift.Note note) {
        super(GnomeGift.text("title"));
        this.note = note;
    }
    static void register(RegisterClientPayloadHandlersEvent event) {
        event.register(GnomeGift.Note.TYPE, (note, ctx) -> Minecraft.getInstance().setScreen(new NoteScreen(note)));
    }
    private int left() { return (width - WIDTH) / 2; }
    private int top() { return (height - HEIGHT) / 2 - 10; }

    @Override protected void init() {
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(width / 2 - 50, top() + HEIGHT + 8, 100, 20).build());
    }
    @Override public boolean isPauseScreen() { return false; }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        super.extractBackground(g, mx, my, delta);
        int x = left(), y = top(), hat = HATS[note.gnome()];
        // Torn sheet: the bottom edge is cut in small steps.
        g.fill(x + 3, y + 3, x + WIDTH + 3, y + HEIGHT + 1, 0x60000000);
        for (int i = 0; i < WIDTH; i += 4) g.fill(x + i, y, x + i + 4, y + HEIGHT - (i * 7 / 4 % 5 % 3), 0xfff6e3b4);
        var lines = font.split(note.message(), WIDTH - 72);
        for (int i = 0; i < 4; i++) {
            int row = y + 29 + i * 12;
            g.fill(x + 60, row + 10, x + WIDTH - 12, row + 11, 0xffe3cb95);
            if (i < lines.size()) g.text(font, lines.get(i), x + 60, row + 1, INK, false);
        }
        g.fill(x, y, x + WIDTH, y + 4, hat);
        g.fill(x + 10, y + 16, x + 52, y + 70, 0xffe9d09a);
        g.pose().pushMatrix();
        g.pose().translate(x - 5, y + 7);
        g.pose().scale(4.5f, 4.5f);
        g.item(GnomeRenderer.portrait(note.gnome()), 0, 0);
        g.pose().popMatrix();
        g.text(font, title, x + 60, y + 14, hat, false);
        g.text(font, note.name(), x + WIDTH - 12 - font.width(note.name()), y + 80, hat, false);
        g.fill(x + 10, y + 91, x + WIDTH - 10, y + 92, 0xffd3b67c);
        for (int i = 0; i < note.stacks().size(); i++) {
            var stack = note.stacks().get(i);
            int sx = x + 12 + i * 20;
            g.item(stack, sx, y + 98);
            g.itemDecorations(font, stack, sx, y + 98);
        }
        if (note.stacks().isEmpty()) g.text(font, GnomeGift.text("ps"), x + 12, y + 102, INK, false);
        if (note.stacks().size() == 1) g.text(font, note.stacks().getFirst().getHoverName(), x + 34, y + 102, INK, false);
    }
}
