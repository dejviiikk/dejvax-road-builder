package cz.dejvax.roadbuilder.road;

/** Geometry settings shared by preview, construction and pure tests. */
public record RoadOptions(Mode mode, int curveRadius, int maxGrade, int slope, int endWidth,
                          boolean crossings, boolean turnLanes, boolean islands, int median,
                          int roundaboutRadius, boolean earthworks, int foundationDepth) {
    public enum Mode { ROAD, T, X, ROUNDABOUT }
    public static RoadOptions defaults() {
        return new RoadOptions(Mode.ROAD, 8, 25, 0, 0, true, false, false, 0, 14, false, 8);
    }
    public RoadOptions {
        if (mode == null || curveRadius < 0 || curveRadius > 32 || maxGrade < 1 || maxGrade > 50
            || Math.abs(slope) > maxGrade || endWidth != 0 && (endWidth < 3 || endWidth > 21)
            || median < 0 || median > 3 || roundaboutRadius < 8 || roundaboutRadius > 40
            || foundationDepth < 0 || foundationDepth > 16) {
            throw new IllegalArgumentException("Neplatné nastavení: poloměr 0–32, sklon do 50 %, pás 0–3, kruháč 8–40, podloží 0–16.");
        }
    }
    public RoadOptions with(String field, int value) {
        return new RoadOptions(mode, field.equals("curve") ? value : curveRadius, field.equals("max_grade") ? value : maxGrade,
            field.equals("slope") ? value : slope, field.equals("end_width") ? value : endWidth,
            field.equals("crossings") ? value != 0 : crossings, field.equals("turn_lanes") ? value != 0 : turnLanes,
            field.equals("islands") ? value != 0 : islands, field.equals("median") ? value : median,
            field.equals("radius") ? value : roundaboutRadius, field.equals("earthworks") ? value != 0 : earthworks,
            field.equals("foundation") ? value : foundationDepth);
    }
    public RoadOptions mode(Mode value) {
        return new RoadOptions(value, curveRadius, maxGrade, slope, endWidth, crossings, turnLanes, islands, median, roundaboutRadius, earthworks, foundationDepth);
    }
}
