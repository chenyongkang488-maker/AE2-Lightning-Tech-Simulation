package dev.overloadsim.compat;

import org.junit.jupiter.api.Test;

import static dev.overloadsim.compat.MachineRecipeBook.machineOnly;
import static org.junit.jupiter.api.Assertions.*;

class MachineRecipeBookTest {
    @Test void addonMachinesAlsoAcceptPackRecipes() {
        for (String name : new String[]{"laser_resonance", "high_energy_workstation"}) {
            assertTrue(machineOnly("overload_sim", "overload_sim", name));
            assertTrue(machineOnly("other_pack", "overload_sim", name));
        }
    }

    @Test void sharedTypesAreScopedToOurRecipeIds() {
        for (String name : new String[]{"lightning_assembly", "lightning_simulation", "overload_processing"}) {
            assertTrue(machineOnly("overload_sim", "ae2lt", name));
            assertFalse(machineOnly("other_pack", "ae2lt", name));
            assertFalse(machineOnly("ae2lt", "ae2lt", name));
        }
    }

    @Test void replacementsAndOtherTypesStayInTheBook() {
        assertFalse(machineOnly("overload_sim", "minecraft", "crafting"));
        assertFalse(machineOnly("overload_sim", "ae2lt", "other"));
        assertFalse(machineOnly("overload_sim", "other", "lightning_assembly"));
        assertFalse(machineOnly("overload_sim", "overload_sim", "other"));
    }
}
