package cz.dejvax.roadbuilder.automatic;

import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static cz.dejvax.roadbuilder.automatic.AutomaticPlanner.*;

class AutomaticPlannerTest {
    private Terrain flat(int size){int[] h=new int[size*size];Arrays.fill(h,64);byte[] k=new byte[h.length];Arrays.fill(k,FREE);return new Terrain(-size/2,-size/2,size,h,k);}
    @Test void allSizesProduceConnectedRoadsAndCompleteStreetMaterials(){
        for(int size:List.of(128,256,512)){
            var p=propose(flat(size),1);assertEquals(8,p.routes().size());assertFalse(p.cells().isEmpty());
            Set<String> cells=new HashSet<>();Set<String> surfaces=new HashSet<>();
            for(var c:p.cells()){assertTrue(cells.add(c.point().x()+","+c.point().z()));surfaces.add(c.surface().name());}
            assertTrue(surfaces.containsAll(Set.of("ASPHALT","CURB","SIDEWALK","WHITE")));
            Set<String> reached=new HashSet<>();var q=new ArrayDeque<String>();q.add(cells.iterator().next());
            while(!q.isEmpty()){String s=q.remove();if(!cells.contains(s)||!reached.add(s))continue;String[] xyz=s.split(",");int x=Integer.parseInt(xyz[0]),z=Integer.parseInt(xyz[1]);for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}})q.add((x+d[0])+","+(z+d[1]));}
            assertEquals(cells,reached,"Every preview cell belongs to a single connected network");
        }
    }
    @Test void unknownAndWaterAndBuildingsCannotBecomeRoads(){
        for(byte kind:new byte[]{UNKNOWN,WATER,OBSTACLE,STEEP}){
            var t=flat(128);Arrays.fill(t.kinds(),kind);assertTrue(propose(t,1).cells().isEmpty());
        }
        var t=flat(128);for(int z=-64;z<64;z++)for(int x=20;x<64;x++)t.kinds()[t.index(x,z)]=OBSTACLE;
        assertTrue(propose(t,2).cells().stream().allMatch(c->c.point().x()<20));
    }
    @Test void detectedRoadIsAnAnchorAndExistingJunctionCanBeExtended(){
        var t=flat(128);for(int z=-64;z<64;z++)for(int x=12;x<=18;x++)t.kinds()[t.index(x,z)]=ROAD;
        assertTrue(propose(t,7).connectedRoads()>0);
    }
    @Test void cliffAndThinStripsAreRejected(){
        var t=flat(128);for(int z=-64;z<64;z++)for(int x=-64;x<64;x++)t.heights()[t.index(x,z)]=64+x*2;
        assertTrue(propose(t,1).cells().isEmpty());
        t=flat(128);Arrays.fill(t.kinds(),UNKNOWN);for(int x=-64;x<64;x++)t.kinds()[t.index(x,0)]=FREE;
        assertTrue(propose(t,1).cells().isEmpty());
    }
    @Test void mildTerrainFollowsSurfaceWithoutEarthworks(){
        var t=flat(128);for(int z=-64;z<64;z++)for(int x=-64;x<64;x++)t.heights()[t.index(x,z)]=64+Math.floorDiv(x,16);
        var p=propose(t,3);assertFalse(p.cells().isEmpty());for(var c:p.cells())assertEquals(t.height(c.point().x(),c.point().z()),c.point().y());
    }
    @Test void sameSeedIsReproducibleAndAnotherSeedChangesNetwork(){
        var t=flat(128);assertEquals(propose(t,1),propose(t,1));assertNotEquals(propose(t,1).cells(),propose(t,2).cells());
    }
    @Test void snapshotCopiesSourceArrays(){
        int[] h=new int[128*128];byte[] k=new byte[h.length];var t=new Terrain(0,0,128,h,k);k[0]=FREE;h[0]=20;assertEquals(UNKNOWN,t.kinds()[0]);assertEquals(0,t.heights()[0]);
    }
}
