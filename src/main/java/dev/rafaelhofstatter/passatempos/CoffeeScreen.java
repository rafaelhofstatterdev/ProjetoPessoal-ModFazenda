package dev.rafaelhofstatter.passatempos;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

final class CoffeeScreen extends SeedScreens.Panel<CoffeeMenu> {
    private static final String[][] LABELS = {
        {"cherry","fuel","out"}, {"beans","out"}, {"ground","water","bowl","extra","out"}
    };

    CoffeeScreen(CoffeeMenu menu, Inventory inv, Component title) { super(menu, inv, title, 272, 220); }

    @Override protected void init() {
        super.init();
        int count = menu.kind == 2 ? 4 : 1;
        for (int i=0; i<count; i++) {
            int recipe = i;
            int x = count == 1 ? 76 : 8+i*64;
            var label = Component.translatable("cafe.action." + (menu.kind + i));
            addRenderableWidget(Button.builder(label, b ->
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, recipe))
                .bounds(leftPos+x, topPos+96, count == 1 ? 120 : 63, 18).build());
        }
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        super.extractLabels(g,mx,my);
        for (int i=0; i<menu.slotsCount; i++) {
            var label = Component.translatable("cafe.slot." + LABELS[menu.kind][i]);
            g.text(font,label,menu.getSlot(i).x+8-font.width(label)/2,30,INK,false);
        }
        int time = CoffeeStation.TIMES[menu.kind];
        g.fill(20,66,252,72,0xff98673c);
        if (menu.remaining.get()>0)
            g.fill(21,67,21+230*(time-menu.remaining.get())/time,71,0xffffc36b);
        centered(g, Component.translatable("cafe.hint."+menu.kind,menu.charge.get()),79,LEAF);
    }
}
