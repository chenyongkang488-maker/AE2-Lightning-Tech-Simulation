package dev.overloadsim.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ResonanceMathTest {
    private int speed(long[] ports,int[] ratios,long base,int tolerance,int max) throws Exception {
        return (int)Class.forName("dev.overloadsim.core.ResonanceMath").getMethod("speed",long[].class,int[].class,long.class,int.class,int.class).invoke(null,ports,ratios,base,tolerance,max);
    }
    @Test void pairsAxesAndTolerance() throws Exception {
        assertEquals(1000,speed(new long[]{100,100,0,0,0,0},new int[]{1},100,5,8));
        assertEquals(1000,speed(new long[]{0,0,100,105,0,0},new int[]{1},100,5,8));
        assertEquals(0,speed(new long[]{100,106,0,0,0,0},new int[]{1},100,5,8));
        assertEquals(0,speed(new long[]{99,100,0,0,0,0},new int[]{1},100,5,8));
        assertEquals(0,speed(new long[]{100,100,1,0,0,0},new int[]{1},100,5,8));
    }
    @Test void permutationsFixedPointAndCap() throws Exception {
        assertEquals(1500,speed(new long[]{300,300,0,0,150,150},new int[]{1,2},100,5,8));
        assertEquals(1000,speed(new long[]{400,400,100,100,200,200},new int[]{1,2,4},100,5,8));
        assertEquals(8000,speed(new long[]{10000,10000,0,0,0,0},new int[]{1},100,5,8));
        assertEquals(0,speed(new long[]{100,0,100,100,0,0},new int[]{1},100,5,8));
    }
    @Test void largeValuesCannotOverflow() throws Exception {
        long p=1_000_000_000_000_000L;
        assertEquals(1000,speed(new long[]{p,p,p/2,p/2,p/4,p/4},new int[]{1,2,4},p/4,5,8));
        assertEquals(0,speed(new long[]{p,p,1,1,0,0},new int[]{1,2},1,5,8));
    }
}
