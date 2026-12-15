package dev.overloadsim.resonance;
record ResonanceSettings(long laserThreshold,int maxParallel,int cycleTicks,int slotCapacity,int tankCapacity,int itemExportLimit,int fluidExportLimit){
 static ResonanceSettings capture(){return new ResonanceSettings(1_000_000_000L,1,400,slotLimit(),tankLimit(),Integer.MAX_VALUE,Integer.MAX_VALUE);}
 static int slotLimit(){return 1_000_000;}
 static int tankLimit(){return 1_024_000_000;}
}
