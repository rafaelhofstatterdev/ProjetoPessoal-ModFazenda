package dev.rafaelhofstatter.passatempos;

import java.util.List;
import net.minecraft.world.effect.*;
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

        @Override protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state,
                net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos,
                net.minecraft.world.entity.player.Player player, net.minecraft.world.phys.BlockHitResult hit) {
            if (this instanceof CornBlock tall && tall.upper) pos = pos.below();
            var base = level.getBlockState(pos);
            if (!recurring(base) || player.isCreative()) return net.minecraft.world.InteractionResult.PASS;
            if (!level.isClientSide() && level.mayInteract(player, pos)) level.destroyBlock(pos, true, player);
            return net.minecraft.world.InteractionResult.SUCCESS;
        }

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

    public record Variety(DeferredBlock<Vegetable> crop, DeferredItem<BlockItem> seed, java.util.function.Supplier<Item> produce) {}

    private static Variety registerCrop(String name) {
        var block = BLOCKS.<Vegetable>registerBlock(name + "_crop",
            p -> switch (name) {
                case "corn", "bean", "cucumber", "hops", "cane" -> new CornBlock(p, false, name);
                case "rice" -> new RiceCrop(p);
                default -> new Vegetable(p);
            });
        BLOCKS.registerBlock("wild_" + name, p -> new BushBlock(plant(p)));
        var seed = ITEMS.registerItem(name + "_seeds", p -> new BlockItem(block.get(), p.useItemDescriptionPrefix()));
        if (name.equals("cane")) return new Variety(block, seed, () -> Items.SUGAR_CANE);
        if (name.equals("cotton") || name.equals("coffee") || name.equals("hops"))
            return new Variety(block, seed, ITEMS.registerItem(name, Item::new));
        var produce = ITEMS.registerItem(name, p -> new Item(p.food(food(2, 0.3f))));
        return new Variety(block, seed, produce);
    }

    public static final List<Variety> CROPS = List.of(registerCrop("corn"), registerCrop("tomato"),
        registerCrop("onion"), registerCrop("lettuce"), registerCrop("bell_pepper"),
        registerCrop("rice"), registerCrop("soybean"), registerCrop("bean"), registerCrop("cucumber"),
        registerCrop("strawberry"), registerCrop("eggplant"), registerCrop("cabbage"),
        registerCrop("cotton"), registerCrop("coffee"), registerCrop("hops"), registerCrop("cane"));
    public static final DeferredItem<Item> ROASTED_COFFEE = ITEMS.registerItem("roasted_coffee", Item::new);
    public static final DeferredItem<Item> GROUND = ITEMS.registerItem("ground_coffee", Item::new);
    public static final DeferredItem<Item> CLAY_CUP = ITEMS.registerItem("clay_cup", Item::new);
    public static final DeferredItem<Item> CUP = ITEMS.registerItem("coffee_cup", Item::new);
    public static final DeferredItem<Item> BREW = drink("brewed_coffee", MobEffects.SPEED, 60);
    public static final DeferredItem<Item> ESPRESSO = drink("espresso", MobEffects.HASTE, 90);
    public static final DeferredItem<Item> LATTE = drink("latte", MobEffects.JUMP_BOOST, 90);
    public static final DeferredItem<Item> MOCHA = drink("mocha", MobEffects.REGENERATION, 10);

    /** Animal feed ground from soybeans. It is worth more friendship than plain food. */
    public static final DeferredItem<Item> FEED = ITEMS.registerItem("soy_feed", Item::new);
    public static final DeferredItem<Item> BEER = ITEMS.registerItem("farm_beer", p -> new Item(p.stacksTo(16)
        .craftRemainder(Items.GLASS_BOTTLE).food(
            new FoodProperties.Builder().nutrition(3).saturationModifier(.4f).alwaysEdible().build(),
            net.minecraft.world.item.component.Consumables.defaultDrink()
                .onConsume(new net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect(
                    new MobEffectInstance(MobEffects.ABSORPTION, 60 * 20), 1f)).build()).usingConvertsTo(Items.GLASS_BOTTLE)));

    private static DeferredItem<Item> drink(String name, net.minecraft.core.Holder<MobEffect> effect, int seconds) {
        return ITEMS.registerItem(name, p -> new Item(p.stacksTo(1).food(
            new FoodProperties.Builder().nutrition(4).saturationModifier(.5f).alwaysEdible().build(),
            net.minecraft.world.item.component.Consumables.defaultDrink()
                .onConsume(new net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect(
                    new MobEffectInstance(effect, seconds * 20), 1f)).build()).usingConvertsTo(CUP.get())));
    }

    static final DeferredBlock<CornBlock> HOPS_TOP = BLOCKS.registerBlock("hops_top", p -> new CornBlock(p.noLootTable(), true, "hops"));
    static final DeferredBlock<CornBlock> CANE_TOP = BLOCKS.registerBlock("cane_top", p -> new CornBlock(p.noLootTable(), true, "cane"));
    static final DeferredBlock<CornBlock> TOP = BLOCKS.registerBlock("corn_top", p -> new CornBlock(p.noLootTable(), true, "corn"));
    static final DeferredBlock<CornBlock> BEAN_TOP = BLOCKS.registerBlock("bean_top", p -> new CornBlock(p.noLootTable(), true, "bean"));
    static final DeferredBlock<CornBlock> CUCUMBER_TOP = BLOCKS.registerBlock("cucumber_top", p -> new CornBlock(p.noLootTable(), true, "cucumber"));
    public static final DeferredBlock<Block> TRELLIS = BLOCKS.registerBlock("trellis",
        p -> new Block(p.strength(1).noOcclusion().sound(SoundType.WOOD)));
    public static final DeferredBlock<Block> PADDY = BLOCKS.registerBlock("rice_bed", RiceCrop.Bed::new);
    public static final DeferredBlock<Vegetable> PUMPKIN = BLOCKS.registerBlock("pumpkin_crop", PumpkinVine::new);
    static final DeferredBlock<Block> FRUIT = BLOCKS.registerBlock("ripe_pumpkin", PumpkinVine.Fruit::new);
    static { BLOCKS.registerBlock("wild_pumpkin", p -> new BushBlock(plant(p))); }

    static boolean recurring(BlockState state) {
        if (!(state.getBlock() instanceof Vegetable crop) || !crop.isMaxAge(state)) return false;
        return switch (crop.getDescriptionId()) {
            case "block.passatempos.strawberry_crop", "block.passatempos.cucumber_crop",
                 "block.passatempos.eggplant_crop", "block.passatempos.coffee_crop",
                 "block.passatempos.hops_crop", "block.passatempos.cane_crop" -> true;
            default -> false;
        };
    }
    public static final DeferredItem<Item> ROASTED = ITEMS.registerItem("roasted_corn", p -> new Item(p.food(food(5, 0.6f))));
    public static final DeferredItem<Item> SALAD = ITEMS.registerItem("vegetable_salad",
        p -> new Item(p.stacksTo(1).food(food(8, 0.7f)).usingConvertsTo(Items.BOWL)));

    static Variety variety(String name) {
        return CROPS.stream().filter(v -> v.crop.getId().getPath().equals(name + "_crop")).findFirst().orElseThrow();
    }
    public static Variety variety(Block block) {
        if (block instanceof CornBlock tall && tall.upper) return variety(tall.base());
        return CROPS.stream().filter(v -> block == v.crop.get()).findFirst().orElseThrow();
    }

    public static void register(IEventBus bus) {
        ITEMS.registerSimpleBlockItem(TRELLIS);
        ITEMS.registerSimpleBlockItem(PADDY);
        BLOCKS.register(bus);
        ITEMS.register(bus);
    }
}
