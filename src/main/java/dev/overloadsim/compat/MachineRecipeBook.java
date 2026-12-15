package dev.overloadsim.compat;

import dev.overloadsim.OverloadSimulation;

/** Machine-only recipes have no vanilla crafting menu. Their JEI views use RecipeManager directly. */
public final class MachineRecipeBook {
    private MachineRecipeBook() {}

    public static boolean machineOnly(String recipeNamespace, String typeNamespace, String typePath) {
        if (OverloadSimulation.ID.equals(typeNamespace)) {
            return switch (typePath) {
                case "laser_resonance", "high_energy_workstation" -> true;
                default -> false;
            };
        }
        // AE2LT owns these types. Only handle the addon's recipes within them.
        return OverloadSimulation.ID.equals(recipeNamespace) && "ae2lt".equals(typeNamespace)
                && switch (typePath) {
                    case "lightning_assembly", "lightning_simulation", "overload_processing" -> true;
                    default -> false;
                };
    }
}
