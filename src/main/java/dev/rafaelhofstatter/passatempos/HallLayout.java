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
    static Project project(BlockState state) { return state.is(STABLE.get()) ? Project.STABLE : Project.BARN; }
    static HallBlock controller(Project project) { return project==Project.STABLE ? STABLE.get() : BARN.get(); }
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
        boolean stable = project==Project.STABLE;
        for (int z=-1;z<=11;z++) for (int x=-6;x<=6;x++) {
            int span = Math.abs(x), top = 9-span;
            boolean end = z==0 || z==10;
            if (span<=5 && z>=0 && z<=10 && (end || span==5)) for (int y=0;y<top;y++) {
                if (stable && z==10 && span<=1 && y<3) continue;
                boolean post = span==5 && (end || z==5) || end && x==0 && y>=4;
                var state = AlpineBeam.of(y==0 ? STONE : y==3 ? LINTEL : post ? POST : WALL,dir);
                if (!post && (y==1 || y==2) && (span==5 && (z%5==2 || z%5==3) || end && span==3))
                    state = Greenhouse.TILE.get().defaultBlockState();
                if (z==0 && y<2 && (x==0 || x==1))
                    state = new Greenhouse.Cell(x,y,z,Greenhouse.Part.SLIDER).state(dir);
                if (z==0 && x==CoopLayout.CONTROL_X && y==0) state = facing(controller(project));
                result.add(new Piece(x,y,z,state));
            }
            result.add(new Piece(x,top,z,RoofPanel.roof(x,z,5,dir)));
        }
        for (int sign : new int[]{-1,1}) {
            result.add(new Piece(sign*5,2,-1,AlpineBeam.of(LAMP,dir)));
            result.add(new Piece(sign*3,0,-1,AlpineBeam.of(stable ? FLOWERS : LOGS,dir)));
            for (int i=1;i<=2;i++) result.add(new Piece(sign*i,3+i,-1,AlpineBeam.of(sign<0 ? LEFT : RIGHT,dir)));
            for (int z : new int[]{1,9})
                result.add(new Piece(sign*4,2,z,AlpineBeam.of(LAMP,sign<0 ? dir.getCounterClockWise() : dir.getClockWise())));
        }
        for (int y=4;y<=8;y++) result.add(new Piece(0,y,-1,AlpineBeam.of(y==4 ? (stable ? HORSESHOE : SHEAF) : STRUT,dir)));
        if (stable) {
            result.add(new Piece(-3,0,2,facing(TROUGH.get())));
            for (int x=-5;x<=5;x++) for (int z=11;z<=18;z++) {
                if (Math.abs(x)!=5 && z!=18) continue;
                var fence = Blocks.OAK_FENCE.defaultBlockState();
                for (var side : Direction.Plane.HORIZONTAL) {
                    int xx=x+side.getStepX(), zz=z+side.getStepZ();
                    if (Math.abs(xx)<=5 && zz>=10 && zz<=18 && (Math.abs(xx)==5 || zz==18)) {
                        var world = switch (side) { case NORTH -> dir.getOpposite(); case WEST -> dir.getCounterClockWise(); case EAST -> dir.getClockWise(); default -> dir; };
                        fence = fence.setValue(switch (world) { case NORTH -> FenceBlock.NORTH; case WEST -> FenceBlock.WEST; case EAST -> FenceBlock.EAST; default -> FenceBlock.SOUTH; },true);
                    }
                }
                if (x==0 && z==18) fence = Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(Greenhouse.INWARD,dir);
                result.add(new Piece(x,0,z,fence));
            }
        } else {
            for (int x : new int[]{-3,-1,1,3}) result.add(new Piece(x,0,8,facing(SILO.get())));
            for (int sign : new int[]{-1,1}) for (int z=2;z<=5;z++)
                result.add(new Piece(sign*4,0,z,facing(CRATE.get()).setValue(Greenhouse.INWARD,
                    sign<0 ? dir.getClockWise() : dir.getCounterClockWise())));
        }
        result.sort(Comparator.comparingInt(Piece::y).thenComparingInt(Piece::z).thenComparingInt(Piece::x));
        return List.copyOf(result);
    }
    static BlockState replacement(Level level,BlockPos pos,Block block) {
        for (var project : List.of(Project.STABLE,Project.BARN)) for (var dir : Direction.Plane.HORIZONTAL)
            for (var part : parts(project,dir)) {
                if (!part.state().is(block)) continue;
                var anchor=pos.below(part.y()).relative(dir,-part.z()).relative(dir.getClockWise(),CoopLayout.CONTROL_X-part.x());
                if (!level.hasChunkAt(anchor)) continue;
                var state=level.getBlockState(anchor);
                if (state.is(controller(project)) && state.getValue(Greenhouse.INWARD)==dir.getOpposite()) return part.state();
            }
        return null;
    }
    static BlockPos missing(Level level,CoopStorage box) {
        var site=Coop.layout(box);
        for (var p : parts(project(box.getBlockState()),site.inward())) {
            var pos=site.at(p.x(),p.y(),p.z());
            if (!level.hasChunkAt(pos)) return pos;
            var actual=level.getBlockState(pos);
            if (!actual.is(p.state().getBlock())) return pos;
            if (actual.is(Greenhouse.DOOR.get())) actual=actual.setValue(SlidingDoor.SLIDE,0);
            if ((actual.is(Greenhouse.BEAM.get()) || actual.is(Greenhouse.DOOR.get()) || actual.is(Greenhouse.TILE.get()))
                    && actual!=p.state()) return pos;
        }
        return null;
    }
}
