package dev.rafaelhofstatter.passatempos;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

final class CoffeeScreen extends SeedScreens.Panel<CoffeeMenu> {
    private static final String[][] LABELS = {
        {"bean","fuel","out"}, {"beans","out"}, {"ground","water","cup","extra","out"}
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
        int left = menu.remaining.get();
        int progress = left == 0 ? 0 : (time-left)*100/time;
        int accent = switch (menu.kind) {
            case 0 -> 0xffe57e38;
            case 1 -> 0xffc89553;
            default -> 0xff63b6ad;
        };
        g.fill(10,63,262,93,INK);
        g.fill(11,64,261,92,0xff60432f);
        g.fill(43,70,221,76,0xff301f18);
        g.fill(44,71,44+176*progress/100,75,accent);
        for (int i=1; i<8; i++) g.fill(44+22*i,70,45+22*i,76,INK);
        g.text(font, progress+"%", 230,69,CREAM,false);
        centered(g,Component.translatable("cafe.hint."+menu.kind,menu.charge.get()),80,CREAM);
        int frame = left == 0 ? 0 : (time-left)/2;
        illustrate(g, frame, accent);
    }

    private void illustrate(GuiGraphicsExtractor g, int frame, int accent) {
        g.fill(15,67,39,89,INK);
        g.fill(17,68,37,88,0xff352920);
        g.fill(19,85,35,87,accent);
        if (menu.kind == 0) {
            g.fill(20,73,34,83,accent);
            g.fill(22,71,32,85,accent);
            g.fill(22,74,32,82,INK);
            for (int i=0; i<4; i++) {
                double angle = frame*.33+i*Math.PI/2;
                int x=26+(int)Math.round(4*Math.cos(angle)), y=77+(int)Math.round(4*Math.sin(angle));
                g.fill(x,y,x+2,y+2,CREAM);
            }
        } else if (menu.kind == 1) {
            g.fill(21,77,33,85,accent);
            g.fill(24,79,30,81,INK);
            g.fill(26,72,28,77,CREAM);
            int end = 27+(int)Math.round(7*Math.cos(frame*.42));
            g.fill(Math.min(26,end),72,Math.max(28,end),74,CREAM);
            g.fill(end-1,69,end+2,73,accent);
        } else {
            g.fill(20,70,34,74,accent);
            g.fill(26,74,28,76,CREAM);
            if (frame>0) g.fill(26,76+frame%4,28,78+frame%4,accent);
            g.fill(21,80,31,84,CREAM);
            g.fill(31,80,34,83,CREAM);
            g.fill(23,84,29,85,CREAM);
        }
    }
}
