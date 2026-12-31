package com.joannka.ping;
import android.app.*;import android.content.*;import android.graphics.*;import android.graphics.drawable.*;import android.os.*;import android.view.*;import android.widget.*;
public class FloatingService extends Service{
 WindowManager wm;LinearLayout panel,body;Bubble ghost;boolean open=false,locked=false,counting=false;
 Handler handler=new Handler(Looper.getMainLooper());long startTime;
 double duration=2.0;boolean runUntil=false;

 class Bubble extends View{
  String text="🪄";float frac=0;
  Bubble(Context c){super(c);}
  protected void onDraw(Canvas cv){
   int w=getWidth(),h=getHeight();float r=Math.min(w,h)/2f-2;
   Path clip=new Path();clip.addCircle(w/2f,h/2f,r,Path.Direction.CW);
   cv.save();cv.clipPath(clip);
   Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
   p.setColor(Color.parseColor("#66000000"));cv.drawRect(0,0,w,h,p);
   if(counting){
    p.setColor(Color.parseColor("#039BE5"));
    cv.drawRect(0,h*(1-frac),w,h,p);
   }
   cv.restore();
   p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);
   p.setColor(Color.parseColor("#88FFFFFF"));
   cv.drawCircle(w/2f,h/2f,r,p);
   p.setStyle(Paint.Style.FILL);p.setColor(Color.WHITE);
   p.setTextAlign(Paint.Align.CENTER);
   p.setTextSize(counting?dp(22):dp(26));
   p.setTypeface(Typeface.DEFAULT_BOLD);
   Paint.FontMetrics fm=p.getFontMetrics();
   cv.drawText(text,w/2f,h/2f-(fm.ascent+fm.descent)/2,p);
  }
 }

 void stopCount(){
  counting=false;handler.removeCallbacks(tick);
  ghost.text="🪄";ghost.frac=0;ghost.invalidate();
 }
 void startCount(){
  counting=true;startTime=System.currentTimeMillis();
  handler.removeCallbacks(tick);handler.post(tick);
 }
 Runnable tick=new Runnable(){public void run(){
  if(!counting)return;
  double elapsed=(System.currentTimeMillis()-startTime)/1000.0;
  double left=runUntil?elapsed:duration-elapsed;
  if(!runUntil&&left<=0){stopCount();return;}
  ghost.text=String.format("%.2f",left);
  ghost.frac=runUntil?1f:(float)(left/duration);
  ghost.invalidate();
  handler.postDelayed(this,50);
 }};

 int dp(int v){return(int)(v*getResources().getDisplayMetrics().density);}
 GradientDrawable bg(String c,int r){GradientDrawable g=new GradientDrawable();g.setColor(Color.parseColor(c));g.setCornerRadius(dp(r));return g;}
 GradientDrawable bd(String c,int r,String s){GradientDrawable g=bg(c,r);g.setStroke(dp(1),Color.parseColor(s));return g;}
 TextView t(String s,int z,String c){TextView v=new TextView(this);v.setText(s);v.setTextSize(z);v.setTextColor(Color.parseColor(c));v.setPadding(dp(6),dp(6),dp(6),dp(6));return v;}
 LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
 LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 public IBinder onBind(Intent i){return null;}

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
   TextView plus=t("＋",20,"#FFFFFF");plus.setGravity(Gravity.CENTER);
   plus.setBackground(bd("#1B2733",30,"#63798C"));
   LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(dp(44),dp(44));
   pp.gravity=Gravity.CENTER_HORIZONTAL;plus.setLayoutParams(pp);body.addView(plus);
   body.addView(t("Add Custom\nScene",22,"#FFFFFF"));
   body.addView(t("You haven't created\nany custom scenes",16,"#8FA6B5"));
   return;
  }
  String[][] scenes={{"♡","Login an...","Simulates a slow ..."},
                     {"⚡","Skill Cas...","Adds light jitter and..."},
                     {"➤","High-Lat...","Simulates a high-lat..."},
                     {"◎","Movement...","Simulates unstable..."}};
  for(int i=0;i<scenes.length;i++){
   LinearLayout c=col();c.setBackground(bd("#121E29",12,i==0?"#00E676":"#263645"));
   c.setPadding(dp(10),dp(8),dp(10),dp(8));
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,0,0,dp(8));
   c.setLayoutParams(p);
   LinearLayout r=row();
   TextView ic=t(scenes[i][0],16,"#FFFFFF");ic.setGravity(Gravity.CENTER);
   ic.setBackground(bg(i==0?"#00C853":"#2A3947",8));
   ic.setLayoutParams(new LinearLayout.LayoutParams(dp(34),dp(34)));r.addView(ic);
   TextView name=t(scenes[i][1]+"  ♛",17,"#FFFFFF");
   name.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));r.addView(name);
   if(i==0)r.addView(t("✓",16,"#00E676"));
   c.addView(r);
   TextView desc=t(scenes[i][2],15,"#63798C");desc.setPadding(dp(42),0,0,0);c.addView(desc);
   body.addView(c);
  }
 }

 void controlTab(){
  body.removeAllViews();
  LinearLayout r1=row();TextView a=t("Run Until Stopped",17,"#FFFFFF");
  a.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));r1.addView(a);
  Switch until=new Switch(this);until.setChecked(runUntil);
  until.setOnCheckedChangeListener((v,on)->runUntil=on);
  r1.addView(until);body.addView(r1);
  LinearLayout r2=row();TextView b=t("Run Duration",17,"#FFFFFF");
  b.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));r2.addView(b);
  TextView dur=t(String.format("%.1fs",duration),16,"#8FA6B5");r2.addView(dur);body.addView(r2);
  SeekBar s1=new SeekBar(this);s1.setMax(100);s1.setProgress((int)(duration*10));
  s1.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int p,boolean u){
    duration=Math.max(0.5,p/10.0);
    dur.setText(String.format("%.1fs",duration));
   }
   public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});
  body.addView(s1);
  LinearLayout r3=row();TextView c=t("Floating Button Size",17,"#FFFFFF");
  c.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));r3.addView(c);
  TextView pct=t("96%",16,"#8FA6B5");r3.addView(pct);body.addView(r3);
  SeekBar s2=new SeekBar(this);s2.setMax(100);s2.setProgress(96);
  s2.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int p,boolean u){
    pct.setText(p+"%");
    int size=dp(Math.max(48,84*p/100));
    ghost.setLayoutParams(new LinearLayout.LayoutParams(size,size));
   }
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
 }

 void settingsTab(){
  body.removeAllViews();
  String[] opts={"Vibration Feedback","Sound Feedback","Keep Screen On","Show on Lock Screen"};
  for(String o:opts){LinearLayout r=row();TextView tx=t(o,16,"#FFFFFF");
   tx.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));r.addView(tx);
   Switch sw=new Switch(this);sw.setChecked(true);r.addView(sw);body.addView(r);}
 }

 public int onStartCommand(Intent intent,int flags,int startId){
  if(panel!=null)return START_STICKY;
  wm=(WindowManager)getSystemService(WINDOW_SERVICE);
  panel=col();panel.setGravity(Gravity.CENTER_HORIZONTAL);

  ghost=new Bubble(this);
  ghost.setLayoutParams(new LinearLayout.LayoutParams(dp(84),dp(84)));
  panel.addView(ghost);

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
  body=col();body.setPadding(0,dp(8),0,0);box.addView(body);
  TextView bar=t("━━━",12,"#33424F");bar.setGravity(Gravity.CENTER);box.addView(bar);
  panel.addView(box);
  scenesTab(0);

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
