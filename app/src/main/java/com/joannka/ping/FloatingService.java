package com.joannka.ping;
import android.app.*;import android.content.*;import android.graphics.*;import android.graphics.drawable.*;import android.os.*;import android.view.*;import android.widget.*;
import org.json.*;
public class FloatingService extends Service{
 WindowManager wm;LinearLayout panel,body;TextView ghost;boolean open=false,locked=false,counting=false;
 Handler handler=new Handler(Looper.getMainLooper());long startTime;
 double duration=2.0;boolean runUntil=false;int selectedScene=0;double frac=1;
 SharedPreferences sp;
 int dp(int v){return(int)(v*getResources().getDisplayMetrics().density);}
 GradientDrawable bg(String c,int r){GradientDrawable g=new GradientDrawable();g.setColor(Color.parseColor(c));g.setCornerRadius(dp(r));return g;}
 GradientDrawable bd(String c,int r,String s){GradientDrawable g=bg(c,r);g.setStroke(dp(1),Color.parseColor(s));return g;}
 TextView t(String s,int z,String c){TextView v=new TextView(this);v.setText(s);v.setTextSize(z);v.setTextColor(Color.parseColor(c));v.setPadding(dp(6),dp(6),dp(6),dp(6));return v;}
 LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
 LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 public IBinder onBind(Intent i){return null;}
 int withAlpha(String hex,int pct){
  int c=Color.parseColor(hex);
  return Color.argb(pct*255/100,Color.red(c),Color.green(c),Color.blue(c));
 }
 String stopGlyph(){
  String s=sp.getString("stopShape","⏸");
  if(s.equals("■"))return "■";
  if(s.equals("🚫"))return "⊘";
  return "❚❚";
 }
 void refreshBubble(){
  if(ghost==null)return;
  int shape=sp.getInt("shape",2);
  int radius=shape==0?0:shape==1?18:shape==2?60:8;
  String effect=sp.getString("cdEffect","▦");
  boolean solid=effect.equals("▦"),pie=effect.equals("◐"),ring=effect.equals("◎");
  GradientDrawable g=new GradientDrawable();
  if(counting&&solid)
   g.setColor(withAlpha(sp.getString("animColor","#039BE5"),95));
  else if(counting&&pie)
   g.setColor(withAlpha(sp.getString("animColor","#039BE5"),(int)(20+75*frac)));
  else
   g.setColor(withAlpha(sp.getString("bgColor","#0A0F14"),sp.getInt("bgOpacity",80)));
  g.setCornerRadius(dp(radius));
  if(counting&&ring)
   g.setStroke(dp(4),Color.parseColor(sp.getString("animColor","#039BE5")));
  else
   g.setStroke(dp(Math.max(1,sp.getInt("borderWidth",10)/5)),
    withAlpha(sp.getString("borderColor","#FFFFFF"),sp.getInt("borderOpacity",80)));
  ghost.setBackground(g);
  int size=dp(40+sp.getInt("appSize",100)*44/100);
  ghost.setLayoutParams(new LinearLayout.LayoutParams(size,size));
  if(!counting){
   ghost.setText("▶");ghost.setTextSize(26);
   ghost.setTextColor(Color.parseColor(sp.getString("iconColor","#FFFFFF")));
  }
 }
 void vibrate(String key){
  if(sp.getBoolean(key,true)){
   Vibrator v=(Vibrator)getSystemService(VIBRATOR_SERVICE);
   if(v!=null)v.vibrate(60);
  }
 }
 void stopCount(){
  counting=false;handler.removeCallbacks(tick);
  refreshBubble();vibrate("Vibrate on Stop");
 }
 void startCount(){
  counting=true;frac=1;startTime=System.currentTimeMillis();
  ghost.setTypeface(null,Typeface.BOLD);refreshBubble();vibrate("Vibrate on Start");
  handler.removeCallbacks(tick);handler.post(tick);
 }
 Runnable tick=new Runnable(){public void run(){
  if(!counting)return;
  double elapsed=(System.currentTimeMillis()-startTime)/1000.0;
  double left=duration-elapsed;
  if(!runUntil&&left<=0){stopCount();return;}
  frac=runUntil?1:Math.max(0,left/duration);
  refreshBubble();
  boolean iconOnly=runUntil||sp.getString("cdEffect","▦").equals("🚫");
  if(iconOnly){
   ghost.setText(stopGlyph());
   ghost.setTextColor(Color.parseColor(sp.getString("stopColor","#FFFFFF")));
   ghost.setTextSize(14+sp.getInt("stopSize",30)/2);
  }else{
   String dec=sp.getString("cdDecimals","3.68");
   int places=dec.equals("3")?0:dec.equals("3.6")?1:2;
   ghost.setTextColor(Color.WHITE);
   ghost.setTextSize(10+Math.max(10,sp.getInt("cdFont",30))/3);
   ghost.setText(String.format("%."+places+"f",left));
  }
  handler.postDelayed(this,50);
 }};
 int addCustomCards(){
  JSONArray arr;
  try{arr=new JSONArray(sp.getString("customScenes","[]"));}
  catch(Exception e){arr=new JSONArray();}
  for(int i=0;i<arr.length();i++){
   try{
    JSONObject o=arr.getJSONObject(i);
    String nm=o.optString("name");String ds=o.optString("desc");
    if(nm.length()>10)nm=nm.substring(0,10)+"...";
    if(ds.length()>24)ds=ds.substring(0,24)+"...";
    LinearLayout c=col();c.setBackground(bd("#121E29",12,"#263645"));
    c.setPadding(dp(10),dp(8),dp(10),dp(8));
    LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,0,0,dp(8));
    c.setLayoutParams(p);
    LinearLayout r=row();
    TextView ic=t("★",16,"#FFFFFF");ic.setGravity(Gravity.CENTER);
    ic.setBackground(bg("#2A3947",8));
    ic.setLayoutParams(new LinearLayout.LayoutParams(dp(34),dp(34)));r.addView(ic);
    TextView name=t(nm+"  ♛",17,"#FFFFFF");
    name.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));r.addView(name);
    c.addView(r);
    TextView desc=t(ds,15,"#63798C");desc.setPadding(dp(42),0,0,0);c.addView(desc);
    body.addView(c);
   }catch(Exception e){}
  }
  return arr.length();
 }
 void scenesTab(int filter){
  body.removeAllViews();
  body.addView(t("Game Scenes",20,"#FFFFFF"));
  LinearLayout tabs=row();String[] names={"All","System","Custom"};
  for(int i=0;i<3;i++){final int idx=i;
   TextView tab=t(names[i],16,i==filter?"#FFFFFF":"#8FA6B5");tab.setGravity(Gravity.CENTER);
   tab.setBackground(bg(i==filter?"#00D65F":"#1B2733",8));
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,-2);p.setMargins(0,0,dp(8),dp(10));
   tab.setLayoutParams(p);tab.setPadding(dp(14),dp(6),dp(14),dp(6));
   tab.setOnClickListener(v->scenesTab(idx));tabs.addView(tab);
  }
  body.addView(tabs);
  if(filter==2){
   int n=addCustomCards();
   TextView plus=t("＋",20,"#FFFFFF");plus.setGravity(Gravity.CENTER);
   plus.setBackground(bd("#1B2733",30,"#63798C"));
   LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(dp(44),dp(44));
   pp.gravity=Gravity.CENTER_HORIZONTAL;plus.setLayoutParams(pp);body.addView(plus);
   plus.setOnClickListener(v->{
    Intent i=new Intent(this,SceneSettingsActivity.class);
    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);
   });
   body.addView(t("Add Custom\nScene",22,"#FFFFFF"));
   if(n==0)body.addView(t("You haven't created\nany custom scenes",16,"#8FA6B5"));
   return;
  }
  String[][] all={{"♡","Login an...","Simulates a slow ..."},
   {"⚡","Skill Cas...","Adds light jitter and..."},
   {"➤","High-Lat...","Simulates a high-lat..."},
   {"◎","Movement...","Simulates unstable..."},
   {"🎒","Looting","Simulates light stut..."},
   {"⭕","Final Cir...","Simulates extreme l..."},
   {"⚔","MOBA T...","Designed to test co..."},
   {"🏃","Chase Mo...","Simulates heavy jitt..."}};
  String[][] system={{"🎒","Looting","Simulates light stut..."},
   {"⭕","Final Cir...","Simulates extreme l..."},
   {"⚔","MOBA T...","Designed to test co..."},
   {"🏃","Chase Mo...","Simulates heavy jitt..."},
   {"♡","Login an...","Simulates a slow ..."},
   {"⚡","Skill Cas...","Adds light jitter and..."}};
  String[][] scenes=filter==1?system:all;
  for(int i=0;i<scenes.length;i++){final int idx=i;
   boolean sel=i==selectedScene;
   LinearLayout c=col();c.setBackground(bd("#121E29",12,sel?"#00E676":"#263645"));
   c.setPadding(dp(10),dp(8),dp(10),dp(8));
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,0,0,dp(8));
   c.setLayoutParams(p);
   LinearLayout r=row();
   TextView ic=t(scenes[i][0],16,"#FFFFFF");ic.setGravity(Gravity.CENTER);
   ic.setBackground(bg(sel?"#00C853":"#2A3947",8));
   ic.setLayoutParams(new LinearLayout.LayoutParams(dp(34),dp(34)));r.addView(ic);
   TextView name=t(scenes[i][1]+"  ♛",17,"#FFFFFF");
   name.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));r.addView(name);
   if(sel)r.addView(t("✓",16,"#00E676"));
   c.addView(r);
   TextView desc=t(scenes[i][2],15,"#63798C");desc.setPadding(dp(42),0,0,0);c.addView(desc);
   c.setOnClickListener(v->{selectedScene=idx;scenesTab(filter);});
   body.addView(c);
  }
  if(filter==0)addCustomCards();
 }
 void controlTab(){
  body.removeAllViews();
  LinearLayout r1=row();TextView a=t("Run Until Stopped",17,"#FFFFFF");
  a.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));r1.addView(a);
  Switch until=new Switch(this);until.setChecked(runUntil);
  until.setOnCheckedChangeListener((v,on)->{
   runUntil=on;
   if(counting){startTime=System.currentTimeMillis();handler.removeCallbacks(tick);handler.post(tick);}
  });
  r1.addView(until);body.addView(r1);
  LinearLayout r2=row();TextView b=t("Run Duration",17,"#FFFFFF");
  b.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));r2.addView(b);
  TextView dur=t(String.format("%.1fs",duration),16,"#8FA6B5");r2.addView(dur);body.addView(r2);
  SeekBar s1=new SeekBar(this);s1.setMax(100);s1.setProgress((int)(duration*10));
  s1.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int p,boolean u){
    duration=Math.max(0.5,p/10.0);dur.setText(String.format("%.1fs",duration));}
   public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});
  body.addView(s1);
  LinearLayout r3=row();TextView c=t("Floating Button Size",17,"#FFFFFF");
  c.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));r3.addView(c);
  TextView pct=t(sp.getInt("appSize",100)+"%",16,"#8FA6B5");r3.addView(pct);body.addView(r3);
  SeekBar s2=new SeekBar(this);s2.setMax(100);s2.setProgress(sp.getInt("appSize",100));
  s2.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int p,boolean u){
    pct.setText(p+"%");sp.edit().putInt("appSize",p).apply();refreshBubble();}
   public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});
  body.addView(s2);
  LinearLayout r4=row();TextView d=t("Lock Button Position",17,"#FFFFFF");
  d.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));r4.addView(d);
  Switch lock=new Switch(this);lock.setChecked(locked);
  lock.setOnCheckedChangeListener((v,on)->locked=on);r4.addView(lock);body.addView(r4);
  TextView custom=t("Customize Floating\nButton        ›",17,"#FFFFFF");
  custom.setBackground(bd("#121E29",12,"#263645"));custom.setPadding(dp(14),dp(12),dp(14),dp(12));
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(10),0,0);
  custom.setLayoutParams(p);body.addView(custom);
  custom.setOnClickListener(v->{
   Intent i=new Intent(this,FloatSettingsActivity.class);
   i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);
  });
 }
 void settingsTab(){
  body.removeAllViews();
  String[] opts={"Vibration Feedback","Sound Feedback","Keep Screen On","Show on Lock Screen"};
  for(String o:opts){LinearLayout r=row();TextView tx=t(o,16,"#FFFFFF");
   tx.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));r.addView(tx);
   Switch sw=new Switch(this);sw.setChecked(true);r.addView(sw);body.addView(r);}
 }
 public int onStartCommand(Intent intent,int flags,int startId){
  sp=getSharedPreferences("float",MODE_PRIVATE);
  if(panel!=null){refreshBubble();scenesTab(0);return START_STICKY;}
  wm=(WindowManager)getSystemService(WINDOW_SERVICE);
  panel=col();panel.setGravity(Gravity.CENTER_HORIZONTAL);
  ghost=t("▶",26,"#FFFFFF");ghost.setGravity(Gravity.CENTER);
  panel.addView(ghost);refreshBubble();
  LinearLayout box=col();box.setBackground(bd("#F20A1622",18,"#263645"));
  box.setPadding(dp(14),dp(12),dp(14),dp(12));box.setVisibility(View.GONE);
  LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(dp(300),-2);
  bp.setMargins(0,dp(8),0,0);box.setLayoutParams(bp);
  LinearLayout head=row();
  head.addView(t("⚡ Game",18,"#FFFFFF"));
  TextView logo2=t("Ping",18,"#00E676");
  logo2.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));head.addView(logo2);
  TextView collapse=t("☰◂",17,"#FFFFFF");
  collapse.setOnClickListener(v->{open=false;box.setVisibility(View.GONE);});
  head.addView(collapse);box.addView(head);
  LinearLayout icons=row();icons.setGravity(Gravity.CENTER);
  String[] ic={"▤","🎚","⚙"};TextView[] iv=new TextView[3];
  for(int i=0;i<3;i++){final int idx=i;
   TextView v=t(ic[i],19,i==0?"#00E676":"#8FA6B5");v.setGravity(Gravity.CENTER);
   v.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
   v.setOnClickListener(x->{
    for(int j=0;j<3;j++)iv[j].setTextColor(Color.parseColor(j==idx?"#00E676":"#8FA6B5"));
    if(idx==0)scenesTab(0);else if(idx==1)controlTab();else settingsTab();
   });
   iv[i]=v;icons.addView(v);
  }
  box.addView(icons);
  ScrollView scroll=new ScrollView(this);
  scroll.setVerticalScrollBarEnabled(true);
  scroll.setLayoutParams(new LinearLayout.LayoutParams(-1,dp(360)));
  body=col();body.setPadding(0,dp(8),0,0);
  scroll.addView(body);box.addView(scroll);
  TextView bar=t("━━━",12,"#33424F");bar.setGravity(Gravity.CENTER);box.addView(bar);
  panel.addView(box);scenesTab(0);
  WindowManager.LayoutParams p=new WindowManager.LayoutParams(-2,-2,
   WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
   WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);
  p.gravity=Gravity.TOP|Gravity.START;p.x=dp(16);p.y=dp(180);
  ghost.setOnTouchListener(new View.OnTouchListener(){
   int sx,sy;float tx,ty;boolean moved;long downAt;
   public boolean onTouch(View v,MotionEvent e){
    if(e.getAction()==MotionEvent.ACTION_DOWN){
     sx=p.x;sy=p.y;tx=e.getRawX();ty=e.getRawY();moved=false;
     downAt=System.currentTimeMillis();return true;}
    if(e.getAction()==MotionEvent.ACTION_MOVE&&!locked){
     int dx=(int)(e.getRawX()-tx),dy=(int)(e.getRawY()-ty);
     if(Math.abs(dx)>8||Math.abs(dy)>8)moved=true;
     p.x=sx+dx;p.y=sy+dy;wm.updateViewLayout(panel,p);return true;}
    if(e.getAction()==MotionEvent.ACTION_UP&&!moved){
     if(System.currentTimeMillis()-downAt>500){
      open=!open;box.setVisibility(open?View.VISIBLE:View.GONE);
      wm.updateViewLayout(panel,p);
     }else if(counting)stopCount();
     else startCount();
    }
    return true;
   }
  });
  wm.addView(panel,p);
  return START_STICKY;
 }
 public void onDestroy(){
  handler.removeCallbacks(tick);
  if(panel!=null)wm.removeView(panel);panel=null;super.onDestroy();
 }
}
