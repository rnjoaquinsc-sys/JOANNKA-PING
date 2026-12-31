package com.joannka.ping;
import android.app.*;import android.content.*;import android.graphics.*;import android.graphics.drawable.*;import android.os.*;import android.view.*;import android.widget.*;
public class FloatSettingsActivity extends Activity{
 SharedPreferences sp;TextView preview;LinearLayout body;
 String[] palette={"#FFFFFF","#0A0F14","#263645","#039BE5","#FF5252","#FFCC80","#00E676","#E040FB","#B0BEC5","#7C4DFF"};
 int dp(int v){return(int)(v*getResources().getDisplayMetrics().density);}
 GradientDrawable bg(String c,int r){GradientDrawable g=new GradientDrawable();g.setColor(Color.parseColor(c));g.setCornerRadius(dp(r));return g;}
 GradientDrawable bd(String c,int r,String s,int w){GradientDrawable g=bg(c,r);g.setStroke(dp(w),Color.parseColor(s));return g;}
 TextView t(String s,int z,String c){TextView v=new TextView(this);v.setText(s);v.setTextSize(z);v.setTextColor(Color.parseColor(c));return v;}
 LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
 LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 LinearLayout card(String title){
  LinearLayout c=col();c.setBackground(bd("#141E28",16,"#263645",1));
  c.setPadding(dp(14),dp(12),dp(14),dp(12));
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,0,0,dp(12));
  c.setLayoutParams(p);
  TextView h=t(title+"   ⌄",19,"#E8F1F8");h.setPadding(0,0,0,dp(10));c.addView(h);
  body.addView(c);return c;
 }
 int withAlpha(String hex,int pct){
  int c=Color.parseColor(hex);
  return Color.argb(pct*255/100,Color.red(c),Color.green(c),Color.blue(c));
 }
 void refresh(){
  int shape=sp.getInt("shape",2);
  int radius=shape==0?0:shape==1?18:shape==2?60:8;
  GradientDrawable g=new GradientDrawable();
  g.setColor(withAlpha(sp.getString("bgColor","#0A0F14"),sp.getInt("bgOpacity",80)));
  g.setCornerRadius(dp(radius));
  g.setStroke(dp(Math.max(1,sp.getInt("borderWidth",10)/5)),
   withAlpha(sp.getString("borderColor","#FFFFFF"),sp.getInt("borderOpacity",80)));
  preview.setBackground(g);
  preview.setTextColor(Color.parseColor(sp.getString("iconColor","#FFFFFF")));
  int size=dp(60+sp.getInt("appSize",100)*60/100);
  preview.setLayoutParams(new LinearLayout.LayoutParams(size,size));
 }
 void colors(LinearLayout parent,String key,String def){
  LinearLayout r=null;TextView[] dots=new TextView[palette.length];
  for(int i=0;i<palette.length;i++){
   if(i%5==0){r=row();parent.addView(r);}
   final int idx=i;
   TextView d=t("",14,"#FFFFFF");dots[i]=d;
   GradientDrawable g=new GradientDrawable();g.setShape(GradientDrawable.OVAL);
   g.setColor(Color.parseColor(palette[i]));
   boolean sel=palette[i].equals(sp.getString(key,def));
   g.setStroke(dp(sel?3:1),Color.parseColor(sel?"#00E676":"#33424F"));
   d.setBackground(g);
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(46),dp(46));
   p.setMargins(0,0,dp(10),dp(10));d.setLayoutParams(p);
   d.setOnClickListener(v->{
    sp.edit().putString(key,palette[idx]).apply();refresh();
    for(int j=0;j<dots.length;j++){
     GradientDrawable gg=new GradientDrawable();gg.setShape(GradientDrawable.OVAL);
     gg.setColor(Color.parseColor(palette[j]));
     gg.setStroke(dp(j==idx?3:1),Color.parseColor(j==idx?"#00E676":"#33424F"));
     dots[j].setBackground(gg);
    }
   });
   r.addView(d);
  }
 }
 void slider(LinearLayout parent,String label,String key,int def){
  LinearLayout r=row();
  TextView l=t(label,16,"#B9CBD8");l.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));r.addView(l);
  TextView val=t(sp.getInt(key,def)+"%",16,"#E8F1F8");r.addView(val);parent.addView(r);
  SeekBar s=new SeekBar(this);s.setMax(100);s.setProgress(sp.getInt(key,def));
  s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar sb,int p,boolean u){
    val.setText(p+"%");sp.edit().putInt(key,p).apply();refresh();}
   public void onStartTrackingTouch(SeekBar sb){}
   public void onStopTrackingTouch(SeekBar sb){}});
  parent.addView(s);
 }
 void chips(LinearLayout parent,String[] names,String key,String def){
  LinearLayout r=null;TextView[] cs=new TextView[names.length];
  for(int i=0;i<names.length;i++){
   if(i%3==0){r=row();parent.addView(r);}
   final int idx=i;
   boolean sel=names[i].equals(sp.getString(key,def));
   TextView c=t(names[i],15,sel?"#FFFFFF":"#B9CBD8");cs[i]=c;
   c.setGravity(Gravity.CENTER);c.setPadding(dp(10),dp(8),dp(10),dp(8));
   c.setBackground(bd(sel?"#00D65F":"#1B2733",8,sel?"#00D65F":"#33424F",1));
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,-2);
   p.setMargins(0,0,dp(8),dp(8));c.setLayoutParams(p);
   c.setOnClickListener(v->{
    sp.edit().putString(key,names[idx]).apply();
    for(int j=0;j<cs.length;j++){
     boolean on=j==idx;
     cs[j].setTextColor(Color.parseColor(on?"#FFFFFF":"#B9CBD8"));
     cs[j].setBackground(bd(on?"#00D65F":"#1B2733",8,on?"#00D65F":"#33424F",1));
    }
   });
   r.addView(c);
  }
 }
 void designTab(){
  body.removeAllViews();
  LinearLayout shape=card("Background Shape");
  String[] shapes={"■","▢","●","⬟"};LinearLayout sr=row();
  for(int i=0;i<4;i++){final int idx=i;
   boolean sel=sp.getInt("shape",2)==i;
   TextView v=t(shapes[i],26,sel?"#00E676":"#14532D");v.setGravity(Gravity.CENTER);
   v.setBackground(bd("#1B2733",10,sel?"#00E676":"#263645",1));
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(64),dp(64));
   p.setMargins(0,0,dp(10),0);v.setLayoutParams(p);
   v.setOnClickListener(x->{sp.edit().putInt("shape",idx).apply();refresh();designTab();});
   sr.addView(v);
  }
  shape.addView(sr);
  LinearLayout size=card("Background Size");
  slider(size,"Appearance Size","appSize",100);
  LinearLayout bgc=card("Background Color");
  colors(bgc,"bgColor","#0A0F14");
  slider(bgc,"Background Opacity","bgOpacity",80);
  LinearLayout border=card("Background Border");
  border.addView(t("Border Color",16,"#B9CBD8"));
  colors(border,"borderColor","#FFFFFF");
  slider(border,"Border Width","borderWidth",10);
  slider(border,"Border Opacity","borderOpacity",80);
 }
 void displayTab(){
  body.removeAllViews();
  LinearLayout play=card("Play Icon Color");
  colors(play,"iconColor","#FFFFFF");
  LinearLayout stopShape=card("Stop Icon Shape");
  chips(stopShape,new String[]{"⏸","■","🚫"},"stopShape","⏸");
  LinearLayout stopSize=card("Stop Icon Size");
  slider(stopSize,"Icon Size","stopSize",30);
  LinearLayout stopColor=card("Stop Icon Color");
  colors(stopColor,"stopColor","#FFFFFF");
  LinearLayout cd=card("Countdown Style");
  cd.addView(t("Background Effect Style",16,"#B9CBD8"));
  chips(cd,new String[]{"🚫","▦","◐","◎"},"cdEffect","▦");
  slider(cd,"Countdown Font Size","cdFont",30);
  cd.addView(t("Countdown Decimal Places",16,"#B9CBD8"));
  chips(cd,new String[]{"3","3.6","3.68"},"cdDecimals","3.68");
  LinearLayout anim=card("Animation Background Color");
  colors(anim,"animColor","#039BE5");
 }
 void interactionTab(){
  body.removeAllViews();
  String[] sounds={"None","Confirm 1","Confirm 2","Confirm 3","Gunshot 1","Gunshot 2",
   "Gunshot 3","Knock 1","Knock 2","Knock 3","Drop 1","Drop 2","Drop 3",
   "Glass 1","Glass 2","Glass 3"};
  LinearLayout start=card("Start Sound");
  start.addView(t("Choose a sound for starting the floating button",14,"#63798C"));
  chips(start,sounds,"startSound","Confirm 2");
  LinearLayout stop=card("Stop Sound");
  stop.addView(t("Choose a sound for stopping the floating button",14,"#63798C"));
  chips(stop,sounds,"stopSound","Confirm 2");
  LinearLayout vib=card("Vibration");
  vib.addView(t("Adjust haptic feedback when the floating button starts or stops.",14,"#63798C"));
  String[] opts={"Vibrate on Start","Vibrate on Stop"};
  for(String o:opts){
   LinearLayout r=row();r.setPadding(0,dp(8),0,dp(8));
   TextView tx=t(o,16,"#E8F1F8");tx.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));r.addView(tx);
   Switch sw=new Switch(this);sw.setChecked(sp.getBoolean(o,true));
   sw.setOnCheckedChangeListener((v,on)->sp.edit().putBoolean(o,on).apply());
   r.addView(sw);vib.addView(r);
  }
 }
 protected void onCreate(Bundle b){super.onCreate(b);
  sp=getSharedPreferences("float",MODE_PRIVATE);
  ScrollView sc=new ScrollView(this);sc.setBackgroundColor(Color.parseColor("#06121C"));
  LinearLayout root=col();root.setPadding(dp(14),dp(12),dp(14),dp(26));sc.addView(root);
  LinearLayout head=row();
  TextView back=t("‹",30,"#FFFFFF");back.setOnClickListener(v->finish());head.addView(back);
  TextView title=t("  Float Settings",24,"#FFFFFF");
  title.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));head.addView(title);
  TextView reset=t("↻",24,"#B9CBD8");
  reset.setOnClickListener(v->{sp.edit().clear().apply();recreate();});
  head.addView(reset);root.addView(head);
  LinearLayout fb=row();fb.setPadding(0,dp(18),0,dp(8));
  TextView fbt=t("Floating Button",20,"#8FA6B5");
  fbt.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));fb.addView(fbt);
  for(int i=1;i<=4;i++){
   TextView n=t(" "+i+" ",16,i==1?"#00E676":"#63798C");n.setGravity(Gravity.CENTER);
   n.setBackground(bd("#0A1622",20,i==1?"#00E676":"#33424F",1));
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(36),dp(36));
   p.setMargins(dp(6),0,0,0);n.setLayoutParams(p);fb.addView(n);
  }
  root.addView(fb);
  LinearLayout prevWrap=col();prevWrap.setGravity(Gravity.CENTER_HORIZONTAL);
  prevWrap.setPadding(0,dp(18),0,dp(18));
  preview=t("🪄",44,"#FFFFFF");preview.setGravity(Gravity.CENTER);
  prevWrap.addView(preview);root.addView(prevWrap);
  refresh();
  LinearLayout tabs=row();
  String[] names={"Design","Display","Interaction"};TextView[] tv=new TextView[3];
  for(int i=0;i<3;i++){final int idx=i;
   TextView v=t(names[i],17,i==0?"#FFFFFF":"#B9CBD8");tv[i]=v;v.setGravity(Gravity.CENTER);
   v.setPadding(0,dp(9),0,dp(9));
   v.setBackground(bd(i==0?"#00D65F":"#141E28",9,i==0?"#00D65F":"#33424F",1));
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);
   p.setMargins(0,0,dp(8),dp(14));v.setLayoutParams(p);
   v.setOnClickListener(x->{
    for(int j=0;j<3;j++){
     tv[j].setTextColor(Color.parseColor(j==idx?"#FFFFFF":"#B9CBD8"));
     tv[j].setBackground(bd(j==idx?"#00D65F":"#141E28",9,j==idx?"#00D65F":"#33424F",1));
    }
    if(idx==0)designTab();else if(idx==1)displayTab();else interactionTab();
   });
   tabs.addView(v);
  }
  root.addView(tabs);
  body=col();root.addView(body);
  designTab();setContentView(sc);
 }
}
