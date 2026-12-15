package dev.overloadsim.core;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class ResonanceGeometryTest {
    @Test void exactSevenCubeBillOfMaterialsAndHollowInterior() throws Exception {
        var method=Class.forName("dev.overloadsim.core.ResonanceGeometry").getMethod("part",int.class,int.class,int.class);
        var counts=new HashMap<String,Integer>();
        for(int x=0;x<7;x++)for(int y=0;y<7;y++)for(int z=0;z<7;z++)counts.merge(method.invoke(null,x,y,z).toString(),1,Integer::sum);
        assertEquals(Map.of("CONTROLLER",1,"FRAME",67,"GLASS",144,"RECEIVER",6,"AIR",125),counts);
    }
}
