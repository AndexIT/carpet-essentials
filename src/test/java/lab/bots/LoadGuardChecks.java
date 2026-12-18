package lab.bots;

import java.time.Duration;

final class LoadGuardChecks {
    private static final long SECOND = Duration.ofSeconds(1).toNanos();

    static void run() {
        LoadGuard guard = new LoadGuard();
        expect(guard, 55, 55, 0, false);
        expect(guard, 59, 55, 9 * SECOND, false);
        expect(guard, 54, 55, 9 * SECOND + 1, false);
        expect(guard, 60, 55, 10 * SECOND, false);
        expect(guard, 60, 55, 20 * SECOND - 1, false);
        expect(guard, 60, 55, 20 * SECOND, true);

        expect(guard, 49, 55, 21 * SECOND, true);
        expect(guard, 50, 55, 35 * SECOND, true);
        expect(guard, 49, 55, 36 * SECOND, true);
        expect(guard, 49, 55, 51 * SECOND - 1, true);
        expect(guard, 49, 55, 51 * SECOND, false);

        expect(guard, 65, 55, 52 * SECOND, false);
        expect(guard, 65, 60, 62 * SECOND, false);
        expect(guard, 65, 60, 72 * SECOND, true);
        expect(guard, 49, 60, 73 * SECOND, true);
        guard.reset();
        expect(guard, 65, 60, 88 * SECOND, false);
        guard.reset();
        expect(guard, 65, 60, 98 * SECOND, false);
        expect(guard, 65, 60, 108 * SECOND, true);
    }

    private static void expect(LoadGuard guard, double mspt, int threshold, long now, boolean blocked) {
        if (guard.sample(mspt, threshold, now) != blocked || guard.blocked() != blocked) {
            throw new AssertionError("Expected blocked=" + blocked + " at " + now + " ns");
        }
    }
}
