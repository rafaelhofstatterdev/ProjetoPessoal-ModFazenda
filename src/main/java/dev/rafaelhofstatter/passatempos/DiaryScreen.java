package dev.rafaelhofstatter.passatempos;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

final class DiaryScreen extends SeedScreens.Panel<FoodDiary.Menu> {
    private static final int PAGE_SIZE = 36;
    private int page;

    DiaryScreen(FoodDiary.Menu menu, Inventory inv, Component title) {
        super(menu, inv, title, 268, 210);
    }

    @Override protected void init() {
        super.init();
        int pages = Math.ceilDiv(FoodDiary.foods().size(), PAGE_SIZE);
        if (pages > 1) {
            addRenderableWidget(Button.builder(Component.literal("<"), b -> page = (page+pages-1)%pages)
                .bounds(leftPos+9, topPos+182, 19, 18).build());
            addRenderableWidget(Button.builder(Component.literal(">"), b -> page = (page+1)%pages)
                .bounds(leftPos+240, topPos+182, 19, 18).build());
        }
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        var foods = FoodDiary.foods();
        var entries = minecraft.player.getData(FoodDiary.TASTED.get());
        int count = entries.size();
        int bonus = FoodDiary.points(count);
        centered(g, title, 9, CREAM);
        centered(g, Component.translatable("diary.passatempos.total", count, foods.size(),
            bonus == 1 ? "½" : (bonus / 2) + (bonus % 2 == 1 ? "½" : "")), 31, INK);
        for (int i = 0; i < PAGE_SIZE && page*PAGE_SIZE+i < foods.size(); i++) {
            var food = foods.get(page*PAGE_SIZE+i);
            var stack = new ItemStack(food);
            boolean seen = entries.contains(FoodDiary.key(food));
            int x = 14+i%9*27, y = 48+i/9*28;
            int edge = seen ? LEAF : 0xffad8358;
            g.fill(x, y, x+24, y+24, edge);
            g.fill(x+1, y+1, x+23, y+23, seen ? 0xffc5df9b : CREAM);
            g.item(stack, x+4, y+3);
            if (seen) g.text(font, "✓", x+16, y+15, LEAF, false);
            if (mx >= x && mx < x+24 && my >= y && my < y+24)
                g.setTooltipForNextFrame(font, stack, mx+leftPos, my+topPos);
        }
        centered(g, Component.translatable("diary.passatempos.legend"), 164, LEAF);
        centered(g, Component.translatable("diary.passatempos.next", FoodDiary.remaining(count)), 185, INK);
    }
}
