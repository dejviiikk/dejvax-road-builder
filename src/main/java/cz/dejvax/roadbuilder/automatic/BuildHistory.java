package cz.dejvax.roadbuilder.automatic;

import com.google.gson.Gson;
import cz.dejvax.roadbuilder.manual.Blueprint;
import java.io.*;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Durable write-ahead intents. Recovery compares exact states; no blindly replayed world writes. */
public final class BuildHistory {
    public record Build(UUID id,UUID owner,String dimension,String status,List<Blueprint.Entry> entries) {
        public Build { Objects.requireNonNull(id);Objects.requireNonNull(owner);Objects.requireNonNull(dimension);Objects.requireNonNull(status);entries=List.copyOf(entries);if(entries.isEmpty()||entries.size()>40000)throw new IllegalArgumentException("history size"); }
        public Build status(String value){return new Build(id,owner,dimension,value,entries);}
    }
    private record Document(int schema,List<Build> builds){}
    private final Path file;
    private List<Build> builds=List.of();
    public BuildHistory(Path file)throws IOException {
        this.file=file;
        if(Files.exists(file))try{
            if(Files.size(file)>96_000_000)throw new IOException("history limit");
            var doc=new Gson().fromJson(Files.readString(file),Document.class);
            if(doc==null||doc.schema!=1||doc.builds==null)throw new IOException("history format");
            validate(doc.builds);builds=List.copyOf(doc.builds);
        }catch(RuntimeException e){throw new IOException("Cannot read automatic history; original file preserved",e);}
    }
    private static void validate(List<Build> list){
        if(list.size()>64||list.stream().mapToInt(b->b.entries.size()).sum()>500000)throw new IllegalArgumentException("history_full");
        Set<UUID> ids=new HashSet<>();for(var b:list)if(!ids.add(b.id))throw new IllegalArgumentException("duplicate history");
    }
    public List<Build> all(){return builds;}
    public List<Build> owned(UUID owner){return builds.stream().filter(b->b.owner.equals(owner)).toList();}
    public void put(Build build)throws IOException {
        var next=new ArrayList<>(builds);next.removeIf(b->b.id.equals(build.id));next.add(build);validate(next);
        Files.createDirectories(file.getParent());Path temp=file.resolveSibling(file.getFileName()+".tmp");
        byte[] bytes=new Gson().toJson(new Document(1,next)).getBytes(StandardCharsets.UTF_8);
        try(var channel=FileChannel.open(temp,StandardOpenOption.CREATE,StandardOpenOption.TRUNCATE_EXISTING,StandardOpenOption.WRITE)){
            var buffer=java.nio.ByteBuffer.wrap(bytes);while(buffer.hasRemaining())channel.write(buffer);channel.force(true);
        }
        // If atomic replacement is unavailable, refuse further world changes.
        Files.move(temp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);builds=List.copyOf(next);
    }
}
