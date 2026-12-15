package dev.overloadsim.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BeamDisplayWindowTest {
    @Test void lateRenewalsOnAnUninterruptedRoute() {
        for (int delay : new int[]{0, 1, 2, 5, 10, 12, 14}) {
            var window = new BeamDisplayWindow();
            int oldMissing = 0, missing = 0;
            for (long start = 0; start < 2400; start += 40) {
                window.receive(start, start + 22, true);
                for (long now = start; now < start + 40; now++) {
                    if (now == start + 20 + delay) window.receive(now, start + 42, true);
                    if (now >= start + 22 && now < start + 20 + delay) oldMissing++;
                    if (!window.visible(now)) missing++;
                }
            }
            assertEquals(60 * Math.max(0, delay - 2), oldMissing);
            assertEquals(60 * Math.max(0, delay - 12), missing);
        }
    }

    @Test void duplicateSyncAndDrawingNeverRenewTheDeadline() {
        var window = new BeamDisplayWindow();
        assertFalse(window.visible(0));
        for (int tick = 0; tick < 50; tick++) {
            window.receive(tick, 22, true);
            for (int frame = 0; frame < 5; frame++) assertEquals(tick < 32, window.visible(tick));
        }
        assertFalse(window.visible(15));
        window.receive(51, 62, true);
        assertTrue(window.visible(51));
    }

    @Test void explicitEmptyOrDisabledAndDetachAreImmediate() {
        var window = new BeamDisplayWindow();
        window.receive(0, 22, true);
        assertTrue(window.visible(24));
        window.receive(24, 22, false);
        assertFalse(window.visible(24));
        window.receive(25, 47, true);
        assertTrue(window.visible(25));
        window.clear();
        assertFalse(window.visible(25));
        window.receive(25, 0, true);
        assertFalse(window.visible(25));
    }

    @Test void skewAndOverflowAreBounded() {
        var window = new BeamDisplayWindow();
        window.receive(100, Long.MAX_VALUE, true);
        window.receive(120, Long.MAX_VALUE, true);
        assertTrue(window.visible(131));
        assertFalse(window.visible(132));
        window.receive(140, 22, true);
        assertFalse(window.visible(140));
        window.receive(Long.MAX_VALUE - 2, Long.MAX_VALUE, true);
        assertTrue(window.visible(Long.MAX_VALUE - 1));
        assertFalse(window.visible(Long.MAX_VALUE));
    }
}
