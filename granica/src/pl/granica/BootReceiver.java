package pl.granica;
import android.content.*;
/** Запуск после перезагрузки планшета и после обновления приложения. */
public class BootReceiver extends BroadcastReceiver {
  @Override public void onReceive(Context c,Intent i){
    if(!c.getSharedPreferences("g",0).getBoolean("on",true)) return;
    if(c.checkSelfPermission("android.permission.ACCESS_BACKGROUND_LOCATION")!=0) return;
    try{c.startForegroundService(new Intent(c,GuardService.class));}catch(Exception e){}
  }
}
