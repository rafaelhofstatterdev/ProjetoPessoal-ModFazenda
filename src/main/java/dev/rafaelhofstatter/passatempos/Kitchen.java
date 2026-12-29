package dev.rafaelhofstatter.passatempos;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.registries.DeferredItem;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

public class Kitchen extends Rural.Facing implements EntityBlock {
    public record Dish(DeferredItem<Item> prep, DeferredItem<Item> food, List<String> ingredients) {}
    private static final List<Dish> dishes = new ArrayList<>();
    public static final List<Dish> MENU = Collections.unmodifiableList(dishes);
    static void registerDishes() {
        dishes.addAll(List.of(
            dish("omelet", 6, null, 0, "egg", "egg", "onion"),
            dish("garden_soup", 7, null, 0, "carrot", "potato", "tomato"),
            dish("rice_beans", 9, MobEffects.HASTE, 60, "rice", "bean", "onion"),
            dish("cornbread", 7, null, 0, "corn", "wheat", "egg"),
            dish("farm_pizza", 10, MobEffects.SPEED, 60, "wheat", "tomato", "bell_pepper", "onion"),
            dish("berry_pie", 8, MobEffects.REGENERATION, 10, "wheat", "strawberry", "egg", "sugar"),
            dish("strawberry_jam", 5, null, 0, "strawberry", "sugar", "glass_bottle"),
            dish("pickles", 5, null, 0, "cucumber", "onion", "glass_bottle"),
            dish("eggplant_parmesan", 10, MobEffects.STRENGTH, 60, "eggplant", "tomato", "egg", "wheat"),
            dish("cabbage_soup", 9, MobEffects.RESISTANCE, 60, "cabbage", "potato", "carrot", "onion")
        ));
    }

    private static Dish dish(String name, int hunger, Holder<MobEffect> effect, int seconds, String... ingredients) {
        var prep = Rural.ITEMS.registerItem(name + "_mix", Item::new);
        var food = Rural.ITEMS.registerItem(name, p -> {
            var eating = Consumables.defaultFood();
            if (List.of(ingredients).contains("glass_bottle")) p.stacksTo(1).usingConvertsTo(Items.GLASS_BOTTLE);
            if (effect != null) eating.onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(effect, seconds * 20), 1f));
            return new Item(p.food(new FoodProperties.Builder().nutrition(hunger).saturationModifier(.6f).build(), eating.build()));
        });
        return new Dish(prep, food, List.of(ingredients));
    }

    static String ingredient(Item item) {
        if (item == Items.EGG || item == Items.BLUE_EGG || item == Items.BROWN_EGG) return "egg";
        var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item);
        return id.getNamespace().equals("minecraft") || id.getNamespace().equals("passatempos") ? id.getPath() : "";
    }

    static Dish match(List<String> inputs, boolean exact) {
        for (Dish dish : MENU) {
            var remaining = new ArrayList<>(dish.ingredients);
            if (inputs.stream().allMatch(remaining::remove) && (!exact || remaining.isEmpty())) return dish;
        }
        return null;
    }

    Kitchen(Properties p) { super(p); }
    @Override public Rural.Sample newBlockEntity(BlockPos pos, BlockState state) { return new Rural.Sample(pos, state); }

    @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof Rural.Sample work) {
            if (work.cutUntil != 0) return InteractionResult.CONSUME;
            var inputs = new ArrayList<String>();
            for (var item : work.items) if (!item.isEmpty()) inputs.add(ingredient(item.getItem()));
            inputs.add(ingredient(stack.getItem()));
            if (match(inputs, false) == null) hint(player, "invalid");
            else {
                work.set(inputs.size()-1, stack.copyWithCount(1));
                stack.consume(1, player);
                hint(player, match(inputs, true) == null ? "more" : "combine");
            }
        }
        return InteractionResult.SUCCESS;
    }

    static void hint(Player player, String key) {
        player.sendOverlayMessage(Component.translatable("kitchen.passatempos." + key));
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof Rural.Sample work) {
            if (work.cutUntil != 0) return InteractionResult.CONSUME;
            var inputs = work.items.stream().filter(i -> !i.isEmpty()).map(i -> ingredient(i.getItem())).toList();
            Dish result = match(inputs, true);
            if (result != null) {
                work.cook = player.getUUID();
                work.cutUntil = level.getGameTime() + CUT_TICKS;
                work.setChanged();
                level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
            } else if (!inputs.isEmpty()) {
                int last = inputs.size()-1;
                var item = work.items.get(last);
                work.set(last, ItemStack.EMPTY);
                player.getInventory().placeItemBackInInventory(item);
            } else hint(player, "start");
        }
        return InteractionResult.SUCCESS;
    }

    static boolean boils(ItemStack mix) {
        var dish = Stove.recipe(mix);
        if (dish == null) return false;
        String name = dish.food().getId().getPath();
        return name.equals("garden_soup") || name.equals("rice_beans") || name.equals("cabbage_soup");
    }

    static final int CUT_TICKS = 20;

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (type != Rural.TYPE.get()) return null;
        if (this instanceof Stove) {
            if (!level.isClientSide() || !state.getValue(LIT)) return null;
            return (l, pos, s, entity) -> KitchenEffects.heat(l, pos, s, (Rural.Sample) entity);
        }
        if (level.isClientSide()) return null;
        return (l, pos, s, entity) -> finishCut(l, pos, (Rural.Sample) entity);
    }

    private void finishCut(Level level, BlockPos pos, Rural.Sample work) {
        if (work.cutUntil == 0 || level.getGameTime() < work.cutUntil) return;
        var player = work.cook == null ? null : level.getPlayerByUUID(work.cook);
        work.cook = null;
        work.cutUntil = 0;
        var inputs = work.items.stream().filter(i -> !i.isEmpty()).map(i -> ingredient(i.getItem())).toList();
        Dish result = match(inputs, true);
        if (result != null) {
            work.items.clear();
            var mix = new ItemStack(result.prep.get());
            if (player != null && player.isAlive() && player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos)) <= 36)
                player.getInventory().placeItemBackInInventory(mix);
            else Block.popResource(level, pos.above(), mix);
        }
        work.set(0, work.items.getFirst());
    }

    static final class Stove extends Kitchen {
        Stove(Properties p) {
            super(p.lightLevel(s -> s.getValue(LIT) ? 12 : 0));
            registerDefaultState(defaultBlockState().setValue(LIT, false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(LIT);
        }
        static Dish recipe(ItemStack stack) {
            return MENU.stream().filter(d -> stack.is(d.prep.get())).findFirst().orElse(null);
        }
        @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                Player player, InteractionHand hand, BlockHitResult hit) {
            if (stack.isEmpty()) return InteractionResult.TRY_WITH_EMPTY_HAND;
            if (!level.isClientSide() && level.getBlockEntity(pos) instanceof Rural.Sample work) {
                var pan = work.items.getFirst();
                if (state.getValue(LIT)) hint(player, "cooking");
                else if (pan.isEmpty() && recipe(stack) != null) {
                    work.set(0, stack.copyWithCount(1));
                    stack.consume(1, player);
                    hint(player, "fuel");
                } else if (recipe(pan) != null && (stack.is(Items.COAL) || stack.is(Items.CHARCOAL))) {
                    stack.consume(1, player);
                    level.setBlockAndUpdate(pos, state.setValue(LIT, true));
                    level.scheduleTick(pos, this, 160);
                    hint(player, "cooking");
                } else hint(player, pan.isEmpty() ? "mix" : recipe(pan) == null ? "ready" : "fuel");
            }
            return InteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide() && level.getBlockEntity(pos) instanceof Rural.Sample work) {
                var item = work.items.getFirst();
                if (state.getValue(LIT)) hint(player, "cooking");
                else if (item.isEmpty()) hint(player, "mix");
                else {
                    work.set(0, ItemStack.EMPTY);
                    player.getInventory().placeItemBackInInventory(item);
                }
            }
            return InteractionResult.SUCCESS;
        }
        @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (state.getValue(LIT) && level.getBlockEntity(pos) instanceof Rural.Sample work) {
                Dish dish = recipe(work.items.getFirst());
                if (dish != null) work.set(0, new ItemStack(dish.food.get()));
                level.setBlockAndUpdate(pos, state.setValue(LIT, false));
                if (dish != null) level.blockEvent(pos, this, 1, 0);
            }
        }
        @Override protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int event, int data) {
            if (event == 1) {
                if (level.isClientSide()) KitchenEffects.finish(level, pos);
                return true;
            }
            return super.triggerEvent(state, level, pos, event, data);
        }
    }
}
