package dev.overloadsim.core;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Opt-in stream and render diagnostics. Disabled by default, no packet or save data. */
public final class BeamTrace {
    public static final boolean ENABLED = Boolean.getBoolean("overload_sim.traceBeams");
    private static final Logger LOG = LoggerFactory.getLogger("overload_sim.beams");
    private BeamTrace() {}

    public static void record(String phase, long tick, Object position, long power, long expiry, int count) {
        LOG.info("BEAM {} tick={} at={} power={} until={} count={}", phase, tick, position, power, expiry, count);
    }
}
