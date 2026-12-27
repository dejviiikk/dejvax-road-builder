package cz.dejvax.roadbuilder.road;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import java.util.*;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;
import static cz.dejvax.roadbuilder.road.RoadPlanner.*;

class AdvancedRoadPlannerTest {
    final RoadSettings city=RoadSettings.preset("city");
    final RoadOptions defaults=RoadOptions.defaults();
    Point p(int x,int z){return new Point(x,64,z);}
    List<Point> line(){return List.of(p(-40,0),p(40,0));}
    Map<String,Cell> columns(List<Cell> cells){var map=new HashMap<String,Cell>();for(Cell c:cells)assertNull(map.put(c.point().x()+","+c.point().z(),c),"Duplicate column");return map;}
    Cell at(List<Cell> cells,int x,int z){return columns(cells).get(x+","+z);}
    boolean pavement(Cell c){return c!=null && !Set.of(Surface.CURB,Surface.SIDEWALK,Surface.SHOULDER).contains(c.surface());}
    Route route(List<Point> points){return new Route(points,city,defaults);}
    List<Cell> junction(RoadOptions.Mode mode){return RoadPlanner.plan(List.of(p(0,0),p(38,0)),city,defaults.mode(mode));}

    @Test void curbAndSidewalkWidthsAreIndependent(){
        var settings=new RoadSettings(7,2,2,RoadSettings.Material.STANDARD,RoadSettings.Marking.NONE,2);
        var cells=RoadPlanner.plan(line(),settings,defaults);
        for(int side:new int[]{-1,1}){
            assertEquals(Surface.CURB,at(cells,10,side*4).surface());
            assertEquals(Surface.CURB,at(cells,10,side*5).surface());
            assertEquals(Surface.SIDEWALK,at(cells,10,side*6).surface());
            assertEquals(Surface.SIDEWALK,at(cells,10,side*7).surface());
            assertNull(at(cells,10,side*8));
        }
        var withoutCurbs=RoadPlanner.plan(line(),new RoadSettings(7,2,2,RoadSettings.Material.STANDARD,RoadSettings.Marking.NONE,0),defaults);
        assertEquals(Surface.SIDEWALK,at(withoutCurbs,10,4).surface());
        assertTrue(withoutCurbs.stream().noneMatch(c->c.surface()==Surface.CURB));
    }

    @Test void curveRoundsCornerInsteadOfFollowingControlVertex() {
        var points=List.of(p(-32,0),p(0,0),p(0,32));
        var narrow=new RoadSettings(3,1,0,RoadSettings.Material.STANDARD,RoadSettings.Marking.NONE);
        var sharp=RoadPlanner.plan(points,narrow,defaults.with("curve",0));
        var smooth=RoadPlanner.plan(points,narrow,defaults.with("curve",16));
        assertTrue(pavement(at(sharp,0,0)));
        assertFalse(pavement(at(smooth,0,0)),"Rounded bend must cut inside the control corner");
        assertTrue(pavement(at(smooth,-4,4)));
        assertContinuous(smooth);
    }
    @ParameterizedTest @ValueSource(ints={-25,-10,10,25})
    void explicitGradeFollowsPercentage(int slope) {
        var cells=RoadPlanner.plan(List.of(p(0,0),p(40,0)),city,defaults.with("slope",slope));
        assertEquals(64+slope*40/100,at(cells,40,0).point().y());
        assertEquals(64,at(cells,0,0).point().y());
        var map=columns(cells);
        for(int x=1;x<40;x++) assertTrue(Math.abs(map.get(x+",0").point().y()-map.get((x-1)+",0").point().y())<=1);
    }
    @Test void controlPointHeightsInterpolateInBothDirections() {
        var points=List.of(p(0,0),new Point(40,72,0));
        var cells=RoadPlanner.plan(points,city,defaults);
        assertEquals(68,at(cells,20,0).point().y());
        assertEquals(72,at(cells,40,0).point().y());
        assertEquals(68,at(RoadPlanner.plan(points.reversed(),city,defaults),20,0).point().y());
    }
    @Test void maxGradeIsEnforcedBeforeRasterization() {
        assertThrows(IllegalArgumentException.class,()->RoadPlanner.plan(List.of(p(0,0),new Point(40,73,0)),city,defaults.with("max_grade",20)));
        assertThrows(IllegalArgumentException.class,()->defaults.with("slope",26));
    }
    @ParameterizedTest @ValueSource(ints={5,7,13,21})
    void taperReachesRequestedWidthWithoutGaps(int endWidth) {
        var cells=RoadPlanner.plan(line(),city,defaults.with("end_width",endWidth));
        long start=cells.stream().filter(c->c.point().x()==-38 && pavement(c)).count();
        long end=cells.stream().filter(c->c.point().x()==38 && pavement(c)).count();
        assertEquals(9,start);assertTrue(Math.abs(end-endWidth)<=1,"End width: "+end);
        assertContinuous(cells);
    }
    @ParameterizedTest @EnumSource(value=RoadOptions.Mode.class,names={"T","X"})
    void intersectionHasClearConflictAreaAndNoInternalCurbs(RoadOptions.Mode mode) {
        var cells=junction(mode);var map=columns(cells);
        for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++) {
            Cell c=map.get(x+","+z);assertNotNull(c);assertEquals(Surface.ASPHALT,c.surface(),"Conflict area at "+x+","+z);
        }
        assertTrue(pavement(map.get("20,0")));assertTrue(pavement(map.get("-20,0")));assertTrue(pavement(map.get("0,20")));
        assertEquals(mode==RoadOptions.Mode.X,pavement(map.get("0,-20")));
        assertContinuous(cells);
    }
    @Test void zebraAndStopLinesAppearOnEachArmAndStopAtCarriagewayEdge() {
        var cells=junction(RoadOptions.Mode.X);
        for(int heading=0;heading<4;heading++) {
            final int h=heading;
            assertTrue(cells.stream().anyMatch(c->c.surface()==Surface.CROSSWALK && quadrant(c.point())==h));
            assertTrue(cells.stream().anyMatch(c->c.surface()==Surface.STOP && quadrant(c.point())==h));
        }
        assertEquals(Surface.CURB,at(cells,9,5).surface());
        assertEquals(Surface.SIDEWALK,at(cells,9,6).surface());
    }
    int quadrant(Point p){return Math.abs(p.x())>=Math.abs(p.z())?p.x()>=0?1:3:p.z()>=0?0:2;}
    @Test void markingsCanResumeOutsideJunctionButNeverCrossItsCenter() {
        var cells=junction(RoadOptions.Mode.X);
        assertTrue(cells.stream().anyMatch(c->c.surface()==Surface.WHITE && Math.hypot(c.point().x(),c.point().z())>20));
        assertTrue(cells.stream().filter(c->c.surface()==Surface.WHITE || c.surface()==Surface.YELLOW).allMatch(c->Math.hypot(c.point().x(),c.point().z())>=5.5));
        var noCross=RoadPlanner.plan(List.of(p(0,0),p(38,0)),city,defaults.mode(RoadOptions.Mode.X).with("crossings",0));
        assertFalse(noCross.stream().anyMatch(c->c.surface()==Surface.CROSSWALK));
    }
    @Test void stopLinesBelongToIncomingRightHandTraffic() {
        var cells=junction(RoadOptions.Mode.X);
        for(Cell cell:cells)if(cell.surface()==Surface.STOP) {
            int x=cell.point().x(),z=cell.point().z();
            assertTrue(Math.abs(x)>Math.abs(z) ? x*z<0 : x*z>0,"Stop line is on outgoing lane: "+x+","+z);
        }
    }
    @Test void importedRoadHasNoTransverseCurbCapAndRespectsDashPhase() {
        var r=new Route(List.of(p(-30,0),p(30,0)),city,defaults.with("curve",0),true,4);
        var cells=AdvancedRoadPlanner.network(List.of(r,route(List.of(p(0,0),p(0,40)))));
        assertNull(at(cells,31,0),"An import must not cap the continuing old road");
        assertEquals(Surface.CURB,at(cells,29,5).surface());
        assertEquals(Surface.WHITE,at(cells,-27,0).surface());
    }
    @Test void networkCrossingUnionsBothRoadsRegardlessOfStageOrder() {
        Route a=route(line()),b=route(List.of(p(0,-40),p(0,40)));
        var first=AdvancedRoadPlanner.network(List.of(a,b));var second=AdvancedRoadPlanner.network(List.of(b,a));
        var one=columns(first);var two=columns(second);
        assertEquals(one.keySet(),two.keySet());
        for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++)assertEquals(Surface.ASPHALT,one.get(x+","+z).surface());
        assertContinuous(first);
    }
    @Test void networkTConnectionClearsExistingMarkingsAndCurbAtMouth() {
        var cells=AdvancedRoadPlanner.network(List.of(route(line()),route(List.of(p(0,0),p(0,40)))));
        assertEquals(Surface.ASPHALT,at(cells,0,0).surface());
        assertTrue(pavement(at(cells,0,5)),"No old curb may remain across the new mouth");
        assertEquals(Surface.CURB,at(cells,20,5).surface());
    }
    @Test void gradeSeparatedCrossingIsRejectedRatherThanFlattened() {
        Route a=route(line()),b=route(List.of(new Point(0,70,-40),new Point(0,70,40)));
        assertThrows(IllegalArgumentException.class,()->AdvancedRoadPlanner.network(List.of(a,b)));
    }
    @Test void obliqueCrossingTerminatesMarkingsBeforeSharedFootprint() {
        var cells=AdvancedRoadPlanner.network(List.of(route(line()),route(List.of(p(-30,-30),p(30,30)))));
        for(Cell cell:cells) {
            int x=cell.point().x(),z=cell.point().z();
            if(Math.abs(z)<4.5 && Math.abs(z-x)/Math.sqrt(2)<4.5)assertEquals(Surface.ASPHALT,cell.surface());
        }
        assertThrows(IllegalArgumentException.class,()->AdvancedRoadPlanner.network(List.of(route(line()),route(List.of(p(-40,-5),p(40,5))))));
    }
    @Test void turnLaneWidensApproachAndHasDirectionalArrows() {
        var options=defaults.mode(RoadOptions.Mode.X).with("turn_lanes",1);
        var cells=RoadPlanner.plan(List.of(p(0,0),p(42,0)),city,options);
        assertTrue(cells.stream().anyMatch(c->c.surface()==Surface.ARROW));
        assertTrue(cells.stream().filter(c->c.surface()==Surface.ARROW).allMatch(c->c.heading()==(quadrant(c.point())+2)%4));
        long approach=cells.stream().filter(c->c.point().x()==15 && pavement(c)).count();
        long far=cells.stream().filter(c->c.point().x()==40 && pavement(c)).count();
        assertTrue(approach>far);
    }
    @Test void trafficIslandsAndMedianAreRaisedAndEndBeforeConflictArea() {
        var options=defaults.mode(RoadOptions.Mode.X).with("islands",1).with("median",1);
        var cells=RoadPlanner.plan(List.of(p(0,0),p(38,0)),city,options);
        assertTrue(cells.stream().anyMatch(Cell::raised));
        assertTrue(cells.stream().filter(Cell::raised).allMatch(c->Math.hypot(c.point().x(),c.point().z())>=7.5));
        assertEquals(Surface.ASPHALT,at(cells,0,0).surface());
        var median=RoadPlanner.plan(line(),city,defaults.with("median",1));
        assertEquals(Surface.MEDIAN,at(median,0,0).surface());
    }
    @ParameterizedTest @ValueSource(ints={10,14,20,30})
    void roundaboutHasContinuousRingCentralIslandAndFourEntrances(int radius) {
        var cells=RoadPlanner.plan(List.of(p(0,0),p(64,0)),city,defaults.mode(RoadOptions.Mode.ROUNDABOUT).with("radius",radius));
        assertEquals(Surface.ISLAND,at(cells,0,0).surface());
        var map=columns(cells);
        for(int degrees=0;degrees<360;degrees+=5) {
            double a=Math.toRadians(degrees);int x=(int)Math.round(radius*Math.cos(a)),z=(int)Math.round(radius*Math.sin(a));
            assertTrue(pavement(map.get(x+","+z)),"Missing ring at "+degrees);
            assertFalse(map.get(x+","+z).raised());
        }
        for(int d=radius;d<60;d++) {assertTrue(pavement(map.get(d+",0")));assertTrue(pavement(map.get("0,"+d)));}
        assertContinuous(cells);
    }
    @Test void invalidArmLayoutAndImpossibleMedianAreRejected() {
        assertThrows(IllegalArgumentException.class,()->RoadPlanner.plan(List.of(p(0,0),p(8,0)),city,defaults.mode(RoadOptions.Mode.T)));
        assertThrows(IllegalArgumentException.class,()->RoadPlanner.plan(List.of(p(0,0),p(40,0),p(40,2),p(0,40)),city,defaults.mode(RoadOptions.Mode.T)));
        assertThrows(IllegalArgumentException.class,()->RoadPlanner.plan(line(),city,defaults.with("median",3).with("end_width",5)));
        assertThrows(IllegalArgumentException.class,()->RoadPlanner.plan(List.of(p(0,0),new Point(40,65,0)),city,defaults.mode(RoadOptions.Mode.X)));
        assertThrows(IllegalArgumentException.class,()->AdvancedRoadPlanner.network(Collections.nCopies(9,route(line()))));
    }
    @Test void roundaboutTapersOnlyItsArmsAndKeepsIslandAgainstTheRing() {
        var cells=RoadPlanner.plan(List.of(p(0,0),p(50,0)),city,defaults.mode(RoadOptions.Mode.ROUNDABOUT).with("turn_lanes",1).with("end_width",13));
        assertEquals(Surface.ISLAND,at(cells,8,0).surface());
        assertEquals(Surface.ISLAND,at(cells,0,8).surface());
        var map=columns(cells);
        assertTrue(pavement(map.get("10,10")));
        assertFalse(map.get("10,10").raised());
        assertContinuous(cells);
    }
    @Test void materialsAreRetainedPerArm() {
        var light=new RoadSettings(9,2,3,RoadSettings.Material.LIGHT,RoadSettings.Marking.YELLOW);
        var cells=AdvancedRoadPlanner.network(List.of(route(line()),new Route(List.of(p(0,-40),p(0,40)),light,defaults)));
        assertEquals(RoadSettings.Material.DARK,at(cells,30,0).material());
        assertEquals(RoadSettings.Material.LIGHT,at(cells,0,30).material());
    }
    void assertContinuous(List<Cell> cells) {
        var map=columns(cells);Set<String> remaining=new HashSet<>(map.keySet());
        ArrayDeque<String> queue=new ArrayDeque<>();queue.add(remaining.iterator().next());remaining.remove(queue.peek());
        while(!queue.isEmpty()) {
            String[] p=queue.remove().split(",");int x=Integer.parseInt(p[0]),z=Integer.parseInt(p[1]);
            for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){String key=(x+d[0])+","+(z+d[1]);if(remaining.remove(key))queue.add(key);}
        }
        assertTrue(remaining.isEmpty(),"Disconnected geometry: "+remaining.size());
    }
    @Test void exportActualPlannerScenariosForVisualInspection() throws Exception {
        var scenarios=new LinkedHashMap<String,List<Cell>>();
        scenarios.put("t",junction(RoadOptions.Mode.T));scenarios.put("x",junction(RoadOptions.Mode.X));
        scenarios.put("roundabout",RoadPlanner.plan(List.of(p(0,0),p(50,0)),city,defaults.mode(RoadOptions.Mode.ROUNDABOUT).with("islands",1)));
        scenarios.put("curve",RoadPlanner.plan(List.of(p(-40,0),p(0,0),p(0,40)),city,defaults.with("curve",24)));
        scenarios.put("turns",RoadPlanner.plan(List.of(p(0,0),p(42,0)),city,defaults.mode(RoadOptions.Mode.X).with("turn_lanes",1).with("islands",1).with("median",1)));
        scenarios.put("taper",RoadPlanner.plan(line(),city,defaults.with("end_width",5)));
        scenarios.put("hill",RoadPlanner.plan(List.of(p(-40,0),new Point(40,80,0)),city,defaults));
        var folder=java.nio.file.Path.of("build","geometry");Files.createDirectories(folder);
        for(var entry:scenarios.entrySet()) {
            String json=entry.getValue().stream().map(c->"["+c.point().x()+","+c.point().y()+","+c.point().z()+",\""+c.surface()+"\","+c.heading()+"]").collect(java.util.stream.Collectors.joining(",\n","[\n","\n]"));
            Files.writeString(folder.resolve(entry.getKey()+".json"),json);
        }
    }
}
