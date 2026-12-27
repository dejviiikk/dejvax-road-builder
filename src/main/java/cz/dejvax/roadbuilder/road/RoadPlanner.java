package cz.dejvax.roadbuilder.road;

import java.util.*;

/** Pure geometry shared by preview and construction. Coordinates denote surface blocks. */
public final class RoadPlanner {
    public static final int MAX_BLOCKS = 40_000;
    public record Point(int x, int y, int z) {}
    public enum Surface { ASPHALT, WHITE, YELLOW, CURB, SIDEWALK, SHOULDER, DRAIN, CROSSWALK, STOP, ARROW, ISLAND, MEDIAN }
    public record Cell(Point point, Surface surface, int heading, RoadSettings.Material material) {
        public Cell(Point point, Surface surface, boolean alongX) { this(point, surface, alongX ? 1 : 0, null); }
        public boolean alongX() { return heading % 2 == 1; }
        public boolean raised() { return surface == Surface.ISLAND || surface == Surface.MEDIAN; }
    }
    public record Route(List<Point> points, RoadSettings settings, RoadOptions options, boolean openEnds, int dashPhase) {
        public Route(List<Point> points, RoadSettings settings, RoadOptions options) {this(points,settings,options,false,0);}
        public Route { points = List.copyOf(points); }
    }
    public static List<Cell> plan(List<Point> points, RoadSettings settings, RoadOptions options) {
        return AdvancedRoadPlanner.network(List.of(new Route(points, settings, options)));
    }
    public static List<Cell> plan(List<Point> points, RoadSettings settings) {
        return plan(points, settings, RoadOptions.defaults().with("curve", 0));
    }
    private RoadPlanner() {}
}
