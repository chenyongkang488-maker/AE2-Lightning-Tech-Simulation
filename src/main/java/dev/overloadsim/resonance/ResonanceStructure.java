package dev.overloadsim.resonance;

import dev.overloadsim.core.ResonanceGeometry;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class ResonanceStructure {
    private ResonanceStructure() {}
    public static BlockPos position(BlockPos controller,Direction facing,int x,int y,int z){if(facing.getAxis()==Direction.Axis.Y)throw new IllegalArgumentException("horizontal resonance");return controller.relative(facing.getClockWise(),x-3).relative(facing.getOpposite(),z).above(y);}
    public static Map<BlockPos,BlockState> template(BlockPos controller,Direction facing){
        var cells=new LinkedHashMap<BlockPos,BlockState>();
        for(int x=0;x<7;x++)for(int y=0;y<7;y++)for(int z=0;z<7;z++){
            var state=switch(ResonanceGeometry.part(x,y,z)){
                case CONTROLLER->ResonanceContent.CONTROLLER.get().defaultBlockState().setValue(ResonanceChamberBlock.FACING,facing);
                case FRAME->ResonanceContent.FRAME.get().defaultBlockState();
                case GLASS->ResonanceContent.GLASS.get().defaultBlockState();
                case RECEIVER->ResonanceContent.PORT.get().defaultBlockState();
                case AIR->Blocks.AIR.defaultBlockState();};
            cells.put(position(controller,facing,x,y,z),state);
        }return Collections.unmodifiableMap(cells);
    }
    public static boolean matches(BlockState expected, BlockState actual) {
        return actual.is(expected.getBlock());
    }
}
