package dev.rafaelhofstatter.passatempos;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;

public final class Greenhouse extends Block {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PassatemposKt.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PassatemposKt.MOD_ID);
    public static final DeferredBlock<Greenhouse> CONTROLLER = BLOCKS.registerBlock("greenhouse_controller", Greenhouse::new);
    public static final DeferredBlock<Greenhouse> GABLED = BLOCKS.registerBlock("oak_controller", p -> new Greenhouse(p, true));
    public static final DeferredBlock<Block> BEAM = BLOCKS.registerBlock("copper_oak_beam",
        p -> new Block(p.strength(2).sound(SoundType.WOOD)));
    public static final DeferredBlock<RoofPanel> PANEL = BLOCKS.registerBlock("lattice_glass", RoofPanel::new);
    public static final DeferredBlock<SlidingDoor> DOOR = BLOCKS.registerBlock("sliding_door", SlidingDoor::new);
    private final boolean gabled;
    public static final DeferredItem<GreenhouseKit> KIT = ITEMS.registerItem("greenhouse_kit", GreenhouseKit::new);
    public static final DeferredItem<Item> BUNDLE = ITEMS.registerSimpleItem("glass_bundle");
    public static final DeferredItem<Item> CRATE = ITEMS.registerSimpleItem("glass_crate");
    static final EnumProperty<Direction> INWARD = BlockStateProperties.HORIZONTAL_FACING;
    static final BooleanProperty LIT = BlockStateProperties.LIT;
    static final int RADIUS = 6;
    private static final int PERIOD = 20;
    private static final Map<ServerLevel, Map<BlockPos, Long>> ACTIVE = new WeakHashMap<>();

    public static void register(IEventBus bus) {
        ITEMS.registerSimpleBlockItem(CONTROLLER);
        ITEMS.registerSimpleBlockItem(GABLED);
        ITEMS.registerSimpleBlockItem(BEAM);
        ITEMS.registerSimpleBlockItem(PANEL);
        ITEMS.registerSimpleBlockItem(DOOR);
        BLOCKS.register(bus);
        ITEMS.register(bus);
    }

    Greenhouse(Properties properties) { this(properties, false); }

    private Greenhouse(Properties properties, boolean gabled) {
        super(properties.strength(2).sound(SoundType.COPPER).pushReaction(PushReaction.BLOCK)
            .lightLevel(s -> s.getValue(LIT) ? 7 : 0));
        this.gabled = gabled;
        registerDefaultState(defaultBlockState().setValue(LIT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(INWARD, LIT);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(INWARD, ctx.getHorizontalDirection());
    }

    enum Part { GLASS, FRAME, LOWER, UPPER, CONTROL, OAK_CONTROL, BEAM, SLIDER, WINDOW, ROOF }
    record Cell(int x, int y, int z, Part part) {
        BlockPos at(BlockPos origin, Direction inward) {
            return origin.relative(inward, z).relative(inward.getClockWise(), x).above(y);
        }

        BlockState state(Direction inward) {
            return switch (part) {
                case OAK_CONTROL -> GABLED.get().defaultBlockState().setValue(INWARD, inward);
                case BEAM -> BEAM.get().defaultBlockState();
                case SLIDER -> DOOR.get().defaultBlockState().setValue(INWARD, inward)
                    .setValue(SlidingDoor.RIGHT, x == 1).setValue(SlidingDoor.TOP, y == 1);
                case WINDOW -> PANEL.get().defaultBlockState();
                case ROOF -> RoofPanel.roof(x, z, inward);
                case GLASS -> Blocks.GLASS.defaultBlockState();
                case FRAME -> Blocks.OAK_PLANKS.defaultBlockState();
                case CONTROL -> CONTROLLER.get().defaultBlockState().setValue(INWARD, inward);
                case LOWER, UPPER -> Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, inward)
                    .setValue(DoorBlock.HALF, part == Part.LOWER ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER);
            };
        }

        boolean matches(BlockState actual, Direction inward) {
            return switch (part) {
                case SLIDER -> actual.is(DOOR.get()) && actual.setValue(SlidingDoor.SLIDE, 0) == state(inward);
                case OAK_CONTROL -> actual.is(GABLED.get()) && actual.getValue(INWARD) == inward;
                case BEAM, WINDOW, ROOF -> actual == state(inward);
                case LOWER, UPPER -> actual.getBlock() instanceof DoorBlock &&
                    actual.getValue(DoorBlock.HALF) == (part == Part.LOWER ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER);
                case CONTROL -> actual.is(CONTROLLER.get()) && actual.getValue(INWARD) == inward;
                case FRAME -> actual.is(net.minecraft.tags.BlockTags.PLANKS);
                case GLASS -> actual.is(Blocks.GLASS) || actual.getBlock() instanceof StainedGlassBlock;
            };
        }
    }

    static final List<Cell> SHELL = plan();

    private static List<Cell> plan() {
        var cells = new ArrayList<Cell>();
        for (int y = 0; y <= 4; y++) for (int z = 0; z <= 12; z++) for (int x = -6; x <= 6; x++) {
            boolean side = Math.abs(x) == RADIUS, end = z == 0 || z == 12;
            if (y < 4 && !side && !end) continue;
            Part part = Part.GLASS;
            if ((side && end) || (y == 4 && ((side && (z == 1 || z == 11)) || (end && Math.abs(x) == 5))))
                part = Part.FRAME;
            if (end && z == 0 && (x == 0 || x == 2) && y < 4) part = Part.FRAME;
            if (z == 0 && x == 1 && y == 2) part = Part.FRAME;
            if (z == 0 && x == 0 && y == 0) part = Part.CONTROL;
            if (z == 0 && x == 1 && y < 2) part = y == 0 ? Part.LOWER : Part.UPPER;
            cells.add(new Cell(x, y, z, part));
        }
        return List.copyOf(cells);
    }

    // Keep the indicator clear of the track when both leaves slide out.
    static BlockPos controllerAt(BlockPos front, Direction inward) {
        return front.relative(inward.getCounterClockWise(), 2).above();
    }

    static final List<Cell> OAK_SHELL = oakPlan();

    private static List<Cell> oakPlan() {
        var cells = new ArrayList<Cell>();
        for (int z = 0; z <= 12; z++) for (int x = -6; x <= 6; x++) {
            boolean end = z == 0 || z == 12;
            int top = 4 + (6 - Math.abs(x)) / 2;
            if (end || Math.abs(x) == 6) for (int y = 0; y < top; y++) {
                boolean post = Math.abs(x) == 6 && z % 4 == 0 || end && Math.abs(x) == 4;
                Part part = post || y == 0 || y == 3 ? Part.BEAM : Part.WINDOW;
                if (z == 0 && y < 3 && x >= -1 && x <= 2) part = Part.BEAM;
                if (z == 0 && y < 2 && (x == 0 || x == 1)) part = Part.SLIDER;
                if (z == 0 && y == 1 && x == -2) part = Part.OAK_CONTROL;
                cells.add(new Cell(x, y, z, part));
            }
            cells.add(new Cell(x, top, z, Part.ROOF));
        }
        return List.copyOf(cells);
    }

    // Infer the correct panel or leaf geometry even with several missing components.
    static BlockState replacement(BlockPlaceContext ctx, Block block) {
        var level = ctx.getLevel();
        var pos = ctx.getClickedPos();
        for (var cell : OAK_SHELL) {
            if (block == DOOR.get() ? cell.part != Part.SLIDER : cell.part != Part.ROOF && cell.part != Part.WINDOW) continue;
            for (var dir : Direction.Plane.HORIZONTAL) {
                var front = pos.below(cell.y).relative(dir, -cell.z).relative(dir.getClockWise(), -cell.x);
                var controller = controllerAt(front, dir);
                if (!level.hasChunkAt(controller)) continue;
                var state = level.getBlockState(controller);
                if (state.is(GABLED.get()) && state.getValue(INWARD) == dir) return cell.state(dir);
            }
        }
        return block == DOOR.get() ? null : block.defaultBlockState();
    }

    private static BlockPos facade(BlockPos controller, BlockState state) {
        return ((Greenhouse)state.getBlock()).gabled
            ? controller.below().relative(state.getValue(INWARD).getClockWise(), 2) : controller;
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moved) {
        if (!level.isClientSide() && !previous.is(this)) level.scheduleTick(pos, this, 1);
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        inspect(level, pos, state, null);
        level.scheduleTick(pos, this, PERIOD);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
            Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) inspect(server, pos, state, player);
        return InteractionResult.SUCCESS;
    }

    static void inspect(ServerLevel level, BlockPos origin, BlockState state, Player player) {
        var inward = state.getValue(INWARD);
        var front = facade(origin, state);
        var center = front.relative(inward, RADIUS);
        Component problem = null;
        for (var cell : ((Greenhouse)state.getBlock()).gabled ? OAK_SHELL : SHELL) {
            var pos = cell.at(front, inward);
            if (!level.hasChunkAt(pos)) {
                problem = Component.translatable("greenhouse.passatempos.unloaded");
                break;
            }
            if (!cell.matches(level.getBlockState(pos), inward)) {
                problem = Component.translatable("greenhouse.passatempos.missing",
                    cell.state(inward).getBlock().getName(), pos.toShortString()).withColor(0xff7060);
                break;
            }
        }
        var active = ACTIVE.computeIfAbsent(level, ignored -> new HashMap<>());
        if (problem == null) active.put(center, level.getGameTime() + PERIOD);
        else active.remove(center);
        if (state.getValue(LIT) != (problem == null))
            level.setBlock(origin, state.setValue(LIT, problem == null), Block.UPDATE_CLIENTS);
        if (player != null) player.sendOverlayMessage(problem == null
            ? Component.translatable("greenhouse.passatempos.active").withColor(0x74ed82) : problem);
    }

    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        var active = ACTIVE.get(level);
        if (active != null) active.remove(facade(pos, state).relative(state.getValue(INWARD), RADIUS));
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
    }

    static boolean inside(BlockPos center, BlockPos crop) {
        return center.getY() == crop.getY() && Math.abs(center.getX() - crop.getX()) < RADIUS
            && Math.abs(center.getZ() - crop.getZ()) < RADIUS;
    }

    public static int growth(ServerLevel level, BlockPos crop, int attempts, RandomSource random) {
        var active = ACTIVE.get(level);
        if (active == null || active.isEmpty()) return attempts;
        var it = active.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            if (entry.getValue() < level.getGameTime()) it.remove();
            else if (inside(entry.getKey(), crop)) return boosted(attempts, random);
        }
        return attempts;
    }

    static int boosted(int attempts, RandomSource random) {
        return attempts + attempts / 4 + (random.nextInt(4) < attempts % 4 ? 1 : 0);
    }
}
