package lab.bots;

import java.lang.ref.WeakReference;
import java.util.*;
import java.util.function.*;

/** Keep at most eight recent connections alive for one minute. After that
 * recovery is possible only if another component still retains the player. */
final class Deferred<T> {
    private record Entry<T>(WeakReference<T> ref,long at) {}
    private final LinkedHashMap<UUID,Entry<T>> entries=new LinkedHashMap<>();
    private final LinkedHashMap<UUID,T> recent=new LinkedHashMap<>();
    void join(UUID id) { entries.remove(id); recent.remove(id); }
    void clear() { entries.clear(); recent.clear(); }
    void add(UUID id,T player,long now) {
        join(id);
        entries.put(id,new Entry<>(new WeakReference<>(player),now));
        recent.put(id,player);
        if(recent.size()>8) recent.pollFirstEntry();
    }
    void tick(long now,boolean enabled,Predicate<UUID> online,Consumer<T> complete) {
        if(entries.isEmpty()) return;
        recent.keySet().removeIf(id -> now-entries.get(id).at()>=60_000_000_000L);
        entries.values().removeIf(e -> e.ref().get()==null);
        if(!enabled) return;
        for(UUID id:List.copyOf(entries.keySet())) {
            Entry<T> entry=entries.get(id);
            if(entry==null) continue;
            T bot=entry.ref().get();
            join(id);
            if(bot!=null && !online.test(id)) complete.accept(bot);
        }
    }
}
