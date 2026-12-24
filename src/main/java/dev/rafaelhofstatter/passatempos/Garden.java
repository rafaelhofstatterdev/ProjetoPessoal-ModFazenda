package dev.rafaelhofstatter.passatempos;

import java.util.List;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;

public final class Garden {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PassatemposKt.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PassatemposKt.MOD_ID);

    public static class Vegetable extends CropBlock {
        Vegetable(Properties properties) { super(plant(properties).randomTicks()); }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(CropQuality.PROPERTY);
        }
    }

    private static BlockBehaviour.Properties plant(BlockBehaviour.Properties p) {
        return p.noCollision().instabreak().sound(SoundType.CROP).pushReaction(PushReaction.DESTROY);
    }

    private static FoodProperties food(int points, float saturation) {
        return new FoodProperties.Builder().nutrition(points).saturationModifier(saturation).build();
    }

    public record Variety(DeferredBlock<Vegetable> crop, DeferredItem<BlockItem> seed, DeferredItem<Item> produce) {}

    private static Variety registerCrop(String name) {
        var block = BLOCKS.<Vegetable>registerBlock(name + "_crop",
            p -> name.equals("corn") ? new CornBlock(p, false) : new Vegetable(p));
        BLOCKS.registerBlock("wild_" + name, p -> new BushBlock(plant(p)));
        var seed = ITEMS.registerItem(name + "_seeds", p -> new BlockItem(block.get(), p.useItemDescriptionPrefix()));
        var produce = ITEMS.registerItem(name, p -> new Item(p.food(food(2, 0.3f))));
        return new Variety(block, seed, produce);
    }

    public static final List<Variety> CROPS = List.of(registerCrop("corn"), registerCrop("tomato"),
        registerCrop("onion"), registerCrop("lettuce"), registerCrop("bell_pepper"));
    static final DeferredBlock<CornBlock> TOP = BLOCKS.registerBlock("corn_top", p -> new CornBlock(p.noLootTable(), true));
    public static final DeferredItem<Item> ROASTED = ITEMS.registerItem("roasted_corn", p -> new Item(p.food(food(5, 0.6f))));
    public static final DeferredItem<Item> SALAD = ITEMS.registerItem("vegetable_salad",
        p -> new Item(p.stacksTo(1).food(food(8, 0.7f)).usingConvertsTo(Items.BOWL)));

    public static Variety variety(Block block) {
        if (block == TOP.get()) return CROPS.getFirst();
        return CROPS.stream().filter(v -> block == v.crop.get()).findFirst().orElseThrow();
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
    }
}
