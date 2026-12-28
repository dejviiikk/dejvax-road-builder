package cz.dejvax.roadbuilder.automatic;

import cz.dejvax.roadbuilder.road.*;
import java.util.*;

/** Local, deterministic graph growth over an immutable, completely sampled terrain snapshot. */
public final class AutomaticPlanner {
    public static final byte UNKNOWN=0, FREE=1, ROAD=2, WATER=3, OBSTACLE=4, STEEP=5, UNCERTAIN=7;
    public record Terrain(int x,int z,int size,int[] heights,byte[] kinds) {
        public Terrain { heights=heights.clone();kinds=kinds.clone();if(heights.length!=size*size||kinds.length!=heights.length)throw new IllegalArgumentException("terrain"); }
        public int index(int wx,int wz){int dx=wx-x,dz=wz-z;return dx<0||dz<0||dx>=size||dz>=size?-1:dz*size+dx;}
        public int height(int wx,int wz){int i=index(wx,wz);return i<0?Integer.MIN_VALUE:heights[i];}
        public boolean safe(int wx,int wz){int i=index(wx,wz);return i>=0&&(kinds[i]==FREE||kinds[i]==ROAD);}
    }
    public record Proposal(List<RoadPlanner.Cell> cells,List<RoadPlanner.Route> routes,int connectedRoads) {}
    private record Node(int x,int z) {}
    private record Edge(Node a,Node b) {}
    public static final RoadSettings SETTINGS=new RoadSettings(7,2,2,RoadSettings.Material.STANDARD,RoadSettings.Marking.WHITE,1);
    private static final RoadOptions OPTIONS=RoadOptions.defaults().with("curve",0).with("max_grade",12).with("foundation",0);

    public static Proposal propose(Terrain t,long seed) {
        return propose(t,seed,RoadSettings.Material.STANDARD);
    }
    public static Proposal propose(Terrain t,long seed,RoadSettings.Material material) {
        RoadSettings settings=new RoadSettings(7,2,2,material,RoadSettings.Marking.WHITE,1);
        // Anchor the lattice directly on a detected road, otherwise on safe land nearest the player.
        Node anchor=null;double best=Double.MAX_VALUE;
        for(int z=t.z+8;z<t.z+t.size-8;z++)for(int x=t.x+8;x<t.x+t.size-8;x++){
            int i=t.index(x,z);if(!t.safe(x,z))continue;
            double score=Math.hypot(x-(t.x+t.size/2),z-(t.z+t.size/2))+(t.kinds[i]==ROAD?0:t.size*2);
            if(score<best&&footprint(t,x,z)){anchor=new Node(x,z);best=score;}
        }
        if(anchor==null)return new Proposal(List.of(),List.of(),0);
        int pitch=Math.max(16,t.size/8);
        List<Edge> edges=new ArrayList<>();
        for(int dz=-8;dz<=8;dz++)for(int dx=-8;dx<=8;dx++){
            Node a=new Node(anchor.x+dx*pitch,anchor.z+dz*pitch);
            for(int axis=0;axis<2;axis++){
                Node b=new Node(a.x+(axis==0?pitch:0),a.z+(axis==1?pitch:0));
                if(corridor(t,a,b))edges.add(new Edge(a,b));
            }
        }
        Collections.shuffle(edges,new Random(seed));Map<Edge,Double> scores=new HashMap<>();Random random=new Random(seed);for(Edge e:edges)scores.put(e,random.nextDouble()*pitch);
        Set<Node> reached=new HashSet<>();reached.add(anchor);
        List<RoadPlanner.Route> routes=new ArrayList<>();Set<Edge> used=new HashSet<>();
        for(int n=0;n<8;n++){
            Edge chosen=null;double rank=-Double.MAX_VALUE;
            for(Edge e:edges)if(!used.contains(e)&&(reached.contains(e.a)||reached.contains(e.b))){
                // Loops are useful, but expansion into free blocks takes priority.
                double r=(reached.contains(e.a)&&reached.contains(e.b)?-1000:0)+scores.get(e);
                if(r>rank){rank=r;chosen=e;}
            }
            if(chosen==null)break;used.add(chosen);reached.add(chosen.a);reached.add(chosen.b);
            Node a=chosen.a,b=chosen.b;
            routes.add(new RoadPlanner.Route(List.of(new RoadPlanner.Point(a.x,t.height(a.x,a.z),a.z),new RoadPlanner.Point(b.x,t.height(b.x,b.z),b.z)),settings,OPTIONS));
        }
        if(routes.isEmpty())return new Proposal(List.of(),List.of(),0);
        List<RoadPlanner.Cell> result=new ArrayList<>();int roads=0;
        for(var c:AdvancedRoadPlanner.network(routes)){
            var p=c.point();if(!t.safe(p.x(),p.z()))return new Proposal(List.of(),List.of(),0);
            if(t.kinds[t.index(p.x(),p.z())]==ROAD)roads++;
            result.add(new RoadPlanner.Cell(new RoadPlanner.Point(p.x(),t.height(p.x(),p.z()),p.z()),c.surface(),c.heading(),c.material()));
        }
        return new Proposal(List.copyOf(result),List.copyOf(routes),roads);
    }
    private static boolean footprint(Terrain t,int x,int z){
        int y=t.height(x,z);
        for(int dz=-6;dz<=6;dz++)for(int dx=-6;dx<=6;dx++)if(!t.safe(x+dx,z+dz)||Math.abs((long)t.height(x+dx,z+dz)-y)>1)return false;
        return true;
    }
    private static boolean corridor(Terrain t,Node a,Node b){
        int length=Math.abs(b.x-a.x)+Math.abs(b.z-a.z),sx=Integer.signum(b.x-a.x),sz=Integer.signum(b.z-a.z);
        if(length==0||!footprint(t,a.x,a.z)||!footprint(t,b.x,b.z))return false;
        for(int i=0;i<=length;i++){
            int x=a.x+sx*i,z=a.z+sz*i;if(!footprint(t,x,z))return false;
            if(i>=8&&Math.abs(t.height(x,z)-t.height(x-sx*8,z-sz*8))>1)return false;
        }
        return Math.abs(t.height(a.x,a.z)-t.height(b.x,b.z))*100<=length*12;
    }
    private AutomaticPlanner(){}
}
