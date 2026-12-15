package dev.overloadsim.client;

import dev.overloadsim.core.BeamTrace;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.overloadsim.ModContent;
import dev.overloadsim.resonance.*;
import dev.overloadsim.core.ResonanceArtMesh;
import dev.overloadsim.core.WorkstationRenderLighting;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;

/** Continuous cosmetic shell over the authoritative, interactive construction blocks. */
public final class ResonanceRenderer implements BlockEntityRenderer<ResonanceChamberBlockEntity> {
    private final BlockEntityRendererProvider.Context context;
    private final PreparedResonanceArt shell=new PreparedResonanceArt(ResonanceArtMesh.shell());
    private final PreparedResonanceArt[] crystals=java.util.stream.IntStream.rangeClosed(0,3)
            .mapToObj(i->new PreparedResonanceArt(ResonanceArtMesh.crystal(i))).toArray(PreparedResonanceArt[]::new);
    private record Lighting(net.minecraft.core.BlockPos center,int turns,PreparedSurfaceLighting samples) {}
    private final Map<ResonanceChamberBlockEntity,Lighting> lighting=new WeakHashMap<>();
    public ResonanceRenderer(BlockEntityRendererProvider.Context context){this.context=context;}
    @Override public boolean shouldRenderOffScreen(ResonanceChamberBlockEntity h){return h.formed();}
    @Override public int getViewDistance(){return 96;}
    // Baked parts stay hidden while loaded: the replacement shell must obey the world frustum,
    // not the old 96-block cutoff which applied only to the suspended effects.
    @Override public boolean shouldRender(ResonanceChamberBlockEntity host,Vec3 camera){return host.formed();}
    @Override public AABB getRenderBoundingBox(ResonanceChamberBlockEntity h){return new AABB(h.center()).inflate(3.6);}
    @Override public void render(ResonanceChamberBlockEntity h,float partial,PoseStack p,MultiBufferSource b,int light,int overlay){
        if(h.getLevel()==null||!h.formed()||!h.loaded()||!ClientRenderVisibility.visible(getRenderBoundingBox(h)))return;
        var center=h.center().getCenter().subtract(Vec3.atLowerCornerOf(h.getBlockPos()));
        p.pushPose();p.translate(center.x,center.y,center.z);
        var powers = h.powers();
        // A shell rebuild may temporarily hide the replacement mesh, but not the live optical paths.
        if (h.resonanceVisualsVisible()) {
            int turns=switch(h.facing()){case EAST->1;case SOUTH->2;case WEST->3;default->0;};
            var cached=lighting.get(h);var origin=h.center().getCenter();
            if(cached==null||!cached.center().equals(h.center())||cached.turns()!=turns) {
                var samples=new PreparedSurfaceLighting(q->WorkstationRenderLighting.world(q.x(),q.y(),q.z(),origin.x,origin.y,origin.z,turns),true);
                cached=new Lighting(h.center(),turns,samples);lighting.put(h,cached);
            }
            p.pushPose();p.mulPose(Axis.YP.rotationDegrees(-90*turns));
            shell.draw(p.last(),b,cached.samples().beginFrame(h.getLevel(),light));
            ResonanceLights.draw(h,p.last(),b,powers);p.popPose();
            p.pushPose();p.mulPose(Axis.YP.rotationDegrees((h.getLevel().getGameTime()+partial)*1.5f));
            int tier=h.targetTier();
            crystals[tier>=1&&tier<=3?tier:0].draw(p.last(),b,quad->LightTexture.FULL_BRIGHT);
            p.popPose();
            for(int slot=0;slot<6;slot++){
                var item=h.inputs().prototype(slot);if(item.isEmpty()||h.inputs().count(slot)<=0)continue;
                var face=h.portFace(slot);var n=face.getNormal();
                double bob=Math.sin((h.getLevel().getGameTime()+partial)*0.05+slot)*0.05;
                p.pushPose();p.translate(n.getX()*2.45,n.getY()*2.45+bob,n.getZ()*2.45);p.scale(0.65f,0.65f,0.65f);
                p.mulPose(face.getRotation());p.mulPose(Axis.XP.rotationDegrees(-90));
                p.mulPose(Axis.ZP.rotationDegrees((h.getLevel().getGameTime()+partial)*0.8f+slot*60));
                context.getItemRenderer().renderStatic(item,ItemDisplayContext.FIXED,LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY,p,b,h.getLevel(),slot);
                p.popPose();
            }
        }
        if (!h.enabled()) {
            p.popPose();
            return;
        }
        int submitted = 0;
        var sprite=Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(ModContent.id("block/workstation_shell_atlas"));
        var beam=b.getBuffer(RenderType.beaconBeam(InventoryMenu.BLOCK_ATLAS,true));
        for(var face:Direction.values())if((h.inputMask() & (1 << face.ordinal())) != 0 && powers[face.ordinal()]>0){submitted++;var n=face.getNormal();LaserEnergyEffects.pinkBeam(p.last(),beam,sprite,new Vec3(n.getX()*2.99,n.getY()*2.99,n.getZ()*2.99),Vec3.ZERO);}
        if (BeamTrace.ENABLED)
            BeamTrace.record("chamber-draw", h.getLevel().getGameTime(), h.getBlockPos(), h.currentPower(), 0, submitted);
        p.popPose();
    }
}
