package dev.overloadsim.core;

/** Per-client-emitter deadline only. Geometry always comes from the latest complete sync. */
public final class BeamDisplayWindow {
    private static final int GRACE = 10;
    private static final int LEASE = 22;
    private long expiry, deadline;

    public void receive(long now, long until, boolean emitting) {
        if (!emitting || until <= 0) {
            clear();
            return;
        }
        if (expiry == until) return;
        expiry = until;
        // A clock correction must not turn a single update into a permanent beam.
        deadline = Math.min(add(until, GRACE), add(now, LEASE + GRACE));
        if (now >= deadline) deadline = 0;
    }

    public boolean visible(long now) {
        if (now >= deadline) deadline = 0;
        return deadline != 0;
    }

    public void clear() {
        expiry = deadline = 0;
    }

    private static long add(long tick, int delta) {
        return tick > Long.MAX_VALUE - delta ? Long.MAX_VALUE : tick + delta;
    }
}
