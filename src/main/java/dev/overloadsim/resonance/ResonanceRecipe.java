package dev.overloadsim.resonance;

import com.moakiee.ae2lt.machine.overloadfactory.recipe.*;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.overloadsim.core.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;

/** Independent counted-material recipe; no invented FE/lightning fields in the public data format. */
public record ResonanceRecipe(List<OverloadProcessingIngredient> inputs,List<ItemStack> results,
        FluidStack inputFluid,FluidStack resultFluid,List<Integer> axisRatios,long basePower,
        int durationTicks,int tolerancePercent,int maxSpeed,int priority) implements Recipe<OverloadProcessingRecipeInput> {
    public ResonanceRecipe {
        inputs=List.copyOf(inputs);results=results.stream().map(ItemStack::copy).toList();inputFluid=inputFluid.copy();resultFluid=resultFluid.copy();axisRatios=List.copyOf(axisRatios);
        if(inputs.size()>9||results.size()>1||inputs.isEmpty()&&inputFluid.isEmpty()||inputs.stream().anyMatch(in->in.count()<1||in.ingredient().isEmpty())||results.isEmpty()&&resultFluid.isEmpty()||results.stream().anyMatch(ItemStack::isEmpty)||durationTicks<1||durationTicks>1_000_000)throw new IllegalArgumentException("invalid resonance recipe");
        ResonanceMath.match(new long[6],axisRatios.stream().mapToInt(Integer::intValue).toArray(),basePower,tolerancePercent,maxSpeed);
    }
    public ResonanceMath.Match match(long[] powers){return ResonanceMath.match(powers,axisRatios.stream().mapToInt(Integer::intValue).toArray(),basePower,tolerancePercent,maxSpeed);}
    /** Minimum distinct stack types covering all ingredient predicates; quantity allocation is still authoritative. */
    public int minimumMaterialSlots(){
        if(inputs.isEmpty())return 0;
        var masks=new java.util.HashSet<Integer>();
        for(var ingredient:inputs)for(var stack:ingredient.ingredient().getItems()){
            int mask=0;for(int i=0;i<inputs.size();i++)if(inputs.get(i).ingredient().test(stack))mask|=1<<i;
            masks.add(mask);
        }
        int target=(1<<inputs.size())-1;int[] cost=new int[target+1];java.util.Arrays.fill(cost,100);cost[0]=0;
        for(int state=0;state<=target;state++)if(cost[state]<100)for(int mask:masks)cost[state|mask]=Math.min(cost[state|mask],cost[state]+1);
        return cost[target];
    }
    @Override public boolean matches(OverloadProcessingRecipeInput input,Level level){
        if(input.size()>9||!inputFluid.isEmpty()&&(input.inputFluid().getAmount()<inputFluid.getAmount()||!FluidStack.isSameFluidSameComponents(inputFluid,input.inputFluid())))return false;
        int[] available=new int[input.size()],demand=new int[inputs.size()];boolean[][] compatible=new boolean[inputs.size()][input.size()];
        for(int slot=0;slot<input.size();slot++)available[slot]=input.getItem(slot).getCount();
        for(int i=0;i<inputs.size();i++){var in=inputs.get(i);demand[i]=in.count();for(int slot=0;slot<input.size();slot++)compatible[i][slot]=in.ingredient().test(input.getItem(slot));}
        return WorkstationAllocation.allocate(available,demand,compatible,1)!=null;
    }
    @Override public ItemStack assemble(OverloadProcessingRecipeInput input,HolderLookup.Provider registries){return getResultItem(registries).copy();}
    @Override public ItemStack getResultItem(HolderLookup.Provider registries){return results.isEmpty()?ItemStack.EMPTY:results.getFirst().copy();}
    @Override public boolean canCraftInDimensions(int width,int height){return true;}
    @Override public NonNullList<Ingredient> getIngredients(){var result=NonNullList.<Ingredient>create();inputs.forEach(i->result.add(i.ingredient()));return result;}
    @Override public RecipeType<?> getType(){return ResonanceContent.RECIPE_TYPE.get();}
    @Override public RecipeSerializer<?> getSerializer(){return ResonanceContent.SERIALIZER.get();}
    // Codec.INT truncates Number.intValue(); fractional and overflowing pack values must be rejected.
    private static final Codec<Integer> EXACT_INT=Codec.DOUBLE.comapFlatMap(n->Double.isFinite(n)&&n==Math.rint(n)&&n>=Integer.MIN_VALUE&&n<=Integer.MAX_VALUE
            ?DataResult.success(n.intValue()):DataResult.error(()->"expected an exact 32-bit integer"),Integer::doubleValue);
    public static final MapCodec<ResonanceRecipe> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
            OverloadProcessingIngredient.CODEC.codec().listOf().optionalFieldOf("inputs",List.of()).forGetter(ResonanceRecipe::inputs),
            ItemStack.CODEC.listOf().optionalFieldOf("results",List.of()).forGetter(ResonanceRecipe::results),
            FluidStack.OPTIONAL_CODEC.optionalFieldOf("inputFluid",FluidStack.EMPTY).forGetter(ResonanceRecipe::inputFluid),
            FluidStack.OPTIONAL_CODEC.optionalFieldOf("resultFluid",FluidStack.EMPTY).forGetter(ResonanceRecipe::resultFluid),
            EXACT_INT.listOf().fieldOf("axis_ratios").forGetter(ResonanceRecipe::axisRatios),
            Codec.STRING.xmap(LaserMath::parseEnergy,p->p+"FE").fieldOf("base_power").forGetter(ResonanceRecipe::basePower),
            EXACT_INT.fieldOf("duration_ticks").forGetter(ResonanceRecipe::durationTicks),
            EXACT_INT.optionalFieldOf("tolerance_percent",5).forGetter(ResonanceRecipe::tolerancePercent),
            EXACT_INT.optionalFieldOf("max_speed",8).forGetter(ResonanceRecipe::maxSpeed),
            EXACT_INT.optionalFieldOf("priority",0).forGetter(ResonanceRecipe::priority)).apply(i,ResonanceRecipe::new));
    public static final class Serializer implements RecipeSerializer<ResonanceRecipe>{
        @Override public MapCodec<ResonanceRecipe> codec(){return CODEC;}
        @Override public StreamCodec<RegistryFriendlyByteBuf,ResonanceRecipe> streamCodec(){return ByteBufCodecs.fromCodecWithRegistries(CODEC.codec());}
    }
}
