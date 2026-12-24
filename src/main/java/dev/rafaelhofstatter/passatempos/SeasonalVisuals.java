package dev.rafaelhofstatter.passatempos;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.*;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;

public final class SeasonalVisuals {
    public enum Intensity { OFF, SOFT, STRONG }
    private static ModConfigSpec.EnumValue<Intensity> setting;
    private static final RandomSource RANDOM = RandomSource.create();
    private static final int[] LEAVES = {0xaade58, 0x258744, 0xf28a23, 0xadc3c4};
    private static final int[] GRASS = {0xa5de64, 0x439f36, 0xe4ac4a, 0xbcd0cc};
    private record Palette(int season, Intensity intensity) {}
    // Chunk compilation runs on workers. Publish both values together.
    private static volatile Palette palette = new Palette(0, Intensity.OFF);

    public static void register(ModContainer container) {
        var builder = new ModConfigSpec.Builder();
        setting = builder.translation("passatempos.configuration.intensity")
            .defineEnum("intensity", Intensity.SOFT);
        container.registerConfig(ModConfig.Type.CLIENT, builder.build());
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new ConfigurationScreen(container, parent));
        NeoForge.EVENT_BUS.addListener(SeasonalVisuals::tick);
    }

    private static boolean temperate(ClientLevel level, BlockPos pos) {
        if (level.dimension() != Level.OVERWORLD) return false;
        var biome = level.getBiome(pos);
        float temperature = biome.value().getBaseTemperature();
        return temperature >= 0.3f && temperature <= 0.8f && !biome.is(BiomeTags.IS_JUNGLE)
            && biome.value().getPrecipitationAt(pos, level.getSeaLevel()) == Biome.Precipitation.RAIN;
    }

    public static int tint(ClientLevel level, BlockPos pos, ColorResolver resolver, int original) {
        var active = palette;
        if (active.intensity == Intensity.OFF) return original;
        boolean grass = resolver == BiomeColors.GRASS_COLOR_RESOLVER;
        if (!grass && resolver != BiomeColors.FOLIAGE_COLOR_RESOLVER &&
            resolver != BiomeColors.DRY_FOLIAGE_COLOR_RESOLVER) return original;
        if (!temperate(level, pos)) return original;
        int target = (grass ? GRASS : LEAVES)[active.season];
        int amount = active.intensity == Intensity.STRONG ? 78 : active.season == 2 && !grass ? 56 : 35;
        return blend(original, target, amount);
    }

    static int blend(int base, int target, int amount) {
        int result = base & 0xff000000;
        for (int shift = 0; shift < 24; shift += 8) {
            int a = base >> shift & 255, b = target >> shift & 255;
            result |= ((a * (100 - amount) + b * amount) / 100) << shift;
        }
        return result;
    }

    private static void tick(ClientTickEvent.Post event) {
        var game = Minecraft.getInstance();
        var level = game.level;
        if (level == null || game.player == null || game.isPaused()) return;
        int season = Seasons.day(level.getOverworldClockTime()) / Seasons.DAYS;
        var intensity = setting.get();
        if (palette.season != season || palette.intensity != intensity) {
            palette = new Palette(season, intensity);
            game.levelRenderer.allChanged();
        }
        if (intensity == Intensity.OFF || level.dimension() != Level.OVERWORLD) return;
        if (level.getGameTime() % (intensity == Intensity.SOFT ? 6 : 2) != 0) return;
        var origin = game.player.blockPosition();
        for (int i = 0; i < 8; i++) {
            var pos = origin.offset(RANDOM.nextInt(19)-9, season == 1 ? RANDOM.nextInt(2) : 1+RANDOM.nextInt(7), RANDOM.nextInt(19)-9);
            if (!level.isEmptyBlock(pos) || !temperate(level, pos)) continue;
            if (season == 2) {
                if (!level.getBlockState(pos.above()).is(BlockTags.LEAVES)) continue;
            } else if (!level.canSeeSky(pos)) continue;
            if (season == 1 && !level.getBlockState(pos.below()).is(BlockTags.DIRT)) continue;
            ParticleOptions particle = switch (season) {
                case 0 -> ParticleTypes.CHERRY_LEAVES;
                case 1 -> ParticleTypes.FIREFLY;
                case 2 -> ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, 0xffe69231);
                default -> ParticleTypes.SNOWFLAKE;
            };
            level.addParticle(particle, pos.getX()+0.5, pos.getY()+0.85, pos.getZ()+0.5, 0, -0.02, 0);
            break;
        }
    }
}
