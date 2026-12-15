package dev.overloadsim.core;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ResonanceLeaseTest {
    @Test void portsSourcesExpiryAndRefreshAreIndependent() throws Exception {
        var c=Class.forName("dev.overloadsim.core.ResonanceLease");var lease=c.getConstructor().newInstance();
        var receive=c.getMethod("receive",int.class,Object.class,long.class,long.class,long.class);
        var power=c.getMethod("power",int.class,long.class);
        receive.invoke(lease,0,"same-root",100L,10L,10L);receive.invoke(lease,1,"same-root",100L,10L,10L);
        receive.invoke(lease,0,"other",80L,10L,10L);
        assertEquals(100L,power.invoke(lease,0,10L));
        c.getMethod("refresh",int.class,Object.class,long.class,long.class,long.class).invoke(lease,0,"same-root",50L,10L,10L);
        assertEquals(80L,power.invoke(lease,0,10L));assertEquals(100L,power.invoke(lease,1,10L));
        c.getMethod("release",int.class,Object.class).invoke(lease,0,"other");assertEquals(50L,power.invoke(lease,0,10L));
        assertEquals(100L,power.invoke(lease,1,31L));assertEquals(0L,power.invoke(lease,1,32L));
        assertEquals(false,receive.invoke(lease,0,"future",100L,40L,35L));
    }
}
