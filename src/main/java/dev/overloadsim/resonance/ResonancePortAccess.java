package dev.overloadsim.resonance;

import appeng.util.InteractionUtil;
import dev.overloadsim.tool.CoilWrench;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.*;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.*;
import net.neoforged.neoforge.items.wrapper.*;

/** All cached handles are bound to one controller object and identity, and validate on every operation. */
public final class ResonancePortAccess {
    private ResonancePortAccess(){}
    public static boolean isPort(net.minecraft.world.level.block.state.BlockState s){return s.is(ResonanceContent.PORT.get());}
    public static boolean tool(ItemStack stack){var id=BuiltInRegistries.ITEM.getKey(stack.getItem());return InteractionUtil.canWrenchDisassemble(stack)||InteractionUtil.canWrenchRotate(stack)||CoilWrench.active(stack)||id.getNamespace().equals("mekanism")&&id.getPath().equals("configurator")||id.getNamespace().equals("ae2")&&(id.getPath().equals("memory_card")||id.getPath().equals("network_tool"));}
    public static InteractionResult use(Level level,BlockPos pos,Player player,InteractionHand hand){
        if(player.level()!=level||!player.isAlive()||player.isSpectator()||!level.hasChunkAt(pos)||!player.canInteractWithBlock(pos,0)||!level.mayInteract(player,pos)||tool(player.getItemInHand(hand)))return InteractionResult.PASS;
        var host=level.isClientSide?ResonanceMenuAnchors.owner(level,pos):ResonanceStructureIndex.owner(level,pos);
        if(host==null||host.portSlot(pos)<0||!isPort(level.getBlockState(pos)))return InteractionResult.PASS;
        if(level.isClientSide)return InteractionResult.SUCCESS;
        var held=player.getItemInHand(hand);
        if(held.isEmpty()){ResonanceMenuAccess.open(host,pos,player);return InteractionResult.CONSUME;}
        if(FluidUtil.getFluidHandler(held).isPresent()){
            var tank=host.manualFluidHandler(false);var inventory=new RangedWrapper(new InvWrapper(player.getInventory()),0,36);var actor=player.getAbilities().instabuild?player:null;
            var result=FluidUtil.tryEmptyContainerAndStow(held,tank,inventory,Integer.MAX_VALUE,actor,true);
            if(!result.isSuccess())result=FluidUtil.tryFillContainerAndStow(held,tank,inventory,Integer.MAX_VALUE,actor,true);
            if(result.isSuccess())player.setItemInHand(hand,result.getResult());else player.displayClientMessage(Component.translatable("gui.overload_sim.resonance.port_fluid_blocked"),true);
            return InteractionResult.CONSUME;
        }
        int slot=host.portSlot(pos);long accepted=host.inputs().insert(slot,held,held.getCount(),false);
        if(accepted>0){if(!player.getAbilities().instabuild)held.shrink((int)accepted);}
        else player.displayClientMessage(Component.translatable("gui.overload_sim.resonance.port_item_blocked"),true);
        return InteractionResult.CONSUME;
    }
    private record Binding(Level level,BlockPos pos,ResonanceChamberBlockEntity host,java.util.UUID identity,int slot){
        boolean valid(){return level.hasChunkAt(pos)&&level.hasChunkAt(host.getBlockPos())&&!host.isRemoved()&&host.identity().equals(identity)&&level.getBlockEntity(host.getBlockPos())==host&&isPort(level.getBlockState(pos))&&host.portSlot(pos)==slot&&ResonanceStructureIndex.owner(level,pos)==host;}
    }
    private static Binding binding(Level level,BlockPos pos){var host=ResonanceStructureIndex.owner(level,pos);int slot=host==null?-1:host.portSlot(pos);return slot<0?null:new Binding(level,pos.immutable(),host,host.identity(),slot);}
    public static IItemHandler items(Level level,BlockPos pos){
        var b=binding(level,pos);if(b==null)return null;return new IItemHandler(){
            private void check(int slot){if(slot!=0)throw new IllegalArgumentException("single resonance port slot");}
            @Override public int getSlots(){return 1;}
            @Override public ItemStack getStackInSlot(int slot){check(slot);return b.valid()?b.host.inputs().prototype(b.slot).copyWithCount(Math.min(b.host.inputs().prototype(b.slot).getMaxStackSize(),b.host.inputs().count(b.slot))):ItemStack.EMPTY;}
            @Override public ItemStack insertItem(int slot,ItemStack stack,boolean simulate){check(slot);if(!b.valid())return stack;int n=(int)b.host.inputs().insert(b.slot,stack,stack.getCount(),simulate);return n==stack.getCount()?ItemStack.EMPTY:stack.copyWithCount(stack.getCount()-n);}
            @Override public ItemStack extractItem(int slot,int amount,boolean simulate){check(slot);return ItemStack.EMPTY;}
            @Override public int getSlotLimit(int slot){check(slot);return b.host.slotCapacity();}
            @Override public boolean isItemValid(int slot,ItemStack stack){check(slot);return b.valid()&&!stack.isEmpty()&&(b.host.inputs().count(b.slot)==0||ItemStack.isSameItemSameComponents(b.host.inputs().prototype(b.slot),stack));}
        };
    }
    public static IFluidHandler fluids(Level level,BlockPos pos){
        var b=binding(level,pos);if(b==null)return null;return new IFluidHandler(){
            private void check(int tank){if(tank!=0)throw new IllegalArgumentException("single resonance input tank");}
            @Override public int getTanks(){return 1;}
            @Override public FluidStack getFluidInTank(int tank){check(tank);return b.valid()?b.host.fluidInput():FluidStack.EMPTY;}
            @Override public int getTankCapacity(int tank){check(tank);return b.host.tankCapacity();}
            @Override public boolean isFluidValid(int tank,FluidStack fluid){check(tank);return b.valid()&&!fluid.isEmpty();}
            @Override public int fill(FluidStack fluid,FluidAction action){return b.valid()?b.host.manualFluidHandler(false).fill(fluid,action):0;}
            @Override public FluidStack drain(FluidStack fluid,FluidAction action){return FluidStack.EMPTY;}
            @Override public FluidStack drain(int amount,FluidAction action){return FluidStack.EMPTY;}
        };
    }
}
