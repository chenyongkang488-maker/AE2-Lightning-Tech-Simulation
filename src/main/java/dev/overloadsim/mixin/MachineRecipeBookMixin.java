package dev.overloadsim.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.overloadsim.compat.MachineRecipeBook;
import net.minecraft.client.ClientRecipeBook;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Limit the exclusion to vanilla book indexing, preserving recipe sync, unlocks and machine lookups. */
@Mixin(ClientRecipeBook.class)
public abstract class MachineRecipeBookMixin {
    @ModifyExpressionValue(method = "categorizeAndGroupRecipes",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/crafting/Recipe;isSpecial()Z"))
    private static boolean overloadSim$skipMachineRecipes(boolean special, @Local RecipeHolder<?> holder) {
        if (special) return true;
        var type = BuiltInRegistries.RECIPE_TYPE.getKey(holder.value().getType());
        return type != null && MachineRecipeBook.machineOnly(
                holder.id().getNamespace(), type.getNamespace(), type.getPath());
    }
}
