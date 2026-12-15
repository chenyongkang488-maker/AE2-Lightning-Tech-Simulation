package dev.overloadsim.mixin;
import com.moakiee.ae2lt.menu.hub.DeviceHubHost;
import dev.overloadsim.compat.CoilHubAccess;
import dev.overloadsim.tool.CoilModules;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(value=DeviceHubHost.class,remap=false)
public class CoilHubHostMixin {
    // AE2LT 2.1.5 also queries other equipment wearers. Earlier builds pass Player.
    @Inject(method={"hasRailgun(Lnet/minecraft/world/entity/player/Player;)Z",
                    "hasRailgun(Lnet/minecraft/world/entity/LivingEntity;)Z"},
            at=@At("HEAD"), cancellable=true, require=1, allow=1)
    private static void coil(@Coerce LivingEntity wearer, CallbackInfoReturnable<Boolean> cir) {
        if (!(wearer instanceof Player player)) return;
        var stack = CoilHubAccess.weapon(player);
        if (CoilModules.isCoil(stack)) cir.setReturnValue(true);
    }
}
