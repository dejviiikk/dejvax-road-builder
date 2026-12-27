package cz.dejvax.roadbuilder.manual;

import java.util.*;

/** Persistent, registry-independent template: full block states, never transient completion flags. */
public record Blueprint(UUID id, UUID owner, String name, String dimension, int opacity, boolean visible,
                        List<Entry> entries, Design design, boolean paused, Integer viewMask) {
    public Blueprint(UUID id,UUID owner,String name,String dimension,int opacity,boolean visible,List<Entry> entries){this(id,owner,name,dimension,opacity,visible,entries,null,false,14);}
    public record Design(List<cz.dejvax.roadbuilder.road.RoadPlanner.Route> routes,Map<String,String> palette,int foundationDepth) {
        public Design {
            routes=List.copyOf(routes);palette=Map.copyOf(palette);
            if(routes.isEmpty()||routes.size()>8||palette.size()>64||foundationDepth<0||foundationDepth>16)throw new IllegalArgumentException("Neplatný návrh plánu.");
        }
    }
    public static final int MAX_ENTRIES=200_000;
    public record Position(int x,int y,int z) {
        public Position { if(Math.abs((long)x)>30_000_000 || Math.abs((long)z)>30_000_000 || Math.abs((long)y)>4096)throw new IllegalArgumentException("Souřadnice mimo rozsah."); }
        public String section(){return Math.floorDiv(x,16)+","+Math.floorDiv(z,16);}
    }
    public enum Role { SURFACE, FOUNDATION, CLEARANCE }
    public record Entry(Position position,String state,Role role,String original) {
        public Entry(Position position,String state,Role role){this(position,state,role,"minecraft:air");}
        public Entry { Objects.requireNonNull(position);Objects.requireNonNull(role);if(state==null || state.isBlank() || state.length()>512 || original==null || original.length()>512)throw new IllegalArgumentException("Neplatný stav bloku."); }
        public boolean clear(){return role==Role.CLEARANCE;}
    }
    public Blueprint {
        Objects.requireNonNull(id);Objects.requireNonNull(owner);
        if(name==null || !name.matches("[\\p{L}\\p{N}_ -]{1,48}"))throw new IllegalArgumentException("Název: 1–48 písmen, číslic, mezer, _ nebo -.");
        if(dimension==null || !dimension.matches("[a-z0-9_.-]+:[a-z0-9_./-]+") || opacity<5 || opacity>90)throw new IllegalArgumentException("Neplatná dimenze nebo průhlednost (5–90 %).");
        entries=List.copyOf(entries);
        viewMask=viewMask==null?14:viewMask;
        if(viewMask<0||viewMask>15)throw new IllegalArgumentException("Neplatný filtr náhledu.");
        if(entries.isEmpty() || entries.size()>MAX_ENTRIES)throw new IllegalArgumentException("Projekt potřebuje 1–200 000 požadavků.");
        Set<Position> positions=new HashSet<>();
        for(Entry entry:entries)if(!positions.add(entry.position))throw new IllegalArgumentException("Dva požadavky na stejný blok.");
    }
    public Blueprint display(int alpha,boolean shown){return new Blueprint(id,owner,name,dimension,alpha,shown,entries,design,paused,viewMask);}
    public Blueprint rename(String value){return new Blueprint(id,owner,value,dimension,opacity,visible,entries,design,paused,viewMask);}
    public Blueprint pause(boolean value){return new Blueprint(id,owner,name,dimension,opacity,visible,entries,design,value,viewMask);}
    public Blueprint filter(int mask){return new Blueprint(id,owner,name,dimension,opacity,visible,entries,design,paused,mask);}
    public Map<String,Integer> materials(){
        Map<String,Integer> result=new TreeMap<>();
        for(Entry entry:entries)if(!entry.clear())result.merge(entry.state.split("\\[",2)[0],1,Integer::sum);
        return result;
    }
}
