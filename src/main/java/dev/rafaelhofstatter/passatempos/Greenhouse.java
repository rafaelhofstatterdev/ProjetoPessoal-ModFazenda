package dev.rafaelhofstatter.passatempos;

import java.util.*;
import static dev.rafaelhofstatter.passatempos.AlpineBeam.Form.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;

public final class Greenhouse extends Block implements EntityBlock {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PassatemposKt.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PassatemposKt.MOD_ID);
    public static final DeferredBlock<Greenhouse> GABLED = BLOCKS.registerBlock("oak_controller", Greenhouse::new);
    private static final DeferredRegister<BlockEntityType<?>> TYPES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, PassatemposKt.MOD_ID);
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GreenhouseBuild>> BUILD =
        TYPES.register("oak_controller", () -> new BlockEntityType<>(GreenhouseBuild::new, GABLED.get()));
    public static final DeferredBlock<Block> BEAM = BLOCKS.registerBlock("copper_oak_beam",
        AlpineBeam::new);
    public static final DeferredBlock<RoofPanel> PANEL = BLOCKS.registerBlock("lattice_glass", RoofPanel::new);
    public static final DeferredBlock<RoofPanel> TILE = BLOCKS.registerBlock("oak_shingle", p -> new RoofPanel(p, SoundType.WOOD));
    public static final DeferredBlock<SlidingDoor> DOOR = BLOCKS.registerBlock("sliding_door", SlidingDoor::new);
    public static final DeferredItem<Blueprint> PLAN = ITEMS.registerItem("greenhouse_plan", Blueprint::new);
    static final EnumProperty<Direction> INWARD = BlockStateProperties.HORIZONTAL_FACING;
    static final BooleanProperty LIT = BlockStateProperties.LIT;
    static final int RADIUS = 6;
    private static final int PERIOD = 20;
    private static final Map<ServerLevel, Map<BlockPos, Long>> ACTIVE = new WeakHashMap<>();

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        ITEMS.registerSimpleBlockItem(GABLED);
        ITEMS.registerSimpleBlockItem(BEAM);
        ITEMS.registerSimpleBlockItem(PANEL);
        ITEMS.registerSimpleBlockItem(TILE);
        ITEMS.registerSimpleBlockItem(DOOR);
        BLOCKS.register(bus);
        ITEMS.register(bus);
    }

    @Override public GreenhouseBuild newBlockEntity(BlockPos pos, BlockState state) {
        return new GreenhouseBuild(pos, state);
    }

    Greenhouse(Properties properties) {
        super(properties.strength(2).sound(SoundType.COPPER).pushReaction(PushReaction.BLOCK)
            .lightLevel(s -> s.getValue(LIT) ? 7 : 0));
        registerDefaultState(defaultBlockState().setValue(LIT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(INWARD, LIT);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(INWARD, ctx.getHorizontalDirection());
    }

    enum Part { OAK_CONTROL, BEAM, SLIDER, WINDOW, ROOF }
    record Cell(int x, int y, int z, Part part, AlpineBeam.Form form) {
        Cell(int x, int y, int z, Part part) { this(x,y,z,part,null); }
        Cell(int x, int y, int z, AlpineBeam.Form form) { this(x,y,z,Part.BEAM,form); }
        BlockPos at(BlockPos origin, Direction inward) {
            return origin.relative(inward, z).relative(inward.getClockWise(), x).above(y);
        }

        BlockState state(Direction inward) {
            return switch (part) {
                case OAK_CONTROL -> GABLED.get().defaultBlockState().setValue(INWARD, inward);
                case BEAM -> AlpineBeam.of(form, form == AlpineBeam.Form.LOGS ? inward.getCounterClockWise() : inward);
                case SLIDER -> DOOR.get().defaultBlockState().setValue(INWARD, inward)
                    .setValue(SlidingDoor.RIGHT, x == 1).setValue(SlidingDoor.TOP, y == 1);
                case WINDOW -> PANEL.get().defaultBlockState();
                case ROOF -> RoofPanel.roof(x, z, 6, inward);
            };
        }

        boolean matches(BlockState actual, Direction inward) {
            return switch (part) {
                case SLIDER -> actual.is(DOOR.get()) && actual.setValue(SlidingDoor.SLIDE, 0) == state(inward);
                case OAK_CONTROL -> actual.is(GABLED.get()) && actual.getValue(INWARD) == inward;
                case BEAM, WINDOW, ROOF -> actual == state(inward);
            };
        }
    }

    // Keep the indicator clear of the track when both leaves slide out.
    static BlockPos controllerAt(BlockPos front, Direction inward) {
        return front.relative(inward.getCounterClockWise(), 2).above();
    }

    static final List<Cell> OAK_SHELL = oakPlan();

    private static List<Cell> oakPlan() {
        var cells = new ArrayList<Cell>();
        for (int z=-1; z<=13; z++) for (int x=-7; x<=7; x++) {
            int span = Math.abs(x);
            int top = 10 - span;
            boolean end = z == 0 || z == 12;
            if (z>=0 && z<=12 && span<=6 && (end || span==6)) for (int y=0; y<top; y++) {
                Cell cell = new Cell(x,y,z,Part.WINDOW);
                if (y==0) cell = new Cell(x,y,z,STONE);
                else if (y==3) cell = new Cell(x,y,z,LINTEL);
                else if (span==6 && z%4==0 || end && (y<3 && span==4 || y>=4 && x==0))
                    cell = new Cell(x,y,z,POST);
                if (z==0 && y<3 && (x==-1 || x==2)) cell = new Cell(x,y,z,POST);
                if (z==0 && y<2 && (x==0 || x==1)) cell = new Cell(x,y,z,Part.SLIDER);
                if (z==0 && y==1 && x==-2) cell = new Cell(x,y,z,Part.OAK_CONTROL);
                cells.add(cell);
            }
            cells.add(new Cell(x,top,z,Part.ROOF));
        }
        for (int sign : new int[]{-1,1}) {
            for (int i=1;i<=3;i++) cells.add(new Cell(sign*i,3+i,-1,sign<0 ? LEFT : RIGHT));
            for (int x=3;x<=5;x++) cells.add(new Cell(sign*x,0,-1,FLOWERS));
            cells.add(new Cell(sign*6,2,-1,LAMP));
        }
        for (int y=4;y<=9;y++) cells.add(new Cell(0,y,-1,STRUT));
        for (int z=1;z<=3;z++) cells.add(new Cell(7,0,z,LOGS));
        cells.sort(Comparator.comparingInt(Cell::y).thenComparingInt(Cell::z).thenComparingInt(Cell::x));
        return List.copyOf(cells);
    }

    // Infer the correct panel or leaf geometry even with several missing components.
    static BlockState replacement(BlockPlaceContext ctx, Block block) {
        var level = ctx.getLevel();
        var pos = ctx.getClickedPos();
        if (block == TILE.get() || block == DOOR.get() || block == BEAM.get()) {
            for (var dir : Direction.Plane.HORIZONTAL) for (var part : CoopLayout.parts(dir)) {
                if (!part.state().is(block)) continue;
                var anchor = pos.below(part.y()).relative(dir, -part.z()).relative(dir.getClockWise(), CoopLayout.CONTROL_X-part.x());
                if (!level.hasChunkAt(anchor)) continue;
                var state = level.getBlockState(anchor);
                if (state.is(SeedShop.COOP.get()) && state.getValue(INWARD) == dir.getOpposite()) return part.state();
            }
            var hall = HallLayout.replacement(level,pos,block);
            if (hall != null) return hall;
            if (block == TILE.get()) return block.defaultBlockState();
        }
        for (var cell : OAK_SHELL) {
            if (!cell.state(Direction.NORTH).is(block)) continue;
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

    static BlockPos facade(BlockPos controller, BlockState state) {
        return controller.below().relative(state.getValue(INWARD).getClockWise(), 2);
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moved) {
        if (!level.isClientSide() && !previous.is(this)) level.scheduleTick(pos, this, 1);
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof GreenhouseBuild build && build.building() && !build.advance(level)) {
            level.scheduleTick(pos, this, 1);
            return;
        }
        inspect(level, pos, state, null);
        level.scheduleTick(pos, this, PERIOD);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
            Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            if (level.getBlockEntity(pos) instanceof GreenhouseBuild build && build.building())
                player.sendOverlayMessage(build.status());
            else inspect(server, pos, state, player);
        }
        return InteractionResult.SUCCESS;
    }

    static void inspect(ServerLevel level, BlockPos origin, BlockState state, Player player) {
        var inward = state.getValue(INWARD);
        var front = facade(origin, state);
        var center = front.relative(inward, RADIUS);
        Component problem = null;
        for (var cell : OAK_SHELL) {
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
        return sheltered(level, crop) ? boosted(attempts, random) : attempts;
    }

    static boolean sheltered(ServerLevel level, BlockPos crop) {
        var active = ACTIVE.get(level);
        if (active == null || active.isEmpty()) return false;
        var it = active.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            if (entry.getValue() < level.getGameTime()) it.remove();
            else if (inside(entry.getKey(), crop)) return true;
        }
        return false;
    }

    static int boosted(int attempts, RandomSource random) {
        return attempts + attempts / 4 + (random.nextInt(4) < attempts % 4 ? 1 : 0);
    }
}
