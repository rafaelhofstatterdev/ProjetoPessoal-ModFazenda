package dev.rafaelhofstatter.passatempos;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;
import java.util.stream.Stream;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.saveddata.*;

/** Weekly orders, shared by a farm or personal for players without one. */
final class Orders extends SavedData {
    static final int WEEK = 7;
    /** Reputation that unlocks each decoration, and its price in seals. */
    private static final int[] LEVELS = {5, 12, 22, 35, 50}, COSTS = {3, 4, 5, 6, 8};
    static final int CROP = 0, DISH = 1, ANIMAL = 2;

    record Order(Item item, int need, boolean done) {
        static final Codec<Order> CODEC = RecordCodecBuilder.create(b -> b.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(Order::item),
            Codec.intRange(1, 999).fieldOf("need").forGetter(Order::need),
            Codec.BOOL.fieldOf("done").forGetter(Order::done)).apply(b, Order::new));
        /** Any egg or wool color fills its order. */
        boolean accepts(ItemStack stack) {
            if (stack.isEmpty()) return false;
            if (item == Items.EGG || item == Items.WHITE_WOOL)
                return Livestock.product(stack.getItem()) && !stack.is(Items.MILK_BUCKET) && egg(stack.getItem()) == (item == Items.EGG);
            return stack.is(item);
        }
        private static boolean egg(Item item) { return item == Items.EGG || item == Items.BLUE_EGG || item == Items.BROWN_EGG; }
        Order finished() { return new Order(item, need, true); }
        int available(Iterable<ItemStack> stacks) {
            int total = 0;
            for (var stack : stacks) if (accepts(stack)) total += stack.getCount();
            return total;
        }
    }

    record Ledger(UUID owner, long week, List<Order> orders, int reputation, int seals) {
        static final Codec<Ledger> CODEC = RecordCodecBuilder.create(b -> b.group(
            UUIDUtil.CODEC.fieldOf("owner").forGetter(Ledger::owner),
            Codec.LONG.fieldOf("week").forGetter(Ledger::week),
            Order.CODEC.listOf().fieldOf("orders").forGetter(Ledger::orders),
            Codec.intRange(0, Integer.MAX_VALUE).fieldOf("reputation").forGetter(Ledger::reputation),
            Codec.intRange(0, Integer.MAX_VALUE).fieldOf("seals").forGetter(Ledger::seals)).apply(b, Ledger::new));
        Ledger { orders = List.copyOf(orders); }
        int level() { return Orders.level(reputation); }
        Ledger complete(int index, int reward) {
            var next = new ArrayList<>(orders);
            next.set(index, next.get(index).finished());
            return new Ledger(owner, week, next, reputation + reward, seals + reward);
        }
        Ledger pay(int cost) { return new Ledger(owner, week, orders, reputation, seals - cost); }
    }

    static final Codec<Orders> CODEC = RecordCodecBuilder.create(b -> b.group(
        Ledger.CODEC.listOf().fieldOf("ledgers").forGetter(o -> List.copyOf(o.ledgers.values()))).apply(b, Orders::new));
    static final SavedDataType<Orders> TYPE = new SavedDataType<>(
        Identifier.fromNamespaceAndPath(PassatemposKt.MOD_ID, "orders"), () -> new Orders(List.of()), CODEC);
    private final Map<UUID, Ledger> ledgers = new LinkedHashMap<>();
    Orders(List<Ledger> saved) { saved.forEach(l -> ledgers.put(l.owner, l)); }

    static Orders get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }
    static long day(long clock) { return Math.floorDiv(clock, 24000L); }
    static long week(long clock) { return Math.floorDiv(day(clock), (long) WEEK); }
    static int season(long week) { return (int) Math.floorMod(week, 8L) / 2; }

    static int level(int reputation) {
        int level = 0;
        while (level < LEVELS.length && reputation >= LEVELS[level]) level++;
        return level;
    }
    static int threshold(int level) { return LEVELS[level]; }
    static int cost(int prize) { return COSTS[prize]; }
    static int prizes() { return LEVELS.length; }

    static List<Item> crops(int season) {
        var result = new ArrayList<Item>();
        for (int i = 0; i < SeedShop.seeds().size(); i++)
            if (Seasons.favorable(i, season)) result.add(Rural.crop(SeedShop.seeds().get(i), true));
        return result;
    }
    /** Dishes that use at least one crop of the season. */
    static List<Item> dishes(int season) {
        var crops = crops(season);
        var names = crops.stream().map(Kitchen::ingredient).toList();
        var result = new ArrayList<Item>();
        for (var dish : Kitchen.MENU) if (dish.ingredients().stream().anyMatch(names::contains)) result.add(dish.food().get());
        if (names.contains("corn")) result.add(Garden.ROASTED.get());
        if (Stream.of("tomato", "onion", "lettuce", "bell_pepper").anyMatch(names::contains)) result.add(Garden.SALAD.get());
        return result;
    }
    static List<Order> draw(long seed, long week, int level) {
        var random = new Random(seed ^ week * 0x9E3779B97F4A7C15L);
        random.nextInt();
        int season = season(week);
        var crop = pick(random, crops(season));
        var dish = pick(random, dishes(season));
        var animal = pick(random, List.of(Items.EGG, Items.WHITE_WOOL, Items.MILK_BUCKET));
        return List.of(
            new Order(crop, 16 + 8 * (random.nextInt(2) + level), false),
            new Order(dish, 2 + level / 2, false),
            new Order(animal, animal == Items.MILK_BUCKET ? 2 + level / 2 : 6 + 2 * level, false));
    }
    private static Item pick(Random random, List<Item> items) { return items.get(random.nextInt(items.size())); }

    Ledger ledger(UUID owner, long seed, long week) {
        var old = ledgers.get(owner);
        if (old != null && old.week == week) return old;
        int reputation = old == null ? 0 : old.reputation;
        var fresh = new Ledger(owner, week, draw(seed ^ owner.getMostSignificantBits() ^ owner.getLeastSignificantBits(), week, level(reputation)),
            reputation, old == null ? 0 : old.seals);
        put(fresh);
        return fresh;
    }
    private void put(Ledger ledger) {
        ledgers.put(ledger.owner, ledger);
        setDirty();
    }

    /** Animal products pay by the average star of the delivered units. */
    static int reward(int index, int need, int stars) {
        if (index == CROP) return 2;
        if (index == DISH) return 3;
        int average = stars / Math.max(1, need);
        return average >= SeedQuality.PURPLE.getMultiplier() ? 5 : average >= SeedQuality.YELLOW.getMultiplier() ? 3 : 2;
    }
    static SeedQuality quality(ItemStack stack) {
        return stack.getOrDefault(Passatempos.Companion.getSeedQuality().get(), SeedQuality.GRAY);
    }
    /** Takes the whole order, best stars first. Returns the summed star multipliers, or -1 without touching anything. */
    static int take(Order order, List<ItemStack> stacks) {
        if (order.available(stacks) < order.need) return -1;
        int left = order.need, stars = 0;
        for (int grade = SeedQuality.values().length - 1; grade >= 0; grade--) for (var stack : stacks) {
            if (left == 0) return stars;
            if (!order.accepts(stack) || quality(stack).ordinal() != grade) continue;
            int amount = Math.min(left, stack.getCount());
            stars += amount * quality(stack).getMultiplier();
            left -= amount;
            stack.shrink(amount);
        }
        return stars;
    }

    /** Returns the reward, or 0 when the order is closed or incomplete. */
    int deliver(UUID owner, int index, List<ItemStack> stacks) {
        var ledger = ledgers.get(owner);
        if (ledger == null || index < 0 || index >= ledger.orders.size() || ledger.orders.get(index).done) return 0;
        var order = ledger.orders.get(index);
        int stars = take(order, stacks);
        if (stars < 0) return 0;
        int reward = reward(index, order.need, stars);
        put(ledger.complete(index, reward));
        return reward;
    }
    boolean buy(UUID owner, int prize) {
        var ledger = ledgers.get(owner);
        if (ledger == null || prize < 0 || prize >= prizes() || ledger.level() <= prize || ledger.seals < cost(prize)) return false;
        put(ledger.pay(cost(prize)));
        return true;
    }
}
