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
        var oak = Blocks.OAK_PLANKS.defaultBlockState();
        for (int x=-3;x<=3;x++) for (int z=0;z<=6;z++) {
            int roof = 6-Math.abs(x);
            if (Math.abs(x)==3 || z==0 || z==6) for (int y=0;y<roof;y++) {
                if (z==0 && x==0 && y<2) continue;
                var state = y==1 && (Math.abs(x)==3 && z>=2 && z<=4 || (z==0 || z==6) && Math.abs(x)==2)
                    ? Blocks.GLASS.defaultBlockState() : oak;
                if (z==0 && x==1 && y==0) state = COOP.get().defaultBlockState().setValue(HORIZONTAL_FACING,dir.getOpposite());
                parts.add(new Piece(x,y,z,state));
            }
            parts.add(new Piece(x,roof,z,x==0 ? oak : Blocks.OAK_STAIRS.defaultBlockState()
                .setValue(HORIZONTAL_FACING,x<0 ? dir.getClockWise() : dir.getCounterClockWise())));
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
        for (var part : parts(Direction.NORTH)) items.merge(part.state.getBlock().asItem(),1,Integer::sum);
        return items;
    }
    BlockPos missing(Level level) {
        for (var p : parts(inward)) {
            var pos = at(p.x,p.y,p.z);
            if (!level.hasChunkAt(pos)) return pos;
            var actual = level.getBlockState(pos);
            if (!actual.is(p.state.getBlock()) || actual.is(Blocks.OAK_STAIRS) &&
                actual.getValue(HORIZONTAL_FACING)!=p.state.getValue(HORIZONTAL_FACING)) return pos;
        }
        return null;
    }
}
