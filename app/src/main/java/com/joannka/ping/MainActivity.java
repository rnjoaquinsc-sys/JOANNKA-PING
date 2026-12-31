package com.joannka.ping;
import android.app.*;import android.content.*;import android.content.pm.*;import android.graphics.*;import android.graphics.drawable.*;import android.net.Uri;import android.net.VpnService;import android.os.*;import android.provider.Settings;import android.view.*;import android.widget.*;
import java.util.*;
public class MainActivity extends Activity{
 ImageView appIcon;TextView appCount,status;SharedPreferences sp;
 boolean runningUi=false;
 int dp(int v){return(int)(v*getResources().getDisplayMetrics().density);}
 GradientDrawable bg(String c,int r){GradientDrawable g=new GradientDrawable();g.setColor(Color.parseColor(c));g.setCornerRadius(dp(r));return g;}
 GradientDrawable bd(String c,int r,String s){GradientDrawable g=bg(c,r);g.setStroke(dp(1),Color.parseColor(s));return g;}
 TextView t(String s,int z,String c){TextView v=new TextView(this);v.setText(s);v.setTextSize(z);v.setTextColor(Color.parseColor(c));return v;}
 TextView one(String s,int z,String c){TextView v=t(s,z,c);v.setSingleLine(true);return v;}
 LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
 LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 LinearLayout card(){LinearLayout l=col();l.setBackground(bd("#141E28",16,"#33424F"));l.setPadding(dp(14),dp(14),dp(14),dp(14));
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,0,0,dp(12));l.setLayoutParams(p);return l;}
 TextView icon(String s,boolean on){TextView v=t(s,18,on?"#FFFFFF":"#7E93A6");v.setGravity(Gravity.CENTER);
  v.setBackground(bg(on?"#FF073A":"#2A3947",10));v.setLayoutParams(new LinearLayout.LayoutParams(dp(44),dp(44)));return v;}
 void openFloat(){openFloat(false);}
 void openFloat(boolean add){
  if(!Settings.canDrawOverlays(this))
   startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));
  else{
   Intent i=new Intent(this,FloatingService.class);
   i.putExtra("add",add);startService(i);
  }
 }
 void reloadVpn(){
  if(!runningUi)return;
  Intent reload=new Intent(this,PingVpnService.class);
  reload.putExtra("reload",true);startService(reload);
 }
 void startVpn(){
  Intent vpn=VpnService.prepare(this);
  if(vpn!=null)startActivityForResult(vpn,7);
  else{
   openFloat();
   Intent i=new Intent(this,PingVpnService.class);
   i.putExtra("active",false);
   i.putExtra("startVpn",true);
   startService(i);
  }
 }
 void stopVpn(){
  Intent stop=new Intent(this,PingVpnService.class);
  stop.putExtra("stop",true);startService(stop);
 }
 protected void onActivityResult(int req,int res,Intent data){
  super.onActivityResult(req,res,data);
  if(req==7&&res==RESULT_OK){
   openFloat();
   Intent i=new Intent(this,PingVpnService.class);
   i.putExtra("active",false);
   i.putExtra("startVpn",true);
   startService(i);
  }
 }
 void pickApp(){
  PackageManager pm=getPackageManager();
  Intent main=new Intent(Intent.ACTION_MAIN);main.addCategory(Intent.CATEGORY_LAUNCHER);
  List<ResolveInfo> apps=pm.queryIntentActivities(main,0);
  Collections.sort(apps,(a,b)->a.loadLabel(pm).toString().compareToIgnoreCase(b.loadLabel(pm).toString()));
  String[] names=new String[apps.size()];
  for(int i=0;i<apps.size();i++)names[i]=apps.get(i).loadLabel(pm).toString();
  new AlertDialog.Builder(this).setTitle("Select Games")
   .setItems(names,(d,w)->{
    appIcon.setImageDrawable(apps.get(w).loadIcon(pm));
    appCount.setText("1 app selected");
    sp.edit().putString("gamePackage",apps.get(w).activityInfo.packageName).apply();
    Toast.makeText(this,names[w]+" selected, restart Start",Toast.LENGTH_SHORT).show();
   }).show();
 }
 void syncScene(int idx){
  for(int i=1;i<=10;i++){
   String name=i==1?"float":"float"+i;
   getSharedPreferences(name,MODE_PRIVATE).edit()
    .putInt("selectedScene",idx).putString("activeVals","").apply();
  }
 }
 protected void onCreate(Bundle b){super.onCreate(b);
  sp=getSharedPreferences("float",MODE_PRIVATE);
  ScrollView sc=new ScrollView(this);sc.setBackgroundColor(Color.parseColor("#06121C"));
  LinearLayout root=col();root.setPadding(dp(14),dp(12),dp(14),dp(26));sc.addView(root);
  LinearLayout head=row();
  TextView menu=t("☰",18,"#B9CBD8");menu.setGravity(Gravity.CENTER);menu.setBackground(bg("#263645",30));
  menu.setLayoutParams(new LinearLayout.LayoutParams(dp(44),dp(44)));head.addView(menu);
  TextView logo=one("🔥 JOANNKA PING 🔥",16,"#FF073A");
  logo.setGravity(Gravity.CENTER);
  logo.setTypeface(null,Typeface.BOLD_ITALIC);
  logo.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));head.addView(logo);
  Handler flameH=new Handler(Looper.getMainLooper());
  String[] flames={"🔥 JOANNKA PING 🔥","♨ JOANNKA PING ♨",
                   "🔥 JOANNKA PING ♨","♨ JOANNKA PING 🔥"};
  int[] glow={18,26,14,30};
  final int[] fi={0};
  flameH.post(new Runnable(){public void run(){
   logo.setText(flames[fi[0]%4]);
   logo.setShadowLayer(glow[fi[0]%4],0,0,Color.parseColor("#FF073A"));
   logo.setTextColor(Color.parseColor(fi[0]%2==0?"#FF073A":"#FF4D6D"));
   fi[0]++;
   flameH.postDelayed(this,220);
  }});
  TextView crown=t("♛",20,"#3A2A00");crown.setGravity(Gravity.CENTER);crown.setBackground(bg("#FFB74D",30));
  crown.setLayoutParams(new LinearLayout.LayoutParams(dp(44),dp(44)));head.addView(crown);root.addView(head);
  LinearLayout selHead=row();selHead.setPadding(0,dp(20),0,dp(10));
  TextView sel=one("Select Games",21,"#FFFFFF");sel.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
  selHead.addView(sel);selHead.addView(one("ⓘ User Manual",14,"#E8F1F8"));root.addView(selHead);
  LinearLayout game=card();game.setGravity(Gravity.CENTER_HORIZONTAL);game.setPadding(dp(14),dp(20),dp(14),dp(18));
  appIcon=new ImageView(this);appIcon.setLayoutParams(new LinearLayout.LayoutParams(dp(56),dp(56)));
  String savedGame=sp.getString("gamePackage","com.dts.freefiremax");
  try{appIcon.setImageDrawable(getPackageManager().getApplicationIcon(savedGame));}
  catch(Exception e){appIcon.setImageResource(android.R.drawable.sym_def_app_icon);}
  game.addView(appIcon);
  appCount=one("1 app selected",16,"#63798C");appCount.setGravity(Gravity.CENTER);
  appCount.setPadding(0,dp(12),0,0);game.addView(appCount);
  game.setOnClickListener(v->pickApp());root.addView(game);
  LinearLayout gcHead=row();gcHead.setPadding(0,dp(10),0,dp(10));
  TextView gc=one("Game Control",21,"#FFFFFF");gc.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
  gcHead.addView(gc);status=one("● Stopped",15,"#FF5252");gcHead.addView(status);root.addView(gcHead);
  status.setOnClickListener(v->{
   Intent snap=new Intent(this,PingVpnService.class);
   snap.putExtra("snapshot",true);startService(snap);
   new Handler(Looper.getMainLooper()).postDelayed(()->{
    String log=sp.getString("debugLog","sin datos");
    new AlertDialog.Builder(this).setTitle("Registro")
     .setMessage(log).setPositiveButton("OK",null).show();
   },400);
  });
  LinearLayout startCard=card();
  Button start=new Button(this);start.setText("Start Network Simulation");start.setTextSize(17);
  start.setSingleLine(true);start.setTextColor(Color.WHITE);start.setAllCaps(false);
  start.setBackground(bg("#FF073A",12));start.setPadding(0,dp(13),0,dp(13));startCard.addView(start);
  TextView note=t("Simulation is active only while enabled, can be ended anytime without affecting account security",14,"#63798C");
  note.setPadding(0,dp(10),0,0);startCard.addView(note);root.addView(startCard);
  TextView gs=one("Game Scenes",21,"#FFFFFF");gs.setPadding(0,dp(14),0,dp(12));root.addView(gs);
  String[][] scenes={{"♡","Login and Matc...","Simulates a slow net..."},
                     {"⚡","Skill Cast Stability","Adds light jitter and ..."},
                     {"➤","High-Latency Duel","Simulates a high-lat..."},
                     {"◎","Movement and Posi...","Simulates unstable..."}};
  String[][] full={
   {"Login and Matchmaking","Simulates a slow network during login and queue entry."},
   {"Skill Cast Stability","Adds light jitter and slight packet loss to test cast timing."},
   {"High-Latency Duel","Simulates a high-latency firefight to validate tracking."},
   {"Movement and Positioning","Simulates unstable movement and position judgment."}};
  int[][] vals={
   {128,256,180,180,40,40,2,2,0,0,0,0},
   {0,0,60,60,25,25,1,1,0,0,0,0},
   {0,0,220,220,30,30,0,0,0,0,0,0},
   {0,0,120,120,70,70,3,3,0,0,0,0}};
  String[] protos={"ALL","UDP","UDP","UDP"};
  LinearLayout[] cards=new LinearLayout[scenes.length];
  int savedScene=sp.getInt("selectedScene",0);
  for(int i=0;i<scenes.length;i++){
   LinearLayout c=card();cards[i]=c;LinearLayout r=row();r.addView(icon(scenes[i][0],i==savedScene));
   LinearLayout tx=col();tx.setPadding(dp(12),0,0,0);tx.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
   tx.addView(one(scenes[i][1]+"  ♛",17,"#E8F1F8"));tx.addView(one(scenes[i][2],14,"#63798C"));r.addView(tx);
   TextView dots=t("⋮",24,"#B9CBD8");dots.setGravity(Gravity.CENTER);
   dots.setPadding(dp(10),dp(6),dp(4),dp(6));
   final int idx=i;
   dots.setOnClickListener(v->{
    Intent in=new Intent(this,SceneSettingsActivity.class);
    in.putExtra("name",full[idx][0]);
    in.putExtra("desc",full[idx][1]);
    in.putExtra("vals",vals[idx]);
    in.putExtra("protocol",protos[idx]);
    startActivity(in);
   });
   r.addView(dots);c.addView(r);
   c.setOnClickListener(v->{
    for(int j=0;j<cards.length;j++)
     cards[j].setBackground(bd(j==idx?"#2A0A12":"#141E28",16,j==idx?"#FF073A":"#33424F"));
    syncScene(idx);
    reloadVpn();
   });
   if(i==savedScene)c.setBackground(bd("#2A0A12",16,"#FF073A"));
   root.addView(c);
  }
  TextView more=t("More Scenes",16,"#D7E6F0");more.setGravity(Gravity.CENTER);
  more.setBackground(bd("#141E28",16,"#33424F"));more.setPadding(0,dp(15),0,dp(15));
  more.setOnClickListener(v->startActivity(new Intent(this,SceneSettingsActivity.class)));
  root.addView(more);
  TextView fbc=one("Floating Button Control",20,"#FFFFFF");fbc.setPadding(0,dp(22),0,dp(10));root.addView(fbc);
  TextView addFb=one("＋   Add Floating Button",16,"#D7E6F0");addFb.setGravity(Gravity.CENTER);
  addFb.setBackground(bd("#141E28",16,"#33424F"));addFb.setPadding(0,dp(15),0,dp(15));
  addFb.setOnClickListener(v->openFloat(true));root.addView(addFb);
  TextView fw=one("Floating Window",21,"#FFFFFF");fw.setPadding(0,dp(22),0,dp(12));root.addView(fw);
  LinearLayout fc=card();LinearLayout fr=row();fr.addView(icon("◉",false));
  TextView ft=t("Floating Style Setting",16,"#E8F1F8");ft.setPadding(dp(12),0,0,0);
  ft.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));fr.addView(ft);
  fr.addView(t("›",22,"#7E93A6"));fc.addView(fr);root.addView(fc);
  fc.setOnClickListener(v->startActivity(new Intent(this,FloatSettingsActivity.class)));
  TextView adv=one("Advanced Settings",21,"#FFFFFF");adv.setPadding(0,dp(10),0,dp(12));root.addView(adv);
  LinearLayout ac=card();
  String[][] advs={{"🔊","Quick Trigger Method"},{"⚙","Custom Scene"}};
  for(String[] a:advs){LinearLayout r=row();r.setPadding(0,dp(6),0,dp(6));r.addView(icon(a[0],false));
   TextView tx=one(a[1],16,"#E8F1F8");tx.setPadding(dp(12),0,0,0);
   tx.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));r.addView(tx);
   r.addView(t("›",22,"#7E93A6"));ac.addView(r);
   r.setOnClickListener(v->startActivity(new Intent(this,SceneSettingsActivity.class)));
  }
  root.addView(ac);
  start.setOnClickListener(v->{
   runningUi=!runningUi;
   start.setText(runningUi?"Stop Network Simulation":"Start Network Simulation");
   start.setBackground(bg(runningUi?"#E53935":"#FF073A",12));
   status.setText(runningUi?"● Running":"● Stopped");
   status.setTextColor(Color.parseColor(runningUi?"#FF073A":"#FF5252"));
   if(runningUi)startVpn();
   else{stopVpn();stopService(new Intent(this,FloatingService.class));}
  });
  setContentView(sc);
 }
}
