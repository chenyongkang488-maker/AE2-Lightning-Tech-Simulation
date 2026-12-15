package dev.overloadsim.core;
/** Six apertures, a clear center, and a controller on the front lower edge. */
public final class ResonanceGeometry {
    public enum Part { CONTROLLER, FRAME, GLASS, RECEIVER, AIR }
    private ResonanceGeometry(){}
    public static Part part(int x,int y,int z){
        if(x<0||x>6||y<0||y>6||z<0||z>6)throw new IllegalArgumentException("outside resonance chamber");
        if(x==3&&y==0&&z==0)return Part.CONTROLLER;
        int boundaries=(x==0||x==6?1:0)+(y==0||y==6?1:0)+(z==0||z==6?1:0);
        if(boundaries>=2)return Part.FRAME;
        if(boundaries==0)return Part.AIR;
        if((x==3?1:0)+(y==3?1:0)+(z==3?1:0)==2)return Part.RECEIVER;
        return Part.GLASS;
    }
}
