package com.joannka.ping;
import android.app.*;import android.content.*;import android.graphics.*;import android.graphics.drawable.*;import android.os.*;import android.view.*;import android.widget.*;
import org.json.*;import java.util.*;
public class FloatingService extends Service{
 WindowManager wm;LinearLayout body,box;boolean open=false;
 Handler handler=new Handler(Looper.getMainLooper());
 int selectedScene=0;
 SharedPreferences sp;List<Bubble> bubbles=new ArrayList<>();Bubble panelOwner=null;
 class Bubble{
  TextView view;WindowManager.LayoutParams p;SharedPreferences sp;
  boolean counting=false,runUntil=false,locked=false;
  long startTime;double frac=1,duration=2.0;Runnable tick,stopTask;
 }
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
 String stopGlyph(Bubble b){
  String s=b.sp.getString("stopShape","⏸");
  if(s.equals("■"))return "■";
  if(s.equals("🚫"))return "⊘";
  return "❚❚";
 }
 void refreshBubble(Bubble b){
  int shape=b.sp.getInt("shape",2);
  int radius=shape==0?0:shape==1?18:shape==2?60:8;
  String effect=b.sp.getString("cdEffect","▦");
  boolean solid=effect.equals("▦"),pie=effect.equals("◐"),ring=effect.equals("◎");
  GradientDrawable g=new GradientDrawable();
  if(b.counting&&solid)g.setColor(withAlpha(b.sp.getString("animColor","#039BE5"),95));
  else if(b.counting&&pie)g.setColor(withAlpha(b.sp.getString("animColor","#039BE5"),(int)(20+75*b.frac)));
  else g.setColor(withAlpha(b.sp.getString("bgColor","#0A0F14"),b.sp.getInt("bgOpacity",80)));
  g.setCornerRadius(dp(radius));
  if(b.counting&&ring)g.setStroke(dp(4),Color.parseColor(b.sp.getString("animColor","#039BE5")));
  else g.setStroke(dp(Math.max(1,b.sp.getInt("borderWidth",10)/5)),
   withAlpha(b.sp.getString("borderColor","#FFFFFF"),b.sp.getInt("borderOpacity",80)));
  b.view.setBackground(g);
  b.view.setAlpha(Math.max(10,b.sp.getInt("bubbleAlpha",100))/100f);
  int size=dp(40+b.sp.getInt("appSize",100)*44/100);
  if(b.p.width!=size){b.p.width=size;b.p.height=size;
   if(wm!=null)wm.updateViewLayout(b.view,b.p);}
  if(!b.counting){
   String pi=b.sp.getString("playIcon","▶");
   b.view.setText(pi);b.view.setSingleLine(true);
   b.view.setTextSize(pi.length()>2?13:10+b.sp.getInt("playSize",72)*36/100);
   b.view.setTextColor(Color.parseColor(b.sp.getString("iconColor","#FFFFFF")));
  }
 }
 void refreshAll(){for(Bubble b:bubbles)refreshBubble(b);}
 void vibrate(Bubble b,String key){
  if(b.sp.getBoolean(key,true)){
   Vibrator v=(Vibrator)getSystemService(VIBRATOR_SERVICE);
   if(v!=null)v.vibrate(60);
  }
 }
 void setLag(boolean on){
  Intent i=new Intent(this,PingVpnService.class);
  i.putExtra("active",on);
  startService(i);
 }
 void reloadVpn(){
  Intent i=new Intent(this,PingVpnService.class);
  i.putExtra("reload",true);
  startService(i);
 }
 Bubble owner(){return panelOwner!=null?panelOwner:(bubbles.isEmpty()?null:bubbles.get(0));}
 SharedPreferences ownerSp(){Bubble o=owner();return o!=null?o.sp:sp;}
 void applyScene(Bubble b){
  int sc=b.sp.getInt("bScene",sp.getInt("selectedScene",0));
  String vs=b.sp.getString("bVals",sp.getString("activeVals",""));
  sp.edit().putInt("selectedScene",sc).putString("activeVals",vs).commit();
 }
 void stopCount(Bubble b){
  if(!b.counting)return;
  b.counting=false;
  handler.removeCallbacks(b.tick);
  if(b.stopTask!=null)handler.removeCallbacks(b.stopTask);
  Bubble activeBubble=null;
  for(Bubble bb:bubbles)if(bb.counting)activeBubble=bb;
  if(activeBubble!=null){
   applyScene(activeBubble);
   reloadVpn();
  }else{
   setLag(false);
  }
  refreshBubble(b);vibrate(b,"Vibrate on Stop");
 }
 void startCount(Bubble b){
  b.counting=true;
  b.frac=1;
  b.startTime=SystemClock.elapsedRealtime();
  applyScene(b);
  setLag(true);
  b.view.setTypeface(null,Typeface.BOLD);
  refreshBubble(b);
  vibrate(b,"Vibrate on Start");
  handler.removeCallbacks(b.tick);
  if(b.stopTask!=null)handler.removeCallbacks(b.stopTask);
  if(!b.runUntil){
   long durMs=Math.round(b.duration*1000.0);
   b.stopTask=()->stopCount(b);
   handler.postDelayed(b.stopTask,durMs);
  }
  handler.post(b.tick);
 }
 Bubble makeBubble(){
  final Bubble b=new Bubble();
  int idx=bubbles.size();
  b.sp=getSharedPreferences(idx==0?"float":"float"+(idx+1),MODE_PRIVATE);
  if(!b.sp.contains("bScene")){
   b.sp.edit().putInt("bScene",sp.getInt("selectedScene",0))
    .putString("bVals",sp.getString("activeVals","")).apply();
  }
  b.duration=Double.longBitsToDouble(b.sp.getLong("duration",Double.doubleToLongBits(2.0)));
  b.runUntil=b.sp.getBoolean("runUntil",false);
  b.locked=b.sp.getBoolean("locked",false);
  b.view=t("▶",26,"#FFFFFF");b.view.setGravity(Gravity.CENTER);
  int size=dp(40+b.sp.getInt("appSize",100)*44/100);
  b.p=new WindowManager.LayoutParams(size,size,
   WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
   WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);
  b.p.gravity=Gravity.TOP|Gravity.START;
  b.p.x=b.sp.getInt("posX",dp(16)+idx*dp(24));
  b.p.y=b.sp.getInt("posY",dp(180)+idx*dp(24));
  b.tick=new Runnable(){public void run(){
   if(!b.counting)return;
   double elapsed=(SystemClock.elapsedRealtime()-b.startTime)/1000.0;
   double left=b.duration-elapsed;
   if(!b.runUntil&&left<=0){stopCount(b);return;}
   b.frac=b.runUntil?1:Math.max(0,left/b.duration);
   refreshBubble(b);
   boolean iconOnly=b.runUntil||b.sp.getString("cdEffect","▦").equals("🚫");
   if(iconOnly){
    b.view.setText(stopGlyph(b));
    b.view.setTextColor(Color.parseColor(b.sp.getString("stopColor","#FFFFFF")));
    b.view.setTextSize(14+b.sp.getInt("stopSize",30)/2);
   }else{
    String dec=b.sp.getString("cdDecimals","3.68");
    int places=dec.equals("3")?0:dec.equals("3.6")?1:2;
    b.view.setTextColor(Color.WHITE);
    b.view.setTextSize(10+Math.max(10,b.sp.getInt("cdFont",30))/3);
    b.view.setText(String.format("%."+places+"f",Math.max(0.0,left)));
   }
   handler.postDelayed(this,25);
  }};
  b.view.setOnTouchListener(new View.OnTouchListener(){
   int sx,sy;float tx,ty;boolean moved;long downAt;
   public boolean onTouch(View v,MotionEvent e){
    if(e.getAction()==MotionEvent.ACTION_DOWN){
     sx=b.p.x;sy=b.p.y;tx=e.getRawX();ty=e.getRawY();moved=false;
     downAt=System.currentTimeMillis();return true;}
    if(e.getAction()==MotionEvent.ACTION_MOVE&&!b.locked){
     int dx=(int)(e.getRawX()-tx),dy=(int)(e.getRawY()-ty);
     if(Math.abs(dx)>8||Math.abs(dy)>8)moved=true;
     b.p.x=sx+dx;b.p.y=sy+dy;wm.updateViewLayout(b.view,b.p);return true;}
    if(e.getAction()==MotionEvent.ACTION_UP&&moved){
     b.sp.edit().putInt("posX",b.p.x).putInt("posY",b.p.y).apply();
    }
    if(e.getAction()==MotionEvent.ACTION_UP&&!moved){
     if(System.currentTimeMillis()-downAt>500){
      open=true;panelOwner=b;scenesTab(0);
      for(Bubble bb:bubbles)bb.view.setVisibility(View.GONE);
      box.setVisibility(View.VISIBLE);
      WindowManager.LayoutParams bp=(WindowManager.LayoutParams)box.getLayoutParams();
      bp.x=Math.max(0,b.p.x-dp(80));bp.y=Math.max(0,b.p.y-dp(20));
      wm.updateViewLayout(box,bp);
     }else if(b.counting)stopCount(b);
     else startCount(b);
    }
    return true;
   }
  });
  bubbles.add(b);
  sp.edit().putInt("bubbleCount",bubbles.size()).apply();
  refreshBubble(b);wm.addView(b.view,b.p);
  return b;
 }
 String valsString(JSONArray a){
  StringBuilder sb=new StringBuilder();
  for(int i=0;i<12;i++){if(i>0)sb.append(",");
   sb.append(a!=null&&i<a.length()?a.optInt(i):0);}
  return sb.toString();
 }
  int addCustomCards(int currentFilter){
  JSONArray arr;
  try{arr=new JSONArray(sp.getString("customScenes","[]"));}
  catch(Exception e){arr=new JSONArray();}
  String active=ownerSp().getString("bVals","");
  for(int i=0;i<arr.length();i++){
   try{
    JSONObject o=arr.getJSONObject(i);
    String nm=o.optString("name");String ds=o.optString("desc");
    String vs=valsString(o.optJSONArray("vals"));
    boolean sel=vs.equals(active)&&!active.isEmpty();
    if(nm.length()>10)nm=nm.substring(0,10)+"...";
    if(ds.length()>24)ds=ds.substring(0,24)+"...";
    LinearLayout c=col();c.setBackground(bd("#121E29",12,sel?"#FF073A":"#263645"));
    c.setPadding(dp(10),dp(8),dp(10),dp(8));
    LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,0,0,dp(8));
    c.setLayoutParams(p);
    LinearLayout r=row();
    TextView ic=t("★",13,"#FFFFFF");ic.setGravity(Gravity.CENTER);
    ic.setBackground(bg(sel?"#FF073A":"#2A3947",8));
    ic.setLayoutParams(new LinearLayout.LayoutParams(dp(28),dp(28)));r.addView(ic);
    TextView name=t(nm+"  ♛",14,"#FFFFFF");name.setSingleLine(true);
    name.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));r.addView(name);
    if(sel)r.addView(t("✓",13,"#FF073A"));
    c.addView(r);
    TextView desc=t(ds,12,"#63798C");desc.setSingleLine(true);
    desc.setPadding(dp(36),0,0,0);c.addView(desc);
    c.setOnClickListener(v->{
     ownerSp().edit().putString("bVals",vs).commit();
     Bubble o2=owner();
     if(o2!=null&&o2.counting){applyScene(o2);reloadVpn();}
     scenesTab(currentFilter);
    });
    body.addView(c);
   }catch(Exception e){}
  }
  return arr.length();
 }
 void scenesTab(int filter){
  body.removeAllViews();
  body.addView(t("Game Scenes",16,"#FFFFFF"));
  LinearLayout tabs=row();String[] names={"All","System","Custom"};
  for(int i=0;i<3;i++){final int idx=i;
   TextView tab=t(names[i],13,i==filter?"#FFFFFF":"#8FA6B5");tab.setGravity(Gravity.CENTER);
   tab.setSingleLine(true);
   tab.setBackground(bg(i==filter?"#FF073A":"#1B2733",8));
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,-2);p.setMargins(0,0,dp(6),dp(8));
   tab.setLayoutParams(p);tab.setPadding(dp(10),dp(4),dp(10),dp(4));
   tab.setOnClickListener(v->scenesTab(idx));tabs.addView(tab);
  }
  body.addView(tabs);
  if(filter==2){
   int n=addCustomCards(2);
   TextView plus=t("＋",16,"#FFFFFF");plus.setGravity(Gravity.CENTER);
   plus.setBackground(bd("#1B2733",30,"#63798C"));
   LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(dp(38),dp(38));
   pp.gravity=Gravity.CENTER_HORIZONTAL;plus.setLayoutParams(pp);body.addView(plus);
   plus.setOnClickListener(v->{
    Intent i=new Intent(this,SceneSettingsActivity.class);
    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);
   });
   body.addView(t("Add Custom\nScene",17,"#FFFFFF"));
   if(n==0)body.addView(t("You haven't created\nany custom scenes",13,"#8FA6B5"));
   return;
  }
  String[][] all={{"♡","Login an...","Simulates a slow ..."},
   {"⚡","Skill Cas...","Adds light jitter and..."},
   {"➤","High-Lat...","Simulates a high-lat..."},
   {"◎","Movement...","Simulates unstable..."},
   {"≋","Teamfight...","Simulates heavy jitt..."},
   {"⌖","Looting...","Simulates light stut..."},
   {"🏆","Final Cir...","Simulates extreme l..."},
   {"⚔","MOBA T...","Designed to test co..."}};
  String[][] system={{"⌖","Looting...","Simulates light stut..."},
   {"🏆","Final Cir...","Simulates extreme l..."},
   {"⚔","MOBA T...","Designed to test co..."},
   {"≋","Teamfight...","Simulates heavy jitt..."},
   {"♡","Login an...","Simulates a slow ..."},
   {"⚡","Skill Cas...","Adds light jitter and..."}};
  String[][] scenes=filter==1?system:all;
  int[] order=filter==1?new int[]{5,6,7,4,0,1}:new int[]{0,1,2,3,4,5,6,7};
  String active=ownerSp().getString("bVals","");
  for(int i=0;i<scenes.length;i++){final int idx=order[i];
   boolean sel=active.isEmpty()&&idx==ownerSp().getInt("bScene",0);
   LinearLayout c=col();c.setBackground(bd("#121E29",12,sel?"#FF073A":"#263645"));
   c.setPadding(dp(10),dp(8),dp(10),dp(8));
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,0,0,dp(8));
   c.setLayoutParams(p);
   LinearLayout r=row();
   TextView ic=t(scenes[i][0],13,"#FFFFFF");ic.setGravity(Gravity.CENTER);
   ic.setBackground(bg(sel?"#FF073A":"#2A3947",8));
   ic.setLayoutParams(new LinearLayout.LayoutParams(dp(28),dp(28)));r.addView(ic);
   TextView name=t(scenes[i][1]+"  ♛",14,"#FFFFFF");name.setSingleLine(true);
   name.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));r.addView(name);
   if(sel)r.addView(t("✓",13,"#FF073A"));
   c.addView(r);
   TextView desc=t(scenes[i][2],12,"#63798C");desc.setSingleLine(true);
   desc.setPadding(dp(36),0,0,0);c.addView(desc);
   c.setOnClickListener(v->{
    ownerSp().edit().putInt("bScene",idx).putString("bVals","").commit();
    Bubble o2=owner();
    if(o2!=null&&o2.counting){applyScene(o2);reloadVpn();}
    scenesTab(filter);
   });
   body.addView(c);
  }
  if(filter==0)addCustomCards(0);
 }
  void controlTab(){
  body.removeAllViews();
  final Bubble o=owner();if(o==null)return;
  LinearLayout r1=row();TextView a=t("Run Until Stopped",14,"#FFFFFF");
  a.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));r1.addView(a);
  Switch until=new Switch(this);until.setChecked(o.runUntil);
  until.setOnCheckedChangeListener((v,on)->{
   o.runUntil=on;
   o.sp.edit().putBoolean("runUntil",on).apply();
   if(o.counting){
    o.startTime=SystemClock.elapsedRealtime();
    if(o.stopTask!=null)handler.removeCallbacks(o.stopTask);
    if(!on){
     o.stopTask=()->stopCount(o);
     handler.postDelayed(o.stopTask,Math.round(o.duration*1000.0));
    }
    handler.removeCallbacks(o.tick);handler.post(o.tick);
   }
  });
  r1.addView(until);body.addView(r1);
  LinearLayout r2=row();TextView b=t("Run Duration",14,"#FFFFFF");
  b.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));r2.addView(b);
  TextView dur=t(String.format("%.1fs",o.duration),13,"#8FA6B5");r2.addView(dur);body.addView(r2);
  SeekBar s1=new SeekBar(this);s1.setMax(100);s1.setProgress((int)(o.duration*10));
  s1.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int p,boolean u){
    o.duration=Math.max(0.5,p/10.0);
    o.sp.edit().putLong("duration",Double.doubleToLongBits(o.duration)).apply();
    dur.setText(String.format("%.1fs",o.duration));}
   public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});
  body.addView(s1);
  LinearLayout r3=row();TextView c=t("Floating Button Size",14,"#FFFFFF");
  c.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));r3.addView(c);
  TextView pct=t(o.sp.getInt("appSize",100)+"%",13,"#8FA6B5");r3.addView(pct);body.addView(r3);
  SeekBar s2=new SeekBar(this);s2.setMax(100);s2.setProgress(o.sp.getInt("appSize",100));
  s2.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int p,boolean u){
    pct.setText(p+"%");
    o.sp.edit().putInt("appSize",p).apply();refreshBubble(o);}
   public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});
  body.addView(s2);
  LinearLayout r5=row();TextView e=t("Bubble Transparency",14,"#FFFFFF");
  e.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));r5.addView(e);
  TextView alphaPct=t(o.sp.getInt("bubbleAlpha",100)+"%",13,"#8FA6B5");r5.addView(alphaPct);body.addView(r5);
  SeekBar s3=new SeekBar(this);s3.setMax(100);s3.setProgress(o.sp.getInt("bubbleAlpha",100));
  s3.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int p,boolean u){
    alphaPct.setText(p+"%");
    o.sp.edit().putInt("bubbleAlpha",p).apply();refreshBubble(o);}
   public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});
  body.addView(s3);
  LinearLayout r4=row();TextView d=t("Lock Button Position",14,"#FFFFFF");
  d.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));r4.addView(d);
  Switch lock=new Switch(this);lock.setChecked(o.locked);
  lock.setOnCheckedChangeListener((v,on)->{
   o.locked=on;o.sp.edit().putBoolean("locked",on).apply();
  });r4.addView(lock);body.addView(r4);
  TextView custom=t("Customize Floating\nButton        ›",14,"#FFFFFF");
  custom.setBackground(bd("#121E29",12,"#263645"));custom.setPadding(dp(14),dp(12),dp(14),dp(12));
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(10),0,0);
  custom.setLayoutParams(p);body.addView(custom);
  custom.setOnClickListener(v->{
   Intent i=new Intent(this,FloatSettingsActivity.class);
   i.putExtra("bubbleIndex",bubbles.indexOf(o));
   i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);
  });
 }
 void settingsTab(){
  body.removeAllViews();
  String[] opts={"Vibration Feedback","Sound Feedback","Keep Screen On","Show on Lock Screen"};
  for(String o:opts){LinearLayout r=row();TextView tx=t(o,13,"#FFFFFF");
   tx.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));r.addView(tx);
   Switch sw=new Switch(this);sw.setChecked(true);r.addView(sw);body.addView(r);}
 }
 void dragPanel(View v){
  v.setOnTouchListener(new View.OnTouchListener(){
   int sx,sy;float tx,ty;
   public boolean onTouch(View view,MotionEvent e){
    WindowManager.LayoutParams bp=(WindowManager.LayoutParams)box.getLayoutParams();
    if(e.getAction()==MotionEvent.ACTION_DOWN){
     sx=bp.x;sy=bp.y;tx=e.getRawX();ty=e.getRawY();return true;}
    if(e.getAction()==MotionEvent.ACTION_MOVE){
     bp.x=sx+(int)(e.getRawX()-tx);
     bp.y=sy+(int)(e.getRawY()-ty);
     wm.updateViewLayout(box,bp);return true;}
    return true;
   }
  });
 }
 void makeBox(){
  box=col();box.setBackground(bd("#F20A1622",18,"#263645"));
  box.setPadding(dp(14),dp(12),dp(14),dp(12));box.setVisibility(View.GONE);
  LinearLayout head=row();
  TextView logo2=t("🔥 JOANNKA PING 🔥",11,"#FF073A");
  logo2.setSingleLine(true);
  logo2.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));head.addView(logo2);
  TextView collapse=t("☰◂",14,"#FFFFFF");
  collapse.setOnClickListener(v->{
   open=false;box.setVisibility(View.GONE);
   for(Bubble bb:bubbles)bb.view.setVisibility(View.VISIBLE);
  });
  head.addView(collapse);box.addView(head);dragPanel(head);
  LinearLayout icons=row();icons.setGravity(Gravity.CENTER);
  String[] ic={"▤","🎚","⚙"};TextView[] iv=new TextView[3];
  for(int i=0;i<3;i++){final int idx=i;
   TextView v=t(ic[i],16,i==0?"#FF073A":"#8FA6B5");v.setGravity(Gravity.CENTER);
   v.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
   v.setOnClickListener(x->{
    for(int j=0;j<3;j++)iv[j].setTextColor(Color.parseColor(j==idx?"#FF073A":"#8FA6B5"));
    if(idx==0)scenesTab(0);else if(idx==1)controlTab();else settingsTab();
   });
   iv[i]=v;icons.addView(v);
  }
  box.addView(icons);
  ScrollView scroll=new ScrollView(this);
  scroll.setVerticalScrollBarEnabled(true);
  scroll.setLayoutParams(new LinearLayout.LayoutParams(-1,dp(270)));
  body=col();body.setPadding(0,dp(8),0,0);
  scroll.addView(body);box.addView(scroll);
  TextView bar=t("━━━",12,"#33424F");bar.setGravity(Gravity.CENTER);box.addView(bar);dragPanel(bar);
  scenesTab(0);
  WindowManager.LayoutParams p=new WindowManager.LayoutParams(dp(245),-2,
   WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
   WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);
  p.gravity=Gravity.TOP|Gravity.START;p.x=dp(16);p.y=dp(280);
  wm.addView(box,p);
 }
 public int onStartCommand(Intent intent,int flags,int startId){
  sp=getSharedPreferences("float",MODE_PRIVATE);
  selectedScene=sp.getInt("selectedScene",0);
  boolean add=intent!=null&&intent.getBooleanExtra("add",false);
  if(wm==null){
   wm=(WindowManager)getSystemService(WINDOW_SERVICE);
   makeBox();
   int count=Math.max(1,sp.getInt("bubbleCount",1));
   for(int i=0;i<count;i++)makeBubble();
  }else if(add){
   makeBubble();
  }else{
   refreshAll();scenesTab(0);
  }
  return START_STICKY;
 }
 public void onDestroy(){
  setLag(false);
  for(Bubble b:bubbles){
   handler.removeCallbacks(b.tick);
   if(b.stopTask!=null)handler.removeCallbacks(b.stopTask);
   wm.removeView(b.view);
  }
  bubbles.clear();
  if(box!=null)wm.removeView(box);box=null;wm=null;super.onDestroy();
 }
}
