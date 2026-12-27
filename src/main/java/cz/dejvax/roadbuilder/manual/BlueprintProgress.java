package cz.dejvax.roadbuilder.manual;

import java.util.*;
import java.util.function.Function;

public final class BlueprintProgress {
    public enum Status { COMPLETE, MISSING, WRONG, OBSTRUCTED, UNLOADED }
    public record Summary(int total,int complete,int missing,int wrong,int obstructed,int unloaded,int sections,int completeSections) {}
    public static Status classify(boolean loaded,boolean expectedAir,boolean matches,boolean actualAir,boolean replaceable,boolean knownMaterial) {
        if(!loaded)return Status.UNLOADED;
        if(matches)return Status.COMPLETE;
        if(expectedAir)return actualAir?Status.COMPLETE:Status.OBSTRUCTED;
        if(actualAir || replaceable)return Status.MISSING;
        return knownMaterial?Status.WRONG:Status.OBSTRUCTED;
    }
    public static Summary count(Blueprint p,Function<Blueprint.Entry,Status> status) {
        int[] counts=new int[Status.values().length];Map<String,Boolean> sections=new HashMap<>();int targets=0;
        for(var e:p.entries()) {
            Status s=status.apply(e);
            if(!e.clear())targets++;
            if(!e.clear()||s!=Status.COMPLETE)counts[s.ordinal()]++;
            sections.merge(e.position().section(),s==Status.COMPLETE,(a,b)->a&&b);
        }
        return new Summary(targets,counts[0],counts[1],counts[2],counts[3],counts[4],sections.size(),(int)sections.values().stream().filter(Boolean::booleanValue).count());
    }
    private BlueprintProgress() {}
}
