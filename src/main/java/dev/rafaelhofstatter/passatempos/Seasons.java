package dev.rafaelhofstatter.passatempos;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

public final class Seasons {
    public static final int DAYS = 14;
    static final int SPRING = 1, SUMMER = 2, AUTUMN = 4, WINTER = 8;
    // Seed stall order. The calendar and seed tooltips use the same schedule as growth.
    static final int[] WINDOWS = {
        SPRING | AUTUMN, AUTUMN | WINTER, SPRING | AUTUMN, SPRING | WINTER,
        SUMMER | AUTUMN, SUMMER, SPRING | AUTUMN, SPRING | AUTUMN | WINTER, SUMMER,
        SUMMER, SUMMER | AUTUMN, SPRING | SUMMER, SUMMER, SPRING, SUMMER | AUTUMN,
        AUTUMN | WINTER, AUTUMN, SUMMER | AUTUMN, SPRING | SUMMER, SUMMER, SUMMER
    };

    public static int day(long ticks) {
        return Math.floorMod(Math.floorDiv(ticks, 24000L), DAYS * 4);
    }

    public static boolean favorable(int crop, int season) {
        return (WINDOWS[crop] & (1 << season)) != 0;
    }

    public static Component name(int season) {
        return Component.translatable("passatempos.season." + season);
    }

    public static Component schedule(int crop) {
        var result = Component.empty();
        for (int i = 0; i < 4; i++) if (favorable(crop, i)) {
            if (!result.getSiblings().isEmpty()) result.append(" / ");
            result.append(name(i));
        }
        return result;
    }

    public static boolean paused(BlockState state, ServerLevel level, BlockPos pos) {
        if (!state.hasProperty(CropQuality.PROPERTY)) return false;
        int crop = SeedShop.seeds().indexOf(CropQuality.seedFor(state));
        return crop >= 0 && !favorable(crop, day(level.getOverworldClockTime()) / DAYS)
            && !Greenhouse.sheltered(level, pos);
    }
}
