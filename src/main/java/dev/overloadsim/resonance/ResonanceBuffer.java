package dev.overloadsim.resonance;

import java.util.Arrays;
import java.util.function.IntSupplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.world.item.ItemStack;

/** Count-one prototypes and separate bounded counts keep every codec-facing stack legal. */
public final class ResonanceBuffer {
    public static final int SLOTS=9,LIMIT=1_000_000;
    private final ItemStack[] items;
    private final int[] counts;
    private final Runnable changed;
    private final int slots;
    private java.util.function.IntUnaryOperator reserved=slot->0;
    private final IntSupplier capacity;
    public ResonanceBuffer(){this(()->{});}
    public ResonanceBuffer(Runnable changed){this(SLOTS,changed,ResonanceSettings::slotLimit);}
    public void reservations(java.util.function.IntUnaryOperator value){reserved=value;}
    public ResonanceBuffer(int slots,Runnable changed){this(slots,changed,ResonanceSettings::slotLimit);}
    private ResonanceBuffer(int slots,Runnable changed,IntSupplier capacity){if(slots!=6&&slots!=9)throw new IllegalArgumentException("resonance buffer size");this.slots=slots;this.items=new ItemStack[slots];this.counts=new int[slots];this.changed=changed;this.capacity=capacity;Arrays.fill(items,ItemStack.EMPTY);}
    public int size(){return slots;}
    private void check(int slot){if(slot<0||slot>=slots)throw new IllegalArgumentException("resonance slot");}
    public ItemStack prototype(int slot){check(slot);return items[slot].copy();}
    public int count(int slot){check(slot);return counts[slot];}
    public long insert(int slot,ItemStack item,long amount,boolean simulate){
        check(slot);if(item.isEmpty()||amount<=0||counts[slot]>0&&!ItemStack.isSameItemSameComponents(items[slot],item))return 0;
        int moved=(int)Math.min(amount,Math.max(0,capacity.getAsInt()-counts[slot]));
        if(!simulate&&moved>0){items[slot]=item.copyWithCount(1);counts[slot]+=moved;changed.run();}return moved;
    }
    public long insert(ItemStack item,long amount,boolean simulate){
        if(simulate)return copy().insert(item,amount,false);
        long left=amount;
        for(int pass=0;pass<2;pass++)for(int slot=0;slot<slots&&left>0;slot++)
            if(pass==0?counts[slot]>0&&ItemStack.isSameItemSameComponents(items[slot],item):counts[slot]==0)left-=insert(slot,item,left,false);
        return amount-left;
    }
    public ItemStack extract(int slot,int amount,boolean simulate){
        check(slot);int moved=Math.min(Math.max(0,amount),Math.min(Math.max(0,counts[slot]-reserved.applyAsInt(slot)),items[slot].getMaxStackSize()));
        if(moved==0)return ItemStack.EMPTY;var result=items[slot].copyWithCount(moved);if(!simulate)debit(slot,moved);return result;
    }
    public void debit(int slot,long amount){check(slot);if(amount<0||amount>counts[slot])throw new IllegalArgumentException("resonance debit");if(amount==0)return;counts[slot]-=(int)amount;if(counts[slot]==0)items[slot]=ItemStack.EMPTY;changed.run();}
    public ResonanceBuffer copy(){return copy(capacity.getAsInt());}
    ResonanceBuffer copy(int limit){var copy=new ResonanceBuffer(slots,()->{},()->limit);for(int i=0;i<slots;i++){copy.items[i]=items[i].copy();copy.counts[i]=counts[i];}return copy;}
    /** A reserved transfer remainder and a synchronized saved count are existing goods, not new inserts. */
    void restore(int slot,ItemStack item,long amount){check(slot);if(amount<=0)return;if(item.isEmpty()||counts[slot]>0&&!ItemStack.isSameItemSameComponents(items[slot],item)||amount>Integer.MAX_VALUE-counts[slot])throw new IllegalStateException("invalid resonance reservation restore");items[slot]=item.copyWithCount(1);counts[slot]+=(int)amount;changed.run();}
    public void replace(ResonanceBuffer other){if(other.slots!=slots)throw new IllegalArgumentException("buffer layout mismatch");for(int i=0;i<slots;i++){items[i]=other.items[i].copy();counts[i]=other.counts[i];}changed.run();}
    public boolean empty(){return Arrays.stream(counts).allMatch(count->count==0);}
    public CompoundTag save(HolderLookup.Provider registries){var tag=new CompoundTag();var entries=new ListTag();for(int i=0;i<slots;i++)if(counts[i]>0){var entry=new CompoundTag();entry.putInt("Slot",i);entry.putInt("Quantity",counts[i]);entry.put("Item",items[i].save(registries));entries.add(entry);}tag.put("Entries",entries);return tag;}
    public void load(CompoundTag tag,HolderLookup.Provider registries){Arrays.fill(items,ItemStack.EMPTY);Arrays.fill(counts,0);for(var value:tag.getList("Entries",Tag.TAG_COMPOUND)){var entry=(CompoundTag)value;int slot=entry.getInt("Slot"),quantity=entry.getInt("Quantity");if(slot<0||slot>=slots||quantity<1)continue;var item=ItemStack.parseOptional(registries,entry.getCompound("Item"));if(!item.isEmpty()){items[slot]=item.copyWithCount(1);counts[slot]=quantity;}}}
}
