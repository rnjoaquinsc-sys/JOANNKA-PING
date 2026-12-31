package com.joannka.ping;
import android.app.*;import android.content.*;import android.graphics.*;import android.graphics.drawable.*;import android.net.Uri;import android.os.*;import android.provider.Settings;import android.view.*;import android.widget.*;
public class MainActivity extends Activity{
 int dp(int v){return(int)(v*getResources().getDisplayMetrics().density);}
 GradientDrawable bg(String c,int r){GradientDrawable g=new GradientDrawable();g.setColor(Color.parseColor(c));g.setCornerRadius(dp(r));return g;}
 GradientDrawable bd(String c,int r,String s){GradientDrawable g=bg(c,r);g.setStroke(dp(1),Color.parseColor(s));return g;}
 TextView t(String s,int z,String c){TextView v=new TextView(this);v.setText(s);v.setTextSize(z);v.setTextColor(Color.parseColor(c));return v;}
 LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
 LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 LinearLayout card(){LinearLayout l=col();l.setBackground(bd("#1B2733",18,"#33424F"));l.setPadding(dp(16),dp(16),dp(16),dp(16));
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,0,0,dp(14));l.setLayoutParams(p);return l;}
 TextView icon(String s,boolean on){TextView v=t(s,22,on?"#FFFFFF":"#7E93A6");v.setGravity(Gravity.CENTER);
  v.setBackground(bg(on?"#00C853":"#2A3947",12));v.setLayoutParams(new LinearLayout.LayoutParams(dp(52),dp(52)));return v;}
 void openFloat(){
  if(!Settings.canDrawOverlays(this))
   startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));
  else startService(new Intent(this,FloatingService.class));
 }

 protected void onCreate(Bundle b){super.onCreate(b);
  ScrollView sc=new ScrollView(this);sc.setBackgroundColor(Color.parseColor("#08131D"));
  LinearLayout root=col();root.setPadding(dp(16),dp(14),dp(16),dp(30));sc.addView(root);

  LinearLayout head=row();
  TextView menu=t("☰",22,"#B9CBD8");menu.setGravity(Gravity.CENTER);menu.setBackground(bg("#263645",30));
  menu.setLayoutParams(new LinearLayout.LayoutParams(dp(52),dp(52)));head.addView(menu);
  TextView logo=t("⚡ Game",25,"#FFFFFF");logo.setGravity(Gravity.RIGHT);
  logo.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));head.addView(logo);
  head.addView(t("Ping",25,"#00E676"));
  TextView crown=t("♛",26,"#3A2A00");crown.setGravity(Gravity.CENTER);crown.setBackground(bg("#FFB74D",30));
  LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(dp(52),dp(52));cp.setMargins(dp(55),0,0,0);
  crown.setLayoutParams(cp);head.addView(crown);root.addView(head);

  LinearLayout selHead=row();selHead.setPadding(0,dp(24),0,dp(12));
  TextView sel=t("Select Games",27,"#FFFFFF");sel.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
  selHead.addView(sel);selHead.addView(t("📖 User Manual",16,"#00E676"));root.addView(selHead);

  LinearLayout game=card();LinearLayout gr=row();
  TextView ff=t("FF",20,"#FFFFFF");ff.setGravity(Gravity.CENTER);ff.setBackground(bg("#E65100",12));
  ff.setLayoutParams(new LinearLayout.LayoutParams(dp(56),dp(56)));gr.addView(ff);
  LinearLayout gt=col();gt.setPadding(dp(14),0,0,0);gt.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
  gt.addView(t("Free Fire",20,"#E8F1F8"));gt.addView(t("com.dts.freefireth",15,"#63798C"));gr.addView(gt);
  TextView check=t("✓",20,"#FFFFFF");check.setGravity(Gravity.CENTER);check.setBackground(bg("#00C853",30));
  check.setLayoutParams(new LinearLayout.LayoutParams(dp(36),dp(36)));gr.addView(check);
  game.addView(gr);root.addView(game);

  LinearLayout startCard=card();
  Button start=new Button(this);start.setText("Start Network Simulation");start.setTextSize(21);
  start.setTextColor(Color.WHITE);start.setAllCaps(false);start.setBackground(bg("#00D65F",14));
  start.setPadding(0,dp(16),0,dp(16));startCard.addView(start);
  TextView note=t("Simulation is active only while enabled, can be ended anytime without affecting account security",16,"#63798C");
  note.setPadding(0,dp(14),0,0);startCard.addView(note);root.addView(startCard);

  TextView fbc=t("Floating Button Control",25,"#FFFFFF");fbc.setPadding(0,dp(10),0,dp(12));root.addView(fbc);
  LinearLayout fb1=card();LinearLayout fr1=row();fr1.addView(icon("👻",false));
  TextView ft1=t("Floating Button 1",20,"#E8F1F8");ft1.setPadding(dp(14),0,0,0);
  ft1.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));fr1.addView(ft1);
  Switch sw=new Switch(this);sw.setChecked(true);fr1.addView(sw);fb1.addView(fr1);root.addView(fb1);
  fb1.setOnClickListener(v->openFloat());
  sw.setOnCheckedChangeListener((v,on)->{if(on)openFloat();else stopService(new Intent(this,FloatingService.class));});

  TextView addFb=t("＋   Add Floating Button",19,"#D7E6F0");addFb.setGravity(Gravity.CENTER);
  addFb.setBackground(bd("#1B2733",18,"#33424F"));addFb.setPadding(0,dp(18),0,dp(18));
  addFb.setOnClickListener(v->openFloat());root.addView(addFb);

  TextView gs=t("Game Scenes",27,"#FFFFFF");gs.setPadding(0,dp(26),0,dp(14));root.addView(gs);
  String[][] scenes={{"♡","Login and Matchmaking","Simulates a slow network"},
                     {"⚡","Skill Cast Stability","Adds light jitter and delay"},
                     {"➤","High-Latency Duel","Simulates a high-latency duel"},
                     {"◎","Movement and Positioning","Simulates unstable movement"}};
  LinearLayout[] cards=new LinearLayout[scenes.length];
  for(int i=0;i<scenes.length;i++){
   LinearLayout c=card();cards[i]=c;LinearLayout r=row();r.addView(icon(scenes[i][0],i==0));
   LinearLayout tx=col();tx.setPadding(dp(14),0,0,0);tx.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
   tx.addView(t(scenes[i][1]+"  ♛",20,"#E8F1F8"));tx.addView(t(scenes[i][2],16,"#63798C"));r.addView(tx);
   r.addView(t("⋮",24,"#63798C"));c.addView(r);
   final int idx=i;
   c.setOnClickListener(v->{for(int j=0;j<cards.length;j++)
     cards[j].setBackground(bd(j==idx?"#0E2A22":"#1B2733",18,j==idx?"#00E676":"#33424F"));});
   if(i==0)c.setBackground(bd("#0E2A22",18,"#00E676"));
   root.addView(c);
  }

  TextView more=t("More Scenes",20,"#D7E6F0");more.setGravity(Gravity.CENTER);
  more.setBackground(bd("#1B2733",18,"#33424F"));more.setPadding(0,dp(18),0,dp(18));root.addView(more);

  TextView fw=t("Floating Window",27,"#FFFFFF");fw.setPadding(0,dp(26),0,dp(14));root.addView(fw);
  LinearLayout fc=card();LinearLayout fr=row();fr.addView(icon("◉",false));
  TextView ft=t("Floating Style\nSetting",20,"#E8F1F8");ft.setPadding(dp(14),0,0,0);
  ft.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));fr.addView(ft);
  fr.addView(t("›",26,"#7E93A6"));fc.addView(fr);root.addView(fc);
  fc.setOnClickListener(v->openFloat());

  TextView adv=t("Advanced Settings",27,"#FFFFFF");adv.setPadding(0,dp(12),0,dp(14));root.addView(adv);
  LinearLayout ac=card();
  String[][] advs={{"🔊","Quick Trigger Method"},{"⚙","Custom Scene"}};
  for(String[] a:advs){LinearLayout r=row();r.setPadding(0,dp(8),0,dp(8));r.addView(icon(a[0],false));
   TextView tx=t(a[1],20,"#E8F1F8");tx.setPadding(dp(14),0,0,0);
   tx.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));r.addView(tx);
   r.addView(t("›",26,"#7E93A6"));ac.addView(r);}
  root.addView(ac);

  final boolean[] on={false};
  start.setOnClickListener(v->{on[0]=!on[0];
   start.setText(on[0]?"Stop Network Simulation":"Start Network Simulation");
   start.setBackground(bg(on[0]?"#E53935":"#00D65F",14));
   if(on[0])openFloat();else stopService(new Intent(this,FloatingService.class));
  });

  setContentView(sc);
 }
}
