package dev.rafaelhofstatter.passatempos;

import java.util.*;
import static dev.rafaelhofstatter.passatempos.AlpineBeam.Form.*;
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
    static final int CONTROL_Y = 2;
    record Piece(int x, int y, int z, BlockState state) {}
    static CoopLayout from(BlockPos controller, BlockState state) {
        var inward = state.getValue(HORIZONTAL_FACING).getOpposite();
        return new CoopLayout(controller.below(HallLayout.project(state).controlY()),inward);
    }
    BlockPos at(int x,int y,int z) {
        return front.relative(inward,z).relative(inward.getClockWise(),x).above(y);
    }
    BlockPos control() { return at(0,CONTROL_Y,0); }
    BlockPos feeder() { return at(-2,0,1); }
    BlockPos basket() { return at(2,0,1); }
    BlockPos nest(int i) { return at(i<3 ? -2 : 2,0,i%3+2); }
    AABB interior() {
        return new AABB(at(-2,0,1)).minmax(new AABB(at(2,2,5)));
    }
    private static List<Piece> make(Direction dir) {
        var parts = new ArrayList<Piece>();
        for (int x=-4;x<=4;x++) for (int z=-1;z<=7;z++) {
            int span = Math.abs(x);
            boolean end = z==0 || z==6;
            int roof = 7-span;
            if (span<=3 && z>=0 && z<=6 && (span==3 || end)) for (int y=0;y<roof;y++) {
                var form = y==0 ? STONE : y==3 ? LINTEL :
                    span==3 && z%3==0 || end && x==0 ? POST : WALL;
                var state = AlpineBeam.of(form,dir);
                if ((y==1 || y==2) && (span==3 ? z%3!=0 : z==6 && x!=0 || z==0 && span==1))
                    state = Greenhouse.TILE.get().defaultBlockState();
                if (x==0 && (z==0 && y<2 || z==6 && y==0))
                    state = Greenhouse.DOOR.get().defaultBlockState().setValue(Greenhouse.INWARD,z==0 ? dir : dir.getOpposite())
                        .setValue(SlidingDoor.COOP_ENTRY,true).setValue(SlidingDoor.RIGHT,z==6).setValue(SlidingDoor.TOP,y==1);
                if (z==0 && x==0 && y==CONTROL_Y) state = COOP.get().defaultBlockState().setValue(HORIZONTAL_FACING,dir.getOpposite());
                parts.add(new Piece(x,y,z,state));
            }
            parts.add(new Piece(x,roof,z,RoofPanel.roof(x,z,3,dir)));
        }
        for (int sign : new int[]{-1,1}) {
            parts.add(new Piece(sign*3,2,-1,AlpineBeam.of(LAMP,dir)));
            parts.add(new Piece(sign,4,-1,AlpineBeam.of(sign<0 ? LEFT : RIGHT,dir)));
        }
        for (int y=4;y<=6;y++) parts.add(new Piece(0,y,-1,AlpineBeam.of(STRUT,dir)));
        parts.add(new Piece(0,0,7,AlpineBeam.of(RAMP,dir.getOpposite())));
        for (int sign : new int[]{-1,1}) {
            parts.add(new Piece(sign,0,-1,AlpineBeam.of(FLOWERS,dir)));
            for (int z=0;z<=6;z++) {
                for (int x=4;x<=6;x++) {
                    parts.add(new Piece(sign*x,0,z,AlpineBeam.of(DECK,dir)));
                    if (x>4) parts.add(new Piece(sign*x,3,z,AlpineBeam.of(CANOPY,dir)));
                }
                parts.add(new Piece(sign*6,1,z,AlpineBeam.of(RAIL,dir.getCounterClockWise())));
                if (z%3==0) parts.add(new Piece(sign*6,2,z,AlpineBeam.of(STRUT,dir)));
                if (z==0 || z==6) parts.add(new Piece(sign*5,1,z,AlpineBeam.of(RAIL,dir)));
            }
        }
        HallLayout.yard(parts,dir,3,6,12);
        for (int i=0;i<6;i++) parts.add(new Piece(i<3?-2:2,0,i%3+2,
            NEST.get().defaultBlockState().setValue(HORIZONTAL_FACING,i<3?dir.getClockWise():dir.getCounterClockWise())));
        parts.add(new Piece(-2,0,1,FEED.get().defaultBlockState().setValue(HORIZONTAL_FACING,dir.getClockWise())));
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
            if (HallLayout.optional(p)) continue;
            var pos = at(p.x,p.y,p.z);
            if (!level.hasChunkAt(pos)) return pos;
            var actual = level.getBlockState(pos);
            if (!actual.is(p.state.getBlock())) return pos;
            if (actual.is(Greenhouse.DOOR.get()) && actual.setValue(SlidingDoor.SLIDE,0) != p.state) return pos;
            if ((actual.is(NEST.get()) || actual.is(Greenhouse.TILE.get()) || actual.is(Greenhouse.BEAM.get())) && actual != p.state) return pos;
        }
        return null;
    }
}
