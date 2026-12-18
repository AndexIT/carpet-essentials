package lab.bots;

import java.util.*;

/** Server thread only. The rule gates expiry, never observation. */
final class LogoutTimers {
    private final Map<UUID,Long> absent=new HashMap<>();
    boolean due(UUID owner,boolean present,boolean enabled,int seconds,long now) {
        if(present) { login(owner); return false; }
        long start=absent.computeIfAbsent(owner, ignored -> now);
        return enabled && now-start>=seconds*1_000_000_000L;
    }
    void login(UUID owner) { absent.remove(owner); }
    void retain(Collection<UUID> owners) {
        if(!absent.isEmpty()) absent.keySet().retainAll(new HashSet<>(owners));
    }
    void clear() { absent.clear(); }
}
