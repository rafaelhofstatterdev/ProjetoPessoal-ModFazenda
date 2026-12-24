package dev.rafaelhofstatter.passatempos;

import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;

public enum Dressing implements StringRepresentable {
    NONE(0), GROWTH(0x7ee65a), YIELD(0xffba41), EVOLUTION(0xce87ff);

    public static final EnumProperty<Dressing> SOIL = EnumProperty.create("passatempos_fertilizer", Dressing.class);
    final int color;
    Dressing(int color) { this.color = color; }
    @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }

    public Component label() {
        return Component.translatable("item.passatempos." + getSerializedName() + "_fertilizer").withColor(color);
    }

    public static BlockPos soilPos(BlockState state, BlockPos pos) {
        if (state.getBlock() instanceof CornBlock corn && corn.upper) return pos.below(2);
        return state.hasProperty(CropQuality.PROPERTY) ? pos.below() : pos;
    }

    public static Dressing at(BlockGetter level, BlockPos pos) {
        return level.getBlockState(pos).getValueOrElse(SOIL, NONE);
    }

    public static int growth(int amount, BlockGetter level, BlockPos pos, RandomSource random) {
        if (at(level, pos.below()) != GROWTH) return amount;
        return amount + amount / 2 + (amount % 2 != 0 && random.nextBoolean() ? 1 : 0);
    }
}
