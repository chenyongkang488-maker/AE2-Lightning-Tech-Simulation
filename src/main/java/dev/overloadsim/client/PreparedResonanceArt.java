package dev.overloadsim.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.overloadsim.ModContent;
import dev.overloadsim.core.ResonanceArtMesh;
import java.util.*;
import java.util.function.ToIntFunction;
import dev.overloadsim.core.ReceiverShellMesh;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.world.inventory.InventoryMenu;

/** Prepared positions/UVs; fixed material groups, no per-frame geometry rebuilding. */
final class PreparedResonanceArt {
    private record Key(String texture,boolean glass) {}
    private final Map<Key,List<Face>> groups=new LinkedHashMap<>();
    PreparedResonanceArt(List<ResonanceArtMesh.Face> source) {
        for(var f:source)groups.computeIfAbsent(new Key(f.texture(),f.glass()),key->new ArrayList<>()).add(new Face(f));
    }
    void draw(PoseStack.Pose pose,MultiBufferSource buffers,ToIntFunction<ReceiverShellMesh.Quad> lighting) {
        var atlas=Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS);
        for(var entry:groups.entrySet()) {
            var sprite=atlas.apply(ModContent.id(entry.getKey().texture()));
            var consumer=buffers.getBuffer(entry.getKey().glass()?RenderType.entityNoOutline(InventoryMenu.BLOCK_ATLAS):RenderType.entityCutout(InventoryMenu.BLOCK_ATLAS));
            for(var face:entry.getValue()) {
                face.sprite(sprite);int light=lighting.applyAsInt(face.quad);var data=face.data;
                for(int i=0;i<4;i++) {
                    int o=i*8;
                    consumer.addVertex(pose.pose(),data[o],data[o+1],data[o+2]).setColor(255,255,255,255)
                        .setUv(face.uv[i*2],face.uv[i*2+1]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                        .setNormal(pose,data[o+3],data[o+4],data[o+5]);
                }
            }
        }
    }
    private static final class Face {
        final ReceiverShellMesh.Quad quad;final float[] data=new float[32],uv=new float[8];TextureAtlasSprite sprite;
        Face(ResonanceArtMesh.Face face) {
            quad=face.quad();var points=new ReceiverShellMesh.Vertex[]{quad.a(),quad.b(),quad.c(),quad.d()};
            for(int i=0;i<4;i++){var p=points[i];int o=i*8;data[o]=(float)p.x();data[o+1]=(float)p.y();data[o+2]=(float)p.z();data[o+3]=(float)p.nx();data[o+4]=(float)p.ny();data[o+5]=(float)p.nz();data[o+6]=(float)p.u();data[o+7]=(float)p.v();}
        }
        void sprite(TextureAtlasSprite next){if(sprite==next)return;for(int i=0;i<4;i++){uv[i*2]=next.getU(data[i*8+6]);uv[i*2+1]=next.getV(data[i*8+7]);}sprite=next;}
    }
}
