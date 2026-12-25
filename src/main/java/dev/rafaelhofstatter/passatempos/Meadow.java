package dev.rafaelhofstatter.passatempos;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Short-lived client geometry anchored to world coordinates, independent of player motion. */
final class Meadow {
    static boolean daylight(long ticks) {
        long time = Math.floorMod(ticks, 24000L);
        return time < 12000 || time >= 23000;
    }

    static void draw(ClientLevel level, BlockPos player, int season, boolean strong) {
        boolean day = daylight(level.getOverworldClockTime());
        double time = level.getGameTime() * 0.05;
        int radius = strong ? 10 : 8;
        for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
            if (dx*dx + dz*dz > radius*radius) continue;
            int x = player.getX()+dx, z = player.getZ()+dz;
            int hash = (int)net.minecraft.util.Mth.getSeed(x, 0, z) & Integer.MAX_VALUE;
            boolean insect = season < 2 && (day || season == 1) && !level.isRaining()
                && hash % (strong ? 4 : 7) == 0;
            if (!insect && (season == 1 || hash % (strong ? 2 : 3) != 0)) continue;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (Math.abs(y-player.getY()) > 4) continue;
            var pos = new BlockPos(x,y,z);
            if (!level.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK) ||
                !SeasonalVisuals.temperate(level,pos)) continue;
            var state = level.getBlockState(pos);
            if (!state.isAir() && !state.is(Blocks.SHORT_GRASS) && !state.is(BlockTags.FLOWERS)) continue;
            if (!level.canSeeSky(pos) && !level.getBlockState(level.getHeightmapPos(
                Heightmap.Types.WORLD_SURFACE, pos).below()).is(BlockTags.LEAVES)) continue;
            var center = Vec3.atBottomCenterOf(pos);
            if (season != 1) scatter(center, season, hash);
            if (insect && level.isEmptyBlock(pos.above())) {
                double phase = time + hash % 101;
                var at = center.add(.33*Math.sin(phase), 1.13+.25*Math.sin(phase*2), .32*Math.cos(phase*1.3));
                if (!day) {
                    double size = .052+.023*Math.sin(phase*3);
                    piece(at,size,size,size,0xfffffc89);
                    piece(at,size*3,size*3,size*3,0x26d6ff68);
                } else fly(at,phase,(hash & 1)==0, (hash & 2)==0);
            }
        }
    }

    private static void scatter(Vec3 center, int season, int hash) {
        int color = switch (season) {
            case 0 -> 0xfff5b6ce;
            case 2 -> (hash & 1)==0 ? 0xffb76930 : 0xffdf9e42;
            default -> 0xbbe7f4fa;
        };
        double w = season == 3 ? .29 : season == 2 ? .14 : .09;
        for (int i=0; i<3; i++) {
            double x = ((hash >> (i*8)) & 15)/22.0-.34;
            double z = ((hash >> (i*8+4)) & 15)/22.0-.34;
            var p = center.add(x,.013+i*.002,z);
            piece(p,w,.006,w*.58,color);
            piece(p.add(w*.14,.002,w*.32),w*.52,.006,w*.55,color);
        }
    }

    private static void fly(Vec3 at, double phase, boolean bee, boolean blue) {
        piece(at,bee?.12:.045,.07,.21,0xff39281e);
        if (bee) for (double z : new double[]{-.06,.035})
            piece(at.add(0,0,z),.128,.08,.052,0xffffb52b);
        double angle = .68+.62*Math.sin(phase*(bee?18:10));
        for (int side : new int[]{-1,1}) {
            var span = new Vec3(side*Math.cos(angle),Math.sin(angle),0).scale(bee?.13:.21);
            var root = at.add(0,.03,-.11);
            var end = root.add(span);
            int color = bee ? 0xc5eafcff : blue ? 0xff72bde4 : 0xfff89437;
            wing(root,end,.13,color);
            if (!bee) {
                wing(root.add(0,0,.13),root.add(span.scale(.7)).add(0,0,.13),.09,color);
                wing(end,end.add(span.scale(.18)),.13,0xff39281e);
            }
        }
    }

    private static void wing(Vec3 a, Vec3 b, double depth, int color) {
        var c = b.add(0,0,depth);
        var d = a.add(0,0,depth);
        Gizmos.rect(a,b,c,d,GizmoStyle.fill(color));
        Gizmos.rect(d,c,b,a,GizmoStyle.fill(color));
    }

    private static void piece(Vec3 p, double x, double y, double z, int color) {
        Gizmos.cuboid(AABB.ofSize(p,x,y,z),GizmoStyle.fill(color));
    }
}
