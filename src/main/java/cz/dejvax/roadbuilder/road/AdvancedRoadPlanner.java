package cz.dejvax.roadbuilder.road;

import java.util.*;
import static cz.dejvax.roadbuilder.road.RoadPlanner.*;

/** Union carriageways before deriving boundaries: no internal sidewalk or curb across a junction. */
public final class AdvancedRoadPlanner {
    private record V(double x, double y, double z) {
        V mix(V b, double t) { return new V(x+(b.x-x)*t, y+(b.y-y)*t, z+(b.z-z)*t); }
        double distance(V b) { return Math.hypot(x-b.x,z-b.z); }
    }
    private record Sample(V pos, double along) {}
    private record Path(List<Sample> samples, Route route, boolean ring) {}
    private record Projection(double along, double lateral, double distance, double y, double width, int heading) {}
    private record Candidate(Cell cell, double distance, RoadSettings settings, int route) {}
    private record XZ(int x, int z) {}
    private record Node(V center, double clearance, Set<Integer> routes) {}
    private record Island(V center, double radius, RoadSettings.Material material) {}
    private record Edge(Candidate source, double distance) {}

    public static List<Cell> network(List<Route> routes) {
        if(routes.isEmpty() || routes.size()>8) fail("Síť vyžaduje 1–8 tras.");
        List<Path> paths=new ArrayList<>(); List<Node> nodes=new ArrayList<>(); List<Island> islands=new ArrayList<>();
        for(Route route:routes) expand(route,paths,nodes,islands);
        if(paths.size()>32) fail("Příliš mnoho ramen v jedné operaci.");
        if(paths.stream().mapToDouble(p->p.samples.getLast().along).sum()>1536) fail("Síť smí mít nejvýše 1536 bloků délky.");
        findIntersections(paths,nodes);
        Map<XZ,Candidate> core=new LinkedHashMap<>();
        for(int id=0;id<paths.size();id++) raster(paths,id,nodes,core);
        Map<XZ,Edge> exterior=new HashMap<>();
        for(var entry:core.entrySet()) {
            Candidate c=entry.getValue(); XZ p=entry.getKey();
            int reach=Math.max(1,c.settings.sidewalk()+c.settings.curbs());
            for(int dx=-reach;dx<=reach;dx++) for(int dz=-reach;dz<=reach;dz++) {
                double distance=Math.hypot(dx,dz); if(distance>reach+0.01)continue;
                XZ q=new XZ(p.x+dx,p.z+dz);
                if(core.containsKey(q) || inIsland(q,islands) || outsideOpenEnds(q,paths.get(c.route)))continue;
                Edge old=exterior.get(q);
                if(old==null || distance<old.distance)exterior.put(q,new Edge(c,distance));
                if(exterior.size()+core.size()>MAX_BLOCKS)fail("Síť přesahuje 40 000 povrchových bloků.");
            }
        }
        List<Cell> result=new ArrayList<>();
        for(var entry:core.entrySet()) if(!inIsland(entry.getKey(),islands)) result.add(entry.getValue().cell);
        for(var entry:exterior.entrySet()) {
            XZ p=entry.getKey();Edge e=entry.getValue();Candidate c=e.source;
            Surface surface=e.distance<=c.settings.curbs()+0.01?Surface.CURB:c.settings.sidewalk()>0?Surface.SIDEWALK:Surface.SHOULDER;
            result.add(new Cell(new Point(p.x,c.cell.point().y(),p.z),surface,c.cell.heading(),c.cell.material()));
        }
        for(Island island:islands) for(int x=(int)Math.floor(island.center.x-island.radius);x<=island.center.x+island.radius;x++) {
            for(int z=(int)Math.floor(island.center.z-island.radius);z<=island.center.z+island.radius;z++) {
                if(Math.hypot(x-island.center.x,z-island.center.z)<island.radius)
                    result.add(new Cell(new Point(x,(int)Math.round(island.center.y),z),Surface.ISLAND,0,island.material));
            }
        }
        if(result.size()>MAX_BLOCKS)fail("Síť přesahuje 40 000 povrchových bloků.");
        // A column has exactly one top surface; reject incompatible rings rather than duplicate writes.
        Set<XZ> unique=new HashSet<>();
        for(Cell cell:result) if(!unique.add(new XZ(cell.point().x(),cell.point().z())))fail("Ostrůvky více kruháčů se překrývají. Rozděl stavbu.");
        result.sort(Comparator.comparingInt((Cell c)->c.point().x()).thenComparingInt(c->c.point().z()));
        return List.copyOf(result);
    }
    private static boolean inIsland(XZ p,List<Island> islands) {
        return islands.stream().anyMatch(i->Math.hypot(p.x-i.center.x,p.z-i.center.z)<i.radius);
    }
    private static void expand(Route route,List<Path> paths,List<Node> nodes,List<Island> islands) {
        var points=route.points();var o=route.options(); validate(points,route.settings(),o);
        if(o.mode()==RoadOptions.Mode.ROAD) {paths.add(sample(route));return;}
        V center=vector(points.getFirst());List<V> ends=new ArrayList<>();
        if(points.size()==2) {
            V ref=vector(points.get(1));double dx=ref.x-center.x,dz=ref.z-center.z;
            ends.add(ref);ends.add(new V(center.x-dx,center.y,center.z-dz));ends.add(new V(center.x-dz,center.y,center.z+dx));
            if(o.mode()!=RoadOptions.Mode.T)ends.add(new V(center.x+dz,center.y,center.z-dx));
        } else {
            int required=o.mode()==RoadOptions.Mode.T?4:o.mode()==RoadOptions.Mode.X?5:points.size();
            if(points.size()!=required || points.size()<4 || points.size()>5)fail("T: střed + 3 konce; X: střed + 4 konce; kruháč: střed + 3–4 konce. Nebo střed + směr pro automatická ramena.");
            for(int i=1;i<points.size();i++)ends.add(vector(points.get(i)));
        }
        double half=Math.max(route.settings().width(),o.endWidth())/2.0+(o.turnLanes()?1.5:0),radius=o.roundaboutRadius();
        if(o.mode()==RoadOptions.Mode.ROUNDABOUT && radius<half+3)fail("Poloměr kruháče musí přesáhnout polovinu vozovky alespoň o 3 bloky.");
        for(V end:ends) {
            if(end.y!=center.y)fail("Ramena křižovatky musí být ve výšce středu; svah napoj samostatnou trasou.");
            double min=(o.mode()==RoadOptions.Mode.ROUNDABOUT?radius:0)+half+12;
            if(center.distance(end)<min)fail("Prodluž ramena alespoň na "+(int)Math.ceil(min)+" bloků.");
        }
        double clearance=half+1;
        for(int a=0;a<ends.size();a++)for(int b=a+1;b<ends.size();b++) {
            V x=ends.get(a),z=ends.get(b);
            double dot=((x.x-center.x)*(z.x-center.x)+(x.z-center.z)*(z.z-center.z))/(x.distance(center)*z.distance(center));
            if(dot>Math.cos(Math.toRadians(45)))fail("Ramena musí svírat alespoň 45 stupňů.");
            clearance=Math.max(clearance,half/Math.sin(Math.acos(Math.clamp(dot,-1,1))/2)+1);
        }
        if(o.mode()!=RoadOptions.Mode.ROUNDABOUT)for(V end:ends) {
            if(center.distance(end)<clearance+11)fail("Pro bezpečný odstup přechodů prodluž ramena alespoň na "+(int)Math.ceil(clearance+11)+" bloků.");
        }
        int ringId=-1;
        if(o.mode()==RoadOptions.Mode.ROUNDABOUT) {
            List<V> circle=new ArrayList<>();int steps=(int)Math.ceil(2*Math.PI*radius/0.5);
            for(int i=0;i<=steps;i++) {double angle=2*Math.PI*i/steps;circle.add(new V(center.x+radius*Math.cos(angle),center.y,center.z+radius*Math.sin(angle)));}
            ringId=paths.size();paths.add(path(circle,route,true));
            islands.add(new Island(center,radius-route.settings().width()/2.0,route.settings().material()));
        }
        Set<Integer> arms=new LinkedHashSet<>();List<V> joins=new ArrayList<>();
        for(V end:ends) {
            V join=ringId<0?center:center.mix(end,radius/center.distance(end));
            arms.add(paths.size());joins.add(join);paths.add(path(List.of(join,end),route,false));
        }
        if(ringId<0)nodes.add(new Node(center,clearance,arms));
        else {int index=0;for(int arm:arms)nodes.add(new Node(joins.get(index++),half+1,Set.of(ringId,arm)));}
    }
    private static void validate(List<Point> points,RoadSettings s,RoadOptions o) {
        if(points.size()<2 || points.size()>16)fail("Trasa vyžaduje 2–16 bodů.");
        int min=Math.min(s.width(),o.endWidth()==0?s.width():o.endWidth());
        if(min-o.median()<s.lanes()*2)fail("Po odečtení pásu potřebuje každý pruh alespoň 2 bloky.");
        if(o.median()>0 && s.lanes()<2)fail("Dělicí pás vyžaduje alespoň dva pruhy.");
        double length=0;
        for(int i=0;i<points.size();i++) {
            Point p=points.get(i);
            if(Math.abs((long)p.x())>29_999_900 || Math.abs((long)p.z())>29_999_900 || Math.abs((long)p.y())>4096)fail("Souřadnice mimo podporovaný rozsah.");
            if(i==0)continue;Point a=points.get(i-1);double d=Math.hypot((double)p.x()-a.x(),(double)p.z()-a.z());
            if(d<1)fail("Sousední body musí mít odlišné vodorovné souřadnice.");
            if(o.mode()==RoadOptions.Mode.ROAD && Math.abs(p.y()-a.y())*100>d*o.maxGrade()+0.001 && o.slope()==0)fail("Trasa překračuje maximální sklon "+o.maxGrade()+" %.");
            length+=d;
        }
        // Junction points describe separate arms, not a polyline running between their ends.
        if(o.mode()==RoadOptions.Mode.ROAD && length>512)fail("Jedna trasa smí mít nejvýše 512 bloků.");
        if(o.mode()!=RoadOptions.Mode.ROAD && o.slope()!=0)fail("Vynucený sklon použij jen v režimu road.");
        if(o.mode()!=RoadOptions.Mode.ROAD && points.stream().anyMatch(p->p.y()!=points.getFirst().y()))fail("Křižovatka musí být v jedné výšce.");
        if(o.mode()!=RoadOptions.Mode.ROAD && points.stream().anyMatch(p->Math.hypot((double)p.x()-points.getFirst().x(),(double)p.z()-points.getFirst().z())>256))fail("Rameno smí mít nejvýše 256 bloků.");
    }
    private static V vector(Point p) {return new V(p.x(),p.y(),p.z());}
    private static Path sample(Route route) {
        List<V> input=route.points().stream().map(AdvancedRoadPlanner::vector).toList();List<V> smooth=new ArrayList<>();smooth.add(input.getFirst());
        for(int i=1;i<input.size()-1;i++) {
            V a=input.get(i-1),b=input.get(i),c=input.get(i+1);
            double trim=Math.min(route.options().curveRadius(),Math.min(a.distance(b),b.distance(c))*0.4);
            if(trim<0.01) {smooth.add(b);continue;}
            V start=b.mix(a,trim/b.distance(a)),end=b.mix(c,trim/b.distance(c));smooth.add(start);
            int steps=Math.max(2,(int)Math.ceil(trim*4));
            for(int j=1;j<=steps;j++){double t=(double)j/steps;smooth.add(start.mix(b,t).mix(b.mix(end,t),t));}
        }
        smooth.add(input.getLast());return path(smooth,route,false);
    }
    private static Path path(List<V> controls,Route route,boolean ring) {
        List<Sample> samples=new ArrayList<>();double length=0;samples.add(new Sample(controls.getFirst(),0));
        for(int i=1;i<controls.size();i++) {
            V a=controls.get(i-1),b=controls.get(i);double d=a.distance(b);if(d<0.00001)continue;
            if(Math.abs(b.y-a.y)*100>d*route.options().maxGrade()+0.01 && route.options().slope()==0)fail("Sklon zaoblené trasy překračuje maximum.");
            int steps=Math.max(1,(int)Math.ceil(d/0.75));
            for(int j=1;j<=steps;j++) {
                double t=(double)j/steps,s=length+d*t;V v=a.mix(b,t);
                if(route.options().slope()!=0)v=new V(v.x,controls.getFirst().y+s*route.options().slope()/100.0,v.z);
                samples.add(new Sample(v,s));
            }
            length+=d;
        }
        if(length<1)fail("Trasa je příliš krátká.");return new Path(samples,route,ring);
    }
    private static void findIntersections(List<Path> paths,List<Node> nodes) {
        for(int a=0;a<paths.size();a++)for(int b=a;b<paths.size();b++) {
            var x=paths.get(a);var z=paths.get(b);
            for(int i=1;i<x.samples.size();i++)for(int j=1;j<z.samples.size();j++) {
                double separation=Math.abs(x.samples.get(i).along-z.samples.get(j).along);
                if(a==b && (j<=i || separation<Math.max(x.route.settings().width()*2,8)
                    || x.ring && x.samples.getLast().along-separation<x.route.settings().width()*2))continue;
                V p=x.samples.get(i-1).pos,q=x.samples.get(i).pos,r=z.samples.get(j-1).pos,s=z.samples.get(j).pos;
                if(Math.max(p.x,q.x)+0.01<Math.min(r.x,s.x) || Math.max(r.x,s.x)+0.01<Math.min(p.x,q.x)
                    || Math.max(p.z,q.z)+0.01<Math.min(r.z,s.z) || Math.max(r.z,s.z)+0.01<Math.min(p.z,q.z))continue;
                double dx=q.x-p.x,dz=q.z-p.z,ex=s.x-r.x,ez=s.z-r.z,den=dx*ez-dz*ex;if(Math.abs(den)<0.00001)continue;
                double t=((r.x-p.x)*ez-(r.z-p.z)*ex)/den,u=((r.x-p.x)*dz-(r.z-p.z)*dx)/den;
                if(t< -0.001 || t>1.001 || u< -0.001 || u>1.001)continue;
                V v=p.mix(q,t),w=r.mix(s,u);
                if(Math.abs(v.y-w.y)>0.51)fail("Křížení v různých výškách není úrovňová křižovatka. Mosty nejsou podporovány.");
                V hit=new V(v.x,(v.y+w.y)/2,v.z);final int routeA=a,routeB=b;
                if(nodes.stream().anyMatch(n->n.center.distance(hit)<2 && n.routes.contains(routeA) && n.routes.contains(routeB)))continue;
                Set<Integer> ids=new LinkedHashSet<>();ids.add(a);ids.add(b);
                double sine=Math.abs(den)/(Math.hypot(dx,dz)*Math.hypot(ex,ez));
                if(sine<0.4999)fail("Automatické křížení musí mít úhel alespoň 30 stupňů. Pro souběžné napojení použij jednu trasu se změnou šířky.");
                double half=Math.max(Math.max(x.route.settings().width(),x.route.options().endWidth()),Math.max(z.route.settings().width(),z.route.options().endWidth()))/2.0
                    +(x.route.options().turnLanes() || z.route.options().turnLanes()?1.5:0);
                double clearance=half/Math.sin(Math.asin(Math.min(1,sine))/2)+1;
                nodes.add(new Node(hit,clearance,ids));if(nodes.size()>64)fail("Síť obsahuje příliš mnoho křížení.");
            }
        }
    }
    private static double width(Path path,double along,List<Node> nodes,int id) {
        var s=path.route.settings();var o=path.route.options();
        double w=s.width()+(path.ring || o.endWidth()==0?0:o.endWidth()-s.width())*along/path.samples.getLast().along;
        if(o.turnLanes() && !path.ring) {
            double nearest=Double.POSITIVE_INFINITY;V v=position(path,along);
            for(Node n:nodes)if(n.routes.contains(id))nearest=Math.min(nearest,n.center.distance(v)-n.clearance);
            w+=3*Math.clamp(1-nearest/20,0,1);
        }
        return w;
    }
    private static V position(Path p,double along) {
        var list=p.samples;int lo=0,hi=list.size()-1;
        while(lo<hi){int mid=(lo+hi)/2;if(list.get(mid).along<along)lo=mid+1;else hi=mid;}return list.get(lo).pos;
    }
    private static void raster(List<Path> paths,int id,List<Node> nodes,Map<XZ,Candidate> core) {
        Path path=paths.get(id);var settings=path.route.settings();var options=path.route.options();
        Map<XZ,Projection> projections=new LinkedHashMap<>();
        for(int i=1;i<path.samples.size();i++) {
            Sample a=path.samples.get(i-1),b=path.samples.get(i);double dx=b.pos.x-a.pos.x,dz=b.pos.z-a.pos.z,d=Math.hypot(dx,dz);if(d<0.00001)continue;
            double maxWidth=Math.max(width(path,a.along,nodes,id),width(path,b.along,nodes,id));int margin=(int)Math.ceil(maxWidth/2+1);
            double nx=-dz/d,nz=dx/d,shift=settings.width()%2==0?0.5:0;
            for(int x=(int)Math.floor(Math.min(a.pos.x,b.pos.x))-margin;x<=Math.ceil(Math.max(a.pos.x,b.pos.x))+margin;x++)for(int z=(int)Math.floor(Math.min(a.pos.z,b.pos.z))-margin;z<=Math.ceil(Math.max(a.pos.z,b.pos.z))+margin;z++) {
                double ax=a.pos.x+nx*shift,az=a.pos.z+nz*shift,t=((x-ax)*dx+(z-az)*dz)/(d*d);
                if(i==1 && t< -0.5/d || i==path.samples.size()-1 && t>1+0.5/d)continue;
                double clamp=Math.clamp(t,0,1),along=a.along+d*clamp,lateral=(x-ax)*nx+(z-az)*nz;
                double distance=Math.hypot(x-(ax+dx*clamp),z-(az+dz*clamp)),w=width(path,along,nodes,id);if(distance>=w/2)continue;
                if(!path.ring) {
                    var first=path.samples.getFirst();var next=path.samples.get(1);
                    var last=path.samples.getLast();var prev=path.samples.get(path.samples.size()-2);
                    if(along<w/2+1 && behind(x,z,first.pos,next.pos,shift))continue;
                    if(last.along-along<w/2+1 && behind(x,z,last.pos,prev.pos,-shift))continue;
                }
                XZ key=new XZ(x,z);Projection old=projections.get(key);
                if(old==null || distance<old.distance)projections.put(key,new Projection(along,lateral,distance,a.pos.y+(b.pos.y-a.pos.y)*clamp,w,heading(dx,dz)));
            }
        }
        for(var entry:projections.entrySet()) {
            XZ p=entry.getKey();Projection v=entry.getValue();Surface surface=Surface.ASPHALT;int direction=v.heading;
            boolean conflict=false;Node nearby=null;double nodeDistance=Double.POSITIVE_INFINITY;
            for(Node node:nodes)if(node.routes.contains(id)) {
                double distance=Math.hypot(p.x-node.center.x,p.z-node.center.z);if(distance<node.clearance)conflict=true;
                if(distance<nodeDistance){nearby=node;nodeDistance=distance;}
            }
            double roadWidth=v.width-options.median();
            if(!conflict) {
                if(settings.marking()!=RoadSettings.Marking.NONE) {
                    int lanes=settings.lanes()+(options.turnLanes() && nearby!=null && nodeDistance-nearby.clearance<18 && !path.ring?1:0);
                    for(int lane=1;lane<lanes;lane++) {
                        double divider=-roadWidth/2+roadWidth*lane/lanes;if(options.median()>0)divider+=Math.signum(divider)*options.median()/2;
                        if(v.lateral-divider>=-0.5 && v.lateral-divider<0.5 && ((int)v.along+path.route.dashPhase())%6<3)surface=settings.marking()==RoadSettings.Marking.WHITE?Surface.WHITE:Surface.YELLOW;
                    }
                }
                if(settings.sidewalk()>0 && v.distance>=v.width/2-1 && (int)v.along%16==0)surface=Surface.DRAIN;
                if(options.median()>0 && Math.abs(v.lateral)<options.median()/2.0 && (nearby==null || nodeDistance>=nearby.clearance+2))surface=Surface.MEDIAN;
                if(nearby!=null && !path.ring) {
                    V node=nearby.center,pos=position(path,v.along);int outward=heading(pos.x-node.x,pos.z-node.z);
                    double clearance=nearby.clearance,along=Math.hypot(pos.x-node.x,pos.z-node.z);
                    if(options.crossings() && along>=clearance+2 && along<clearance+5)surface=Surface.CROSSWALK;
                    if(inbound(v,pos,node) && along>=clearance+5.5 && along<clearance+6.5)surface=Surface.STOP;
                    if(options.turnLanes() && inbound(v,pos,node) && Math.abs(along-(clearance+11))<0.5
                        && Math.abs(v.lateral)>=options.median()/2.0+1 && Math.abs(v.lateral)<options.median()/2.0+2){surface=Surface.ARROW;direction=(outward+2)%4;}
                    if(options.islands() && Math.abs(v.lateral)<0.75 && along>=clearance+2 && along<clearance+10)surface=Surface.ISLAND;
                    if(options.median()>0 && Math.abs(v.lateral)<options.median()/2.0 && along>=clearance+2)surface=Surface.MEDIAN;
                }
            }
            Cell cell=new Cell(new Point(p.x,(int)Math.round(v.y),p.z),surface,direction,settings.material());Candidate old=core.get(p);
            if(old!=null && Math.abs(old.cell.point().y()-cell.point().y())>1)fail("Povrchy tras se překrývají v různých výškách; mosty nejsou podporovány.");
            if(old==null || v.distance/v.width<old.distance || v.distance/v.width==old.distance && id<old.route)
                core.put(p,new Candidate(cell,v.distance/v.width,settings,id));
            if(core.size()>MAX_BLOCKS)fail("Síť přesahuje 40 000 povrchových bloků.");
        }
    }
    private static boolean inbound(Projection p,V pos,V node) {
        double dx=p.heading==1?1:p.heading==3?-1:0,dz=p.heading==0?1:p.heading==2?-1:0;
        return p.lateral*((pos.x-node.x)*dx+(pos.z-node.z)*dz)<0;
    }
    private static boolean behind(int x,int z,V end,V inner,double shift) {
        double dx=inner.x-end.x,dz=inner.z-end.z,d=Math.hypot(dx,dz);
        double ax=end.x-dz/d*shift,az=end.z+dx/d*shift;
        return ((x-ax)*dx+(z-az)*dz)/d < -0.5;
    }
    private static boolean outsideOpenEnds(XZ p,Path path) {
        if(!path.route.openEnds())return false;
        var first=path.samples.getFirst();var next=path.samples.get(1);
        var last=path.samples.getLast();var prev=path.samples.get(path.samples.size()-2);
        return behind(p.x,p.z,first.pos,next.pos,0) || behind(p.x,p.z,last.pos,prev.pos,0);
    }
    private static int heading(double dx,double dz){return Math.abs(dx)>=Math.abs(dz)?dx>=0?1:3:dz>=0?0:2;}
    private static void fail(String text){throw new IllegalArgumentException(text);}
    private AdvancedRoadPlanner() {}
}
