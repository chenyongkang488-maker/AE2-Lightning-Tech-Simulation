package dev.overloadsim.core;

import dev.overloadsim.laser.LaserKind;
import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RingDisplayTest {
    @Test void onlyTheFourFlatMatricesAreOptional() {
        var rings = EnumSet.of(LaserKind.CONSTRAINT, LaserKind.ENHANCEMENT, LaserKind.BURST, LaserKind.FOCUS);
        for (var kind : LaserKind.values()) assertEquals(rings.contains(kind), kind.isRingMatrix(), kind.name());
    }

    @Test void switchingShellAcrossAChunkBoundaryOnlyReleasesItsOwnFrames() {
        var registry = new ReceiverShellRegistry();
        var ring = new Object();
        var other = new Object();
        var cells = Set.of(new ReceiverShellRegistry.Point(16, 66, 0), new ReceiverShellRegistry.Point(14, 66, 0));
        registry.replace(other, 18, 64, 4, Set.of(new ReceiverShellRegistry.Point(19, 64, 4)));
        for (int i = 0; i < 3; i++) {
            assertEquals(cells, registry.replace(ring, 15, 64, 0, cells));
            assertTrue(registry.owns(ring, 15, 64, 0));
            assertEquals(cells, registry.remove(ring, 15, 64, 0));
            assertFalse(registry.hidden(16, 66, 0));
            assertTrue(registry.hidden(19, 64, 4));
        }
        registry.replace(ring, 15, 64, 0, cells);
        assertEquals(cells, registry.unloadChunk(0, 0));
        assertTrue(registry.hidden(19, 64, 4));
    }
}
