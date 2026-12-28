package cz.dejvax.roadbuilder.automatic;

import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static cz.dejvax.roadbuilder.automatic.AutomaticPlanner.*;

class VanillaRoadDetectorTest {
    final int size=64;
    final int[] heights=new int[size*size];
    final byte[] kinds=new byte[size*size];
    VanillaRoadDetectorTest(){Arrays.fill(heights,63);Arrays.fill(kinds,FREE);}
    void rectangle(int x,int z,int w,int l){for(int dz=z;dz<z+l;dz++)for(int dx=x;dx<x+w;dx++)kinds[dz*size+dx]=UNCERTAIN;}
    void detect(){VanillaRoadDetector.recognize(size,heights,kinds);}
    long roads(){int n=0;for(byte kind:kinds)if(kind==ROAD)n++;return n;}
    @Test void flatLongStripsInBothAxesAreRoads(){rectangle(8,8,7,32);rectangle(24,46,32,5);detect();assertEquals(384,roads());}
    @Test void loneBlocksAndSquaresStayUncertain(){rectangle(8,8,1,1);rectangle(20,20,16,16);detect();assertEquals(0,roads());assertEquals(UNCERTAIN,kinds[8*size+8]);}
    @Test void elevatedRoofIsNotRoad(){rectangle(8,8,7,32);for(int z=8;z<40;z++)for(int x=8;x<15;x++)heights[z*size+x]=67;detect();assertEquals(0,roads());}
    @Test void blockedOrUnloadedShoulderIsNotRoad(){rectangle(8,8,7,32);kinds[20*size+7]=UNKNOWN;detect();assertEquals(0,roads());kinds[20*size+7]=OBSTACLE;detect();assertEquals(0,roads());}
    @Test void HoleAndIrregularHeightAreUncertain(){rectangle(8,8,7,32);kinds[20*size+10]=FREE;detect();assertEquals(0,roads());kinds[20*size+10]=UNCERTAIN;heights[20*size+10]++;detect();assertEquals(0,roads());}
    @Test void clippedStripIsUncertain(){rectangle(0,8,7,32);detect();assertEquals(0,roads());}
    @Test void uncertainSurfacesAreExcludedFromRoutes(){Arrays.fill(kinds,UNCERTAIN);assertTrue(propose(new Terrain(0,0,size,heights,kinds),1).cells().isEmpty());}
    @Test void materialChoiceReachesEveryGeneratedCell(){var proposal=propose(new Terrain(0,0,size,heights,kinds),1,cz.dejvax.roadbuilder.road.RoadSettings.Material.LIGHT);assertFalse(proposal.cells().isEmpty());assertTrue(proposal.cells().stream().allMatch(c->c.material()==cz.dejvax.roadbuilder.road.RoadSettings.Material.LIGHT));}
}
