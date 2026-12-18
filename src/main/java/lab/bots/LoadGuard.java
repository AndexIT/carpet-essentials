package lab.bots;

import java.util.concurrent.TimeUnit;

/** Tracks sustained server load on a single server thread. */
final class LoadGuard {
    private static final long BLOCK_DELAY = TimeUnit.SECONDS.toNanos(10);
    private static final long RECOVERY_DELAY = TimeUnit.SECONDS.toNanos(15);
    private static final double RECOVERY_MARGIN = 5.0;

    private boolean blocked;
    private boolean timing;
    private long startedAt;
    private int sampledThreshold;

    boolean sample(double averageMspt, int highThreshold, long nowNanos) {
        if (sampledThreshold != highThreshold) {
            timing = false;
            sampledThreshold = highThreshold;
        }

        boolean qualifies = blocked
            ? averageMspt < highThreshold - RECOVERY_MARGIN
            : averageMspt >= highThreshold;
        if (!qualifies) {
            timing = false;
        } else if (!timing) {
            timing = true;
            startedAt = nowNanos;
        } else if (nowNanos - startedAt >= (blocked ? RECOVERY_DELAY : BLOCK_DELAY)) {
            blocked = !blocked;
            timing = false;
        }
        return blocked;
    }

    boolean blocked() {
        return blocked;
    }

    void reset() {
        blocked = false;
        timing = false;
    }
}
