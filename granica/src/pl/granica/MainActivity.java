package pl.granica;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
public class MainActivity extends Activity {
  private LinearLayout box; private TextView status; private SharedPreferences sp;
  private final Handler h=new Handler(Looper.getMainLooper());
  private static final String FINE="android.permission.ACCESS_FINE_LOCATION",COARSE="android.permission.ACCESS_COARSE_LOCATION",
    BG="android.permission.ACCESS_BACKGROUND_LOCATION",NOTIFY="android.permission.POST_NOTIFICATIONS";

  @Override public void onCreate(Bundle b){super.onCreate(b); sp=getSharedPreferences("g",0);}
  @Override public void onResume(){super.onResume(); build(); if(ready()&&sp.getBoolean("on",true)) send(null); tick.run();}
  @Override public void onPause(){super.onPause(); h.removeCallbacks(tick); h.removeCallbacks(hidePreview); hidePreview.run();}
  private final Runnable tick=new Runnable(){public void run(){status.setText(GuardService.status); h.removeCallbacks(this); h.postDelayed(this,1000);}};
  @Override public void onRequestPermissionsResult(int c,String[] p,int[] r){build(); if(ready()) send(null);}

  private Card preview;
  private final Runnable hidePreview=new Runnable(){public void run(){if(preview!=null) preview.hide();}};
  /** Ползунок размера 50–150%; пока его двигают, внизу экрана видна сама табличка. */
  private void sizeControl(){
    int pct=sp.getInt("size",100);
    final TextView label=text("Размер таблички: "+pct+"%",20);
    SeekBar bar=new SeekBar(this); bar.setMax(20); bar.setProgress((pct-50)/5); bar.setPadding(dp(24),dp(16),dp(24),dp(16)); box.addView(bar);
    bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
      public void onStartTrackingTouch(SeekBar s){showPreview();}
      public void onProgressChanged(SeekBar s,int p,boolean user){
        int v=50+p*5; sp.edit().putInt("size",v).apply(); label.setText("Размер таблички: "+v+"%");
        if(preview!=null) preview.resize();
      }
      public void onStopTrackingTouch(SeekBar s){h.removeCallbacks(hidePreview); h.postDelayed(hidePreview,3000);}
    });
  }
  private void showPreview(){
    h.removeCallbacks(hidePreview);
    if(!Settings.canDrawOverlays(this)){toast("Сначала пункт 1");return;}
    if(preview==null){preview=new Card(this); preview.gravity=Gravity.BOTTOM;}
    if(!preview.visible()) preview.show("FR","Франция",new java.text.SimpleDateFormat("HH:mm",java.util.Locale.getDefault()).format(new java.util.Date()),sp.getInt("theme",0)==2);
  }

  private boolean has(String p){return checkSelfPermission(p)==0;}
  private boolean ready(){return has(FINE)&&Settings.canDrawOverlays(this);}
  private boolean battery(){return ((PowerManager)getSystemService(POWER_SERVICE)).isIgnoringBatteryOptimizations(getPackageName());}
  private int dp(int v){return (int)(v*getResources().getDisplayMetrics().density);}

  private void build(){
    box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(dp(24),dp(16),dp(24),dp(40));
    text("Граница",28); status=text(GuardService.status,18);
    sizeControl();
    text("Разрешения (нажмите по очереди)",20);
    step(Settings.canDrawOverlays(this),"1. Показывать поверх других приложений",new Runnable(){public void run(){
      startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));}});
    step(has(FINE),"2. Геолокация: точная, «При использовании»",new Runnable(){public void run(){
      if(Build.VERSION.SDK_INT>=33) requestPermissions(new String[]{FINE,COARSE,NOTIFY},1); else requestPermissions(new String[]{FINE,COARSE},1);}});
    step(has(BG),"3. Геолокация: «Разрешить в любом режиме»",new Runnable(){public void run(){
      if(has(FINE)) requestPermissions(new String[]{BG},2); else toast("Сначала пункт 2");}});
    step(battery(),"4. Не экономить батарею на этом приложении",new Runnable(){public void run(){
      startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,Uri.parse("package:"+getPackageName())));}});
    text("Проверка дома",20);
    button("Показать дневную табличку",new Runnable(){public void run(){test(GuardService.TEST_DAY);}});
    button("Показать ночную табличку",new Runnable(){public void run(){test(GuardService.TEST_NIGHT);}});
    button("Пробный переезд Франция → Германия",new Runnable(){public void run(){
      if(test(GuardService.DRIVE)) toast("Откройте навигатор. Табличка появится примерно через 20 секунд и сама погаснет после «остановки»");}});
    text("Тема таблички",20);
    final String[] t={"Авто: по солнцу","Всегда дневная","Всегда ночная"};
    final Button th=button(t[sp.getInt("theme",0)],null);
    th.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
      int m=(sp.getInt("theme",0)+1)%3; sp.edit().putInt("theme",m).apply(); th.setText(t[m]);}});
    text("Слежение",20);
    button("Включить",new Runnable(){public void run(){sp.edit().putBoolean("on",true).apply(); if(ready()) send(null); else toast("Нужны пункты 1 и 2");}});
    button("Выключить",new Runnable(){public void run(){sp.edit().putBoolean("on",false).apply();
      stopService(new Intent(MainActivity.this,GuardService.class)); GuardService.status="Остановлено";}});
    ScrollView s=new ScrollView(this); s.addView(box); setContentView(s);
  }
  private boolean test(String a){if(!ready()){toast("Нужны пункты 1 и 2");return false;} send(a); return true;}
  private void send(String a){startForegroundService(new Intent(this,GuardService.class).setAction(a));}
  private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
  private TextView text(String s,int size){TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setPadding(0,dp(12),0,dp(6)); box.addView(t); return t;}
  private Button button(String s,final Runnable r){Button b=new Button(this); b.setText(s); b.setAllCaps(false); b.setTextSize(17); box.addView(b);
    if(r!=null) b.setOnClickListener(new View.OnClickListener(){public void onClick(View v){r.run();}}); return b;}
  private void step(boolean ok,String s,Runnable r){button((ok?"✅ ":"⬜ ")+s,r);}
}
