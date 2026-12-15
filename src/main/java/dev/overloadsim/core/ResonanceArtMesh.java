package dev.overloadsim.core;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import dev.overloadsim.core.ReceiverShellMesh.Quad;
import dev.overloadsim.core.ReceiverShellMesh.Vertex;

/** Immutable artwork shared verbatim with the editable Blockbench projects. Units are blocks. */
public final class ResonanceArtMesh {
    public record Face(Quad quad,String texture,boolean glass) {}
    private static final List<Face> SHELL=read("chamber");
    private static final List<List<Face>> CRYSTALS=List.of(read("crystal_idle"),read("crystal_t1"),read("crystal_t2"),read("crystal_t3"));
    private ResonanceArtMesh() {}
    public static List<Face> shell(){return SHELL;}
    public static List<Face> crystal(){return crystal(0);}
    public static List<Face> crystal(int tier){return CRYSTALS.get(tier>=1&&tier<=3?tier:0);}

    private static List<Face> read(String name) {
        String path="/assets/overload_sim/resonance_art/"+name+".json";
        try(var stream=ResonanceArtMesh.class.getResourceAsStream(path)) {
            if(stream==null)throw new IOException("Missing artwork "+path);
            var data=JsonParser.parseReader(new InputStreamReader(stream,StandardCharsets.UTF_8)).getAsJsonObject();
            var result=new ArrayList<Face>();
            for(var value:data.getAsJsonArray("boxes")) {
                var box=value.getAsJsonObject();double[] a=coords(box.getAsJsonArray("from")),b=coords(box.getAsJsonArray("to"));
                double x=a[0],y=a[1],z=a[2],X=b[0],Y=b[1],Z=b[2];
                Map<String,double[][]> sides=Map.of(
                    "north",new double[][]{{X,Y,z},{X,y,z},{x,y,z},{x,Y,z}},
                    "south",new double[][]{{x,Y,Z},{x,y,Z},{X,y,Z},{X,Y,Z}},
                    "west",new double[][]{{x,Y,z},{x,y,z},{x,y,Z},{x,Y,Z}},
                    "east",new double[][]{{X,Y,Z},{X,y,Z},{X,y,z},{X,Y,z}},
                    "up",new double[][]{{x,Y,z},{x,Y,Z},{X,Y,Z},{X,Y,z}},
                    "down",new double[][]{{x,y,Z},{x,y,z},{X,y,z},{X,y,Z}});
                for(var side:box.getAsJsonObject("faces").entrySet()) {
                    var f=side.getValue().getAsJsonObject();var uv=f.getAsJsonArray("uv");
                    double u=uv.get(0).getAsDouble(),v=uv.get(1).getAsDouble(),U=uv.get(2).getAsDouble(),V=uv.get(3).getAsDouble();
                    double[][] tex={{u,v},{u,V},{U,V},{U,v}};
                    int turn=f.has("rotation")?f.get("rotation").getAsInt()/90:0;
                    double[][] rotated=new double[4][];for(int i=0;i<4;i++)rotated[i]=tex[(i+turn)%4];
                    result.add(face(sides.get(side.getKey()),rotated,data.get("texture").getAsString(),data.getAsJsonArray("texture_size").get(0).getAsDouble(),false));
                }
            }
            for(var value:data.getAsJsonArray("panes")) {
                var p=value.getAsJsonObject();var points=p.getAsJsonArray("vertices");var uv=p.getAsJsonArray("uv");
                double[][] positions=new double[4][],tex=new double[4][];
                for(int i=0;i<4;i++){positions[i]=coords(points.get(i).getAsJsonArray());tex[i]=coords(uv.get(i).getAsJsonArray());}
                result.add(face(positions,tex,p.get("texture").getAsString(),32,p.get("glass").getAsBoolean()));
            }
            return List.copyOf(result);
        }catch(IOException|RuntimeException ex){throw new IllegalStateException("Invalid resonance artwork "+path,ex);}
    }
    private static double[] coords(JsonArray a){double[] out=new double[a.size()];for(int i=0;i<out.length;i++)out[i]=a.get(i).getAsDouble();return out;}
    private static Face face(double[][] p,double[][] uv,String texture,double pixels,boolean glass) {
        double ax=p[1][0]-p[0][0],ay=p[1][1]-p[0][1],az=p[1][2]-p[0][2];
        double bx=p[2][0]-p[0][0],by=p[2][1]-p[0][1],bz=p[2][2]-p[0][2];
        double nx=ay*bz-az*by,ny=az*bx-ax*bz,nz=ax*by-ay*bx,length=Math.sqrt(nx*nx+ny*ny+nz*nz);
        if(length<1e-8)throw new IllegalArgumentException("Degenerate artwork face");
        Vertex[] v=new Vertex[4];for(int i=0;i<4;i++)v[i]=new Vertex(p[i][0]/16,p[i][1]/16,p[i][2]/16,nx/length,ny/length,nz/length,uv[i][0]/pixels,uv[i][1]/pixels);
        return new Face(new Quad(v[0],v[1],v[2],v[3]),texture,glass);
    }
}
