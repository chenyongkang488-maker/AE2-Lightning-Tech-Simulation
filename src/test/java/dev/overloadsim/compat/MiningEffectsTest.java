package dev.overloadsim.compat;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import static org.junit.jupiter.api.Assertions.*;

/** Inspect both sides without booting a physical client or applying the mixin to the test JVM. */
class MiningEffectsTest {
    private static List<String> calls(String type, String method) throws IOException {
        var node = new ClassNode();
        try (var in = MiningEffectsTest.class.getResourceAsStream("/dev/overloadsim/" + type + ".class")) {
            assertNotNull(in);
            new ClassReader(in).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        var code = node.methods.stream().filter(m -> m.name.equals(method)).findFirst().orElseThrow();
        var calls = new ArrayList<String>();
        for (var op : code.instructions) if (op instanceof MethodInsnNode call) calls.add(call.name);
        return calls;
    }

    @Test void chargeStillHasOneParticleAndDoesNotReadMiningInput() throws IOException {
        var effects = calls("client/CoilClient", "effects");
        assertEquals(1, effects.stream().filter("addParticle"::equals).count());
        assertTrue(effects.contains("isUsingItem"));
        assertFalse(effects.contains("ready"));
        assertFalse(effects.contains("isDown"));
        assertTrue(calls("client/CoilClient", "suppressSwing").contains("setSwingHand"));
    }

    @Test void paidBreakNoLongerBroadcastsTheSpark() throws IOException {
        var commit = calls("mixin/CoilMiningCommitMixin", "commit");
        assertEquals(1, commit.stream().filter("tryConsume"::equals).count());
        assertFalse(commit.contains("spark"));
        assertFalse(commit.contains("sendParticles"));
        assertTrue(calls("tool/CoilMining", "afterTerrain").contains("spark"));
        assertTrue(calls("tool/ResonanceCoilItem", "hurtEnemy").contains("spark"));
    }
}
