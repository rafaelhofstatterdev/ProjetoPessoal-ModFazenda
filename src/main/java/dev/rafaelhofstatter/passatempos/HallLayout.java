package dev.rafaelhofstatter.passatempos;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import static dev.rafaelhofstatter.passatempos.SeedShop.*;
import static dev.rafaelhofstatter.passatempos.AlpineBeam.Form.*;
import dev.rafaelhofstatter.passatempos.Blueprint.Project;
import dev.rafaelhofstatter.passatempos.CoopLayout.Piece;

record HallLayout(Project project, Direction dir) {
    private static final Map<HallLayout,List<Piece>> CACHE = new java.util.concurrent.ConcurrentHashMap<>();
    static Project project(BlockState state) {
        return state.is(STABLE.get()) ? Project.STABLE : state.is(GnomeMine.MINE.get()) ? Project.MINE : state.is(COOP.get()) ? Project.COOP : Project.BARN;
    }
    static Block controller(Project project) {
        return project==Project.STABLE ? STABLE.get() : project==Project.MINE ? GnomeMine.MINE.get() : BARN.get();
    }
    static List<Piece> parts(Project project,Direction dir) {
        return CACHE.computeIfAbsent(new HallLayout(project,dir),HallLayout::make);
    }
    static List<Piece> order(Project project,Direction dir) {
        return parts(project,dir).stream().filter(p -> !p.state().is(controller(project))).toList();
    }
    private BlockState facing(Block block) {
        return block.defaultBlockState().setValue(Greenhouse.INWARD,dir.getOpposite());
    }
    private List<Piece> make() {
        var result = new ArrayList<Piece>();
        if (project==Project.MINE) return sorted(GnomeMine.layout(dir));
        boolean stable = project==Project.STABLE;
        int radius=stable ? 5 : 7;
        for (int z=-1;z<=2*radius+1;z++) for (int x=-radius-1;x<=radius+1;x++) {
            int span = Math.abs(x), top = 4+radius-span;
            boolean end = z==0 || z==2*radius;
            if (span<=radius && z>=0 && z<=2*radius && (end || span==radius)) for (int y=0;y<top;y++) {
                if (stable && z==10 && span<=1 && y<3) continue;
                boolean post = span==radius && (end || z==5) || end && x==0 && y>=4;
                var state = AlpineBeam.of(y==0 ? STONE : y==3 ? LINTEL : post ? POST : WALL,dir);
                if (!post && (y==1 || y==2) && (span==radius && (z%5==2 || z%5==3) || end && span==3))
                    state = Greenhouse.TILE.get().defaultBlockState();
                if (z==0 && y<2 && span<=1)
                    state = new Greenhouse.Cell(x,y,z,Greenhouse.Part.SLIDER).state(dir);
                if (z==0 && x==0 && y==CoopLayout.CONTROL_Y) state = facing(controller(project));
                result.add(new Piece(x,y,z,state));
            }
            result.add(new Piece(x,top,z,RoofPanel.roof(x,z,radius,dir)));
        }
        for (int sign : new int[]{-1,1}) {
            result.add(new Piece(sign*radius,2,-1,AlpineBeam.of(LAMP,dir)));
            result.add(new Piece(sign*3,0,-1,AlpineBeam.of(stable ? FLOWERS : LOGS,dir)));
            for (int i=1;i<=radius/2;i++) result.add(new Piece(sign*i,3+i,-1,AlpineBeam.of(sign<0 ? LEFT : RIGHT,dir)));
            for (int z : new int[]{1,2*radius-1})
                result.add(new Piece(sign*(radius-1),2,z,AlpineBeam.of(LAMP,sign<0 ? dir.getCounterClockWise() : dir.getClockWise())));
        }
        for (int y=4;y<=radius+3;y++) result.add(new Piece(0,y,-1,AlpineBeam.of(y==4 ? (stable ? HORSESHOE : SHEAF) : STRUT,dir)));
        if (stable) {
            result.add(new Piece(-3,0,1,facing(TROUGH.get())));
            for (int i=0;i<8;i++) {
                int sign=i<4 ? -1 : 1;
                Direction aisle=sign<0 ? dir.getClockWise() : dir.getCounterClockWise();
                result.add(new Piece(sign*3,0,bedZ(i),BED.get().defaultBlockState().setValue(Greenhouse.INWARD,aisle)));
                result.add(new Piece(sign*4,0,bedZ(i),AlpineBeam.of(STRAW,aisle.getOpposite())));
            }
            yard(result,dir,5,10,18);
        } else {
            for (int sign : new int[]{-1,1}) {
                for (int z : new int[]{4,10}) silo(result,sign,z);
                for (int z : new int[]{2,6,8,12})
                    result.add(new Piece(sign*6,0,z,facing(CRATE.get()).setValue(Greenhouse.INWARD,
                        sign<0 ? dir.getClockWise() : dir.getCounterClockWise())));
            }
        }
        return sorted(result);
    }
    private static List<Piece> sorted(List<Piece> parts) {
        parts.sort(Comparator.comparingInt(Piece::y).thenComparingInt(Piece::z).thenComparingInt(Piece::x));
        return List.copyOf(parts);
    }
    static int bedZ(int slot) { return 2+2*(slot%4); }
    static BlockPos bed(CoopLayout site,int slot) { return site.at(slot<4 ? -3 : 3,0,bedZ(slot)); }

    // The port is part of the lower ring. Its recess leaves room for a hopper.
    private void silo(List<Piece> result,int sign,int center) {
        Direction aisle=sign<0 ? dir.getClockWise() : dir.getCounterClockWise();
        for (int y=0;y<7;y++) for (int dx=-1;dx<=1;dx++) for (int dz=-1;dz<=1;dz++) {
            boolean port=dx==-sign && dz==0;
            if (port && y==1) continue;
            Direction face=dx<0 ? dir.getClockWise() : dx>0 ? dir.getCounterClockWise()
                : dz<0 ? dir : dir.getOpposite();
            boolean corner=dx!=0 && dz!=0;
            if (corner) face=dz<0 ? dir : dir.getOpposite();
            var form=corner ? (dx*dz>0 ? ROUND_LEFT : ROUND_RIGHT) : SILO_WALL;
            if (y==6) form=corner ? (dx*dz>0 ? CAP_LEFT : CAP_RIGHT) : SILO_CAP;
            if (dx==0 && dz==0) form=SILO_CAP;
            var state=port && y==0 ? SILO.get().defaultBlockState().setValue(Greenhouse.INWARD,aisle) : AlpineBeam.of(form,face);
            result.add(new Piece(sign*3+dx,y,center+dz,state));
        }
    }
    static boolean optional(Piece p) { return p.state().is(Blocks.OAK_FENCE) || p.state().is(Blocks.OAK_FENCE_GATE); }
    static void yard(List<Piece> result,Direction dir,int radius,int start,int end) {
        for (int x=-radius;x<=radius;x++) for (int z=start+1;z<=end;z++) {
            if (Math.abs(x)!=radius && z!=end) continue;
            var fence=Blocks.OAK_FENCE.defaultBlockState();
            for (var side : Direction.Plane.HORIZONTAL) {
                int xx=x+side.getStepX(), zz=z+side.getStepZ();
                if (Math.abs(xx)>radius || zz<start || zz>end || Math.abs(xx)!=radius && zz!=end) continue;
                var world=switch(side) {
                    case NORTH -> dir.getOpposite();
                    case WEST -> dir.getCounterClockWise();
                    case EAST -> dir.getClockWise();
                    default -> dir;
                };
                fence=fence.setValue(switch(world) {
                    case NORTH -> FenceBlock.NORTH;
                    case WEST -> FenceBlock.WEST;
                    case EAST -> FenceBlock.EAST;
                    default -> FenceBlock.SOUTH;
                },true);
            }
            if (x==0 && z==end) fence=Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(Greenhouse.INWARD,dir);
            result.add(new Piece(x,0,z,fence));
        }
    }
    static BlockState replacement(Level level,BlockPos pos,Block block) {
        for (var project : List.of(Project.STABLE,Project.BARN,Project.MINE)) for (var dir : Direction.Plane.HORIZONTAL)
            for (var part : parts(project,dir)) {
                if (!part.state().is(block)) continue;
                var anchor=pos.above(project.controlY()-part.y()).relative(dir,-part.z()).relative(dir.getClockWise(),-part.x());
                if (!level.hasChunkAt(anchor)) continue;
                var state=level.getBlockState(anchor);
                if (state.is(controller(project)) && state.getValue(Greenhouse.INWARD)==dir.getOpposite()) return part.state();
            }
        return null;
    }
    static BlockPos missing(Level level,CoopStorage box) {
        var site=Coop.layout(box);
        for (var p : parts(project(box.getBlockState()),site.inward())) {
            if (optional(p)) continue;
            var pos=site.at(p.x(),p.y(),p.z());
            if (!level.hasChunkAt(pos)) return pos;
            var actual=level.getBlockState(pos);
            if (!actual.is(p.state().getBlock())) return pos;
            if (actual.is(Greenhouse.DOOR.get())) actual=actual.setValue(SlidingDoor.SLIDE,0);
            if ((actual.is(BED.get()) || actual.is(SILO.get()) || actual.is(Greenhouse.BEAM.get()) || actual.is(Greenhouse.DOOR.get()) || actual.is(Greenhouse.TILE.get()))
                    && actual!=p.state()) return pos;
        }
        return null;
    }
}
