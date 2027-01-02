package pl.granica;
/** Переезд засчитывается: 300 м вглубь новой страны и ещё 500 м пути (или 3 минуты). */
public class Detector {
  public static final class Crossing { public final String from,to; public final long time;
    Crossing(String f,String t,long m){from=f;to=t;time=m;} }
  static final double DEPTH=300, TRAVEL=500; static final long WAIT=180000, FORGET=6*3600000L;
  private final Borders b;
  public String current; public long lastTime;
  private String cand; private long candTime,deepTime; private boolean deep; private double travel,lastLat,lastLon; private boolean has;
  public Detector(Borders b){this.b=b;}
  public Crossing update(double lat,double lon,long t){
    double step=has?meters(lastLat,lastLon,lat,lon):0;
    has=true; lastLat=lat; lastLon=lon;
    String cc=b.country(lat,lon,cand!=null?cand:current);
    if(cc==null) return null;
    // долго не было сигнала (планшет выключен): просто запоминаем страну
    boolean stale=lastTime>0&&t-lastTime>FORGET; lastTime=t;
    if(current==null||stale){current=cc;cand=null;return null;}
    if(cc.equals(current)){cand=null;return null;}
    if(!cc.equals(cand)){cand=cc;candTime=t;deep=false;}
    if(!deep){
      if(b.depth(cc,lat,lon,DEPTH+1)>=DEPTH){deep=true;deepTime=t;travel=0;}
      return null;
    }
    travel+=step;
    if(travel>=TRAVEL||t-deepTime>=WAIT){
      Crossing c=new Crossing(current,cc,candTime); current=cc; cand=null; return c;
    }
    return null;
  }
  static double meters(double a,double o,double c,double d){
    return Math.hypot((c-a)*111200,(d-o)*111200*Math.cos(Math.toRadians(a)));
  }
}
