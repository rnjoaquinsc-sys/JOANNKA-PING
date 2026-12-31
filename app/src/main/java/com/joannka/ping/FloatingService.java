package com.joannka.ping;
import android.app.*;import android.content.*;import android.graphics.*;import android.graphics.drawable.*;import android.os.*;import android.view.*;import android.widget.*;
public class FloatingService extends Service{
 WindowManager wm;LinearLayout panel,body;TextView ghost;boolean open=false;
 int dp(int v){return(int)(v*getResources().getDisplayMetrics().density);}
 GradientDrawable bg(String c,int r){GradientDrawable g=new GradientDrawable();g.setColor(Color.parseColor(c));g.setCornerRadius(dp(r));return g;}
 GradientDrawable bd(String c,int r,String s){GradientDrawable g=bg(c,r);g.setStroke(dp(1),Color.parseColor(s));return g;}
 TextView t(String s,int z,String c){TextView v=new TextView(this);v.setText(s);v.setTextSize(z);v.setTextColor(Color.parseColor(c));v.setPadding(dp(8),dp(7),dp(8),dp(7));return v;}
 LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
 LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 public IBinder onBind(Intent i){return null;}

 void showTab(int n){
  body.removeAllViews();
  if(n==0){
   String[] scenes={"♡  Login and Matchmaking","⚡  Skill Cast Stability","➤  High-Latency Duel","◎  Movement and Positioning","＋  Add Scene"};
   for(int i=0;i<scenes.length;i++){
    TextView s=t(scenes[i],16,"#E8F1F8");
    s.setBackground(bd(i==0?"#0E2A22":"#1B2733",12,i==0?"#00E676":"#33424F"));
    LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,0,0,dp(8));
    s.setLayoutParams(p);body.addView(s);
   }
   body.addView(t("Run Duration:  30s    ›",16,"#B9CBD8"));
  }else if(n==1){
   body.addView(t("Button Size",16,"#FFFFFF"));
   SeekBar size=new SeekBar(this);size.setMax(100);size.setProgress(50);body.addView(size);
   body.addView(t("Transparency",16,"#FFFFFF"));
   SeekBar tr=new SeekBar(this);tr.setMax(100);tr.setProgress(20);body.addView(tr);
   body.addView(t("○  White      ●  Green      ○  Blue",16,"#B9CBD8"));
  }else{
   String[] opts={"Tap to Open Panel","Drag to Move","Double Tap to Close","Vibration Feedback"};
   for(String o:opts){LinearLayout r=row();TextView tx=t(o,16,"#E8F1F8");
    tx.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));r.addView(tx);
    Switch sw=new Switch(this);sw.setChecked(true);r.addView(sw);body.addView(r);}
  }
 }

 public int onStartCommand(Intent intent,int flags,int startId){
  if(panel!=null)return START_STICKY;
  wm=(WindowManager)getSystemService(WINDOW_SERVICE);
  panel=col();panel.setPadding(dp(10),dp(10),dp(10),dp(10));

  ghost=t("👻",24,"#FFFFFF");ghost.setGravity(Gravity.CENTER);
  ghost.setBackground(bd("#66000000",16,"#FFFFFF"));
  ghost.setLayoutParams(new LinearLayout.LayoutParams(dp(58),dp(58)));
  panel.addView(ghost);

  LinearLayout box=col();box.setBackground(bd("#F208131D",18,"#33424F"));
  box.setPadding(dp(14),dp(12),dp(14),dp(14));box.setVisibility(View.GONE);
  LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(dp(320),-2);
  bp.setMargins(0,dp(10),0,0);box.setLayoutParams(bp);

  LinearLayout head=row();
  TextView title=t("Float Settings",19,"#FFFFFF");
  title.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));head.addView(title);
  TextView close=t("✕",19,"#B9CBD8");close.setOnClickListener(v->stopSelf());head.addView(close);
  box.addView(head);

  LinearLayout tabs=row();String[] names={"Scenes","Design","Interaction"};
  TextView[] tabViews=new TextView[3];
  for(int i=0;i<3;i++){final int idx=i;
   TextView tab=t(names[i],15,"#FFFFFF");tab.setGravity(Gravity.CENTER);
   tab.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
   tab.setBackground(bg(i==0?"#00C853":"#263645",10));
   tab.setOnClickListener(v->{for(int j=0;j<3;j++)tabViews[j].setBackground(bg(j==idx?"#00C853":"#263645",10));showTab(idx);});
   tabViews[i]=tab;tabs.addView(tab);
  }
  box.addView(tabs);
  body=col();body.setPadding(0,dp(12),0,0);box.addView(body);
  panel.addView(box);
  showTab(0);

  WindowManager.LayoutParams p=new WindowManager.LayoutParams(-2,-2,
   WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
   WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);
  p.gravity=Gravity.TOP|Gravity.START;p.x=dp(16);p.y=dp(180);

  ghost.setOnTouchListener(new View.OnTouchListener(){
   int sx,sy;float tx,ty;boolean moved;
   public boolean onTouch(View v,MotionEvent e){
    if(e.getAction()==MotionEvent.ACTION_DOWN){sx=p.x;sy=p.y;tx=e.getRawX();ty=e.getRawY();moved=false;return true;}
    if(e.getAction()==MotionEvent.ACTION_MOVE){
     int dx=(int)(e.getRawX()-tx),dy=(int)(e.getRawY()-ty);
     if(Math.abs(dx)>8||Math.abs(dy)>8)moved=true;
     p.x=sx+dx;p.y=sy+dy;wm.updateViewLayout(panel,p);return true;}
    if(e.getAction()==MotionEvent.ACTION_UP&&!moved){
     open=!open;box.setVisibility(open?View.VISIBLE:View.GONE);wm.updateViewLayout(panel,p);}
    return true;
   }
  });

  wm.addView(panel,p);
  return START_STICKY;
 }
 public void onDestroy(){if(panel!=null)wm.removeView(panel);panel=null;super.onDestroy();}
}
