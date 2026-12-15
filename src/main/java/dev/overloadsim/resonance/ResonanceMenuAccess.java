package dev.overloadsim.resonance;

import appeng.menu.MenuOpener;
import appeng.menu.locator.MenuLocators;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

/** The clicked, owned member is the distance anchor for menus opened from a far frame. */
public final class ResonanceMenuAccess {
    private static final ThreadLocal<BlockPos> ANCHOR=new ThreadLocal<>();
    private ResonanceMenuAccess() {}
    public static BlockPos openingAnchor(ResonanceChamberBlockEntity host){var anchor=ANCHOR.get();return anchor==null?host.getBlockPos():anchor;}
    public static boolean validateFrameAnchor(ResonanceChamberBlockEntity host,BlockPos anchor,Player player){
        var level=host.getLevel();if(level==null||host.isRemoved()||player.level()!=level||!level.hasChunkAt(host.getBlockPos())||level.getBlockEntity(host.getBlockPos())!=host||!level.hasChunkAt(anchor)||player.distanceToSqr(anchor.getCenter())>64)return false;
        if(anchor.equals(host.getBlockPos()))return level.getBlockState(anchor).is(ResonanceContent.CONTROLLER.get());
        var state=level.getBlockState(anchor);return (state.is(ResonanceContent.FRAME.get())||ResonancePortAccess.isPort(state))&&ResonanceStructureIndex.owner(level,anchor)==host;
    }
    public static void open(ResonanceChamberBlockEntity host,BlockPos anchor,Player player){
        host.checkStructure();if(!validateFrameAnchor(host,anchor,player))return;ANCHOR.set(anchor.immutable());try{MenuOpener.open(ResonanceContent.MENU.get(),player,MenuLocators.forBlockEntity(host));}finally{ANCHOR.remove();}
    }
}
