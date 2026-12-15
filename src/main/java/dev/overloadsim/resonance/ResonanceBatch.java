package dev.overloadsim.resonance;

import dev.overloadsim.core.*;
import java.util.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/** A fixed transaction. Reservation prototypes remain in the input buffers until atomic settlement. */
public final class ResonanceBatch {
    public final String recipe;
    public final int[] debit,ratios;
    public final ItemStack[] prototypes;
    public final List<ItemStack> results;
    public final FluidStack inputFluid,resultFluid;
    public final long basePower;
    public final int duration,tolerance,maxSpeed;
    public int work;
    private CompoundTag original;
    private boolean unresolved;
    private ResonanceBatch(String recipe,int[] debit,ItemStack[] prototypes,List<ItemStack> results,FluidStack in,FluidStack out,int[] ratios,long base,int duration,int tolerance,int maxSpeed){
        this.recipe=recipe;this.debit=debit.clone();this.prototypes=Arrays.stream(prototypes).map(ItemStack::copy).toArray(ItemStack[]::new);this.results=results.stream().map(ItemStack::copy).toList();this.inputFluid=in.copy();this.resultFluid=out.copy();this.ratios=ratios.clone();this.basePower=base;this.duration=duration;this.tolerance=tolerance;this.maxSpeed=maxSpeed;
        if((debit.length!=6&&debit.length!=9)||prototypes.length!=debit.length||Arrays.stream(debit).anyMatch(n->n<0)||duration<1||duration>1_000_000)throw new IllegalArgumentException("resonance snapshot");
        ResonanceMath.match(new long[6],ratios,base,tolerance,maxSpeed);
    }
    public int reserved(int slot){return slot>=0&&slot<debit.length?debit[slot]:0;}
    public boolean unresolved(){return unresolved;}
    public ResonanceMath.Match match(long[] powers){return ResonanceMath.match(powers,ratios,basePower,tolerance,maxSpeed);}
    public boolean inputsMatch(ResonanceBuffer buffer,FluidStack fluid){
        if(buffer.size()!=debit.length)return false;
        for(int i=0;i<debit.length;i++)if(debit[i]>0&&(buffer.count(i)<debit[i]||!ItemStack.isSameItemSameComponents(buffer.prototype(i),prototypes[i])))return false;
        return inputFluid.isEmpty()||fluid.getAmount()>=inputFluid.getAmount()&&FluidStack.isSameFluidSameComponents(inputFluid,fluid);
    }
    public boolean fits(ResonanceBuffer buffer,FluidStack fluid){
        if(unresolved)return false;var copy=buffer.copy();for(var item:results)if(copy.insert(item,item.getCount(),false)!=item.getCount())return false;
        return resultFluid.isEmpty()||(long)fluid.getAmount()+resultFluid.getAmount()<=ResonanceChamberBlockEntity.TANK_CAPACITY&&(fluid.isEmpty()||FluidStack.isSameFluidSameComponents(resultFluid,fluid));
    }
    public static ResonanceBatch plan(ResourceLocation id,ResonanceRecipe r,ResonanceBuffer inputs,ResonanceBuffer outputs,FluidStack in,FluidStack out){
        int slots=inputs.size();int[] available=new int[slots],demand=new int[r.inputs().size()];boolean[][] matches=new boolean[demand.length][slots];var prototypes=new ItemStack[slots];
        for(int i=0;i<slots;i++){available[i]=inputs.count(i);prototypes[i]=inputs.prototype(i);}
        for(int i=0;i<demand.length;i++){demand[i]=r.inputs().get(i).count();for(int slot=0;slot<slots;slot++)matches[i][slot]=available[slot]>0&&r.inputs().get(i).ingredient().test(prototypes[slot].copyWithCount(available[slot]));}
        int[] debit=WorkstationAllocation.allocate(available,demand,matches,1);if(debit==null)return null;
        var batch=new ResonanceBatch(id.toString(),debit,prototypes,r.results(),r.inputFluid(),r.resultFluid(),r.axisRatios().stream().mapToInt(Integer::intValue).toArray(),r.basePower(),r.durationTicks(),r.tolerancePercent(),r.maxSpeed());
        return batch.inputsMatch(inputs,in)&&batch.fits(outputs,out)?batch:null;
    }
    private static CompoundTag fluidTag(FluidStack fluid,HolderLookup.Provider r){var tank=new FluidTank(Integer.MAX_VALUE);tank.setFluid(fluid.copy());var tag=new CompoundTag();tank.writeToNBT(r,tag);return tag;}
    private static FluidStack fluid(CompoundTag tag,HolderLookup.Provider r){var tank=new FluidTank(Integer.MAX_VALUE);tank.readFromNBT(r,tag);return tank.getFluid().copy();}
    public CompoundTag save(HolderLookup.Provider r){
        if(unresolved){var tag=original.copy();tag.putInt("Work",work);return tag;}
        var tag=new CompoundTag();tag.putString("Recipe",recipe);tag.putIntArray("Debit",debit);tag.putIntArray("Ratios",ratios);tag.putLong("Base",basePower);tag.putInt("Duration",duration);tag.putInt("Tolerance",tolerance);tag.putInt("MaxSpeed",maxSpeed);tag.putInt("Work",work);
        var items=new ListTag();for(var prototype:prototypes)items.add(prototype.isEmpty()?new CompoundTag():prototype.save(r));tag.put("Prototypes",items);
        var result=new ListTag();results.forEach(item->result.add(item.save(r)));tag.put("Results",result);tag.put("InputFluid",fluidTag(inputFluid,r));tag.put("ResultFluid",fluidTag(resultFluid,r));return tag;
    }
    public static ResonanceBatch load(CompoundTag tag,HolderLookup.Provider r){
        try{return readSnapshot(tag,r);}catch(RuntimeException invalid){return inert(tag,r);}
    }
    private static ResonanceBatch readSnapshot(CompoundTag tag,HolderLookup.Provider r){
        if(!tag.contains("Recipe",Tag.TAG_STRING)||ResourceLocation.tryParse(tag.getString("Recipe"))==null
                ||!tag.contains("Debit",Tag.TAG_INT_ARRAY)||!tag.contains("Ratios",Tag.TAG_INT_ARRAY)||!tag.contains("Base",Tag.TAG_LONG)
                ||!tag.contains("Duration",Tag.TAG_INT)||!tag.contains("Tolerance",Tag.TAG_INT)||!tag.contains("MaxSpeed",Tag.TAG_INT)||!tag.contains("Work",Tag.TAG_INT)
                ||!tag.contains("InputFluid",Tag.TAG_COMPOUND)||!tag.contains("ResultFluid",Tag.TAG_COMPOUND)
                ||!(tag.get("Prototypes") instanceof ListTag prototypeTags)||prototypeTags.size()!=tag.getIntArray("Debit").length||prototypeTags.getElementType()!=Tag.TAG_COMPOUND
                ||!(tag.get("Results") instanceof ListTag resultTags)||!resultTags.isEmpty()&&resultTags.getElementType()!=Tag.TAG_COMPOUND)
            throw new IllegalArgumentException("incomplete resonance snapshot");
        var prototypes=new ItemStack[tag.getIntArray("Debit").length];var items=tag.getList("Prototypes",Tag.TAG_COMPOUND);for(int i=0;i<prototypes.length;i++)prototypes[i]=ItemStack.parseOptional(r,items.getCompound(i));
        var results=new ArrayList<ItemStack>();boolean missing=false;
        for(var value:tag.getList("Results",Tag.TAG_COMPOUND)){var item=ItemStack.parseOptional(r,(CompoundTag)value);missing|=item.isEmpty();results.add(item);}
        var in=fluid(tag.getCompound("InputFluid"),r);var out=fluid(tag.getCompound("ResultFluid"),r);
        missing|=in.isEmpty()&&!tag.getCompound("InputFluid").equals(fluidTag(FluidStack.EMPTY,r))||out.isEmpty()&&!tag.getCompound("ResultFluid").equals(fluidTag(FluidStack.EMPTY,r));
        var batch=new ResonanceBatch(tag.getString("Recipe"),tag.getIntArray("Debit"),prototypes,results,in,out,tag.getIntArray("Ratios"),tag.getLong("Base"),tag.getInt("Duration"),tag.getInt("Tolerance"),tag.getInt("MaxSpeed"));
        for(int i=0;i<prototypes.length;i++)missing|=batch.debit[i]>0&&prototypes[i].isEmpty();
        if(results.size()>1||results.isEmpty()&&out.isEmpty()||Arrays.stream(batch.debit).allMatch(n->n==0)&&in.isEmpty()
                ||tag.getInt("Work")<0||tag.getInt("Work")>batch.duration*1000)throw new IllegalArgumentException("invalid resonance transaction");
        batch.work=tag.getInt("Work");batch.unresolved=missing;batch.original=tag.copy();return batch;
    }
    /** Keep damaged data opaque and cancellable. Never invent an executable material transaction. */
    private static ResonanceBatch inert(CompoundTag tag,HolderLookup.Provider r){
        int[] debit=tag.getIntArray("Debit");if((debit.length!=6&&debit.length!=9)||Arrays.stream(debit).anyMatch(n->n<0))debit=new int[9];
        var prototypes=new ItemStack[debit.length];Arrays.fill(prototypes,ItemStack.EMPTY);var items=tag.getList("Prototypes",Tag.TAG_COMPOUND);
        for(int i=0;i<Math.min(prototypes.length,items.size());i++)try{prototypes[i]=ItemStack.parseOptional(r,items.getCompound(i));}catch(RuntimeException ignored){}
        var in=FluidStack.EMPTY;try{in=fluid(tag.getCompound("InputFluid"),r);}catch(RuntimeException ignored){}
        var batch=new ResonanceBatch(tag.getString("Recipe"),debit,prototypes,List.of(),in,FluidStack.EMPTY,new int[]{1},1,1,5,8);
        batch.original=tag.copy();batch.work=Math.clamp(tag.getInt("Work"),0,1_000_000_000);batch.unresolved=true;return batch;
    }
}
