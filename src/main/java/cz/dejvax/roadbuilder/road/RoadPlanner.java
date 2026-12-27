package cz.dejvax.roadbuilder.road;

import java.util.*;

/** Pure geometry shared by preview and construction. Coordinates denote surface blocks. */
public final class RoadPlanner {
    public static final int MAX_BLOCKS = 40_000;
    public record Point(int x, int y, int z) {}
    public enum Surface { ASPHALT, WHITE, YELLOW, CURB, SIDEWALK, SHOULDER, DRAIN }
    public record Cell(Point point, Surface surface, boolean alongX) {}
    private record Candidate(Cell cell, double distance) {}

    public static List<Cell> plan(List<Point> points, RoadSettings settings) {
        if (points.size() < 2 || points.size() > 16) throw new IllegalArgumentException("Trasa vyžaduje 2–16 bodů.");
        int y = points.getFirst().y();
        double length = 0;
        for (int i = 1; i < points.size(); i++) {
            Point a = points.get(i - 1), b = points.get(i);
            if (b.y() != y) throw new IllegalArgumentException("ALPHA podporuje rovnou výšku všech bodů.");
            double segment = Math.hypot((double)b.x() - a.x(), (double)b.z() - a.z());
            if (segment < 1) throw new IllegalArgumentException("Sousední body musí být různé.");
            length += segment;
        }
        if (length > 512) throw new IllegalArgumentException("Celková délka trasy smí být nejvýše 512 bloků.");
        Map<Point, Candidate> result = new LinkedHashMap<>();
        double roadHalf = settings.width() / 2.0;
        double radius = roadHalf + (settings.sidewalk() == 0 ? 1 : settings.sidewalk() + 1);
        double previousLength = 0;
        for (int i = 1; i < points.size(); i++) {
            Point a = points.get(i - 1), b = points.get(i);
            double dx = (double)b.x() - a.x(), dz = (double)b.z() - a.z();
            double segment = Math.hypot(dx, dz);
            // Half-block offset preserves the requested width for even widths too.
            double shift = settings.width() % 2 == 0 ? 0.5 : 0;
            double nx = -dz / segment, nz = dx / segment;
            double ax = a.x() + nx * shift, az = a.z() + nz * shift;
            int margin = (int)Math.ceil(radius + 1);
            for (int x = Math.min(a.x(), b.x()) - margin; x <= Math.max(a.x(), b.x()) + margin; x++) {
                for (int z = Math.min(a.z(), b.z()) - margin; z <= Math.max(a.z(), b.z()) + margin; z++) {
                    double t = ((x - ax) * dx + (z - az) * dz) / (segment * segment);
                    // Square ends and overlapping sections give simple, solid polyline joins.
                    if (t < -0.5 / segment || t > 1 + 0.5 / segment) continue;
                    double lateral = (x - ax) * nx + (z - az) * nz;
                    double distance = Math.abs(lateral);
                    if (distance >= radius) continue;
                    double along = previousLength + Math.clamp(t, 0, 1) * segment;
                    Surface surface;
                    if (distance < roadHalf) {
                        surface = Surface.ASPHALT;
                        if (settings.marking() != RoadSettings.Marking.NONE) {
                            for (int lane = 1; lane < settings.lanes(); lane++) {
                                double divider = -roadHalf + settings.width() * (double)lane / settings.lanes();
                                if (lateral - divider >= -0.5 && lateral - divider < 0.5 && (int)along % 6 < 3) {
                                    surface = settings.marking() == RoadSettings.Marking.WHITE ? Surface.WHITE : Surface.YELLOW;
                                }
                            }
                        }
                        if (settings.sidewalk() > 0 && distance >= roadHalf - 1 && (int)along % 16 == 0) surface = Surface.DRAIN;
                    } else if (settings.sidewalk() == 0) surface = Surface.SHOULDER;
                    else if (distance < roadHalf + 1) surface = Surface.CURB;
                    else surface = Surface.SIDEWALK;
                    Point p = new Point(x, y, z);
                    Candidate old = result.get(p);
                    if (old == null || distance < old.distance()) {
                        result.put(p, new Candidate(new Cell(p, surface, Math.abs(dx) >= Math.abs(dz)), distance));
                    }
                    if (result.size() > MAX_BLOCKS) throw new IllegalArgumentException("Trasa přesahuje limit 40 000 bloků.");
                }
            }
            previousLength += segment;
        }
        return result.values().stream().map(Candidate::cell).toList();
    }
    private RoadPlanner() {}
}
