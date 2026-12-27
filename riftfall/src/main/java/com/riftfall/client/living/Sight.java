package com.riftfall.client.living;

import com.riftfall.client.ClientState;
import com.riftfall.core.FloorLayout;
import com.riftfall.core.Room;

import java.util.ArrayList;
import java.util.List;

/**
 * What can be seen from where you are. Rooms only meet at their doors, so that is this room, and as much of the next as shows
 * through the way to it, and of the one after that. Seen from above: how high anything is does not come into it.
 */
final class Sight {
    private static final int CELL = FloorLayout.CELL;
    /** Half the width of a doorway and of a passage, with something to spare for walls that breathe. */
    private static final double GAP = 3.6;
    private static final int DEEP = 3;

    /** One room's ground, and the sides of the gaps it is seen through, as a direction to stay on the right side of. */
    private static final class Part {
        double x, z;
        double[] sides = {};
        int depth, from = -1;
        ClientState.RoomView room;
    }

    private final List<Part> parts = new ArrayList<Part>();
    private double ex, ez;
    private boolean all;
    /** Hides nothing, to check the rest of this against. */
    boolean open;

    void look(ClientState.MapView map, double ex, double ez) {
        this.ex = ex;
        this.ez = ez;
        parts.clear();
        Part first = null;
        if (map != null) {
            ClientState.RoomView r = at(map, (int) Math.floor((ex - map.ox) / CELL), (int) Math.floor((ez - map.oz) / CELL));
            if (r != null) first = part(map, r);
        }
        all = open || first == null;
        if (all) return;
        parts.add(first);
        for (int i = 0; i < parts.size(); i++) {
            Part p = parts.get(i);
            if (p.depth == DEEP) continue;
            for (int d = 0; d < 4; d++) {
                if (d == p.from || (p.room.doors & 1 << d) == 0) continue;
                ClientState.RoomView n = at(map, p.room.x + Room.DX[d], p.room.z + Room.DZ[d]);
                if (n == null) continue;
                double mx = p.x + CELL / 2. * (1 + Room.DX[d]), mz = p.z + CELL / 2. * (1 + Room.DZ[d]);
                // Its own door first, then where its passage meets the other.
                double[] s = through(p.sides, mx - Room.DX[d] * 4.5, mz - Room.DZ[d] * 4.5, d);
                if (s != null) s = through(s, mx, mz, d);
                if (s == null) continue;
                Part q = part(map, n);
                q.depth = p.depth + 1;
                q.from = d + 2 & 3;
                q.sides = s;
                parts.add(q);
            }
        }
    }

    private static ClientState.RoomView at(ClientState.MapView map, int x, int z) {
        for (ClientState.RoomView r : map.rooms) if (r.x == x && r.z == z) return r;
        return null;
    }

    private static Part part(ClientState.MapView map, ClientState.RoomView r) {
        Part p = new Part();
        p.room = r;
        p.x = map.ox + r.x * CELL;
        p.z = map.oz + r.z * CELL;
        return p;
    }

    /** What is left of a view once it has gone through a gap, or null if none of it does. */
    private double[] through(double[] sides, double x, double z, int d) {
        double away = (x - ex) * Room.DX[d] + (z - ez) * Room.DZ[d];
        // In the gap already, or past it.
        if (away < 1.5) return sides;
        double wx = Math.abs(Room.DZ[d]) * GAP, wz = Math.abs(Room.DX[d]) * GAP;
        if (!meets(sides, x - wx, z - wz, x + wx, z + wz)) return null;
        double ax = x - wx - ex, az = z - wz - ez, bx = x + wx - ex, bz = z + wz - ez;
        double turn = ax * bz - az * bx > 0 ? 1 : -1;
        double[] o = java.util.Arrays.copyOf(sides, sides.length + 4);
        o[sides.length] = -az * turn;
        o[sides.length + 1] = ax * turn;
        o[sides.length + 2] = bz * turn;
        o[sides.length + 3] = -bx * turn;
        return o;
    }

    /** Whether any of a box can be on the right side of each. It may say yes to one that only just misses, never no to one that shows. */
    private boolean meets(double[] sides, double x0, double z0, double x1, double z1) {
        for (int i = 0; i < sides.length; i += 2) {
            double a = sides[i], b = sides[i + 1];
            if (a * ((a > 0 ? x1 : x0) - ex) + b * ((b > 0 ? z1 : z0) - ez) < 0) return false;
        }
        return true;
    }

    /** Whether a piece of ground shows, or anything that reaches out of it by so much. */
    boolean sees(double x0, double z0, double x1, double z1, double out) {
        if (all) return true;
        for (int i = 0; i < parts.size(); i++) {
            Part p = parts.get(i);
            // Moulding and doors stand a little over the line.
            double a = Math.max(x0, p.x - 1), b = Math.max(z0, p.z - 1), c = Math.min(x1, p.x + CELL + 1), d = Math.min(z1, p.z + CELL + 1);
            if (a > c || b > d) continue;
            if (meets(p.sides, a - out, b - out, c + out, d + out)) return true;
        }
        return false;
    }
}
