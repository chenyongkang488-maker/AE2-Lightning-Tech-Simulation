package dev.overloadsim.mixin;
import com.moakiee.ae2lt.menu.hub.DeviceHubMenu;
import dev.overloadsim.compat.CoilHubAccess;
import dev.overloadsim.tool.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(value=DeviceHubMenu.class,remap=false)
public class CoilHubMenuMixin implements CoilHubAccess.Configuration {
    @Shadow private int selectedTab;
    @Shadow private Player trackedPlayer;
    @Unique private ItemStack overloadSim$original=ItemStack.EMPTY;
    @Inject(method="<init>(ILnet/minecraft/world/entity/player/Inventory;I)V",at=@At("RETURN"))
    private void bind(int id,Inventory inv,int tab,CallbackInfo ci){overloadSim$original=CoilHubAccess.weapon(inv.player);}
    // AE2LT 2.1.5 also queries other equipment wearers. Earlier builds pass Player.
    @Inject(method={"findRailgun(Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/item/ItemStack;",
                    "findRailgun(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;"},
            at=@At("HEAD"), cancellable=true, require=1, allow=1)
    private static void coil(@Coerce LivingEntity wearer, CallbackInfoReturnable<ItemStack> cir) {
        if (!(wearer instanceof Player player)) return;
        var stack = CoilHubAccess.weapon(player);
        if (CoilModules.isCoil(stack)) cir.setReturnValue(stack);
    }
    @Inject(method="<init>(ILnet/minecraft/world/entity/player/Inventory;ILnet/minecraft/world/entity/LivingEntity;)V",
            at=@At("RETURN"), require=0)
    private void bindWearer(int id, Inventory inv, int tab, LivingEntity wearer, CallbackInfo ci) {
        if (wearer == inv.player) overloadSim$original = CoilHubAccess.weapon(inv.player);
    }
    @Unique private boolean overloadSim$personal() {
        return CoilHubAccess.isPersonal((DeviceHubMenu)(Object)this);
    }
    @Override public boolean overloadSim$configure(ServerPlayer p,int action,int value){
        if(!overloadSim$personal()||p!=trackedPlayer||!p.isAlive()||p.containerMenu!=(Object)this||selectedTab!=DeviceHubMenu.TAB_RAILGUN||CoilHubAccess.weapon(p)!=overloadSim$original)return false;
        return CoilConfiguration.apply(overloadSim$original,action,value);
    }
    @Inject(method={"toggleRailgunTerrain","toggleRailgunPvp","toggleRailgunSound","toggleRailgunChainDamage","cycleRailgunExecutionMode","toggleRailgunChargedSplash"},at=@At("HEAD"),cancellable=true)
    private void rejectGunAction(CallbackInfo ci){if(overloadSim$personal()&&trackedPlayer!=null&&CoilModules.isCoil(CoilHubAccess.weapon(trackedPlayer)))ci.cancel();}
}
