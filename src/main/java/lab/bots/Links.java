package lab.bots;

import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Persistent ownership registry. Canonical spelling and isolated identities survive reassignment. */
final class Links {
    private static final String ISOLATED = "carpetlab:isolated";
    private static final Gson JSON = new Gson();
    private final Path file;
    private Map<String,Set<String>> entries = new LinkedHashMap<>();
    Links(Path file) throws IOException {
        this.file = file;
        if (Files.notExists(file)) return;
        try (Reader in = Files.newBufferedReader(file)) {
            var data = JSON.fromJson(in, new TypeToken<Map<String,Set<String>>>() {});
            if (data == null) throw new IOException("Missing link map");
            data.forEach((name, bots) -> entries.put(name, Set.copyOf(bots)));
        } catch (RuntimeException bad) {
            throw new IOException("Invalid link map", bad);
        }
    }
    Set<String> get(String owner) { return entries.getOrDefault(owner, Set.of()); }
    Set<String> allNames() {
        var result=new TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
        entries.values().forEach(result::addAll);
        return result;
    }
    boolean reserved(String bot) {
        return entries.values().stream().flatMap(Set::stream).anyMatch(bot::equalsIgnoreCase);
    }
    boolean change(String owner, String bot, boolean add) throws IOException {
        var names = new TreeSet<>(get(owner));
        if (!(add ? names.add(bot) : names.remove(bot))) return false;
        var updated = new LinkedHashMap<>(entries);
        if (names.isEmpty()) updated.remove(owner);
        else updated.put(owner,Set.copyOf(names));
        persist(updated);
        return true;
    }

    Optional<String> ownerOf(String bot) {
        return entries.entrySet().stream().filter(entry -> !entry.getKey().equals(ISOLATED))
            .filter(entry -> entry.getValue().stream().anyMatch(bot::equalsIgnoreCase))
            .map(Map.Entry::getKey).findFirst();
    }

    String canonical(String bot) {
        return entries.values().stream().flatMap(Set::stream).filter(bot::equalsIgnoreCase).findFirst().orElse(bot);
    }

    boolean isolated(String bot) {
        return get(ISOLATED).stream().anyMatch(bot::equalsIgnoreCase);
    }

    void assign(String owner, String bot) throws IOException {
        assign(owner, bot, false);
    }

    void assign(String owner, String bot, boolean isolate) throws IOException {
        var updated = new LinkedHashMap<>(entries);
        String original=canonical(bot);
        updated.replaceAll((id, names) -> {
            if (id.equals(ISOLATED)) return names;
            var clean = new TreeSet<>(names);
            clean.removeIf(original::equalsIgnoreCase);
            return Set.copyOf(clean);
        });
        updated.values().removeIf(Set::isEmpty);
        var names = new TreeSet<>(updated.getOrDefault(owner, Set.of()));
        names.add(original);
        updated.put(owner, Set.copyOf(names));
        if (isolate) {
            var isolated = new TreeSet<>(get(ISOLATED));
            isolated.add(original);
            updated.put(ISOLATED, Set.copyOf(isolated));
        }
        persist(updated);
    }

    private void persist(Map<String,Set<String>> updated) throws IOException {
        Path tmp = Files.createTempFile(file.getParent(),"links-", ".tmp");
        try {
            Files.writeString(tmp, JSON.toJson(updated));
            Files.move(tmp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
            entries = updated;
        } finally { Files.deleteIfExists(tmp); }
    }
}
