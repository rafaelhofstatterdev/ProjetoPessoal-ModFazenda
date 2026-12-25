package dev.rafaelhofstatter.passatempos;

import java.util.ArrayList;
import net.minecraft.client.Minecraft;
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
        var flowers = new ArrayList<Vec3>();
        var meadow = new ArrayList<Vec3>();
        boolean active = season < 2 && !level.isRaining();
        int radius = strong ? 10 : 8;
        for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
            if (dx*dx + dz*dz > radius*radius) continue;
            int x = player.getX()+dx, z = player.getZ()+dz;
            int hash = (int)net.minecraft.util.Mth.getSeed(x, 0, z) & Integer.MAX_VALUE;
            if (!active && (season == 1 || hash % (strong ? 2 : 3) != 0)) continue;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (Math.abs(y-player.getY()) > 4) continue;
            var pos = new BlockPos(x,y,z);
            boolean water = level.getBlockState(pos.below()).is(Blocks.WATER);
            if ((!water && !level.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK))
                || !SeasonalVisuals.temperate(level,pos)) continue;
            var state = level.getBlockState(pos);
            if (!state.isAir() && !state.is(Blocks.SHORT_GRASS) && !state.is(BlockTags.FLOWERS)) continue;
            if (!level.canSeeSky(pos) && !level.getBlockState(level.getHeightmapPos(
                Heightmap.Types.WORLD_SURFACE, pos).below()).is(BlockTags.LEAVES)) continue;
            var center = Vec3.atBottomCenterOf(pos);
            if (!water && season != 1 && hash % (strong ? 2 : 3) == 0) scatter(center, season, hash);
            if (!active || !level.isEmptyBlock(pos.above())) continue;
            if (!day && season == 1 && (water || !state.isAir()) && hash % (strong ? 3 : 6) == 0)
                swarm(center, time, hash);
            if (!day || water) continue;
            if (state.is(BlockTags.SMALL_FLOWERS)) {
                var bounds = state.getShape(level,pos);
                if (!bounds.isEmpty()) {
                    var box = bounds.bounds();
                    flowers.add(box.getCenter().add(x,y,z).add(0,box.getYsize()/2+.055,0));
                }
            } else if (hash % 5 == 0) meadow.add(center.add(0,1.1,0));
        }
        if (active && day) visit(level,flowers,meadow,time,season,strong);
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

    private static final int[][] COLORS = {
        {0xff78cfff,0xffef93bf,0xffac87f2,0xff79ffcf},
        {0xffff973e,0xffffd54e,0xffef6555,0xff86eaff}
    };

    static int variety(int seed) {
        return seed % 20 == 0 ? 3 : seed % 3;
    }

    static Vec3 flee(Vec3 at, Vec3 player) {
        Vec3 away = at.subtract(player);
        double distance = away.length();
        if (distance >= 1.85) return at;
        double force = 1.85-distance;
        return at.add(new Vec3(away.x,0,away.z).normalize().scale(force*.72)).add(0,force*.85,0);
    }

    private static void visit(ClientLevel level, ArrayList<Vec3> flowers, ArrayList<Vec3> grass,
                              double time, int season, boolean strong) {
        var sites = flowers.isEmpty() ? grass : flowers;
        var player = Minecraft.getInstance().player.position().add(0,.85,0);
        // Prioritize nearby patches instead of filling the entire budget on one side.
        sites.sort(java.util.Comparator.comparingDouble(player::distanceToSqr));
        int count = 0;
        for (var start : sites) {
            int seed = (int)net.minecraft.util.Mth.getSeed(BlockPos.containing(start)) & Integer.MAX_VALUE;
            Vec3 end = start;
            double best = 25;
            for (var candidate : sites) {
                double d = start.distanceToSqr(candidate);
                if (d > 0 && (d < best || (d == best && candidate.hashCode() < end.hashCode()))) {
                    best = d;
                    end = candidate;
                }
            }
            double phase = time + seed % 137;
            double cycle = phase % 10;
            double t = Math.max(0, Math.min(1, ((cycle < 5 ? cycle : 10-cycle)-1.5)/2));
            double lift = Math.sin(Math.PI*t);
            if (flowers.isEmpty()) lift = 1;
            Vec3 at = start.lerp(end,t).add(.42*lift*Math.cos(phase),lift*(.64+.16*Math.sin(phase*3)),.38*lift*Math.sin(phase));
            Vec3 escaped = flee(at, player);
            var cell = BlockPos.containing(escaped);
            if (escaped.distanceToSqr(player) < .25 || !level.getBlockState(cell)
                .getCollisionShape(level,cell).isEmpty()) continue;
            fly(escaped,phase,seed / 37 % 5 < 2,COLORS[season][variety(seed/7)],season,
                lift < .01 && escaped == at);
            if (++count >= (strong ? 14 : 8)) break;
        }
    }

    private static void swarm(Vec3 center, double time, int seed) {
        for (int i=0; i<3; i++) {
            double phase = time*(.7 + (seed%7+i)*.06) + seed%89 + i*2.1;
            var p = center.add(.65*Math.sin(phase),.84+.38*Math.sin(phase*1.4),.62*Math.cos(phase));
            double glow = .5+.32*Math.sin(phase*3)+.18*Math.sin(phase*5.7);
            piece(p,.038,.034,.075,0xff463c25);
            var light = p.add(0,0,.045);
            double size = .025+.032*glow;
            piece(light,size,size,size,0xfffffc97);
            piece(light,size*3,size*3,size*3,((int)(32*glow)<<24)|0xdaff70);
        }
    }

    private static void fly(Vec3 at, double phase, boolean bee, int color, int season, boolean resting) {
        int dark = 0xff39281e;
        piece(at,bee?.13:.045,bee?.105:.055,.22,dark);
        piece(at.add(0,.012,-.115),bee?.12:.067,bee?.10:.064,.065,dark);
        if (bee) for (double z : new double[]{-.06,.035})
            piece(at.add(0,0,z),.135,.11,.052,0xffffb52b);
        double angle = resting ? .36+.16*Math.sin(phase*2) : .76+.57*Math.sin(phase*(bee?18:10));
        for (int side : new int[]{-1,1}) {
            piece(at.add(side*.029,.045,-.147),.014,.05,.018,bee?0xffe9fbff:dark);
            var span = new Vec3(side*Math.cos(angle),Math.sin(angle),0).scale(bee?.14:.22);
            var root = at.add(0,.035,-.105);
            if (bee) {
                wing(root,root.add(span),.09,0xc5eafcff);
                var back = root.add(0,0,.09);
                wing(back,back.add(span.scale(.65)),.062,0xafd0faff);
                continue;
            }
            String[] pattern = season == 0 ? SPRING : SUMMER;
            for (int row=0; row<pattern.length; row++) {
                var origin = root.add(0,0,row*.041);
                for (int col=0; col<pattern[row].length(); col++) {
                    int tint = switch (pattern[row].charAt(col)) {
                        case '#' -> dark;
                        case '*' -> 0xfffff5ca;
                        default -> color;
                    };
                    wing(origin.add(span.scale(col*.2)),origin.add(span.scale((col+1)*.2)),.041,tint);
                }
            }
        }
    }

    private static final String[] SPRING = {"####","oo*o#","oooo#","o#o#","o*o#","###"};
    private static final String[] SUMMER = {"#####","oo#*#","ooo##","o#o#","oo*#","o##"};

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
