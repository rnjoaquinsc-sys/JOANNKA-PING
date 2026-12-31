package com.joannka.ping;
import android.app.*;import android.content.*;import android.graphics.*;
import android.graphics.drawable.*;import android.net.*;import android.os.*;
import android.provider.*;import android.view.*;import android.widget.*;
import org.json.*;
public class MainActivity extends Activity{
 LinearLayout body;boolean on=false;int selectedScene=0;SharedPreferences sp;
 String[][] scenes={
  {"♡","Login and Loading","Simulates a slow login"},
  {"⚡","Skill Casting","Adds light jitter"},
  {"➤","High-Latency","Simulates high latency"},
  {"◎","Movement","Simulates unstable movement"},
  {"🎒","Looting","Simulates light stutter"},
  {"⭕","Final Circle","Simulates extreme lag"},
  {"⚔","MOBA Teamfight","Designed to test combat"},
  {"🏃","Chase Mode","Simulates heavy jitter"}};
 int dp(int v){return(int)(v*getResources().getDisplayMetrics().density);}
 GradientDrawable bg(String c,int r){GradientDrawable g=new GradientDrawable();g.setColor(Color.parseColor(c));g.setCornerRadius(dp(r));return g;}
 GradientDrawable bd(String c,int r,String s){GradientDrawable g=bg(c,r);g.setStroke(dp(1),Color.parseColor(s));return g;}
 TextView t(String s,int z,String c){TextView v=new TextView(this);v.setText(s);v.setTextSize(z);v.setTextColor(Color.parseColor(c));v.setPadding(dp(6),dp(6),dp(6),dp(6));return v;}
 LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
 LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 void reloadVpn(){
  Intent reload=new Intent(this,PingVpnService.class);
  reload.putExtra("reload",true);startService(reload);
 }
 void pickScene(int idx){
  selectedScene=idx;
  sp.edit().putInt("selectedScene",idx).putString("activeVals","").apply();
  reloadVpn();drawScenes();
 }
 void pickCustom(JSONObject o){
  String vals=o.optString("vals","");
  if(vals.isEmpty()){
   vals=o.optInt("bwUp",0)+","+o.optInt("bwDown",0)+","+
    o.optInt("latUp",60)+","+o.optInt("latDown",60)+","+
    o.optInt("jitUp",25)+","+o.optInt("jitDown",25)+","+
    o.optInt("lossUp",1)+","+o.optInt("lossDown",1)+","+
    o.optInt("spikeMsUp",0)+","+o.optInt("spikeEveryUp",0)+","+
    o.optInt("spikeMsDown",0)+","+o.optInt("spikeEveryDown",0);
  }
  selectedScene=-1;
  sp.edit().putString("activeVals",vals).apply();
  reloadVpn();drawScenes();
 }
 void card(String icon,String name,String desc,boolean sel,Runnable click){
  LinearLayout c=col();c.setBackground(bd("#121E29",12,sel?"#FF073A":"#263645"));
  c.setPadding(dp(10),dp(8),dp(10),dp(8));
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,0,0,dp(8));
  c.setLayoutParams(p);
  LinearLayout r=row();
  TextView ic=t(icon,16,"#FFFFFF");ic.setGravity(Gravity.CENTER);
  ic.setBackground(bg(sel?"#FF073A":"#2A3947",8));
  ic.setLayoutParams(new LinearLayout.LayoutParams(dp(34),dp(34)));r.addView(ic);
  TextView nm=t(name+"  ♛",17,"#FFFFFF");
  nm.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));r.addView(nm);
  if(sel)r.addView(t("✓",16,"#FF073A"));
  c.addView(r);
  TextView ds=t(desc,15,"#63798C");ds.setPadding(dp(42),0,0,0);c.addView(ds);
  c.setOnClickListener(v->click.run());
  body.addView(c);
 }
 void drawScenes(){
  body.removeAllViews();
  body.addView(t("Game Scenes",20,"#FFFFFF"));
  for(int i=0;i<scenes.length;i++){final int idx=i;
   card(scenes[i][0],scenes[i][1],scenes[i][2],i==selectedScene,()->pickScene(idx));
  }
  try{
   JSONArray arr=new JSONArray(sp.getString("customScenes","[]"));
   for(int i=0;i<arr.length();i++){
    JSONObject o=arr.getJSONObject(i);
    boolean sel=selectedScene==-1&&sp.getString("activeVals","").equals(o.optString("vals","x"));
    card("★",o.optString("name","Custom"),o.optString("desc",""),sel,()->pickCustom(o));
   }
  }catch(Exception e){}
  TextView plus=t("＋  Add Custom Scene",17,"#FFFFFF");plus.setGravity(Gravity.CENTER);
  plus.setBackground(bd("#1B2733",12,"#63798C"));plus.setPadding(dp(10),dp(12),dp(10),dp(12));
  plus.setOnClickListener(v->startActivity(new Intent(this,SceneSettingsActivity.class)));
  body.addView(plus);
 }
 void openFloat(){
  if(!Settings.canDrawOverlays(this)){
   startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
    Uri.parse("package:"+getPackageName())));
   Toast.makeText(this,"Activa el permiso de burbuja y dale Start otra vez",Toast.LENGTH_LONG).show();
   return;
  }
  startService(new Intent(this,FloatingService.class));
 }
 void startAll(){
  openFloat();
  Intent vpn=VpnService.prepare(this);
  if(vpn!=null)startActivityForResult(vpn,7);
  else startService(new Intent(this,PingVpnService.class));
 }
 void stopAll(){
  stopService(new Intent(this,FloatingService.class));
  Intent stop=new Intent(this,PingVpnService.class);
  stop.putExtra("stop",true);startService(stop);
 }
 protected void onActivityResult(int req,int res,Intent data){
  super.onActivityResult(req,res,data);
  if(req==7&&res==RESULT_OK)startService(new Intent(this,PingVpnService.class));
 }
 protected void onResume(){super.onResume();if(body!=null)drawScenes();}
 protected void onCreate(Bundle b){
  super.onCreate(b);
  sp=getSharedPreferences("float",MODE_PRIVATE);
  selectedScene=sp.getInt("selectedScene",0);
  LinearLayout root=col();root.setBackgroundColor(Color.parseColor("#0A1622"));
  root.setPadding(dp(16),dp(16),dp(16),dp(16));
  TextView logo=t("🔥 JOANNKA PING 🔥",22,"#FF073A");
  logo.setGravity(Gravity.CENTER);logo.setTypeface(null,Typeface.BOLD);root.addView(logo);
  ScrollView scroll=new ScrollView(this);
  scroll.setLayoutParams(new LinearLayout.LayoutParams(-1,0,1));
  body=col();scroll.addView(body);root.addView(scroll);
  drawScenes();
  Button start=new Button(this);start.setText("Start");
  start.setTextColor(Color.WHITE);start.setTextSize(18);
  start.setBackground(bg("#FF073A",14));
  start.setOnClickListener(v->{
   on=!on;
   start.setText(on?"Stop":"Start");
   start.setBackground(bg(on?"#2A3947":"#FF073A",14));
   if(on)startAll();else stopAll();
  });
  root.addView(start);
  setContentView(root);
 }
}
