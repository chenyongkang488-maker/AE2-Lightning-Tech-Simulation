package dev.overloadsim.resonance;

import net.minecraft.core.BlockPos;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Static construction part. Inventory and transactions belong exclusively to its controller. */
public final class ResonancePortBlock extends Block {
    public ResonancePortBlock(){super(Properties.of().strength(4).sound(SoundType.METAL).noOcclusion());}
    @Override protected ItemInteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        var result=ResonancePortAccess.use(level,pos,player,hand);
        return result==InteractionResult.PASS?ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION:ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){return ResonancePortAccess.use(level,pos,player,InteractionHand.MAIN_HAND);}
    @Override protected void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){if(!state.is(next.getBlock())){ResonanceStructureIndex.removed(level,pos);ResonanceShellVisuals.changed(level,pos);}super.onRemove(state,level,pos,next,moving);}
}
