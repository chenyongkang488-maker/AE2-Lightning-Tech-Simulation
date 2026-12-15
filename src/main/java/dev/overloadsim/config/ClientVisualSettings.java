package dev.overloadsim.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Physical client preferences. Never used for machine validation or laser routing. */
public final class ClientVisualSettings {
    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue RENDER_RINGS;

    static {
        var builder = new ModConfigSpec.Builder();
        builder.push("rendering");
        RENDER_RINGS = builder.comment(
                "Render formed constraint, enhancement, burst and focus matrices as a single model.",
                "Disable to show the original blocks without burst arcs. Lasers and processing remain active.",
                "关闭后，约束、强化、爆发、聚焦矩阵显示原方块，隐藏爆发电弧。激光和加工不受影响。")
                .define("renderFormedRingMatrices", true);
        builder.pop();
        SPEC = builder.build();
    }

    public static boolean renderFormedRingMatrices() {
        return !SPEC.isLoaded() || RENDER_RINGS.get();
    }

    private ClientVisualSettings() {}
}
