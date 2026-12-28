package cz.dejvax.roadbuilder.automatic;

import java.util.*;
import static cz.dejvax.roadbuilder.automatic.AutomaticPlanner.*;

/** Conservative snapshot-only recognition. Ambiguous black surfaces stay protected. */
public final class VanillaRoadDetector {
    public static void recognize(int size,int[] heights,byte[] kinds) {
        boolean[] seen=new boolean[kinds.length];
        for(int start=0;start<kinds.length;start++) {
            if(seen[start]||kinds[start]!=UNCERTAIN)continue;
            var component=new ArrayList<Integer>();var queue=new ArrayDeque<Integer>();
            queue.add(start);seen[start]=true;
            int minX=size,minZ=size,maxX=0,maxZ=0,y=heights[start];boolean flat=true;
            while(!queue.isEmpty()) {
                int i=queue.remove(),x=i%size,z=i/size;component.add(i);
                minX=Math.min(minX,x);maxX=Math.max(maxX,x);minZ=Math.min(minZ,z);maxZ=Math.max(maxZ,z);
                flat&=heights[i]==y;
                for(int d:new int[]{-1,1,-size,size}) {
                    int next=i+d;
                    if(next<0||next>=kinds.length||Math.abs(next%size-x)+Math.abs(next/size-z)!=1||seen[next]||kinds[next]!=UNCERTAIN)continue;
                    seen[next]=true;queue.add(next);
                }
            }
            int width=maxX-minX+1,length=maxZ-minZ+1;
            boolean alongZ=length>=width;int narrow=Math.min(width,length),longSide=Math.max(width,length);
            // Only complete, flat strips with natural/known walkable shoulders on BOTH sides.
            // Squares, roofs, walls, isolated blocks, junctions and clipped strips remain uncertain.
            if(!flat||narrow<3||narrow>9||longSide<24||longSide<narrow*4||component.size()!=width*length)continue;
            boolean shoulders=true;
            for(int n=alongZ?minZ:minX;n<=(alongZ?maxZ:maxX);n++)for(int side:new int[]{-1,1}) {
                int x=alongZ?(side<0?minX-1:maxX+1):n,z=alongZ?n:(side<0?minZ-1:maxZ+1);
                if(x<0||z<0||x>=size||z>=size){shoulders=false;continue;}
                int i=z*size+x;
                if(kinds[i]!=FREE||heights[i]!=y)shoulders=false;
            }
            if(shoulders)for(int i:component)kinds[i]=ROAD;
        }
    }
    private VanillaRoadDetector(){}
}
