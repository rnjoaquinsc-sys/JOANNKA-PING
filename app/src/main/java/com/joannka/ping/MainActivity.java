package com.joannka.ping;
import android.app.*;import android.content.*;import android.content.pm.*;import android.graphics.*;import android.graphics.drawable.*;import android.net.Uri;import android.os.*;import android.provider.Settings;import android.view.*;import android.widget.*;
import java.util.*;
public class MainActivity extends Activity{
 ImageView appIcon;TextView appCount,status;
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
  v.setBackground(bg(on?"#00C853":"#2A3947",10));v.setLayoutParams(new LinearLayout.LayoutParams(dp(44),dp(44)));return v;}
 void openFloat(){openFloat(false);}
 void openFloat(boolean add){
  if(!Settings.canDrawOverlays(this))
   startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));
  else{
   Intent i=new Intent(this,FloatingService.class);
   i.putExtra("add",add);startService(i);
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
    Toast.makeText(this,names[w]+" selected",Toast.LENGTH_SHORT).show();
   }).show();
 }
 protected void onCreate(Bundle b){super.onCreate(b);
  ScrollView sc=new ScrollView(this);sc.setBackgroundColor(Color.parseColor("#06121C"));
  LinearLayout root=col();root.setPadding(dp(14),dp(12),dp(14),dp(26));sc.addView(root);
  LinearLayout head=row();
  TextView menu=t("☰",18,"#B9CBD8");menu.setGravity(Gravity.CENTER);menu.setBackground(bg("#263645",30));
  menu.setLayoutParams(new LinearLayout.LayoutParams(dp(44),dp(44)));head.addView(menu);
  TextView logo=one("Ⓖ GamePing",21,"#FFFFFF");logo.setGravity(Gravity.CENTER);
  logo.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));head.addView(logo);
  TextView crown=t("♛",20,"#3A2A00");crown.setGravity(Gravity.CENTER);crown.setBackground(bg("#FFB74D",30));
  crown.setLayoutParams(new LinearLayout.LayoutParams(dp(44),dp(44)));head.addView(crown);root.addView(head);
  LinearLayout selHead=row();selHead.setPadding(0,dp(20),0,dp(10));
  TextView sel=one("Select Games",21,"#FFFFFF");sel.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
  selHead.addView(sel);selHead.addView(one("ⓘ User Manual",14,"#E8F1F8"));root.addView(selHead);
  LinearLayout game=card();game.setGravity(Gravity.CENTER_HORIZONTAL);game.setPadding(dp(14),dp(20),dp(14),dp(18));
  appIcon=new ImageView(this);appIcon.setLayoutParams(new LinearLayout.LayoutParams(dp(56),dp(56)));
  try{appIcon.setImageDrawable(getPackageManager().getApplicationIcon("com.zhiliaoapp.musically"));}
  catch(Exception e){appIcon.setImageResource(android.R.drawable.sym_def_app_icon);}
  game.addView(appIcon);
  appCount=one("1 app selected",16,"#63798C");appCount.setGravity(Gravity.CENTER);
  appCount.setPadding(0,dp(12),0,0);game.addView(appCount);
  game.setOnClickListener(v->pickApp());root.addView(game);
  LinearLayout gcHead=row();gcHead.setPadding(0,dp(10),0,dp(10));
  TextView gc=one("Game Control",21,"#FFFFFF");gc.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
  gcHead.addView(gc);status=one("● Stopped",15,"#FF5252");gcHead.addView(status);root.addView(gcHead);
  LinearLayout startCard=card();
  Button start=new Button(this);start.setText("Start Network Simulation");start.setTextSize(17);
  start.setSingleLine(true);start.setTextColor(Color.WHITE);start.setAllCaps(false);
  start.setBackground(bg("#00D65F",12));start.setPadding(0,dp(13),0,dp(13));startCard.addView(start);
  TextView note=t("Simulation is active only while enabled, can be ended anytime without affecting account security",14,"#63798C");
  note.setPadding(0,dp(10),0,0);startCard.addView(note);root.addView(startCard);
  TextView gs=one("Game Scenes",21,"#FFFFFF");gs.setPadding(0,dp(14),0,dp(12));root.addView(gs);
  String[][] scenes={{"♡","Login and Matc...","Simulates a slow net..."},
                     {"⚡","Skill Cast Stability","Adds light jitter and ..."},
                     {"➤","High-Latency Duel","Simulates a high-lat..."},
                     {"◎","Movement and Posi...","Simulates unstable..."}};
  String[][] values={
   {"Login and Matchmaking",
    "Uplink Bandwidth: 128 kbps\nDownlink Bandwidth: 256 kbps\n"+
    "Uplink Latency: 180 ms\nDownlink Latency: 180 ms\n"+
    "Uplink Jitter: 40 ms\nDownlink Jitter: 40 ms\n"+
    "Uplink Packet Loss: 2%\nDownlink Packet Loss: 2%\n"+
    "Continuous Loss: Off\nProtocol: ALL"},
   {"Skill Cast Stability",
    "Uplink Bandwidth: 0 kbps\nDownlink Bandwidth: 0 kbps\n"+
    "Uplink Latency: 60 ms\nDownlink Latency: 60 ms\n"+
    "Uplink Jitter: 25 ms\nDownlink Jitter: 25 ms\n"+
    "Uplink Packet Loss: 1%\nDownlink Packet Loss: 1%\n"+
    "Continuous Loss: Off\nProtocol: UDP"},
   {"High-Latency Duel",
    "Uplink Bandwidth: 0 kbps\nDownlink Bandwidth: 0 kbps\n"+
    "Uplink Latency: 220 ms\nDownlink Latency: 220 ms\n"+
    "Uplink Jitter: 30 ms\nDownlink Jitter: 30 ms\n"+
    "Uplink Packet Loss: 0%\nDownlink Packet Loss: 0%\n"+
    "Continuous Loss: Off\nProtocol: UDP"},
   {"Movement and Positioning",
    "Uplink Bandwidth: 0 kbps\nDownlink Bandwidth: 0 kbps\n"+
    "Uplink Latency: 120 ms\nDownlink Latency: 120 ms\n"+
    "Uplink Jitter: 70 ms\nDownlink Jitter: 70 ms\n"+
    "Uplink Packet Loss: 3%\nDownlink Packet Loss: 3%\n"+
    "Continuous Loss: Off\nProtocol: UDP"}};
  LinearLayout[] cards=new LinearLayout[scenes.length];
  for(int i=0;i<scenes.length;i++){
   LinearLayout c=card();cards[i]=c;LinearLayout r=row();r.addView(icon(scenes[i][0],i==0));
   LinearLayout tx=col();tx.setPadding(dp(12),0,0,0);tx.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
   tx.addView(one(scenes[i][1]+"  ♛",17,"#E8F1F8"));tx.addView(one(scenes[i][2],14,"#63798C"));r.addView(tx);
   TextView dots=t("⋮",24,"#B9CBD8");dots.setGravity(Gravity.CENTER);
   dots.setPadding(dp(10),dp(6),dp(4),dp(6));
   final int idx=i;
   dots.setOnClickListener(v->new AlertDialog.Builder(this)
    .setTitle(values[idx][0])
    .setMessage(values[idx][1])
    .setPositiveButton("OK",null).show());
   r.addView(dots);c.addView(r);
   c.setOnClickListener(v->{for(int j=0;j<cards.length;j++)
     cards[j].setBackground(bd(j==idx?"#0A2018":"#141E28",16,j==idx?"#00E676":"#33424F"));});
   if(i==0)c.setBackground(bd("#0A2018",16,"#00E676"));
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
  final boolean[] on={false};
  start.setOnClickListener(v->{on[0]=!on[0];
   start.setText(on[0]?"Stop Network Simulation":"Start Network Simulation");
   start.setBackground(bg(on[0]?"#E53935":"#00D65F",12));
   status.setText(on[0]?"● Running":"● Stopped");
   status.setTextColor(Color.parseColor(on[0]?"#00E676":"#FF5252"));
   if(on[0])openFloat();else stopService(new Intent(this,FloatingService.class));
  });
  setContentView(sc);
 }
}
