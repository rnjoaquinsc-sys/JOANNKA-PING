package com.joannka.ping;
import android.app.*;import android.content.*;import android.graphics.*;import android.graphics.drawable.*;import android.os.*;import android.view.*;import android.widget.*;
public class FloatSettingsActivity extends Activity{
 SharedPreferences sp;LinearLayout root,content;TextView preview;int btn=1,tab=0;
 String[] colors={"#0A0F14","#FFFFFF","#00E676","#039BE5","#E53935","#FFB74D","#AB47BC","#26A69A"};
 int dp(int v){return(int)(v*getResources().getDisplayMetrics().density);}
 GradientDrawable bg(String c,int r){GradientDrawable g=new GradientDrawable();g.setColor(Color.parseColor(c));g.setCornerRadius(dp(r));return g;}
 GradientDrawable bd(String c,int r,String s){GradientDrawable g=bg(c,r);g.setStroke(dp(1),Color.parseColor(s));return g;}
 TextView t(String s,int z,String c){TextView v=new TextView(this);v.setText(s);v.setTextSize(z);v.setTextColor(Color.parseColor(c));return v;}
 LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
 LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 void refreshPreview(){
  int shape=sp.getInt("shape",2);
  int radius=shape==0?0:shape==1?18:shape==2?60:8;
  GradientDrawable g=new GradientDrawable();
  int c=Color.parseColor(sp.getString("bgColor","#0A0F14"));
  g.setColor(Color.argb(sp.getInt("bgOpacity",80)*255/100,Color.red(c),Color.green(c),Color.blue(c)));
  g.setCornerRadius(dp(radius));
  g.setStroke(dp(Math.max(1,sp.getInt("borderWidth",10)/5)),
   Color.parseColor(sp.getString("borderColor","#FFFFFF")));
  preview.setBackground(g);
  int size=dp(50+sp.getInt("appSize",100)*50/100);
  preview.setLayoutParams(new LinearLayout.LayoutParams(size,size));
  String pi=sp.getString("playIcon","▶");
  preview.setText(pi);preview.setSingleLine(true);
  preview.setTextSize(pi.length()>2?16:14+sp.getInt("playSize",72)/2);
  preview.setTextColor(Color.parseColor(sp.getString("iconColor","#FFFFFF")));
 }
 LinearLayout section(String title){
  LinearLayout c=col();c.setBackground(bd("#121E29",16,"#263645"));
  c.setPadding(dp(14),dp(12),dp(14),dp(12));
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,0,0,dp(12));
  c.setLayoutParams(p);c.addView(t(title+"  ⌄",18,"#E8F1F8"));
  LinearLayout body=col();body.setPadding(0,dp(10),0,0);c.addView(body);
  content.addView(c);return body;
 }
 void options(LinearLayout parent,String[] vals,String key,String def){
  LinearLayout r=row();
  for(String val:vals){
   boolean sel=sp.getString(key,def).equals(val);
   TextView v=t(val,18,sel?"#00E676":"#B9CBD8");v.setGravity(Gravity.CENTER);
   v.setBackground(bd("#0A1622",10,sel?"#00E676":"#263645"));
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(52),1);
   p.setMargins(0,0,dp(8),0);v.setLayoutParams(p);
   v.setOnClickListener(x->{sp.edit().putString(key,val).apply();show();});
   r.addView(v);
  }
  parent.addView(r);
 }
 void colorRow(LinearLayout parent,String key,String def){
  LinearLayout r=row();
  for(String col:colors){
   boolean sel=sp.getString(key,def).equals(col);
   TextView v=t(sel?"✓":"",16,"#00E676");v.setGravity(Gravity.CENTER);
   GradientDrawable g=bg(col,24);g.setStroke(dp(sel?3:1),Color.parseColor(sel?"#00E676":"#63798C"));
   v.setBackground(g);
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(40),dp(40));
   p.setMargins(0,0,dp(8),0);v.setLayoutParams(p);
   v.setOnClickListener(x->{sp.edit().putString(key,col).apply();show();});
   r.addView(v);
  }
  parent.addView(r);
 }
 void slider(LinearLayout parent,String label,String key,int def,int max,String unit){
  LinearLayout r=row();
  TextView l=t(label,16,"#B9CBD8");l.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
  r.addView(l);
  TextView val=t(sp.getInt(key,def)+unit,16,"#8FA6B5");r.addView(val);parent.addView(r);
  SeekBar s=new SeekBar(this);s.setMax(max);s.setProgress(sp.getInt(key,def));
  s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar sb,int p,boolean u){
    val.setText(p+unit);sp.edit().putInt(key,p).apply();refreshPreview();}
   public void onStartTrackingTouch(SeekBar sb){}public void onStopTrackingTouch(SeekBar sb){}});
  parent.addView(s);
 }
 void switchRow(LinearLayout parent,String label){
  LinearLayout r=row();
  TextView l=t(label,16,"#E8F1F8");l.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
  r.addView(l);
  Switch sw=new Switch(this);sw.setChecked(sp.getBoolean(label,true));
  sw.setOnCheckedChangeListener((v,on)->sp.edit().putBoolean(label,on).apply());
  r.addView(sw);parent.addView(r);
 }
 void show(){
  content.removeAllViews();refreshPreview();
  if(tab==0){
   LinearLayout s1=section("Background Shape");
   LinearLayout r=row();String[] shapes={"■","▢","●","⬟"};
   for(int i=0;i<4;i++){final int idx=i;
    boolean sel=sp.getInt("shape",2)==i;
    TextView v=t(shapes[i],20,sel?"#00E676":"#63798C");v.setGravity(Gravity.CENTER);
    v.setBackground(bd("#0A1622",10,sel?"#00E676":"#263645"));
    LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(56),1);
    p.setMargins(0,0,dp(8),0);v.setLayoutParams(p);
    v.setOnClickListener(x->{sp.edit().putInt("shape",idx).apply();show();});
    r.addView(v);
   }
   s1.addView(r);
   LinearLayout s2=section("Background Size");
   slider(s2,"Appearance Size","appSize",100,100,"%");
   LinearLayout s3=section("Background Color");
   colorRow(s3,"bgColor","#0A0F14");
   slider(s3,"Opacity","bgOpacity",80,100,"%");
   LinearLayout s4=section("Border");
   colorRow(s4,"borderColor","#FFFFFF");
   slider(s4,"Border Width","borderWidth",10,30,"");
   slider(s4,"Border Opacity","borderOpacity",80,100,"%");
   LinearLayout s5=section("Icon Color");
   colorRow(s5,"iconColor","#FFFFFF");
  }else if(tab==1){
   LinearLayout s0=section("Play Icon Shape");
   String[] icons={"👻","👽","❤","★","◐",
                   "🎮","🚀","🛡","🧟","✚",
                   "☄","🔫","🚀","🔨","💣",
                   "🥷","╾━╤デ╦︻","🪖","🎯","⚔"};
   String cur=sp.getString("playIcon","▶");
   for(int r=0;r<4;r++){
    LinearLayout rowI=row();
    for(int cix=0;cix<5;cix++){
     String ic=icons[r*5+cix];
     boolean sel=cur.equals(ic);
     TextView v=t(ic,ic.length()>2?13:24,sel?"#00E676":"#2E7D5B");
     v.setGravity(Gravity.CENTER);v.setSingleLine(true);
     v.setBackground(bd("#0A1622",10,sel?"#00E676":"#263645"));
     LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(64),1);
     p.setMargins(0,0,dp(8),dp(8));v.setLayoutParams(p);
     v.setOnClickListener(x->{sp.edit().putString("playIcon",ic).apply();show();});
     rowI.addView(v);
    }
    s0.addView(rowI);
   }
   LinearLayout s0b=section("Play Icon Size");
   slider(s0b,"Icon Size","playSize",72,100,"%");
   LinearLayout s1=section("Stop Icon");
   options(s1,new String[]{"⏸","■","🚫"},"stopShape","⏸");
   colorRow(s1,"stopColor","#FFFFFF");
   slider(s1,"Stop Icon Size","stopSize",30,60,"");
   LinearLayout s2=section("Countdown");
   s2.addView(t("Background Effect Style",16,"#B9CBD8"));
   options(s2,new String[]{"🚫","▦","◐","◎"},"cdEffect","▦");
   s2.addView(t("Animation Color",16,"#B9CBD8"));
   colorRow(s2,"animColor","#039BE5");
   s2.addView(t("Decimals",16,"#B9CBD8"));
   options(s2,new String[]{"3","3.6","3.68"},"cdDecimals","3.68");
   slider(s2,"Countdown Font Size","cdFont",30,60,"");
  }else{
   LinearLayout s1=section("Feedback");
   switchRow(s1,"Vibrate on Start");
   switchRow(s1,"Vibrate on Stop");
  }
 }
 protected void onCreate(Bundle b){super.onCreate(b);
  btn=getIntent().getIntExtra("btn",1);
  tab=getIntent().getIntExtra("tab",0);
  sp=getSharedPreferences(btn==1?"float":"float"+btn,MODE_PRIVATE);
  ScrollView sc=new ScrollView(this);sc.setBackgroundColor(Color.parseColor("#06121C"));
  root=col();root.setPadding(dp(14),dp(12),dp(14),dp(26));sc.addView(root);
  LinearLayout head=row();
  TextView back=t("‹",32,"#FFFFFF");back.setOnClickListener(v->finish());head.addView(back);
  TextView title=t("  Float Settings",24,"#FFFFFF");
  title.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));head.addView(title);
  TextView reset=t("↻",24,"#B9CBD8");
  reset.setOnClickListener(v->{sp.edit().clear().apply();show();
   Toast.makeText(this,"Button "+btn+" reset",Toast.LENGTH_SHORT).show();});
  head.addView(reset);root.addView(head);
  LinearLayout sel=row();sel.setPadding(0,dp(18),0,dp(6));
  TextView lbl=t("Floating\nButton",20,"#8FA6B5");
  lbl.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));sel.addView(lbl);
  for(int i=1;i<=4;i++){final int idx=i;
   boolean on=btn==i;
   TextView n=t(""+i,19,on?"#00E676":"#63798C");n.setGravity(Gravity.CENTER);
   n.setBackground(bd("#06121C",24,on?"#00E676":"#33424F"));
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(48),dp(48));
   p.setMargins(dp(6),0,0,0);n.setLayoutParams(p);
   n.setOnClickListener(v->{
    Intent in=new Intent(this,FloatSettingsActivity.class);
    in.putExtra("btn",idx);in.putExtra("tab",tab);
    startActivity(in);finish();});
   sel.addView(n);
  }
  root.addView(sel);
  LinearLayout prev=row();prev.setGravity(Gravity.CENTER);prev.setPadding(0,dp(14),0,dp(14));
  preview=t("▶",28,"#FFFFFF");preview.setGravity(Gravity.CENTER);prev.addView(preview);
  TextView wand=t("🪄",44,"#FFFFFF");wand.setGravity(Gravity.CENTER);
  wand.setBackground(bd("#0A0F14",70,"#FFFFFF"));
  LinearLayout.LayoutParams wp=new LinearLayout.LayoutParams(dp(140),dp(140));
  wp.setMargins(dp(24),0,0,0);wand.setLayoutParams(wp);prev.addView(wand);
  root.addView(prev);
  LinearLayout tabs=row();
  String[] names={"Design","Display","Interaction"};
  for(int i=0;i<3;i++){final int idx=i;
   boolean on=tab==i;
   TextView v=t(names[i],15,on?"#FFFFFF":"#B9CBD8");v.setGravity(Gravity.CENTER);
   v.setSingleLine(true);
   v.setPadding(dp(10),dp(10),dp(10),dp(10));
   v.setBackground(bd(on?"#00D65F":"#141E28",10,on?"#00D65F":"#33424F"));
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);
   p.setMargins(0,0,dp(8),dp(12));v.setLayoutParams(p);
   v.setOnClickListener(x->{
    Intent in=new Intent(this,FloatSettingsActivity.class);
    in.putExtra("btn",btn);in.putExtra("tab",idx);
    startActivity(in);finish();});
   tabs.addView(v);
  }
  root.addView(tabs);
  content=col();root.addView(content);
  show();setContentView(sc);
 }
}
