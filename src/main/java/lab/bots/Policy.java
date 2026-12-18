package lab.bots;

import java.util.*;

public record Policy(boolean restricted, boolean admin, String owner, Set<String> linked) {
    public boolean bypass() { return !restricted || admin || owner == null; }
    public boolean controls(String target) { return bypass() || owner.equals(target) || linked.contains(target); }
    public boolean hasSlot(int limit, long active) { return bypass() || limit < 0 || active < limit; }
    public Collection<String> suggestions(Collection<String> original) {

        Set<String> result = new LinkedHashSet<>();
        if (admin || !restricted) result.addAll(original);
        if (owner != null) { result.add(owner); result.addAll(linked); }
        return result;
    }
    public static boolean validLimit(int n) { return n >= -1; }
}
