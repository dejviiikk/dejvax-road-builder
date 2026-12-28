package cz.dejvax.roadbuilder.automatic;

import cz.dejvax.roadbuilder.manual.Blueprint;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class BuildHistoryTest {
    @TempDir Path temp;
    private BuildHistory.Build build(){return new BuildHistory.Build(UUID.randomUUID(),UUID.randomUUID(),"minecraft:overworld","BUILDING",List.of(new Blueprint.Entry(new Blueprint.Position(1,63,2),"dejvax_road_builder:asphalt_standard",Blueprint.Role.SURFACE,"minecraft:grass_block[snowy=false]")));}
    @Test void unfinishedIntentAndExactOriginalSurviveRestart()throws Exception{
        Path path=temp.resolve("history.json");var h=new BuildHistory(path);var b=build();h.put(b);assertEquals(List.of(b),new BuildHistory(path).all());h.put(b.status("UNDONE"));assertEquals("UNDONE",new BuildHistory(path).owned(b.owner()).getFirst().status());
    }
    @Test void unreadableHistoryIsPreserved()throws Exception{
        Path path=temp.resolve("history.json");Files.writeString(path,"{broken");assertThrows(java.io.IOException.class,()->new BuildHistory(path));assertEquals("{broken",Files.readString(path));
    }
    @Test void failedWriteNeverChangesInMemoryHistory()throws Exception{
        Path path=temp.resolve("history.json");var h=new BuildHistory(path);var b=build();h.put(b);Files.createDirectory(temp.resolve("history.json.tmp"));assertThrows(java.io.IOException.class,()->h.put(b.status("BUILT")));assertEquals("BUILDING",h.all().getFirst().status());
    }
}
