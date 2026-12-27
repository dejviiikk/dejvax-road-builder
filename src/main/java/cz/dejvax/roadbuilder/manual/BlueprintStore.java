package cz.dejvax.roadbuilder.manual;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** One bounded, versioned file per world. Failed writes never mutate the in-memory collection. */
public final class BlueprintStore {
    private static final Gson JSON=new GsonBuilder().setPrettyPrinting().create();
    private record Document(int schema,List<Blueprint> projects,Map<UUID,UUID> selected) {}
    private final Path file;
    private List<Blueprint> projects;
    private Map<UUID,UUID> selected;
    private int schema=2;
    public BlueprintStore(Path file) throws IOException {
        this.file=file;
        if(Files.exists(file)) {
            if(Files.size(file)>96_000_000)throw new IOException("Soubor projektů překračuje limit.");
            try(var reader=Files.newBufferedReader(file,StandardCharsets.UTF_8)) {
                Document doc=JSON.fromJson(reader,Document.class);
                if(doc==null || (doc.schema!=1&&doc.schema!=2) || doc.projects==null || doc.selected==null)throw new IOException("Nepodporovaný nebo neúplný formát projektů.");
                schema=doc.schema;
                validate(doc.projects,doc.selected);projects=List.copyOf(doc.projects);selected=Map.copyOf(doc.selected);
            } catch(RuntimeException e) {throw new IOException("Projekty nelze načíst; původní soubor zůstává zachován.",e);}
        } else {projects=List.of();selected=Map.of();}
    }
    public List<Blueprint> owned(UUID owner){return projects.stream().filter(p->p.owner().equals(owner)).toList();}
    public List<Blueprint> all(){return projects;}
    public Blueprint selected(UUID owner){UUID id=selected.get(owner);return projects.stream().filter(p->p.id().equals(id)&&p.owner().equals(owner)).findFirst().orElse(null);}
    public Blueprint find(UUID owner,String name){return owned(owner).stream().filter(p->p.name().equalsIgnoreCase(name)).findFirst().orElseThrow(()->new IllegalArgumentException("Projekt nebyl nalezen: "+name));}
    public void add(Blueprint p) throws IOException {
        if(owned(p.owner()).size()>=16)throw new IllegalArgumentException("Nejvýše 16 projektů na hráče.");
        if(owned(p.owner()).stream().anyMatch(x->x.name().equalsIgnoreCase(p.name())))throw new IllegalArgumentException("Projekt s tímto názvem už existuje.");
        var list=new ArrayList<>(projects);list.add(p);var selections=new HashMap<>(selected);selections.put(p.owner(),p.id());commit(list,selections);
    }
    public void select(UUID owner,UUID id)throws IOException {
        if(projects.stream().noneMatch(p->p.id().equals(id)&&p.owner().equals(owner)))throw new IllegalArgumentException("Cizí nebo chybějící projekt.");
        var selections=new HashMap<>(selected);selections.put(owner,id);commit(projects,selections);
    }
    public void update(Blueprint p)throws IOException {
        var list=new ArrayList<>(projects);int index=-1;
        for(int i=0;i<list.size();i++)if(list.get(i).id().equals(p.id())&&list.get(i).owner().equals(p.owner()))index=i;
        if(index<0)throw new IllegalArgumentException("Projekt neexistuje.");list.set(index,p);commit(list,selected);
    }
    public void delete(UUID owner,UUID id)throws IOException {
        if(projects.stream().noneMatch(p->p.id().equals(id)&&p.owner().equals(owner)))throw new IllegalArgumentException("Cizí nebo chybějící projekt.");
        var list=projects.stream().filter(p->!p.id().equals(id)).toList();var selections=new HashMap<>(selected);selections.remove(owner,id);commit(list,selections);
    }
    private static void validate(List<Blueprint> list,Map<UUID,UUID> selected) {
        if(list.size()>128 || list.stream().mapToInt(p->p.entries().size()).sum()>500_000)throw new IllegalArgumentException("Svět smí obsahovat 128 projektů a 500 000 požadavků celkem.");
        Set<UUID> ids=new HashSet<>();Set<String> names=new HashSet<>();Map<UUID,Integer> owners=new HashMap<>();
        for(Blueprint p:list) {
            if(!ids.add(p.id()) || !names.add(p.owner()+":"+p.name().toLowerCase(Locale.ROOT)) || owners.merge(p.owner(),1,Integer::sum)>16)throw new IllegalArgumentException("Duplicitní projekt nebo překročený limit.");
        }
        if(selected.size()>128)throw new IllegalArgumentException("Příliš mnoho výběrů.");
        for(var e:selected.entrySet())if(list.stream().noneMatch(p->p.id().equals(e.getValue())&&p.owner().equals(e.getKey())))throw new IllegalArgumentException("Výběr odkazuje na cizí nebo neexistující projekt.");
    }
    private void commit(List<Blueprint> list,Map<UUID,UUID> selections)throws IOException {
        validate(list,selections);Files.createDirectories(file.toAbsolutePath().getParent());
        Path temp=file.resolveSibling(file.getFileName()+".tmp");
        String encoded=JSON.toJson(new Document(2,list,selections));
        if(encoded.getBytes(StandardCharsets.UTF_8).length>96_000_000)throw new IOException("Soubor projektů překračuje 96 MB; zmenši počet projektů.");
        Files.writeString(temp,encoded,StandardCharsets.UTF_8);
        Path backup=file.resolveSibling(file.getFileName()+".v1.bak");
        if(schema==1&&Files.exists(file)&&!Files.exists(backup))Files.copy(file,backup);
        try {Files.move(temp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
        catch(AtomicMoveNotSupportedException e){Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING);}
        projects=List.copyOf(list);selected=Map.copyOf(selections);schema=2;
    }
}
