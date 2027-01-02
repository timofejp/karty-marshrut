package pl.granica;
import android.content.Context;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import org.json.JSONObject;
/** Всплывающая табличка поверх других приложений. Гаснет, если держать палец 2 секунды. */
class Card {
  private final Context c; private final WindowManager wm; private final Handler h=new Handler(Looper.getMainLooper());
  private WebView v;
  Card(Context c){this.c=c; wm=(WindowManager)c.getSystemService(Context.WINDOW_SERVICE);}
  boolean visible(){return v!=null;}
  /** Где стоит табличка: сверху, а пока настраивают размер в приложении — снизу. */
  int gravity=Gravity.TOP;
  private int width(){
    float d=c.getResources().getDisplayMetrics().density;
    int pct=c.getSharedPreferences("g",0).getInt("size",100);
    return (int)Math.min(600*d*pct/100f,c.getResources().getDisplayMetrics().widthPixels);
  }
  /** Применить новый размер к уже показанной табличке. */
  void resize(){
    if(v==null) return;
    WindowManager.LayoutParams p=(WindowManager.LayoutParams)v.getLayoutParams();
    p.width=width(); p.height=(int)(p.width*0.26f); wm.updateViewLayout(v,p);
  }
  void show(final String cc,final String name,final String time,final boolean night){
    remove();
    final WebView w=new WebView(c);
    w.setBackgroundColor(0);
    w.getSettings().setJavaScriptEnabled(true);
    w.setVerticalScrollBarEnabled(false); w.setHorizontalScrollBarEnabled(false);
    w.setLongClickable(false);
    w.setOnLongClickListener(new View.OnLongClickListener(){public boolean onLongClick(View x){return true;}});
    w.setHapticFeedbackEnabled(false);
    w.setWebViewClient(new WebViewClient(){public void onPageFinished(WebView x,String u){
      x.evaluateJavascript("show("+JSONObject.quote(cc)+","+JSONObject.quote(name)+","+JSONObject.quote(time)+","+night+")",null);}});
    final Runnable held=new Runnable(){public void run(){
      Vibrator vb=(Vibrator)c.getSystemService(Context.VIBRATOR_SERVICE); if(vb!=null) vb.vibrate(60);
      hide();}};
    w.setOnTouchListener(new View.OnTouchListener(){float x0,y0; public boolean onTouch(View x,MotionEvent e){
      float slop=40*c.getResources().getDisplayMetrics().density;
      if(e.getActionMasked()==MotionEvent.ACTION_DOWN){x0=e.getX();y0=e.getY();h.postDelayed(held,2000);w.evaluateJavascript("hold(true)",null);}
      else if(e.getActionMasked()==MotionEvent.ACTION_UP||e.getActionMasked()==MotionEvent.ACTION_CANCEL
          ||Math.hypot(e.getX()-x0,e.getY()-y0)>slop){h.removeCallbacks(held);w.evaluateJavascript("hold(false)",null);}
      return true;}});
    float d=c.getResources().getDisplayMetrics().density;
    int wd=width();
    WindowManager.LayoutParams p=new WindowManager.LayoutParams(wd,(int)(wd*0.26f),
      WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL|WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
      PixelFormat.TRANSLUCENT);
    p.gravity=gravity|Gravity.CENTER_HORIZONTAL; p.y=(int)(8*d);
    w.loadUrl("file:///android_asset/card.html");
    wm.addView(w,p); v=w;
  }
  void hide(){
    final WebView w=v; if(w==null) return; v=null;
    w.setOnTouchListener(null);
    w.evaluateJavascript("hide()",null);
    h.postDelayed(new Runnable(){public void run(){try{wm.removeView(w);}catch(Exception e){} w.destroy();}},500);
  }
  private void remove(){ if(v!=null){try{wm.removeView(v);}catch(Exception e){} v.destroy(); v=null;} }
}
