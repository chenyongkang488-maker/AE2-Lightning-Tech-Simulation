package dev.overloadsim.mixin;

import com.moakiee.ae2lt.menu.hub.DeviceHubMenu;
import dev.overloadsim.compat.CoilHubAccess;
import org.spongepowered.asm.mixin.Mixin;

/** Use the upstream implementation directly, without linking it on legacy builds. */
@Mixin(value = DeviceHubMenu.class, remap = false)
public abstract class EquipmentMenuMixin implements CoilHubAccess.EquipmentMenu {}
