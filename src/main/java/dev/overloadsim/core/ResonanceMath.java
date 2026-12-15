package dev.overloadsim.core;

import java.math.BigInteger;
import java.util.*;

/** Exact power-ratio comparisons; face order is DOWN, UP, NORTH, SOUTH, WEST, EAST. */
public final class ResonanceMath {
    public record Match(int speedMilli,int[] axisRatios,String reason) {
        public boolean valid(){return speedMilli>0;}
    }
    private ResonanceMath(){}
    private static BigInteger n(long x){return BigInteger.valueOf(x);}
    public static int speed(long[] powers,int[] ratios,long base,int tolerance,int maxSpeed){return match(powers,ratios,base,tolerance,maxSpeed).speedMilli();}
    public static Match match(long[] p,int[] ratios,long base,int tolerance,int maxSpeed){
        if(p.length!=6||ratios.length<1||ratios.length>3||base<=0||tolerance<0||tolerance>25||maxSpeed<1||maxSpeed>8)throw new IllegalArgumentException("resonance parameters");
        for(long power:p)if(power<0||power>LaserMath.MAX_BEAM)throw new IllegalArgumentException("beam power");
        for(int r:ratios)if(r<1||n(base).multiply(n(r)).compareTo(n(LaserMath.MAX_BEAM))>0)throw new IllegalArgumentException("axis ratio");
        var axes=new ArrayList<Integer>();
        for(int axis=0;axis<3;axis++){
            if((p[axis*2]>0)!=(p[axis*2+1]>0))return new Match(0,new int[3],"missing_pair");
            if(p[axis*2]>0)axes.add(axis);
        }
        if(axes.size()!=ratios.length)return new Match(0,new int[3],axes.size()>ratios.length?"extra_beam":"missing_pair");
        var orders=new ArrayList<int[]>();permute(ratios.clone(),0,orders);
        Match best=null;boolean balanced=false;
        for(int[] order:orders){
            int[] mapped=new int[3];for(int i=0;i<order.length;i++)mapped[axes.get(i)]=order[i];
            long minP=0,maxP=0;int minR=1,maxR=1;boolean above=true;
            for(int axis:axes)for(int face=axis*2;face<=axis*2+1;face++){
                int r=mapped[axis];long power=p[face];above&=n(power).compareTo(n(base).multiply(n(r)))>=0;
                if(minP==0||n(power).multiply(n(minR)).compareTo(n(minP).multiply(n(r)))<0){minP=power;minR=r;}
                if(maxP==0||n(power).multiply(n(maxR)).compareTo(n(maxP).multiply(n(r)))>0){maxP=power;maxR=r;}
            }
            boolean ratioOk=n(maxP).multiply(n(minR)).multiply(n(100)).compareTo(n(minP).multiply(n(maxR)).multiply(n(100+tolerance)))<=0;
            balanced|=ratioOk;
            if(ratioOk&&above){int speed=n(minP).multiply(n(1000)).divide(n(minR).multiply(n(base))).min(n(maxSpeed*1000L)).intValueExact();if(best==null||speed>best.speedMilli())best=new Match(speed,mapped,"");}
        }
        return best!=null?best:new Match(0,new int[3],balanced?"below_power":"ratio_mismatch");
    }
    private static void permute(int[] a,int index,List<int[]> out){if(index==a.length){out.add(a.clone());return;}for(int i=index;i<a.length;i++){int x=a[index];a[index]=a[i];a[i]=x;permute(a,index+1,out);x=a[index];a[index]=a[i];a[i]=x;}}
}
