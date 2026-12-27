package cz.dejvax.roadbuilder.road;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static cz.dejvax.roadbuilder.road.RoadPlanner.*;

class RoadPlannerTest {
    private List<Point> straight() { return List.of(new Point(0, 64, 0), new Point(30, 64, 0)); }
    @ParameterizedTest @ValueSource(ints = {3, 4, 5, 6, 7, 8, 9, 10, 21})
    void exactRoadWidthForOddAndEvenSizes(int width) {
        var s = new RoadSettings(width, 1, 0, RoadSettings.Material.DARK, RoadSettings.Marking.NONE);
        var row = plan(straight(), s).stream().filter(c -> c.point().x() == 10 && c.surface() == Surface.ASPHALT).toList();
        assertEquals(width, row.size());
    }
    @ParameterizedTest @ValueSource(strings = {"village", "one_way", "city", "two_lane", "residential"})
    void everyPresetProducesUniqueBoundedCells(String preset) {
        var cells = plan(straight(), RoadSettings.preset(preset));
        assertFalse(cells.isEmpty());
        assertEquals(cells.size(), cells.stream().map(Cell::point).distinct().count());
        assertTrue(cells.stream().allMatch(c -> c.point().y() == 64));
        assertTrue(cells.size() <= MAX_BLOCKS);
    }
    @Test void sidewalkWidthAndCurbAreSeparateFromRoad() {
        var cells = plan(straight(), RoadSettings.preset("city")).stream().filter(c -> c.point().x() == 10).toList();
        assertEquals(6, cells.stream().filter(c -> c.surface() == Surface.SIDEWALK).count());
        assertEquals(2, cells.stream().filter(c -> c.surface() == Surface.CURB).count());
    }
    @Test void dashedYellowLineHasGapsAndSingleBlockThickness() {
        var s = new RoadSettings(8, 2, 0, RoadSettings.Material.LIGHT, RoadSettings.Marking.YELLOW);
        var cells = plan(straight(), s);
        assertEquals(1, cells.stream().filter(c -> c.point().x() == 1 && c.surface() == Surface.YELLOW).count());
        assertEquals(0, cells.stream().filter(c -> c.point().x() == 4 && c.surface() == Surface.YELLOW).count());
    }
    @Test void polylineHasContinuousCenterAndNoDuplicates() {
        var cells = plan(List.of(new Point(0, 64, 0), new Point(20, 64, 0), new Point(20, 64, 20)), RoadSettings.preset("city"));
        var positions = new HashSet<>(cells.stream().map(Cell::point).toList());
        assertEquals(cells.size(), positions.size());
        for (int i = 0; i <= 20; i++) { assertTrue(positions.contains(new Point(i, 64, 0))); assertTrue(positions.contains(new Point(20, 64, i))); }
    }
    @Test void diagonalContainsEveryCenterPoint() {
        var cells = plan(List.of(new Point(-20, 64, -20), new Point(20, 64, 20)), RoadSettings.preset("two_lane"));
        var positions = new HashSet<>(cells.stream().map(Cell::point).toList());
        for (int i = -20; i <= 20; i++) assertTrue(positions.contains(new Point(i, 64, i)));
    }
    @Test void axisReversalPreservesOddWidthFootprint() {
        var a = straight(); var settings = RoadSettings.preset("city");
        assertEquals(new HashSet<>(plan(a, settings).stream().map(Cell::point).toList()), new HashSet<>(plan(a.reversed(), settings).stream().map(Cell::point).toList()));
    }
    @Test void invalidSelectionsAreRejected() {
        var s = RoadSettings.preset("city");
        assertThrows(IllegalArgumentException.class, () -> plan(List.of(), s));
        assertThrows(IllegalArgumentException.class, () -> plan(List.of(new Point(0, 64, 0), new Point(0, 64, 0)), s));
        assertThrows(IllegalArgumentException.class, () -> plan(List.of(new Point(0, 64, 0), new Point(20, 75, 0)), s));
        assertThrows(IllegalArgumentException.class, () -> plan(List.of(new Point(0, 64, 0), new Point(513, 64, 0)), s));
    }
    @Test void lengthLimitIncludesAllSegments() {
        assertThrows(IllegalArgumentException.class, () -> plan(List.of(new Point(0, 64, 0), new Point(300, 64, 0), new Point(300, 64, 300)), RoadSettings.preset("city")));
    }
    @Test void invalidSettingsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new RoadSettings(3, 2, 0, RoadSettings.Material.DARK, RoadSettings.Marking.WHITE));
        assertThrows(IllegalArgumentException.class, () -> new RoadSettings(9, 2, 7, RoadSettings.Material.DARK, RoadSettings.Marking.WHITE));
        assertThrows(IllegalArgumentException.class, () -> RoadSettings.preset("unknown"));
    }
}
