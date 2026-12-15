package dev.overloadsim.core;

import org.junit.jupiter.api.Test;
import java.lang.reflect.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class ResonanceArtMeshTest {
    @Test void cubeUvMatchesMinecraftFaceInfoForAllSixSidesAndRotatedFaces() throws Exception {
        try(var stream=getClass().getResourceAsStream("/assets/overload_sim/resonance_art/chamber.json")) {
            var root=com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(stream,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            var actual=faces("shell");int index=0;Set<String> covered=new HashSet<>();
            // Vertex order from Minecraft 1.21.1 FaceInfo, independent of the art reader.
            Map<String,int[][]> corners=Map.of("north",new int[][]{{1,1,0},{1,0,0},{0,0,0},{0,1,0}},"south",new int[][]{{0,1,1},{0,0,1},{1,0,1},{1,1,1}},"west",new int[][]{{0,1,0},{0,0,0},{0,0,1},{0,1,1}},"east",new int[][]{{1,1,1},{1,0,1},{1,0,0},{1,1,0}},"up",new int[][]{{0,1,0},{0,1,1},{1,1,1},{1,1,0}},"down",new int[][]{{0,0,1},{0,0,0},{1,0,0},{1,0,1}});
            for(var box:root.getAsJsonArray("boxes")) {
                var c=box.getAsJsonObject();var lo=c.getAsJsonArray("from");var hi=c.getAsJsonArray("to");
                for(var side:c.getAsJsonObject("faces").entrySet()) {
                    var f=side.getValue().getAsJsonObject();int rotation=f.get("rotation").getAsInt()/90;var uv=f.getAsJsonArray("uv");var pts=points(actual.get(index++));covered.add(side.getKey()+rotation);
                    for(int j=0;j<4;j++) {
                        int[] v=corners.get(side.getKey())[j];double[] pos=new double[3];for(int k=0;k<3;k++)pos[k]=(v[k]==0?lo:hi).get(k).getAsDouble()/16;
                        var p=pts.stream().filter(t->Math.abs(n(t,"x")-pos[0])<1e-8&&Math.abs(n(t,"y")-pos[1])<1e-8&&Math.abs(n(t,"z")-pos[2])<1e-8).findFirst().orElseThrow();
                        int shifted=(j+rotation)%4;
                        assertEquals(uv.get(shifted<2?0:2).getAsDouble()/256,n(p,"u"),1e-9,side.getKey()+" U");
                        assertEquals(uv.get(shifted==0||shifted==3?1:3).getAsDouble()/256,n(p,"v"),1e-9,side.getKey()+" V");
                    }
                }
            }
            for(String side:corners.keySet()){assertTrue(covered.contains(side+"0"));assertTrue(covered.contains(side+"1"));}
        }
    }
    private List<?> faces(String method) throws Exception {
        return (List<?>)Class.forName("dev.overloadsim.core.ResonanceArtMesh").getMethod(method).invoke(null);
    }
    private double n(Object point,String name) {
        try { return ((Number)point.getClass().getMethod(name).invoke(point)).doubleValue(); }
        catch(Exception ex){throw new AssertionError(ex);}
    }
    private Object quad(Object face) throws Exception {return face.getClass().getMethod("quad").invoke(face);}
    private List<Object> points(Object face) throws Exception {
        Object q=quad(face);return List.of(q.getClass().getMethod("a").invoke(q),q.getClass().getMethod("b").invoke(q),q.getClass().getMethod("c").invoke(q),q.getClass().getMethod("d").invoke(q));
    }
    @Test void shellIsBoundedAndHasContinuousMembersAndSixOpenNormals() throws Exception {
        var faces=faces("shell"); assertEquals(21*6+24,faces.size()); // 8 nodes + 13 beams + 24 panes. Ports stay baked.
        for(var f:faces)for(var p:points(f)) {
            assertTrue(Math.abs(n(p,"x"))<=3.5 && Math.abs(n(p,"y"))<=3.5 && Math.abs(n(p,"z"))<=3.5);
            assertTrue(n(p,"u")>=0&&n(p,"u")<=1&&n(p,"v")>=0&&n(p,"v")<=1);
            assertEquals(1,Math.sqrt(Math.pow(n(p,"nx"),2)+Math.pow(n(p,"ny"),2)+Math.pow(n(p,"nz"),2)),1e-7);
        }
        for(int axis=0;axis<3;axis++)for(int sign:new int[]{-1,1}) {
            final int a=axis,s=sign;String[] axes={"x","y","z"};
            for(var f:faces) {
                var p=points(f);double plane=n(p.getFirst(),axes[a]);
                if(s*plane<2.5||!p.stream().allMatch(v->Math.abs(n(v,axes[a])-plane)<1e-7))continue;
                boolean covers=true;
                for(int t=0;t<3;t++)if(t!=a) {
                    String ax=axes[t];double lo=p.stream().mapToDouble(v->n(v,ax)).min().orElseThrow(),hi=p.stream().mapToDouble(v->n(v,ax)).max().orElseThrow();
                    covers &= lo<.5&&hi>-.5;
                }
                assertFalse(covers,"Keep the entire physical port cell clear of shell geometry");
            }
        }
    }
    @Test void pinnedTiersUseDifferentThreeDimensionalMeshesAndUnknownRecipesUseIdle() {
        assertSame(ResonanceArtMesh.crystal(),ResonanceArtMesh.crystal(0));
        assertSame(ResonanceArtMesh.crystal(),ResonanceArtMesh.crystal(4));
        var sizes = new HashSet<Integer>();
        for(int tier=1;tier<=3;tier++) {
            var faces=ResonanceArtMesh.crystal(tier);
            assertTrue(sizes.add(faces.size()));
            assertTrue(faces.size()<=240);
            double depth=0;
            for(var f:faces) {
                assertEquals("item/resonance_crystal_t"+tier,f.texture());
                for(var p:List.of(f.quad().a(),f.quad().b(),f.quad().c(),f.quad().d())) {
                    assertTrue(p.u()>=0&&p.u()<=1&&p.v()>=0&&p.v()<=1);
                    depth=Math.max(depth,Math.abs(p.z()));
                }
            }
            assertTrue(depth>.35);
        }
    }
    @Test void crystalFacetsHaveDepthAndOutwardWinding() throws Exception {
        var faces=faces("crystal");assertEquals(18,faces.size());
        for(var f:faces) {
            var pts=points(f);var p=pts.getFirst();
            double cx=pts.stream().mapToDouble(v->n(v,"x")).average().orElseThrow();
            double cy=pts.stream().mapToDouble(v->n(v,"y")).average().orElseThrow();
            double cz=pts.stream().mapToDouble(v->n(v,"z")).average().orElseThrow();
            assertTrue(cx*n(p,"nx")+cy*n(p,"ny")+cz*n(p,"nz")>0,"Facets must face outward, including pointed caps");
        }
    }
}
