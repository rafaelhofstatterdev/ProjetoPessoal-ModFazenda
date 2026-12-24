package dev.rafaelhofstatter.passatempos;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.PlaceOnWaterBlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;

public final class Irrigation {
    static final int CAPACITY = 32;
    static final int CAN_RADIUS = 1;
    static final int SPRINKLER_RADIUS = 5;
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PassatemposKt.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PassatemposKt.MOD_ID);
    private static final DeferredRegister.DataComponents DATA =
        DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, PassatemposKt.MOD_ID);
    static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> WATER =
        DATA.registerComponentType("water_charges", b -> b.persistent(Codec.intRange(0, CAPACITY))
            .networkSynchronized(ByteBufCodecs.VAR_INT));
    public static final DeferredItem<WateringCan> CAN = ITEMS.registerItem("watering_can", WateringCan::new);
    public static final DeferredBlock<Sprinkler> SPRINKLER = BLOCKS.registerBlock("sprinkler", Sprinkler::new);

    public static void register(IEventBus bus) {
        ITEMS.registerItem("sprinkler", p -> new PlaceOnWaterBlockItem(SPRINKLER.get(), p));
        DATA.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
    }

    static boolean isSource(BlockState state) {
        return state.is(Blocks.WATER) && state.getFluidState().isSourceOfType(Fluids.WATER);
    }

    static Iterable<BlockPos> area(BlockPos center, int radius) {
        return BlockPos.betweenClosed(center.offset(-radius, 0, -radius), center.offset(radius, 0, radius));
    }

    static BlockState hydrate(BlockState soil) {
        if (!soil.is(Blocks.FARMLAND)) return soil;
        return soil.setValue(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE);
    }

    static boolean water(ServerLevel level, BlockPos center, int radius, Player player) {
        boolean changed = false;
        for (var pos : area(center, radius)) {
            if (!level.isLoaded(pos)) continue;
            var soil = level.getBlockState(pos);
            var wet = hydrate(soil);
            if (wet == soil || (player != null && !level.mayInteract(player, pos))) continue;
            if (level.setBlock(pos.immutable(), wet, Block.UPDATE_CLIENTS)) {
                changed = true;
                if (player != null) {
                    level.sendParticles(ParticleTypes.SPLASH, pos.getX()+0.5, pos.getY()+1.08, pos.getZ()+0.5,
                        5, 0.24, 0.04, 0.24, 0.02);
                }
            }
        }
        return changed;
    }
}
