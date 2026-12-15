package dev.overloadsim.client;

import dev.overloadsim.core.BeamTrace;
import dev.overloadsim.laser.ReceiverShellVisuals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.overloadsim.ModContent;
import dev.overloadsim.core.ReceiverShellMesh;
import dev.overloadsim.core.IndustrialMachineMesh;
import dev.overloadsim.core.EmitterReactorMesh;
import dev.overloadsim.core.GateMatrixMesh;
import dev.overloadsim.core.DeflectorShellMesh;
import dev.overloadsim.core.DeflectorCrystalMesh;
import dev.overloadsim.core.ReceiverPedestalMesh;
import dev.overloadsim.core.ReceiverPortMesh;
import dev.overloadsim.core.ReceiverParticleVisuals;
import dev.overloadsim.core.ParticleFlightVisuals;
import dev.overloadsim.core.WorkstationRenderLighting;
import dev.overloadsim.laser.LaserContent;
import dev.overloadsim.laser.LaserKind;
import dev.overloadsim.laser.LaserMachineBlockEntity;
import dev.overloadsim.laser.LaserSegment;
import dev.overloadsim.laser.LaserStructureGeometry;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.ToIntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Bounded cosmetic geometry only: neither beams nor particles create world entities. */
public final class LaserRenderer implements BlockEntityRenderer<LaserMachineBlockEntity> {
    private static final int SIDES = 12, MAX_SEGMENTS = 128;
    private final BlockEntityRendererProvider.Context context;
    private final Map<LaserMachineBlockEntity,Skin> skins = new WeakHashMap<>();
    private final Map<LaserMachineBlockEntity,Lighting> lighting = new WeakHashMap<>();
    private final Map<LaserMachineBlockEntity,Geometry> geometry = new WeakHashMap<>();
    private final PreparedMachineMesh crystal=PreparedMachineMesh.surfaces(DeflectorCrystalMesh.surfaces());
    private final Map<LaserMachineBlockEntity,ParticleFlightVisuals.Clock> flights = new WeakHashMap<>();
    private record Basis(Vec3 right,Vec3 up,Vec3 forward) {
        Vec3 apply(double x,double y,double z) { return right.scale(x).add(up.scale(y)).add(forward.scale(z)); }
        Vec3 local(Vec3 world) { return new Vec3(world.dot(right),world.dot(up),world.dot(forward)); }
    }
    private record Skin(Direction facing,boolean pedestal,int deflectorShape,long tick,List<BlockPos> openings,
            List<IndustrialMachineMesh.Surface> mesh,List<ReceiverShellMesh.Quad> glass) {}
    private record Lighting(BlockPos center,Basis basis,PreparedSurfaceLighting samples) {}
    private record Geometry(List<IndustrialMachineMesh.Surface> source,List<ReceiverShellMesh.Quad> glass,
            Vec3 center,Basis basis,PreparedMachineMesh body,PreparedMachineMesh panes,
            PreparedMachineMesh screen,PreparedMachineMesh core) {}

    public LaserRenderer(BlockEntityRendererProvider.Context context) { this.context = context; }
    void invalidateRing(LaserMachineBlockEntity host) {
        skins.remove(host);
        lighting.remove(host);
        geometry.remove(host);
    }

    @Override public boolean shouldRenderOffScreen(LaserMachineBlockEntity be) {
        return be.formed() && ReceiverShellVisuals.renderModel(be.kind());
    }
    @Override public int getViewDistance() { return 128; }

    @Override public boolean shouldRender(LaserMachineBlockEntity be, Vec3 camera) {
        // The emitter may be beyond the view distance while a segment passes next to the camera.
        return shouldRenderOffScreen(be) && getRenderBoundingBox(be).distanceToSqr(camera) <= 128 * 128;
    }

    @Override public AABB getRenderBoundingBox(LaserMachineBlockEntity be) {
        if (!ReceiverShellVisuals.renderModel(be.kind())) return new AABB(be.getBlockPos());
        AABB box = bodyBounds(be);
        int count = 0;
        for (LaserSegment segment : be.segments()) {
            if (++count > MAX_SEGMENTS) break;
            if (valid(segment)) box = box.minmax(segment.bounds());
        }
        return box;
    }

    private static AABB bodyBounds(LaserMachineBlockEntity be) {
        AABB box=new AABB(be.getBlockPos());
        if (be.formed()) {
            Vec3 center=Vec3.atCenterOf(be.center());
            // Include rotating core corners, outer matrix collars and burst arcs at every animation age.
            double radius=be.kind()==LaserKind.CORE?3:be.kind()==LaserKind.EMITTER?3.75:4.3;
            box=box.minmax(new AABB(center,center).inflate(radius));
            if(be.kind()==LaserKind.RECEIVER&&be.receiverPedestalLayout()) {
                var basis=basis(be);
                for(int x:new int[]{-1,1})for(int y:new int[]{-1,1})for(int z:new int[]{-1,1}) {
                    Vec3 corner=center.add(basis.apply(x*3.6,y<0?-5.6:-3.4,z*3.6));
                    box=box.minmax(new AABB(corner,corner));
                }
            }
        }
        return box;
    }

    @Override public void render(LaserMachineBlockEntity be, float partial, PoseStack poses,
            MultiBufferSource buffers, int light, int overlay) {
        if (be.getLevel() == null || !shouldRenderOffScreen(be)) return;
        boolean bodyVisible=ClientRenderVisibility.visible(bodyBounds(be));
        boolean active=be.activeUntil()>be.getLevel().getGameTime();
        boolean optical = be.opticalBeamVisible();
        if (BeamTrace.ENABLED && be.kind() == LaserKind.EMITTER && !optical)
            BeamTrace.record("inactive", be.getLevel().getGameTime(), be.getBlockPos(), be.lastPower(), be.activeUntil(), 0);
        if(!bodyVisible) {
            if(!active && !optical)return;
            boolean beamVisible=false;int checked=0;
            for(var segment:be.segments()) {
                if(++checked>MAX_SEGMENTS)break;
                if(valid(segment)&&ClientRenderVisibility.visible(segment.bounds())){beamVisible=true;break;}
            }
            if(!beamVisible)return;
        }
        double time = be.getLevel().getGameTime() + partial;
        Vec3 origin = Vec3.atLowerCornerOf(be.getBlockPos());
        Vec3 center = Vec3.atCenterOf(be.center()).subtract(origin);
        if(bodyVisible) {
            var basis=basis(be);
            var skin=be.receiverSkinVisible()?skin(be,basis):null;
            var prepared=geometry(be,skin,center,basis);
            var faceLight=surfaceLighting(be,light);
            if(skin!=null)machineSkin(be,prepared,center,poses,buffers,faceLight);
            if(be.kind()==LaserKind.CORE) {
                var solid=buffers.getBuffer(RenderType.entitySolid(InventoryMenu.BLOCK_ATLAS));
                prepared.core.draw(poses.last(),solid,solid,atlas(),faceLight);
                if(active)LaserEnergyEffects.core(context,center,time,be.collapseStartTick(),poses,buffers);
            }
        }
        VertexConsumer vertices = buffers.getBuffer(RenderType.lightning());
        Matrix4f matrix = poses.last().pose();
        if (be.kind() == LaserKind.RECEIVER && bodyVisible)
            containment(matrix, vertices, center, time, be.particles().stored(), be.particles().capacity());
        ParticleFlightVisuals.Clock flightClock=null;
        if(be.kind()==LaserKind.EMITTER){
            flightClock=flights.computeIfAbsent(be,host->new ParticleFlightVisuals.Clock());
            flightClock.beginFrame(time,be.segments().stream().limit(MAX_SEGMENTS).filter(s->s.particle()&&s.particleCount()>0)
                    .mapToLong(LaserSegment::launchTick).toArray());
        }
        if (!active && !optical) return;
        if(active&&be.kind()==LaserKind.BURST&&be.lastPower()>0&&bodyVisible){
            var b=basis(be);LaserEnergyEffects.burst(matrix,vertices,center,b.right,b.up,b.forward,time,be.getBlockPos().asLong());
        }
        List<LaserSegment> rays = optical ? new java.util.ArrayList<>() : List.of();
        int count = 0;
        for (LaserSegment segment : be.segments()) {
            if (++count > MAX_SEGMENTS) break;
            if (!valid(segment)) continue;
            if (!ClientRenderVisibility.visible(segment.bounds())) continue;
            if (!segment.particle()) {
                if (optical) rays.add(segment);
            } else if (active) {
                Vec3 start = segment.start().subtract(origin), end = segment.end().subtract(origin);
                int dots = flightClock==null?ParticleFlightVisuals.visibleCount(segment.particleCount(),segment.launchTick(),time)
                        :flightClock.visibleCount(segment.particleCount(),segment.launchTick(),time);
                double t = ParticleFlightVisuals.progress(segment.launchTick(),time);
                Vec3 direction=end.subtract(start).normalize();
                Vec3 normal=direction.cross(Math.abs(direction.y)<.9?new Vec3(0,1,0):new Vec3(1,0,0)).normalize();
                Vec3 tangent=direction.cross(normal).normalize();
                for (int dot = 0; dot < dots; dot++) {
                    double spread=dots==1?0:.14*Math.sqrt((dot+.5)/dots)*Math.sin(t*Math.PI),angle=dot*2.399963229728653;
                    Vec3 point = start.lerp(end, t).add(normal.scale(spread*Math.cos(angle))).add(tangent.scale(spread*Math.sin(angle)));
                    spark(matrix,vertices,point,.035,1,.85f,.96f,.92f);
                }
            }
        }
        // Finish each consumer before requesting the next one, including under shader wrappers.
        if (!rays.isEmpty()) {
            drawRays(poses, buffers, rays, origin, true);
            drawRays(poses, buffers, rays, origin, false);
        }
        if (BeamTrace.ENABLED && optical)
            BeamTrace.record(active ? "draw" : "grace", be.getLevel().getGameTime(), be.getBlockPos(),
                    be.lastPower(), be.activeUntil(), rays.size());
    }

    private static void drawRays(PoseStack poses, MultiBufferSource buffers, List<LaserSegment> rays, Vec3 origin, boolean core) {
        var sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(ModContent.id(core ? "block/workstation_shell_atlas" : "block/laser_energy_flow"));
        var consumer = buffers.getBuffer(RenderType.beaconBeam(InventoryMenu.BLOCK_ATLAS, !core));
        for (var segment : rays) {
            LaserEnergyEffects.opticalBeam(poses.last(), consumer, sprite, segment.start().subtract(origin),
                    segment.end().subtract(origin), segment.startRadius(), segment.endRadius(), core);
        }
    }

    private static boolean valid(LaserSegment segment) {
        Vec3 start = segment.start(), end = segment.end();
        return finite(start) && finite(end) && start.distanceToSqr(end) > .0001
                && start.distanceToSqr(end) <= 128 * 128;
    }

    private static TextureAtlasSprite atlas() {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(ModContent.id("block/laser_pixel_atlas"));
    }

    private static Basis basis(LaserMachineBlockEntity be) {
        if(be.kind()==LaserKind.DEFLECTOR)return new Basis(new Vec3(1,0,0),new Vec3(0,1,0),new Vec3(0,0,1));
        Direction forward=be.receiverVisualFacing().getOpposite();
        Vec3 f=Vec3.atLowerCornerOf(forward.getNormal()),up=Vec3.atLowerCornerOf(LaserStructureGeometry.basisUp(forward).getNormal());
        return new Basis(up.cross(f),up,f);
    }

    private ToIntFunction<ReceiverShellMesh.Quad> surfaceLighting(LaserMachineBlockEntity be,int fallback) {
        var basis=basis(be);var center=be.center();var cached=lighting.get(be);
        if(cached==null||!cached.center.equals(center)||!cached.basis.equals(basis)) {
            var origin=center.getCenter();
            var samples=new PreparedSurfaceLighting(p -> new WorkstationRenderLighting.Point(
                    origin.x+basis.right.x*p.x()+basis.up.x*p.y()+basis.forward.x*p.z(),
                    origin.y+basis.right.y*p.x()+basis.up.y*p.y()+basis.forward.y*p.z(),
                    origin.z+basis.right.z*p.x()+basis.up.z*p.y()+basis.forward.z*p.z()),true);
            cached=new Lighting(center,basis,samples);lighting.put(be,cached);
        }
        return cached.samples.beginFrame(be.getLevel(),fallback);
    }

    private Geometry geometry(LaserMachineBlockEntity be,Skin skin,Vec3 center,Basis basis) {
        List<IndustrialMachineMesh.Surface> source=skin==null?List.of():skin.mesh;
        List<ReceiverShellMesh.Quad> glass=skin==null?List.of():skin.glass;
        var cached=geometry.get(be);
        if(cached==null||cached.source!=source||cached.glass!=glass||!cached.center.equals(center)||!cached.basis.equals(basis)) {
            cached=new Geometry(source,glass,center,basis,
                    PreparedMachineMesh.surfaces(source,center,basis.right,basis.up,basis.forward),
                    PreparedMachineMesh.panes(glass,center,basis.right,basis.up,basis.forward,66.5f,2.5f,11,11),
                    PreparedMachineMesh.panes(List.of(ReceiverPedestalMesh.screen()),center,basis.right,basis.up,basis.forward,0,0,128,128),
                    PreparedMachineMesh.surfaces(be.kind()==LaserKind.CORE?IndustrialMachineMesh.coreAttachments():List.of(),
                            center,basis.right,basis.up,basis.forward));
            geometry.put(be,cached);
        }
        return cached;
    }

    private void machineSkin(LaserMachineBlockEntity be,Geometry prepared,Vec3 center,PoseStack poses,MultiBufferSource buffers,
            ToIntFunction<ReceiverShellMesh.Quad> faceLight) {
        var sprite = atlas();
        var porcelain = buffers.getBuffer(RenderType.entitySolid(InventoryMenu.BLOCK_ATLAS));
        var emissive = buffers.getBuffer(RenderType.beaconBeam(InventoryMenu.BLOCK_ATLAS,false));
        prepared.body.draw(poses.last(),porcelain,emissive,sprite,faceLight);
        if(be.kind()==LaserKind.DEFLECTOR) {
            poses.pushPose();poses.translate(center.x,center.y,center.z);
            poses.mulPose(com.mojang.math.Axis.YP.rotationDegrees((float)((be.getLevel().getGameTime()%7200)*.05)));
            crystal.draw(poses.last(),emissive,emissive,sprite,q -> LightTexture.FULL_BRIGHT);
            poses.popPose();
        }
        if(be.kind()==LaserKind.RECEIVER) {
            // Keep the established fixed translucent buffer; never flush it while opaque atlas geometry is queued.
            var glass=buffers.getBuffer(RenderType.entityNoOutline(InventoryMenu.BLOCK_ATLAS));
            prepared.panes.draw(poses.last(),glass,glass,sprite,faceLight);
            if(be.receiverPedestalLayout()) {
                var screen=Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(ModContent.id("block/simulation_controller_ecg"));
                prepared.screen.draw(poses.last(),emissive,emissive,screen,q -> LightTexture.FULL_BRIGHT);
            }
        }
    }

    private Skin skin(LaserMachineBlockEntity be,Basis basis) {
        long tick=be.getLevel().getGameTime();var facing=be.receiverVisualFacing();boolean pedestal=be.receiverPedestalLayout();int deflectorShape=be.deflectorShapeVersion();
        var previous=skins.get(be);
        if(previous!=null&&previous.tick==tick&&previous.facing==facing&&previous.pedestal==pedestal&&previous.deflectorShape==deflectorShape)return previous;
        var openings=new ArrayList<BlockPos>();
        for(var entry:be.structureTemplate().entrySet()) {
            // Custom collars already contain their apertures. Legacy pole ports remain capped.
            if(be.kind()==LaserKind.DEFLECTOR&&entry.getValue()==LaserStructureGeometry.Part.PORT)continue;
            if(entry.getValue()!=LaserStructureGeometry.Part.AIR&&entry.getValue()!=LaserStructureGeometry.Part.FRAME
                    &&entry.getValue()!=LaserStructureGeometry.Part.GLASS) {openings.add(entry.getKey());continue;}
            if(entry.getValue()!=LaserStructureGeometry.Part.FRAME)continue;
            var pos=be.getBlockPos().offset(entry.getKey());
            if(be.getLevel().getBlockState(pos).getBlock()!=LaserContent.FRAME.get())openings.add(entry.getKey());
        }
        if(previous!=null&&previous.facing==facing&&previous.pedestal==pedestal&&previous.deflectorShape==deflectorShape&&previous.openings.equals(openings)) {
            var next=new Skin(facing,pedestal,deflectorShape,tick,previous.openings,previous.mesh,previous.glass);
            skins.put(be,next);return next;
        }
        var result=new ArrayList<IndustrialMachineMesh.Surface>();
        List<ReceiverShellMesh.Quad> panes=List.of();
        var centerOffset=Vec3.atLowerCornerOf(be.center().subtract(be.getBlockPos()));
        if(be.kind()==LaserKind.RECEIVER) {
            for(int axis=0;axis<3;axis++)result.addAll(IndustrialMachineMesh.armouredRing(axis,3.3));
            var glassMesh=new ArrayList<IndustrialMachineMesh.Surface>();
            for(var quad:ReceiverShellMesh.glass())glassMesh.add(new IndustrialMachineMesh.Surface(quad,4,false));
            for(var opening:openings) {
                var local=basis.local(Vec3.atLowerCornerOf(opening).subtract(centerOffset));
                result=new ArrayList<>(IndustrialMachineMesh.withoutCell(result,local.x,local.y,local.z));
                glassMesh=new ArrayList<>(IndustrialMachineMesh.withoutCell(glassMesh,local.x,local.y,local.z));
            }
            for(var entry:be.structureTemplate().entrySet())if(entry.getValue()==LaserStructureGeometry.Part.PORT) {
                var local=basis.local(Vec3.atLowerCornerOf(entry.getKey()).subtract(centerOffset));
                int axis=Math.abs(local.x)>2.5?0:Math.abs(local.y)>2.5?1:2;
                int sign=(axis==0?local.x:axis==1?local.y:local.z)>0?1:-1;
                result.addAll(ReceiverPortMesh.surfaces(axis,sign));
                for(var lens:ReceiverPortMesh.glass(axis,sign))glassMesh.add(new IndustrialMachineMesh.Surface(lens,4,false));
            }
            panes=glassMesh.stream().map(IndustrialMachineMesh.Surface::quad).toList();
            if(pedestal) {
                var plinth=ReceiverPedestalMesh.surfaces();
                for(var opening:openings) {
                    if(opening.equals(BlockPos.ZERO))continue;
                    var local=basis.local(Vec3.atLowerCornerOf(opening).subtract(centerOffset));
                    if(local.y<=-3.5)plinth=IndustrialMachineMesh.withoutCell(plinth,local.x,local.y,local.z);
                }
                result.addAll(plinth);
            }
        } else if(be.kind()==LaserKind.CONSTRAINT||be.kind()==LaserKind.ENHANCEMENT
                ||be.kind()==LaserKind.BURST||be.kind()==LaserKind.FOCUS) {
            result.addAll(IndustrialMachineMesh.armouredRing(2,3.05));
            if(be.kind()==LaserKind.CONSTRAINT||be.kind()==LaserKind.FOCUS)result.addAll(GateMatrixMesh.outer(be.kind()==LaserKind.FOCUS));
            for(var opening:openings) {
                var local=basis.local(Vec3.atLowerCornerOf(opening).subtract(centerOffset));
                result=new ArrayList<>(IndustrialMachineMesh.withoutCell(result,local.x,local.y,local.z));
            }
        } else if(be.kind()==LaserKind.EMITTER) {
            result.addAll(EmitterReactorMesh.surfaces());
            for(var opening:openings) {
                var local=basis.local(Vec3.atLowerCornerOf(opening).subtract(centerOffset));
                // The central source and front optical port are enclosed by the reactor.
                // Real rear controller and optional upstream network interfaces stay exposed.
                if(Math.abs(local.x)<.01&&Math.abs(local.y)<.01&&local.z>=0)continue;
                result=new ArrayList<>(IndustrialMachineMesh.withoutCell(result,local.x,local.y,local.z));
            }
        } else if(be.kind()==LaserKind.DEFLECTOR) {
            result.addAll(DeflectorShellMesh.surfaces(be.deflectorShapeVersion()>=2));
            for(var opening:openings) {
                var local=basis.local(Vec3.atLowerCornerOf(opening).subtract(centerOffset));
                result=new ArrayList<>(IndustrialMachineMesh.withoutCell(result,local.x,local.y,local.z));
            }
        }
        var next=new Skin(facing,pedestal,deflectorShape,tick,List.copyOf(openings),List.copyOf(result),panes);
        skins.put(be,next);lighting.remove(be);return next;
    }

    private static boolean finite(Vec3 v) {
        return Double.isFinite(v.x) && Double.isFinite(v.y) && Double.isFinite(v.z);
    }

    private static void containment(Matrix4f m,VertexConsumer v,Vec3 center,double time,long stored,long capacity) {
        int count=ReceiverParticleVisuals.count(stored,capacity);
        for(int index=0;index<count;index++) {
            Vec3 point=particlePoint(index,time,center),trail=particlePoint(index,time-1.5,center),tail=particlePoint(index,time-3,center);
            spark(m,v,point,.027,1,.93f,.98f,1);
            particleRibbon(m,v,trail,point,.016f,.9f);
            particleRibbon(m,v,tail,trail,.009f,.38f);
        }
    }
    private static Vec3 particlePoint(int index,double time,Vec3 center) {
        var p=ReceiverParticleVisuals.position(index,time);return center.add(p.x(),p.y(),p.z());
    }
    private static void spark(Matrix4f m,VertexConsumer vertices,Vec3 point,double radius,float r,float g,float b,float alpha) {
        for(int axis=0;axis<3;axis++)for(int reverse=0;reverse<2;reverse++)for(int corner=0;corner<4;corner++) {
            int i=reverse==0?corner:3-corner;double a=i==0||i==3?-radius:radius,c=i<2?-radius:radius;
            Vec3 offset=axis==0?new Vec3(0,a,c):axis==1?new Vec3(a,0,c):new Vec3(a,c,0);
            var p=point.add(offset);vertices.addVertex(m,(float)p.x,(float)p.y,(float)p.z).setColor(r,g,b,alpha);
        }
    }
    private static void particleRibbon(Matrix4f m,VertexConsumer vertices,Vec3 start,Vec3 end,float width,float alpha) {
        for(int axis=0;axis<2;axis++)for(int reverse=0;reverse<2;reverse++)for(int corner=0;corner<4;corner++) {
            int i=reverse==0?corner:3-corner;Vec3 p=i==0||i==3?start:end;
            double offset=i<2?-width:width;p=p.add(axis==0?offset:0,axis==1?offset:0,0);
            vertices.addVertex(m,(float)p.x,(float)p.y,(float)p.z).setColor(1,.55f,.78f,alpha);
        }
    }

    /** A 12-sided round cylinder, or a cone when its endpoint radius is smaller. */
    private static void tube(Matrix4f m, VertexConsumer v, Vec3 start, Vec3 end,
            double startRadius, double endRadius, float r, float g, float b, float alpha) {
        Vec3 direction = end.subtract(start).normalize();
        Vec3 normal = direction.cross(Math.abs(direction.y) < .9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0)).normalize();
        Vec3 tangent = direction.cross(normal).normalize();
        for (int i = 0; i < SIDES; i++) {
            double a = i * Math.PI * 2 / SIDES, next = (i + 1) * Math.PI * 2 / SIDES;
            Vec3 u = normal.scale(Math.cos(a)).add(tangent.scale(Math.sin(a)));
            Vec3 w = normal.scale(Math.cos(next)).add(tangent.scale(Math.sin(next)));
            Vec3[] points = {start.add(u.scale(startRadius)), end.add(u.scale(endRadius)),
                    end.add(w.scale(endRadius)), start.add(w.scale(startRadius))};
            // Draw both windings so the tube remains visible from inside its bounds.
            for (int reverse = 0; reverse < 2; reverse++) for (int j = 0; j < 4; j++) {
                Vec3 point = points[reverse == 0 ? j : 3 - j];
                v.addVertex(m, (float) point.x, (float) point.y, (float) point.z).setColor(r, g, b, alpha);
            }
        }
    }
}
