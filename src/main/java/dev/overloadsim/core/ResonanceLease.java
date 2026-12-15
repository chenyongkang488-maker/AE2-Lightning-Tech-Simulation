package dev.overloadsim.core;
import java.util.*;
/** Transient per-port receipts. Never serialize optical leases into a saved machine. */
public final class ResonanceLease {
    private record Receipt(long power,long tick){}
    private final List<Map<Object,Receipt>> ports=new ArrayList<>();
    public ResonanceLease(){for(int i=0;i<6;i++)ports.add(new HashMap<>());}
    public boolean receive(int port,Object source,long power,long tick,long now){return update(port,source,power,tick,now,false);}
    public boolean refresh(int port,Object source,long power,long tick,long now){return update(port,source,power,tick,now,true);}
    private boolean update(int port,Object source,long power,long tick,long now,boolean refresh){
        if(port<0||port>=6||source==null||power<0||power>LaserMath.MAX_BEAM||tick<0||tick>now||now-tick>=22)return false;
        var previous=ports.get(port).get(source);if(previous!=null&&previous.tick()>tick)return false;
        if(!refresh&&previous!=null&&previous.tick()==tick)power=Math.max(previous.power(),power);
        ports.get(port).put(source,new Receipt(power,tick));return true;
    }
    public long power(int port,long now){var map=ports.get(port);map.values().removeIf(r->r.tick()>now||now-r.tick()>=22);return map.values().stream().mapToLong(Receipt::power).max().orElse(0);}
    public long[] powers(long now){long[] result=new long[6];for(int i=0;i<6;i++)result[i]=power(i,now);return result;}
    public void release(int port,Object source){ports.get(port).remove(source);}
    public void clear(int port){ports.get(port).clear();}
    public void clear(){ports.forEach(Map::clear);}
}
