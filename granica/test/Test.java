import pl.granica.*;
import java.io.*;
public class Test {
  static Borders b; static int fail=0;
  static void check(String n,boolean ok){System.out.println((ok?"ok   ":"FAIL ")+n); if(!ok) fail++;}
  static String drive(Detector d,double lat1,double lon1,double lat2,double lon2,int sec){
    String out="";
    for(int i=0;i<=sec;i++){Detector.Crossing c=d.update(lat1+(lat2-lat1)*i/sec,lon1+(lon2-lon1)*i/sec,1000000+1000L*i);
      if(c!=null) out+=c.from+">"+c.to+"@"+((c.time-1000000)/1000)+" after "+i+";";}
    return out;
  }
  public static void main(String[] a) throws Exception {
    b=new Borders(new FileInputStream("assets/borders.bin"));
    String[][] pts={{"48.8566,2.3522","FR"},{"52.52,13.405","DE"},{"52.23,21.01","PL"},{"50.85,4.35","BE"},{"49.61,6.13","LU"},{"52.37,4.9","NL"},{"40.42,-3.70","ES"},{"45.07,7.69","IT"},{"47.37,8.54","CH"},{"50.08,14.43","CZ"}};
    for(String[] p:pts){String[] q=p[0].split(",");check("город в "+p[1],p[1].equals(b.country(Double.parseDouble(q[0]),Double.parseDouble(q[1]),null)));}
    Detector d=new Detector(b); String r=drive(d,48.573,7.775,48.573,7.86,290); System.out.println(r);
    check("Страсбург → Кель: один переезд FR>DE",r.startsWith("FR>DE")&&r.split(";").length==1);
    d=new Detector(b); r=drive(d,49.45,1.0,49.46,1.2,600); check("внутри Франции тихо",r.isEmpty());
    // заезд за линию меньше чем на 300 м и назад
    d=new Detector(b); double lon=7.79; while(!"DE".equals(b.country(48.573,lon,null))) lon+=0.0002;
    r=""; r+=drive(d,48.573,lon-0.01,48.573,lon+0.002,50); r+=drive(d,48.573,lon+0.002,48.573,lon-0.01,50); check("вдоль самой линии тихо",r.isEmpty());
    d=new Detector(b); d.current="FR"; d.lastTime=1; Detector.Crossing c=d.update(52.52,13.405,90000000L); check("после долгого выключения без сигнала",c==null&&"DE".equals(d.current));
    check("солнце в полдень в январе над горизонтом",Sun.elevation(48.8,2.3,1799064000000L)>10);
    check("в полночь под горизонтом",Sun.elevation(48.8,2.3,1799064000000L+43200000L)<-20);
    System.exit(fail==0?0:1);
  }
}
