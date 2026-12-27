package cz.dejvax.roadbuilder.manual;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class BlueprintStoreTest {
    @TempDir Path temp;
    final UUID owner=UUID.randomUUID();
    Blueprint project(String name){return new Blueprint(UUID.randomUUID(),owner,name,"minecraft:overworld",40,true,List.of(
        new Blueprint.Entry(new Blueprint.Position(0,64,0),"minecraft:gray_concrete",Blueprint.Role.SURFACE,"minecraft:dirt"),
        new Blueprint.Entry(new Blueprint.Position(0,65,0),"minecraft:air",Blueprint.Role.CLEARANCE),
        new Blueprint.Entry(new Blueprint.Position(16,64,0),"minecraft:stone_bricks",Blueprint.Role.SURFACE)) );}
    @Test void severalProjectsAndSelectedProjectSurviveFreshStoreInstance()throws Exception {
        Path file=temp.resolve("nested/projects.json");var store=new BlueprintStore(file);var a=project("Městská ulice");var b=project("Obchvat");
        store.add(a);store.add(b);store.select(owner,a.id());store.update(a.display(65,false));
        var reloaded=new BlueprintStore(file);
        assertEquals(2,reloaded.owned(owner).size());assertEquals(a.id(),reloaded.selected(owner).id());
        assertEquals(65,reloaded.selected(owner).opacity());assertFalse(reloaded.selected(owner).visible());
        assertEquals("minecraft:dirt",reloaded.selected(owner).entries().getFirst().original());
    }
    @Test void anotherOwnerCannotSelectDeleteOrReadByName()throws Exception {
        var store=new BlueprintStore(temp.resolve("projects.json"));var p=project("A");store.add(p);UUID other=UUID.randomUUID();
        assertTrue(store.owned(other).isEmpty());assertNull(store.selected(other));
        assertThrows(IllegalArgumentException.class,()->store.find(other,"A"));
        assertThrows(IllegalArgumentException.class,()->store.select(other,p.id()));
        assertThrows(IllegalArgumentException.class,()->store.delete(other,p.id()));
        assertEquals(p,store.selected(owner));
    }
    @Test void duplicatesAreRejectedWithoutChangingSave()throws Exception {
        Path file=temp.resolve("projects.json");var store=new BlueprintStore(file);store.add(project("Road"));String saved=Files.readString(file);
        assertThrows(IllegalArgumentException.class,()->store.add(project("road")));
        assertEquals(saved,Files.readString(file));assertEquals(1,store.owned(owner).size());
    }
    @Test void corruptOrUnknownSchemaNeverOverwritesSave()throws Exception {
        Path file=temp.resolve("projects.json");Files.writeString(file,"{ broken");
        assertThrows(java.io.IOException.class,()->new BlueprintStore(file));assertEquals("{ broken",Files.readString(file));
        Files.writeString(file,"{\"schema\":17,\"projects\":[],\"selected\":{}}");
        assertThrows(java.io.IOException.class,()->new BlueprintStore(file));assertTrue(Files.readString(file).contains("17"));
    }
    @Test void diskWriteFailureDoesNotPublishUnsavedProjectInMemory()throws Exception {
        Path parent=temp.resolve("bad");var store=new BlueprintStore(parent.resolve("projects.json"));Files.writeString(parent,"not a directory");
        assertThrows(java.io.IOException.class,()->store.add(project("Unsaved")));assertTrue(store.owned(owner).isEmpty());
    }
    @Test void deletionPreservesWorldIndependentTemplateForOtherProject()throws Exception {
        Path file=temp.resolve("projects.json");var store=new BlueprintStore(file);var a=project("A");var b=project("B");store.add(a);store.add(b);
        store.delete(owner,a.id());assertEquals(b.id(),store.selected(owner).id());store.delete(owner,b.id());assertNull(new BlueprintStore(file).selected(owner));
    }
    @Test void limitsAndDuplicatePositionsAreEnforced()throws Exception {
        assertThrows(IllegalArgumentException.class,()->project("../outside"));
        var p=project("A");assertThrows(IllegalArgumentException.class,()->new Blueprint(p.id(),owner,p.name(),p.dimension(),0,true,p.entries()));
        assertThrows(IllegalArgumentException.class,()->new Blueprint(p.id(),owner,p.name(),p.dimension(),40,true,List.of(p.entries().getFirst(),p.entries().getFirst())));
        var store=new BlueprintStore(temp.resolve("projects.json"));for(int i=0;i<16;i++)store.add(project("Road "+i));
        assertThrows(IllegalArgumentException.class,()->store.add(project("17")));
    }
    @Test void materialTotalsIgnoreClearanceAndGroupStateProperties() {
        var p=new Blueprint(UUID.randomUUID(),owner,"Road","minecraft:overworld",40,true,List.of(
            new Blueprint.Entry(new Blueprint.Position(0,0,0),"minecraft:oak_stairs[facing=north]",Blueprint.Role.SURFACE),
            new Blueprint.Entry(new Blueprint.Position(1,0,0),"minecraft:oak_stairs[facing=east]",Blueprint.Role.SURFACE),
            new Blueprint.Entry(new Blueprint.Position(0,1,0),"minecraft:air",Blueprint.Role.CLEARANCE)));
        assertEquals(Map.of("minecraft:oak_stairs",2),p.materials());
    }
    @Test void statusDistinguishesWrongMaterialObstructionAndUnload() {
        assertEquals(BlueprintProgress.Status.UNLOADED,BlueprintProgress.classify(false,false,false,false,false,true));
        assertEquals(BlueprintProgress.Status.COMPLETE,BlueprintProgress.classify(true,false,true,false,false,true));
        assertEquals(BlueprintProgress.Status.MISSING,BlueprintProgress.classify(true,false,false,true,true,false));
        assertEquals(BlueprintProgress.Status.WRONG,BlueprintProgress.classify(true,false,false,false,false,true));
        assertEquals(BlueprintProgress.Status.OBSTRUCTED,BlueprintProgress.classify(true,false,false,false,false,false));
        assertEquals(BlueprintProgress.Status.OBSTRUCTED,BlueprintProgress.classify(true,true,false,false,false,true));
    }
    @Test void completionIsRecomputedAndSectionsNeedEveryRequirement() {
        var p=project("A");var s=BlueprintProgress.count(p,e->e.position().x()==16?BlueprintProgress.Status.UNLOADED:BlueprintProgress.Status.COMPLETE);
        assertEquals(2,s.total());assertEquals(1,s.complete());assertEquals(1,s.unloaded());assertEquals(2,s.sections());assertEquals(1,s.completeSections());
        assertEquals(0,BlueprintProgress.count(p,e->BlueprintProgress.Status.WRONG).completeSections());
        assertEquals(2,BlueprintProgress.count(p,e->BlueprintProgress.Status.COMPLETE).completeSections());
    }
    @Test void legacySchemaMigratesWithoutLosingEntriesAndKeepsOriginalBackup()throws Exception {
        Path file=temp.resolve("projects.json");var p=project("Legacy");
        var json=new com.google.gson.Gson();
        String old="{\"schema\":1,\"projects\":["+json.toJson(p).replace(",\"paused\":false,\"viewMask\":14","")+"],\"selected\":{\""+owner+"\":\""+p.id()+"\"}}";
        Files.writeString(file,old);var store=new BlueprintStore(file);var loaded=store.selected(owner);
        assertNull(loaded.design());assertEquals(14,loaded.viewMask());assertEquals(p.entries(),loaded.entries());
        store.update(loaded.rename("Renamed").pause(true).filter(3));
        assertEquals(old,Files.readString(temp.resolve("projects.json.v1.bak")));
        var restored=new BlueprintStore(file).selected(owner);assertEquals(p.entries(),restored.entries());assertTrue(restored.paused());assertEquals(3,restored.viewMask());assertEquals("Renamed",restored.name());
    }
    @Test void designRecipeSurvivesPersistenceAndDisplayUpdates()throws Exception {
        var p=project("Editable");var design=new Blueprint.Design(List.of(new cz.dejvax.roadbuilder.road.RoadPlanner.Route(List.of(new cz.dejvax.roadbuilder.road.RoadPlanner.Point(0,64,0),new cz.dejvax.roadbuilder.road.RoadPlanner.Point(20,66,8)),cz.dejvax.roadbuilder.road.RoadSettings.preset("city"),cz.dejvax.roadbuilder.road.RoadOptions.defaults())),Map.of("asphalt","minecraft:stone"),8);
        p=new Blueprint(p.id(),p.owner(),p.name(),p.dimension(),p.opacity(),true,p.entries(),design,false,14);
        Path file=temp.resolve("projects.json");var store=new BlueprintStore(file);store.add(p);store.update(p.pause(true).filter(1).display(75,false));
        var actual=new BlueprintStore(file).selected(owner);assertEquals(design,actual.design());assertEquals(p.entries(),actual.entries());assertTrue(actual.paused());assertEquals(1,actual.viewMask());
    }
}
