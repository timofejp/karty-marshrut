package pl.granica;
/** Высота солнца над горизонтом, градусы: для выбора дневной или ночной таблички. */
public class Sun {
  public static double elevation(double lat,double lon,long ms){
    double d=ms/86400000.0-10957.5;
    double g=Math.toRadians(357.529+0.98560028*d), q=280.459+0.98564736*d;
    double l=Math.toRadians(q+1.915*Math.sin(g)+0.020*Math.sin(2*g)), e=Math.toRadians(23.439-0.00000036*d);
    double ra=Math.atan2(Math.cos(e)*Math.sin(l),Math.cos(l)), dec=Math.asin(Math.sin(e)*Math.sin(l));
    double h=Math.toRadians((18.697374558+24.06570982441908*d)*15+lon)-ra, f=Math.toRadians(lat);
    return Math.toDegrees(Math.asin(Math.sin(f)*Math.sin(dec)+Math.cos(f)*Math.cos(dec)*Math.cos(h)));
  }
}
