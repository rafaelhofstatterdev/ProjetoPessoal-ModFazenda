package dev.rafaelhofstatter.passatempos;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.*;
import static dev.rafaelhofstatter.passatempos.OrderBoard.text;

final class OrderScreen extends SeedScreens.Panel<OrderBoard.Menu> {
    private static final int ROW = 22, TOP = 37, SHELF = 117, CELL = 55;
    private static final int RUST = 0xff973e37, WARM = 0xff98673c;

    OrderScreen(OrderBoard.Menu menu, Inventory inv, Component title) { super(menu, inv, title, 292, 244); }

    private final Button[] deliveries = new Button[3];

    private int held(Orders.Order order) {
        return order.available(menu.slots.stream().map(s -> s.getItem()).toList());
    }
    private void press(int button) { minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button); }

    @Override protected void init() {
        super.init();
        for (int i = 0; i < deliveries.length; i++) {
            int index = i;
            deliveries[i] = null;
            if (menu.view.orders().get(i).done()) continue;
            deliveries[i] = addRenderableWidget(Button.builder(text("deliver"), b -> press(index))
                .bounds(leftPos + 222, topPos + TOP + i * ROW + 1, 60, 18).build());
        }
        refresh();
        for (int i = 0; i < Orders.prizes(); i++) {
            int prize = i;
            var stack = new ItemStack(Prize.ALL.get(i).get());
            boolean open = menu.view.level() > i;
            var name = stack.getHoverName();
            var button = new Button(Button.builder(name, b -> press(OrderBoard.BUY + prize)).bounds(leftPos + 9 + i * CELL, topPos + SHELF, CELL - 2, 26)
                    .tooltip(Tooltip.create(open ? text("prize", name, Orders.cost(i)) : text("prize_locked", name, Orders.threshold(i))))) {
                @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
                    int x = getX(), y = getY();
                    g.fill(x, y, x + width, y + height, active ? LEAF : WARM);
                    g.fill(x + 1, y + 1, x + width - 1, y + height - 1, !open ? 0xffc9ab7c : active && isHoveredOrFocused() ? 0xffdce9ac : CREAM);
                    g.item(stack, x + 4, y + 5);
                    var price = Component.literal(open ? "✿ " + Orders.cost(prize) : "★ " + Orders.threshold(prize));
                    g.text(font, price, x + 24, y + 9, open ? active ? LEAF : RUST : INK, false);
                }
            };
            button.active = open && menu.view.seals() >= Orders.cost(i);
            addRenderableWidget(button);
        }
    }

    /** The inventory arrives after the screen opens and may change while it is open. */
    private void refresh() {
        for (int i = 0; i < deliveries.length; i++) if (deliveries[i] != null) {
            var order = menu.view.orders().get(i);
            deliveries[i].active = held(order) >= order.need();
        }
    }
    @Override protected void containerTick() {
        super.containerTick();
        refresh();
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        super.extractBackground(g, mx, my, delta);
        // Rows go behind the buttons; labels are drawn after them.
        for (int i = 0; i < deliveries.length; i++) {
            boolean done = menu.view.orders().get(i).done();
            int x = leftPos + 9, y = topPos + TOP + i * ROW, right = leftPos + imageWidth - 9;
            g.fill(x, y, right, y + 20, done ? 0xff9fb07a : WARM);
            g.fill(x + 1, y + 1, right - 1, y + 19, done ? 0xffe0e8b9 : CREAM);
        }
    }

    private void fit(GuiGraphicsExtractor g, Component label, int x, int y, int width, int color) {
        float scale = Math.min(1f, width / (float) Math.max(1, font.width(label)));
        g.pose().pushMatrix();
        g.pose().translate(x, y + (1 - scale) * 4);
        g.pose().scale(scale, scale);
        g.text(font, label, 0, 0, color, false);
        g.pose().popMatrix();
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        super.extractLabels(g, mx, my);
        var view = menu.view;
        fit(g, menu.farm.isEmpty() ? text("personal") : text("farm", menu.farm), 11, 26, 160, LEAF);
        long left = (view.week() + 1) * Orders.WEEK - Orders.day(minecraft.level.getOverworldClockTime());
        var days = left <= 0 ? text("turned") : left == 1 ? text("last") : text("days", left);
        g.text(font, days, imageWidth - 11 - font.width(days), 26, left <= 1 ? RUST : INK, false);
        for (int i = 0; i < view.orders().size(); i++) {
            var order = view.orders().get(i);
            int y = TOP + i * ROW;
            g.item(new ItemStack(order.item()), 13, y + 2);
            var name = order.item() == Items.EGG ? text("eggs") : order.item() == Items.WHITE_WOOL ? text("wool") : new ItemStack(order.item()).getHoverName();
            fit(g, name, 34, y + 6, 88, INK);
            if (order.done()) {
                var done = text("done");
                g.text(font, done, 252 - font.width(done) / 2, y + 6, LEAF, false);
            } else {
                int held = Math.min(held(order), order.need());
                var count = Component.literal(held + "/" + order.need());
                g.text(font, count, 126, y + 6, held < order.need() ? RUST : LEAF, false);
            }
            fit(g, Component.literal(i == Orders.ANIMAL ? "✿ 2 · 3 · 5" : "✿ " + Orders.reward(i, 1, 1)), 165, y + 6, 54, INK);
        }
        int level = view.level();
        boolean top = level == Orders.prizes();
        int from = level == 0 ? 0 : Orders.threshold(level - 1), to = top ? view.reputation() : Orders.threshold(level);
        g.fill(9, 104, 283, 115, INK);
        g.fill(10, 105, 10 + (top ? 272 : 272 * (view.reputation() - from) / (to - from)), 114, 0xff5f8a4e);
        centered(g, top ? text("reputation_top", view.reputation(), view.seals()) : text("reputation", view.reputation(), to, view.seals()), 106, CREAM);
        if (!menu.message.getString().isEmpty())
            fit(g, menu.message, 122, inventoryLabelY - 1, 160, LEAF);
    }
}
