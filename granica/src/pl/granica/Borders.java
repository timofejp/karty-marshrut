package pl.granica;
import java.io.*;
import java.util.*;
/** Границы стран внутри приложения, без интернета. Координаты int = градусы * 10000. */
public class Borders {
  static final class Ring { int[] p; int x0=Integer.MAX_VALUE,y0=Integer.MAX_VALUE,x1=Integer.MIN_VALUE,y1=Integer.MIN_VALUE; }
  private final LinkedHashMap<String,Ring[]> all=new LinkedHashMap<String,Ring[]>();
  public Borders(InputStream in) throws IOException {
    DataInputStream d=new DataInputStream(new BufferedInputStream(in,1<<16));
    int n=d.readInt();
    for(int i=0;i<n;i++){
      String cc=""+(char)d.readByte()+(char)d.readByte();
      Ring[] rs=new Ring[d.readInt()];
      for(int k=0;k<rs.length;k++){
        Ring r=new Ring(); r.p=new int[d.readInt()*2];
        for(int j=0;j<r.p.length;j+=2){
          int x=d.readInt(),y=d.readInt(); r.p[j]=x; r.p[j+1]=y;
          r.x0=Math.min(r.x0,x); r.x1=Math.max(r.x1,x); r.y0=Math.min(r.y0,y); r.y1=Math.max(r.y1,y);
        }
        rs[k]=r;
      }
      all.put(cc,rs);
    }
    d.close();
  }
  private static boolean inside(Ring[] rs,double x,double y){
    boolean in=false;
    for(Ring r:rs){
      if(x<r.x0||x>r.x1||y<r.y0||y>r.y1) continue;
      int n=r.p.length;
      for(int i=0,j=n-2;i<n;j=i,i+=2){
        double yi=r.p[i+1],yj=r.p[j+1];
        if((yi>y)!=(yj>y) && x<(double)(r.p[j]-r.p[i])*(y-yi)/(yj-yi)+r.p[i]) in=!in;
      }
    }
    return in;
  }
  /** Код страны или null (море, вне карты). */
  public String country(double lat,double lon,String hint){
    double x=lon*1e4,y=lat*1e4;
    if(hint!=null){ Ring[] h=all.get(hint); if(h!=null&&inside(h,x,y)) return hint; }
    for(Map.Entry<String,Ring[]> e:all.entrySet()) if(inside(e.getValue(),x,y)) return e.getKey();
    return null;
  }
  /** Расстояние в метрах до ближайшей линии границы этой страны, не больше cap. */
  public double depth(String cc,double lat,double lon,double cap){
    Ring[] rs=all.get(cc); if(rs==null) return 0;
    double ky=11.12, kx=ky*Math.cos(Math.toRadians(lat)), x=lon*1e4, y=lat*1e4, best=cap;
    double mx=cap/kx, my=cap/ky;
    for(Ring r:rs){
      if(x<r.x0-mx||x>r.x1+mx||y<r.y0-my||y>r.y1+my) continue;
      int n=r.p.length;
      for(int i=0,j=n-2;i<n;j=i,i+=2){
        double ax=(r.p[j]-x)*kx, ay=(r.p[j+1]-y)*ky, bx=(r.p[i]-x)*kx, by=(r.p[i+1]-y)*ky;
        double dx=bx-ax, dy=by-ay, l=dx*dx+dy*dy, t=l>0?Math.max(0,Math.min(1,-(ax*dx+ay*dy)/l)):0;
        double d=Math.hypot(ax+t*dx,ay+t*dy); if(d<best) best=d;
      }
    }
    return best;
  }
}
