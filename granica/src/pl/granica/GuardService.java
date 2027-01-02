package pl.granica;
import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.location.*;
import android.os.*;
import android.provider.Settings;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.*;
import org.json.JSONObject;
/** Работает в фоне: следит за GPS и показывает табличку. */
public class GuardService extends Service implements LocationListener {
  static final String TEST_DAY="day",TEST_NIGHT="night",DRIVE="drive",STOP="stop";
  static volatile String status="Не запущено";
  private Borders borders; private Detector det; private JSONObject names;
  private Card card; private SharedPreferences sp;
  private final Handler h=new Handler(Looper.getMainLooper());
  private long slowSince; private Location last; private boolean listening, simulating; private String lastNote="";

  @Override public IBinder onBind(Intent i){return null;}

  @Override public void onCreate(){
    super.onCreate();
    sp=getSharedPreferences("g",0); card=new Card(this);
    NotificationChannel ch=new NotificationChannel("g","Слежение за границей",NotificationManager.IMPORTANCE_LOW);
    ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(ch);
    try{
      InputStream in=getAssets().open("borders.bin"); borders=new Borders(in);
      InputStream n=getAssets().open("names.json"); Scanner s=new Scanner(n,"UTF-8").useDelimiter("\\A");
      names=new JSONObject(s.next()); s.close();
    }catch(Exception e){throw new RuntimeException(e);}
    det=new Detector(borders); det.current=sp.getString("cc",null); det.lastTime=sp.getLong("t",0);
  }

  private Notification note(String text){
    PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE);
    return new Notification.Builder(this,"g").setSmallIcon(R.drawable.ic_stat).setContentTitle("Граница")
      .setContentText(text).setContentIntent(open).setOngoing(true).build();
  }

  @Override public int onStartCommand(Intent i,int flags,int id){
    String a=i==null?null:i.getAction();
    if(STOP.equals(a)){sp.edit().putBoolean("on",false).apply(); status="Остановлено"; stopSelf(); return START_NOT_STICKY;}
    boolean fine=checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==0;
    if(!fine){status="Нет разрешения на геолокацию"; stopSelf(); return START_NOT_STICKY;}
    try{ startForeground(1,note("Жду сигнал GPS"),ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION); }
    catch(Exception e){status="Android не дал запустить: откройте приложение"; stopSelf(); return START_NOT_STICKY;}
    if(!listening){
      LocationManager lm=(LocationManager)getSystemService(LOCATION_SERVICE);
      lm.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000,0,this,Looper.getMainLooper());
      listening=true; status="Жду сигнал GPS";
    }
    if(TEST_DAY.equals(a)||TEST_NIGHT.equals(a)){show("FR",System.currentTimeMillis(),TEST_NIGHT.equals(a));slowSince=0;}
    if(DRIVE.equals(a)) simulate();
    return START_STICKY;
  }

  @Override public void onDestroy(){
    h.removeCallbacksAndMessages(null);
    if(listening)((LocationManager)getSystemService(LOCATION_SERVICE)).removeUpdates(this);
    card.hide(); super.onDestroy();
  }

  private String name(String cc){return names.optString(cc,cc);}

  private boolean night(double lat,double lon){
    int m=sp.getInt("theme",0); if(m==1) return false; if(m==2) return true;
    return Sun.elevation(lat,lon,System.currentTimeMillis())<-3;
  }

  private void show(String cc,long time,boolean night){
    if(!Settings.canDrawOverlays(this)){status="Нет разрешения «поверх других приложений»";return;}
    slowSince=0;
    card.show(cc,name(cc),new SimpleDateFormat("HH:mm",Locale.getDefault()).format(new Date(time)),night);
  }

  /** Табличка гаснет, когда скорость меньше 3 км/ч десять секунд подряд. */
  private void stopCheck(float speed){
    if(!card.visible()){slowSince=0;return;}
    long now=SystemClock.elapsedRealtime();
    if(speed>0.83f){slowSince=0;return;}
    if(slowSince==0) slowSince=now; else if(now-slowSince>=10000){card.hide();slowSince=0;}
  }

  @Override public void onLocationChanged(Location l){
    if(simulating||l.getAccuracy()>60) return;
    float speed=l.hasSpeed()?l.getSpeed()
      :last==null?0:l.distanceTo(last)/Math.max(1,(l.getElapsedRealtimeNanos()-last.getElapsedRealtimeNanos())/1e9f);
    last=l;
    Detector.Crossing c=det.update(l.getLatitude(),l.getLongitude(),System.currentTimeMillis());
    if(det.current!=null){
      sp.edit().putString("cc",det.current).putLong("t",det.lastTime).apply();
      status="Слежу. Сейчас: "+name(det.current);
      if(!status.equals(lastNote)){lastNote=status;((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).notify(1,note(status));}
    }
    if(c!=null) show(c.to,c.time,night(l.getLatitude(),l.getLongitude()));
    stopCheck(speed);
  }
  @Override public void onProviderEnabled(String p){}
  @Override public void onProviderDisabled(String p){status="GPS выключен";}
  @Override public void onStatusChanged(String p,int s,Bundle b){}

  /** Пробный переезд Франция → Германия: настоящая логика на выдуманных точках. */
  private void simulate(){
    if(simulating) return; simulating=true; card.hide();
    final Detector d=new Detector(borders);
    h.postDelayed(new Runnable(){
      int n=0, stopAt=-1; long t=System.currentTimeMillis(); double lon=7.790;
      public void run(){
        boolean moving=stopAt<0||n<stopAt;
        if(moving) lon+=22/(111200*Math.cos(Math.toRadians(48.573)));
        t+=1000; n++;
        Detector.Crossing c=d.update(48.573,lon,t);
        if(c!=null){show(c.to,System.currentTimeMillis(),night(48.573,lon));stopAt=n+60;}
        stopCheck(moving?22:0);
        if(n<400&&(stopAt<0||card.visible())) h.postDelayed(this,250); else simulating=false;
      }
    },8000);
  }
}
