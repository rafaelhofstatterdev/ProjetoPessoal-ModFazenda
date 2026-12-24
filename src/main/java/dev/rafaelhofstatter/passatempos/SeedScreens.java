package dev.rafaelhofstatter.passatempos;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

public final class SeedScreens {
    public static void register(RegisterMenuScreensEvent event) {
        event.register(SeedShop.CALENDAR_MENU.get(), CalendarScreen::new);
        event.register(SeedShop.DESK_MENU.get(), DeskScreen::new);
        event.register(SeedShop.SALES_MENU.get(), Sales::new);
        event.register(SeedShop.BAG_MENU.get(), Bag::new);
        event.register(SeedShop.STALL_MENU.get(), Stall::new);
    }

    abstract static class Panel<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
        static final int INK = 0xff493122;
        static final int LEAF = 0xff345739;
        static final int CREAM = 0xffffefc7;

        Panel(T menu, Inventory inv, Component title, int w, int h) {
            super(menu, inv, title, w, h);
            inventoryLabelX = (w - 162) / 2;
            inventoryLabelY = h - 94;
        }

        @Override
        public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
            super.extractBackground(g, mx, my, delta);
            int x = leftPos, y = topPos, w = imageWidth, h = imageHeight;
            g.fill(x, y, x+w, y+h, INK);
            g.fill(x+2, y+2, x+w-2, y+h-2, 0xffa6673b);
            g.fill(x+4, y+4, x+w-4, y+h-5, 0xffecd3a2);
            g.fill(x+4, y+4, x+w-4, y+22, LEAF);
            g.fill(x+4, y+22, x+w-4, y+23, 0xffb3864e);
            // Oak rails, gingham bindings and hammered copper pins.
            for (int row = 0; row < 4; row++) {
                for (int col = 0; col < 4; col++) {
                    int tint = (row + col) % 2 == 1 ? 0xffcf8061 : row % 2 == 0 ? 0xff993f32 : CREAM;
                    for (int edge : new int[]{x+5, x+w-21}) {
                        int u = edge + col*4, v = y+5 + row*4;
                        g.fill(u, v, u+4, v+4, tint);
                    }
                }
            }
            for (int edge : new int[]{x+1, x+w-4}) {
                g.fill(edge, y+3, edge+1, y+h-3, 0xffdc9b56);
                for (int v : new int[]{y+6, y+h-12}) {
                    g.fill(edge, v, edge+3, v+6, 0xffbc603c);
                    g.fill(edge, v, edge+3, v+1, 0xffffca86);
                    g.fill(edge+1, v+3, edge+2, v+4, INK);
                }
            }
            g.fill(x+6, y+h-5, x+w-6, y+h-4, 0xff83482c);
            for (var slot : menu.slots) {
                int sx = x + slot.x, sy = y + slot.y;
                g.fill(sx-1, sy-1, sx+17, sy+17, 0xff946d48);
                g.fill(sx, sy, sx+17, sy+17, CREAM);
                g.fill(sx, sy, sx+16, sy+16, 0xffc5a57c);
            }
        }

        @Override
        protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
            g.centeredText(font, title, imageWidth/2, 9, CREAM);
            g.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, INK, false);
        }

        void centered(GuiGraphicsExtractor g, Component text, int y, int color) {
            g.text(font, text, (imageWidth - font.width(text))/2, y, color, false);
        }
    }

    private static final class Sales extends Panel<SalesMenu> {
        Sales(SalesMenu menu, Inventory inv, Component title) { super(menu, inv, title, 260, 224); }

        @Override
        protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
            super.extractLabels(g, mx, my);
            centered(g, Component.translatable("sales.passatempos.rate"), 85, LEAF);
            var payment = Component.translatable("sales.passatempos.payment");
            g.text(font, payment, 214 - font.width(payment)/2, 34, LEAF, false);
            centered(g, Component.translatable("sales.passatempos.raw"), 96, INK);
            centered(g, Component.translatable("sales.passatempos.food"), 107, INK);
            centered(g, Component.translatable("sales.passatempos.seeds"), 118, INK);
        }
    }

    private static final class Bag extends Panel<BagMenu> {
        Bag(BagMenu menu, Inventory inv, Component title) { super(menu, inv, title, 200, 212); }

        @Override
        protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
            super.extractLabels(g, mx, my);
            int selected = menu.selected();
            if (selected >= 0 && selected < SeedBag.SIZE) {
                var slot = menu.getSlot(selected);
                g.fill(slot.x-1, slot.y-1, slot.x+17, slot.y+17, LEAF);
                g.fill(slot.x, slot.y, slot.x+16, slot.y+16, 0xfffce58c);
                var stack = slot.getItem();
                var quality = stack.getOrDefault(Passatempos.Companion.getSeedQuality().get(), SeedQuality.GRAY);
                var crop = Component.translatable("passatempos.stall." + SeedShop.seeds().indexOf(stack.getItem()));
                var active = crop.append("  ")
                    .append(Component.translatable("passatempos.quality." + quality.getSerializedName())
                        .withColor(quality.getColor()));
                g.fill(5, 84, imageWidth - 5, 96, INK);
                centered(g, active, 86, CREAM);
            } else {
                centered(g, Component.translatable("passatempos.bag.empty"), 86, INK);
            }
            centered(g, Component.translatable("passatempos.bag.select"), 100, LEAF);
        }
    }

    private static final class Stall extends Panel<StallMenu> {
        private int page;
        Stall(StallMenu menu, Inventory inv, Component title) { super(menu, inv, title, 292, 221); }

        @Override
        protected void init() {
            super.init();
            addRenderableWidget(Button.builder(Component.literal(page == 0 ? "1/2 >" : "< 2/2"), b -> {
                page = 1 - page;
                rebuildWidgets();
            }).bounds(leftPos + 225, topPos + 113, 55, 16).build());
            for (int i = page * 9; i < Math.min((page + 1) * 9, SeedShop.seeds().size()); i++) {
                int offer = i;
                var seed = new ItemStack(SeedShop.seeds().get(i));
                var name = Component.translatable("passatempos.stall." + i);
                int x = leftPos + 9 + (i % 3) * 92;
                int y = topPos + 39 + (i % 9 / 3) * 25;
                addRenderableWidget(new Button(Button.builder(seed.getHoverName(), b ->
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId, offer)).bounds(x, y, 90, 23)) {
                    @Override
                    protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
                        int bx = getX(), by = getY();
                        boolean hover = isHoveredOrFocused();
                        boolean inSeason = Seasons.favorable(offer, Seasons.day(minecraft.level.getOverworldClockTime()) / Seasons.DAYS);
                        g.fill(bx, by, bx+90, by+23, hover || inSeason ? LEAF : 0xff98673c);
                        g.fill(bx+1, by+1, bx+89, by+21, hover ? 0xffdce9ac : inSeason ? 0xffe6ebc0 : CREAM);
                        g.item(seed, bx+3, by+3);
                        g.itemDecorations(font, seed, bx+3, by+3);
                        g.text(font, name, bx+21, by+7, INK, false);
                        g.item(new ItemStack(Items.EMERALD), bx+72, by+3);
                    }
                });
            }
        }

        @Override
        protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
            super.extractLabels(g, mx, my);
            centered(g, Component.translatable("passatempos.stall.price"), 27, INK);
            int balance = menu.slots.stream().map(slot -> slot.getItem()).filter(s -> s.is(Items.EMERALD))
                .mapToInt(ItemStack::getCount).sum();
            var status = balance == 0 ? Component.translatable("passatempos.stall.no_emerald")
                : Component.translatable("passatempos.stall.balance", balance);
            centered(g, status, 115, balance == 0 ? 0xff933f2b : LEAF);
        }
    }
}
