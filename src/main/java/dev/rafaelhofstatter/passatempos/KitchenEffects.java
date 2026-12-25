package dev.rafaelhofstatter.passatempos;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.common.ModConfigSpec;
import dev.rafaelhofstatter.passatempos.SeasonalVisuals.Intensity;

final class KitchenEffects {
    private static ModConfigSpec.EnumValue<Intensity> particles, sounds;

    static void configure(ModConfigSpec.Builder builder) {
        particles = builder.translation("passatempos.configuration.kitchenParticles").defineEnum("kitchenParticles", Intensity.SOFT);
        sounds = builder.translation("passatempos.configuration.kitchenSounds").defineEnum("kitchenSounds", Intensity.SOFT);
    }

    private static float volume() {
        return switch (sounds.get()) {
            case OFF -> 0;
            case SOFT -> .16f;
            case STRONG -> .36f;
        };
    }

    static void heat(Level level, BlockPos pos, BlockState state, Rural.Sample pan) {
        long time = level.getGameTime() + pos.asLong() % 97;
        var intensity = particles.get();
        var random = level.getRandom();
        if (intensity != Intensity.OFF && time % (intensity == Intensity.SOFT ? 4 : 2) == 0) {
            var face = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            double side = (random.nextDouble() - .5) * .52;
            level.addParticle(ParticleTypes.SMALL_FLAME,
                pos.getX()+.5+face.getStepX()*.55+face.getStepZ()*side, pos.getY()+.29,
                pos.getZ()+.5+face.getStepZ()*.55+face.getStepX()*side, 0,.008,0);
            if (time % (intensity == Intensity.SOFT ? 12 : 4) == 0) steam(level, pos, 1);
        }
        float gain = volume();
        if (gain == 0) return;
        if (time % 47 == 0) level.playLocalSound(pos, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, gain*.55f, .9f, false);
        if (time % 12 == 0) {
            var mix = pan.items.getFirst();
            boolean boil = Kitchen.boils(mix);
            level.playLocalSound(pos, boil ? SoundEvents.BUBBLE_COLUMN_BUBBLE_POP : SoundEvents.FIRE_EXTINGUISH,
                SoundSource.BLOCKS, gain * (boil ? .8f : .28f), (boil ? .85f : 1.65f) + random.nextFloat()*.22f, false);
        }
    }

    static void finish(Level level, BlockPos pos) {
        if (particles.get() != Intensity.OFF) steam(level, pos, particles.get() == Intensity.SOFT ? 7 : 14);
        float gain = volume();
        if (gain > 0) level.playLocalSound(pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, gain*2, 1.3f, false);
    }

    private static void steam(Level level, BlockPos pos, int count) {
        var r = level.getRandom();
        for (int i = 0; i < count; i++) {
            level.addParticle(ParticleTypes.POOF, pos.getX()+.3+r.nextDouble()*.4,
                pos.getY()+1.38, pos.getZ()+.3+r.nextDouble()*.4, 0,.035+r.nextDouble()*.04,0);
        }
    }
}
