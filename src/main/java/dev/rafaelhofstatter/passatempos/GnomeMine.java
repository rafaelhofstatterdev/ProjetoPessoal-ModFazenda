package dev.rafaelhofstatter.passatempos;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.util.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.registries.*;
import dev.rafaelhofstatter.passatempos.CoopLayout.Piece;

/** A garden hill where gnomes mine the ore shown on the plaque, a little every night. */
final class GnomeMine {
    static final int PERIOD = 200, RADIUS = 8, MAX_GNOMES = 4, MAX_NIGHTS = 3, CONTROL_Y = 1, CART_Z = -2;
    /** Different decorations that bring the second, third and fourth gnome. */
    static final int[] CHARMS = {4, 8, 12};
    static final int MAX_FLOWERS = 4;
    static final TagKey<Block> CHARM = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(PassatemposKt.MOD_ID, "gnome_charms"));

    static final DeferredBlock<Controller> MINE = Rural.BLOCKS.registerBlock("mine_controller", Controller::new);
    static final DeferredBlock<Rock> ROCK = Rural.BLOCKS.registerBlock("gnome_rock", Rock::new);
    static final DeferredBlock<House> HOUSE = Rural.BLOCKS.registerBlock("gnome_house", House::new);
    static final DeferredBlock<Rail> RAIL = Rural.BLOCKS.registerBlock("gnome_rail", Rail::new);
    static final DeferredBlock<Cart> CART = Rural.BLOCKS.registerBlock("gnome_cart", Cart::new);
    static final List<DeferredBlock<? extends Block>> ALL = List.of(MINE, ROCK, HOUSE, RAIL, CART);
    static final DeferredItem<Blueprint> PLAN = Rural.ITEMS.registerItem("mine_plan", Blueprint::new);
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CoopStorage>> TYPE = Rural.TYPES.register("gnome_mine",
        () -> new BlockEntityType<>((pos, state) -> new CoopStorage(GnomeMine.TYPE.get(), pos, state), MINE.get(), CART.get()));

    /** Loads the registrations above. */
    static void init() {}
    static Component text(String key, Object... args) { return Component.translatable("mine.passatempos." + key, args); }

    /** Work is counted in eighths of an item per gnome and night. */
    record Ore(Item product, int rate, List<Item> samples) {}
    private static final List<Ore> ORES = List.of(
        new Ore(Items.RAW_COPPER, 48, List.of(Items.COPPER_INGOT, Items.COPPER_ORE, Items.DEEPSLATE_COPPER_ORE)),
        new Ore(Items.COAL, 48, List.of(Items.COAL_ORE, Items.DEEPSLATE_COAL_ORE)),
        new Ore(Items.RAW_IRON, 32, List.of(Items.IRON_INGOT, Items.IRON_ORE, Items.DEEPSLATE_IRON_ORE)),
        new Ore(Items.REDSTONE, 24, List.of(Items.REDSTONE_ORE, Items.DEEPSLATE_REDSTONE_ORE)),
        new Ore(Items.LAPIS_LAZULI, 24, List.of(Items.LAPIS_ORE, Items.DEEPSLATE_LAPIS_ORE)),
        new Ore(Items.QUARTZ, 24, List.of(Items.NETHER_QUARTZ_ORE)),
        new Ore(Items.RAW_GOLD, 16, List.of(Items.GOLD_INGOT, Items.GOLD_ORE, Items.DEEPSLATE_GOLD_ORE, Items.NETHER_GOLD_ORE)),
        new Ore(Items.EMERALD, 2, List.of(Items.EMERALD_ORE, Items.DEEPSLATE_EMERALD_ORE)),
        new Ore(Items.DIAMOND, 1, List.of(Items.DIAMOND_ORE, Items.DEEPSLATE_DIAMOND_ORE)));
    /** Raw metals from other mods are mined at the pace of gold. */
    static Ore ore(ItemStack sample) {
        if (sample.isEmpty()) return null;
        for (var ore : ORES) if (sample.is(ore.product) || ore.samples.contains(sample.getItem())) return ore;
        return sample.is(net.neoforged.neoforge.common.Tags.Items.RAW_MATERIALS) ? new Ore(sample.getItem(), 16, List.of()) : null;
    }

    static int gnomes(int charms) {
        int gnomes = 1;
        for (int needed : CHARMS) if (charms >= needed) gnomes++;
        return gnomes;
    }
    /** Different decorations around the hill. Repeating one adds nothing and flowers alone are not enough. */
    static int charms(Collection<BlockState> garden) {
        var flowers = new HashSet<Block>();
        var others = new HashSet<Block>();
        for (var state : garden) {
            if (state.is(BlockTags.FLOWERS)) flowers.add(state.getBlock());
            // Colors and variants of the same ornament count once.
            else if (state.is(BlockTags.FLOWER_POTS)) others.add(Blocks.FLOWER_POT);
            else if (state.is(BlockTags.CANDLES)) others.add(Blocks.CANDLE);
            else if (state.is(BlockTags.LANTERNS)) others.add(Blocks.LANTERN);
            else if (state.is(CHARM)) others.add(state.getBlock());
        }
        return Math.min(MAX_FLOWERS, flowers.size()) + others.size();
    }
    static Iterable<BlockPos> garden(CoopStorage mine) {
        var center = Coop.layout(mine).at(0, 0, 1);
        return BlockPos.betweenClosed(center.offset(-RADIUS, -1, -RADIUS), center.offset(RADIUS, 5, RADIUS));
    }
    static int charms(ServerLevel level, CoopStorage mine) {
        var garden = new HashSet<BlockState>();
        for (var pos : garden(mine))
            if (level.hasChunkAt(pos)) garden.add(level.getBlockState(pos));
        return charms(garden);
    }

    /** Adds the nights' work to the cart. Whatever does not fit stays in the hill. */
    static int work(CoopStorage mine, CoopStorage cart, int gnomes, int nights) {
        var ore = ore(mine.getItem(0));
        if (ore == null) return 0;
        int total = mine.work + ore.rate * gnomes * nights, count = 0;
        while (count < total / 8 && cart.deposit(new ItemStack(ore.product))) count++;
        mine.work = total % 8;
        mine.setChanged();
        return count;
    }

    static void update(ServerLevel level, CoopStorage mine) {
        settle(level, mine);
        if (HallLayout.missing(level, mine) != null) {
            mine.plate(0, "");
            return;
        }
        int gnomes = gnomes(charms(level, mine));
        mine.plate(gnomes, "");
        GnomeDinner.update(level, mine, gnomes);
        long today = Math.floorDiv(level.getOverworldClockTime(), 24000L);
        if (mine.supplied == today) return;
        long nights = mine.supplied == Long.MIN_VALUE ? 0 : Math.clamp(today - mine.supplied, 0, MAX_NIGHTS);
        mine.supplied = today;
        mine.setChanged();
        if (nights > 0 && level.getBlockEntity(Coop.layout(mine).at(0, 0, CART_Z)) instanceof CoopStorage cart) work(mine, cart, gnomes, (int) nights);
    }

    /** Rocks placed before the plaque take the shape of the hill afterwards. */
    private static void settle(ServerLevel level, CoopStorage mine) {
        var site = Coop.layout(mine);
        for (var part : HallLayout.parts(Blueprint.Project.MINE, site.inward())) {
            var pos = site.at(part.x(), part.y(), part.z());
            if (part.state().is(MINE.get()) || !level.hasChunkAt(pos)) continue;
            var actual = level.getBlockState(pos);
            if (actual.is(part.state().getBlock()) && actual != part.state()) level.setBlock(pos, part.state(), Block.UPDATE_CLIENTS);
        }
    }

    private static void use(ServerPlayer p, CoopStorage mine) {
        var level = p.level();
        if (mine.building()) {
            p.sendOverlayMessage(mine.progress());
            return;
        }
        var hand = p.getMainHandItem();
        var sample = mine.getItem(0);
        if (hand.isEmpty() && p.isShiftKeyDown() && !sample.isEmpty()) {
            mine.setItem(0, ItemStack.EMPTY);
            mine.work = 0;
            p.getInventory().placeItemBackInInventory(sample);
            p.sendOverlayMessage(text("removed"));
            return;
        }
        var ore = ore(hand);
        if (ore != null && !hand.is(sample.getItem())) {
            mine.setItem(0, hand.copyWithCount(1));
            mine.work = 0;
            hand.consume(1, p);
            if (!sample.isEmpty()) p.getInventory().placeItemBackInInventory(sample);
            level.playSound(null, mine.getBlockPos(), SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1, 1);
        }
        update(level, mine);
        var missing = HallLayout.missing(level, mine);
        if (missing != null) p.sendOverlayMessage(HallBlock.text("missing", missing.toShortString()));
        else p.sendOverlayMessage(status(mine, charms(level, mine)));
    }
    static Component status(CoopStorage mine, int charms) {
        int gnomes = gnomes(charms);
        var garden = gnomes == MAX_GNOMES ? text("full", gnomes) : text("garden", gnomes, MAX_GNOMES, charms, CHARMS[gnomes - 1]);
        var ore = ore(mine.getItem(0));
        if (ore == null) return Component.empty().append(text("empty")).append(" • ").append(garden);
        int eighths = ore.rate * gnomes, common = Integer.lowestOneBit(eighths | 8);
        var pace = common == 8 ? text("nightly", eighths / 8) : text("slow", eighths / common, 8 / common);
        return Component.empty().append(ore.product.getDefaultInstance().getHoverName()).append(" • ").append(pace).append(" • ").append(garden);
    }

    // Layout. The tunnel is the entrance and the tracks run out of the hill.
    static List<Piece> layout(Direction dir) {
        var parts = new ArrayList<Piece>();
        var front = dir.getOpposite();
        for (int y = 0; y < 2; y++) for (int z = y; z <= 4 - y; z++) for (int x = y - 2; x <= 2 - y; x++)
            parts.add(new Piece(x, y, z, rock(x, y, z, dir)));
        parts.add(new Piece(0, CONTROL_Y, 0, MINE.get().defaultBlockState().setValue(Greenhouse.INWARD, front)));
        parts.add(new Piece(0, 2, 2, HOUSE.get().defaultBlockState().setValue(Greenhouse.INWARD, front)));
        parts.add(new Piece(0, 0, -1, RAIL.get().defaultBlockState().setValue(Greenhouse.INWARD, front)));
        parts.add(new Piece(0, 0, CART_Z, CART.get().defaultBlockState().setValue(Greenhouse.INWARD, front)));
        return parts;
    }
    private static BlockState rock(int x, int y, int z, Direction dir) {
        int edge = 2 - y;
        Direction front = dir.getOpposite(), left = dir.getCounterClockWise(), right = dir.getClockWise();
        if (y == 0 && x == 0 && z == 0) return Rock.of(Form.TUNNEL, front);
        boolean near = z == y, far = z == 4 - y;
        if (Math.abs(x) == edge && (near || far)) return Rock.of(Form.CORNER, x < 0 ? near ? front : left : near ? right : dir);
        if (Math.abs(x) < edge && !near && !far || y == 1 && x == 0 && near) return Rock.of(Form.CORE, front);
        var form = switch (Math.floorMod(x * 2 + z * 3 + y, 5)) { case 0, 3 -> Form.FLOWERS; case 1 -> Form.VEIN; default -> Form.LEDGE; };
        return Rock.of(form, near ? front : far ? dir : x < 0 ? left : right);
    }
    /** Surface of the hill under a point, in blocks above the ground. Used by the wandering gnomes. */
    static int height(double x, double z) {
        double side = Math.max(Math.abs(x), Math.abs(z - 2));
        return side < 1.5 ? 2 : side < 2.5 ? 1 : 0;
    }

    enum Form implements StringRepresentable {
        CORE, LEDGE, VEIN, FLOWERS, CORNER, TUNNEL;
        public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    static final class Rock extends Rural.Facing {
        static final EnumProperty<Form> FORM = EnumProperty.create("form", Form.class);
        Rock(Properties p) {
            super(p.sound(SoundType.STONE).lightLevel(s -> s.getValue(FORM) == Form.TUNNEL ? 9 : 0));
            registerDefaultState(defaultBlockState().setValue(FORM, Form.CORE));
        }
        static BlockState of(Form form, Direction outward) {
            return ROCK.get().defaultBlockState().setValue(FORM, form).setValue(Greenhouse.INWARD, outward);
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(FORM);
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            var state = HallLayout.replacement(ctx.getLevel(), ctx.getClickedPos(), this);
            return state != null ? state : super.getStateForPlacement(ctx);
        }
        @Override public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource random) {
            // Faint picks from inside the hill while the gnomes work.
            if (s.getValue(FORM) != Form.TUNNEL || random.nextInt(5) != 0 || !working(level, pos.above())) return;
            level.playLocalSound(pos, SoundEvents.NETHER_GOLD_ORE_HIT, SoundSource.BLOCKS, .22f, 1.5f + random.nextFloat() * .3f, false);
            level.addParticle(ParticleTypes.WAX_ON, pos.getX() + .3 + random.nextDouble() * .4, pos.getY() + .3 + random.nextDouble() * .3,
                pos.getZ() + .3 + random.nextDouble() * .4, 0, .5, 0);
        }
    }
    static boolean working(Level level, BlockPos plaque) {
        long time = Math.floorMod(level.getOverworldClockTime(), 24000L);
        return time > 12500 && time < 23500 && level.getBlockEntity(plaque) instanceof CoopStorage mine && mine.number > 0 && !mine.getItem(0).isEmpty();
    }

    static final class House extends Rural.Facing {
        House(Properties p) { super(p.lightLevel(s -> 10)); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext ctx) { return Block.box(1, 0, 1, 15, 16, 15); }
        @Override public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(4) != 0) return;
            var back = s.getValue(Greenhouse.INWARD).getOpposite();
            var side = back.getClockWise();
            level.addParticle(ParticleTypes.SMOKE, pos.getX() + .5 + back.getStepX() * .2 + side.getStepX() * .24, pos.getY() + 1.15,
                pos.getZ() + .5 + back.getStepZ() * .2 + side.getStepZ() * .24, 0, .02, 0);
        }
    }

    static final class Rail extends Rural.Facing {
        Rail(Properties p) { super(p); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext ctx) { return Block.box(0, 0, 0, 16, 2, 16); }
    }

    static class Cart extends Rural.Facing implements EntityBlock {
        Cart(Properties p) { super(p); }
        @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new CoopStorage(TYPE.get(), pos, state); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext ctx) { return Block.box(2, 0, 2, 14, 10, 14); }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (player instanceof ServerPlayer p && !p.isSpectator() && level.getBlockEntity(pos) instanceof CoopStorage box) p.openMenu(box);
            return InteractionResult.SUCCESS;
        }
    }

    static final class Controller extends Rural.Facing implements EntityBlock {
        Controller(Properties p) { super(p.pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)); }
        @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new CoopStorage(TYPE.get(), pos, state); }
        @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> type) {
            if (l.isClientSide() || type != TYPE.get()) return null;
            return (level, pos, state, be) -> {
                var mine = (CoopStorage) be;
                if (mine.building()) mine.advance((ServerLevel) level);
                else if (Math.floorMod(level.getGameTime() + pos.asLong(), PERIOD) == 0) update((ServerLevel) level, mine);
            };
        }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (player instanceof ServerPlayer p && !p.isSpectator() && level.getBlockEntity(pos) instanceof CoopStorage mine) use(p, mine);
            return InteractionResult.SUCCESS;
        }
    }
}
