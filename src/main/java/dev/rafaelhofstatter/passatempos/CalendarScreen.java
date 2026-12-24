package dev.rafaelhofstatter.passatempos;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

public final class CalendarScreen extends SeedScreens.Panel<WallCalendar.Menu> {
    private static final int[] COLORS = {0xff487145, 0xff996020, 0xff984932, 0xff44647a};

    CalendarScreen(WallCalendar.Menu menu, Inventory inv, Component title) {
        super(menu, inv, title, 312, 232);
    }

    private static Component date(int day) {
        return Component.translatable("passatempos.date", Seasons.name(day / Seasons.DAYS), day % Seasons.DAYS + 1);
    }

    public static void hud(RenderGuiEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.options.hideGui || mc.screen != null
            || mc.player.isHolding(Greenhouse.PLAN.get())) return;
        int day = Seasons.day(mc.level.getOverworldClockTime());
        var g = event.getGuiGraphics();
        var label = date(day);
        int end = 20 + mc.font.width(label);
        g.fill(5, 5, end, 20, 0xda35241d);
        g.fill(6, 6, 10, 19, COLORS[day / Seasons.DAYS]);
        g.fill(7, 10, 9, 14, 0xffffcf87);
        g.text(mc.font, label, 14, 9, CREAM, false);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        int day = Seasons.day(minecraft.level.getOverworldClockTime());
        int current = day / Seasons.DAYS;
        centered(g, title, 9, CREAM);
        centered(g, date(day), 28, INK);
        for (int i = 0; i < Seasons.DAYS; i++) {
            int x = 17 + i * 20;
            boolean today = i == day % Seasons.DAYS;
            g.fill(x, 40, x+18, 53, today ? COLORS[current] : CREAM);
            String number = Integer.toString(i + 1);
            g.text(font, number, x+9-font.width(number)/2, 43, today ? CREAM : INK, false);
        }
        for (int season = 0; season < 4; season++) {
            int x = 7 + 75 * season;
            g.fill(x, 57, x+73, 209, season == current ? COLORS[season] : 0xffc59b69);
            g.fill(x+1, 72, x+72, 208, season == current ? 0xfffff2cb : 0xfff0d7a9);
            g.fill(x, 57, x+73, 71, COLORS[season]);
            g.centeredText(font, Seasons.name(season), x+36, 60, CREAM);
            int count = 0;
            for (int crop = 0; crop < SeedShop.seeds().size(); crop++)
                if (Seasons.favorable(crop, season)) count++;
            int spacing = Math.min(17, 134 / count);
            int y = 73;
            for (int crop = 0; crop < SeedShop.seeds().size(); crop++) {
                if (!Seasons.favorable(crop, season)) continue;
                var icon = switch (crop) {
                    case 0 -> Items.WHEAT;
                    case 1 -> Items.BEETROOT;
                    case 2 -> Items.CARROT;
                    case 3 -> Items.POTATO;
                    case 16 -> Items.PUMPKIN;
                    default -> Garden.CROPS.get(crop - 4).produce().get();
                };
                g.item(new ItemStack(icon), x+1, y);
                var label = Component.translatable("passatempos.stall." + crop);
                g.text(font, label, x+18, y+4, INK, false);
                y += spacing;
            }
        }
        centered(g, Component.translatable("passatempos.shelter"), 215, LEAF);
    }
}
