package dev.overloadsim.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.overloadsim.ModContent;
import dev.overloadsim.resonance.ResonanceChamberBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.InventoryMenu;

/** Outer rails run from each corner to the midpoint. No world light or translucent halo. */
final class ResonanceLights {
    private record Strip(int slot, int step, float[] vertices) {}
    private static final List<Strip> STRIPS = strips();

    private static List<Strip> strips() {
        var result = new ArrayList<Strip>();
        for (var face : Direction.values()) {
            int axis = face.getAxis().ordinal();
            for (int u = 0; u < 3; u++) {
                if (axis == u) continue;
                int v = 3-axis-u;
                for (int side : new int[]{-1,1}) {
                    // The north bottom beam is interrupted by the physical controller.
                    boolean bay = u==0 && side<0 && (face==Direction.NORTH || face==Direction.DOWN);
                    for (int sign : new int[]{-1,1}) {
                        for (int k=0; k<(bay?4:5); k++)
                            result.add(strip(face,u,v,sign*(36-8*k),side*48,3.75f,1,k));
                    }
                    // Each 2-unit rail spans 6..8. Light only its centre inlay, leaving the end nodes exposed.
                    result.add(strip(face,u,v,0,side*7,3f,.25f,5));
                    if(u<v)for(int sign : new int[]{-1,1})
                        result.add(strip(face,u,v,sign*48,side*48,1.5f,1.5f,-1));
                }
            }
        }
        return List.copyOf(result);
    }

    private static Strip strip(Direction face,int u,int v,float x,float y,float w,float h,int step) {
        float[] xyz = new float[12];
        for(int i=0;i<4;i++){
            xyz[3*i+3-u-v]=face.getAxisDirection().getStep()*56.035f/16;
            xyz[3*i+u]=(x+(i<2?-w:w))/16;
            xyz[3*i+v]=(y+(i==0||i==3?-h:h))/16;
        }
        // NORTH-facing local Direction order matches the controller's six local inventory slots.
        return new Strip(face.ordinal(),step,xyz);
    }

    static void draw(ResonanceChamberBlockEntity host,PoseStack.Pose pose,MultiBufferSource buffers,long[] powers) {
        var sprite=Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(ModContent.id("block/resonance_neon"));
        var out=buffers.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
        int phase=(int)(host.getLevel().getGameTime()/3%7);
        for(var strip:STRIPS) {
            int index=host.portFace(strip.slot).ordinal();
            boolean open=host.enabled()&&(host.inputMask()&(1<<index))!=0;
            int light=open?(powers[index]>0?165:112):38;
            if(open&&host.working()&&powers[index]>0){
                light=strip.step==phase?255:strip.step==phase-1?210:145;
            }
            for(int i=0;i<4;i++) {
                int j=i*3;
                out.addVertex(pose.pose(),strip.vertices[j],strip.vertices[j+1],strip.vertices[j+2])
                        .setColor(light,light,light,255).setUv(i<2?sprite.getU0():sprite.getU1(),i==0||i==3?sprite.getV0():sprite.getV1())
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(open?LightTexture.FULL_BRIGHT:0).setNormal(0,1,0);
            }
        }
    }
}
