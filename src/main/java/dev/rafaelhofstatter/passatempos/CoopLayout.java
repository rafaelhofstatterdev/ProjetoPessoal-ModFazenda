package dev.rafaelhofstatter.passatempos;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static dev.rafaelhofstatter.passatempos.SeedShop.*;

// Coordinates are relative to the entrance, with positive z pointing into the house.
record CoopLayout(BlockPos front, Direction inward) {
    record Piece(int x, int y, int z, BlockState state) {}
    static CoopLayout from(BlockPos controller, BlockState state) {
        var inward = state.getValue(HORIZONTAL_FACING).getOpposite();
        return new CoopLayout(controller.relative(inward.getCounterClockWise()),inward);
    }
    BlockPos at(int x,int y,int z) {
        return front.relative(inward,z).relative(inward.getClockWise(),x).above(y);
    }
    BlockPos control() { return at(1,0,0); }
    BlockPos feeder() { return at(-2,0,2); }
    BlockPos basket() { return at(2,0,1); }
    BlockPos nest(int i) { return i==5 ? at(-2,0,4) : at(i-2,0,5); }
    AABB interior() {
        return new AABB(at(-2,0,1)).minmax(new AABB(at(2,2,5)));
    }
    private static List<Piece> make(Direction dir) {
        var parts = new ArrayList<Piece>();
        for (int x=-3;x<=3;x++) for (int z=0;z<=6;z++) {
            int span = Math.abs(x);
            boolean end = z == 0 || z == 6;
            int roof = 3 + (3 - span) / 2;
            if (span == 3 || end) for (int y=0;y<roof;y++) {
                boolean window = y == 1 && (span == 3 ? z % 3 != 0 : z == 6 || span == 2);
                var state = window ? Greenhouse.TILE.get().defaultBlockState() : Greenhouse.BEAM.get().defaultBlockState();
                if (z == 0 && y < 2 && (x == -1 || x == 0))
                    state = new Greenhouse.Cell(x+1,y,z,Greenhouse.Part.SLIDER).state(dir);
                if (z==0 && x==1 && y==0) state = COOP.get().defaultBlockState().setValue(HORIZONTAL_FACING,dir.getOpposite());
                parts.add(new Piece(x,y,z,state));
            }
            var profile = span == 0 ? (end ? RoofPanel.Profile.RIDGE_END : RoofPanel.Profile.RIDGE)
                : span == 2 ? (end ? RoofPanel.Profile.HIGH_END : RoofPanel.Profile.HIGH)
                : (end ? RoofPanel.Profile.LOW_END : RoofPanel.Profile.LOW);
            parts.add(new Piece(x,roof,z,Greenhouse.TILE.get().defaultBlockState()
                .setValue(RoofPanel.PROFILE,profile).setValue(Greenhouse.INWARD,x<0 ? dir : dir.getOpposite())));
        }
        for (int i=0;i<6;i++) parts.add(new Piece(i==5?-2:i-2,0,i==5?4:5,
            NEST.get().defaultBlockState().setValue(HORIZONTAL_FACING,i==5?dir.getClockWise():dir.getOpposite())));
        parts.add(new Piece(-2,0,2,FEED.get().defaultBlockState().setValue(HORIZONTAL_FACING,dir.getClockWise())));
        parts.add(new Piece(2,0,1,EGGS.get().defaultBlockState().setValue(HORIZONTAL_FACING,dir.getCounterClockWise())));
        return List.copyOf(parts);
    }
    private static final Map<Direction,List<Piece>> CACHE = new java.util.concurrent.ConcurrentHashMap<>();
    static List<Piece> parts(Direction dir) { return CACHE.computeIfAbsent(dir,CoopLayout::make); }
    static Map<Item,Integer> bill() {
        var items = new LinkedHashMap<Item,Integer>();
        for (Block block : List.of(Greenhouse.BEAM.get(), Greenhouse.TILE.get(), Greenhouse.DOOR.get(), COOP.get()))
            items.put(block.asItem(), 0);
        for (var part : parts(Direction.NORTH)) items.merge(part.state.getBlock().asItem(),1,Integer::sum);
        return items;
    }
    BlockPos missing(Level level) {
        for (var p : parts(inward)) {
            var pos = at(p.x,p.y,p.z);
            if (!level.hasChunkAt(pos)) return pos;
            var actual = level.getBlockState(pos);
            if (!actual.is(p.state.getBlock())) return pos;
            if (actual.is(Greenhouse.DOOR.get()) && actual.setValue(SlidingDoor.SLIDE,0) != p.state) return pos;
            if (actual.is(Greenhouse.TILE.get()) && actual != p.state) return pos;
        }
        return null;
    }
}
