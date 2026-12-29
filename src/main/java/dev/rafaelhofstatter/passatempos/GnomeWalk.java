package dev.rafaelhofstatter.passatempos;

import java.util.*;
import java.util.function.Predicate;

/** Where each gnome and the cart are at a given time of day. A pure function, so every player sees the same scene. */
final class GnomeWalk {
    record Spot(double x, double z) {
        boolean hill() { return GnomeMine.height(x, z) > 0; }
    }
    /** Position in hill coordinates; heading zero looks out of the hill and grows counterclockwise. */
    record Pose(double x, double y, double z, double heading, float sway, boolean gear) {}

    static final List<Spot> SPOTS = List.of(new Spot(-1.4, -1), new Spot(1.4, -1), new Spot(-2.2, -1.9), new Spot(2.2, -1.9),
        new Spot(-1.1, -2.6), new Spot(1.1, -2.6), new Spot(-2, 1), new Spot(2, 1), new Spot(-2, 3), new Spot(2, 3),
        new Spot(-1, 1), new Spot(1, 1), new Spot(-1, 3), new Spot(1, 3));
    private static final Spot DOOR = new Spot(0, .3), PORCH = new Spot(0, -.7);
    static final int LEG = 420, WAKE = 260, HOME = WAKE + 28 * LEG, STAGGER = 90;
    private static final double SPEED = .05;

    /** Depth of the cart along the tracks. Zero or more is inside the hill. */
    static double cart(double time) {
        double out = Math.clamp((time - 60) / 140, 0, 1), in = Math.clamp((time - 12480) / 140, 0, 1);
        double gone = 1 - out + in;
        return GnomeMine.CART_Z * (1 - gone * gone * (3 - 2 * gone));
    }

    private static Spot spot(int gnome, int leg, Predicate<Spot> free) {
        var open = SPOTS.stream().filter(free).toList();
        if (open.isEmpty()) return PORCH;
        // Each gnome has its own share of the spots, since one may arrive before another leaves.
        int share = open.size() < GnomeMine.MAX_GNOMES ? 1 : GnomeMine.MAX_GNOMES;
        int first = gnome % share, count = (open.size() - first + share - 1) / share;
        return open.get(first + share * Math.floorMod((leg * 2654435 ^ leg >>> 3) + 7 + gnome, count));
    }

    /** Hill spots are reached around the front, never through the plaque or the house. */
    private static List<Spot> path(Spot from, Spot to) {
        var path = new ArrayList<Spot>(List.of(from));
        if (from == DOOR) path.add(PORCH);
        else if (from.hill()) path.add(new Spot(Math.signum(from.x) * 1.5, -.9));
        if (to == DOOR) path.add(PORCH);
        else if (to.hill()) path.add(new Spot(Math.signum(to.x) * 1.5, -.9));
        path.add(to);
        return path;
    }
    private static double length(List<Spot> path) {
        double sum = 0;
        for (int i = 1; i < path.size(); i++) sum += Math.hypot(path.get(i).x - path.get(i-1).x, path.get(i).z - path.get(i-1).z);
        return sum;
    }

    /** Null while the gnome is inside the hill. */
    static Pose pose(int gnome, double time, Predicate<Spot> free) {
        double wake = WAKE + gnome * STAGGER, home = HOME + gnome * STAGGER;
        if (time < wake) return null;
        List<Spot> path;
        double walked;
        int leg = (int) ((Math.min(time, home - 1) - wake) / LEG);
        if (time >= home) {
            path = path(spot(gnome, leg, free), DOOR);
            walked = (time - home) * SPEED;
            if (walked >= length(path)) return null;
        } else {
            path = path(leg == 0 ? DOOR : spot(gnome, leg - 1, free), spot(gnome, leg, free));
            walked = (time - wake - leg * LEG) * SPEED;
        }
        boolean gear = time >= home || leg == 0 && walked < length(path);
        double left = walked;
        for (int i = 1; i < path.size(); i++) {
            Spot a = path.get(i-1), b = path.get(i);
            double span = Math.hypot(b.x - a.x, b.z - a.z);
            if (left < span) {
                double t = left / span, x = a.x + (b.x - a.x) * t, z = a.z + (b.z - a.z) * t;
                double step = Math.abs(Math.sin(time * .45));
                return new Pose(x, ground(x, z, (b.x - a.x) / span, (b.z - a.z) / span) + step * .05, z,
                    Math.atan2(b.x - a.x, -(b.z - a.z)) , (float) (7 * Math.sin(time * .45)), gear);
            }
            left -= span;
        }
        // Resting: look around, with a little hop now and then.
        var end = path.getLast();
        double phase = time * .02 + gnome * 2.1;
        double hop = Math.floorMod((long) time + gnome * 37L, 160L) < 12 ? Math.abs(Math.sin((time + gnome * 37) % 160 * Math.PI / 6)) * .1 : 0;
        return new Pose(end.x, GnomeMine.height(end.x, end.z) + hop, end.z, .7 * Math.sin(phase) + .25 * end.x, 0, false);
    }
    // Averages the terraces just ahead and behind, which turns each step into a short climb.
    private static double ground(double x, double z, double dx, double dz) {
        double sum = 0;
        for (int i = -3; i <= 3; i++) sum += GnomeMine.height(x + dx * i * .07, z + dz * i * .07);
        // The tunnel floor is level with the garden.
        return Math.abs(x) < .3 && z < 1 ? 0 : sum / 7;
    }
}
