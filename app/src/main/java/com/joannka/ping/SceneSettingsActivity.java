package com.joannka.ping;
import android.app.*;import android.content.*;import android.graphics.*;import android.graphics.drawable.*;import android.os.*;import android.text.*;import android.view.*;import android.widget.*;
import org.json.*;import java.util.*;
public class SceneSettingsActivity extends Activity{
 SharedPreferences sp;LinearLayout root;int tab=0,selected=0;
 int[] editVals=null;int valPos=0;List<EditText> numFields=new ArrayList<>();
 String[][] scenes={
  {"♡","Login and Matchmaking","Simulates a slow network during login, authentication, list loading, and queue entry to test lobby flows."},
  {"⚡","Skill Cast Stability","Adds light jitter and slight packet loss to test cast timing, interrupts, and hit feedback consistency."},
  {"➤","High-Latency Duel","Simulates a high-latency firefight to validate pre-aiming, target tracking, and leading shots."},
  {"◎","Movement and Positioning","Simulates moderate latency and obvious jitter to verify movement, mobility skills, and position judgment."},
  {"≋","Teamfight High Jitter","Simulates heavy jitter and sustained packet loss during teamfights to test combat control and state synchronization."},
  {"⌖","Looting and Angle Holding","Simulates light stutter and fluctuation during tactical rotation to test camera switching, scouting, and angle holding."},
  {"🏆","Final Circle Stress Test","Simulates extreme late-game latency, jitter, and burst loss to validate stability in chaotic final-circle fights."},
  {"⚔","MOBA Teamfight Combo","Designed to test combo timing, crowd-control chains, and skill feedback during MOBA teamfights."}};
 int[][] sceneVals={
  {128,256,180,180,40,40,2,2,0,0,0,0},
  {0,0,60,60,25,25,1,1,0,0,0,0},
  {0,0,220,220,30,30,0,0,0,0,0,0},
  {0,0,120,120,70,70,3,3,0,0,0,0},
  {0,0,140,140,60,60,4,4,0,0,0,0},
  {0,0,150,150,90,90,6,6,300,2000,300,2000},
  {32,64,260,260,110,110,10,10,500,3000,500,3000},
  {64,128,90,90,35,35,1,1,0,0,0,0}};
 String[] sceneProtos={"ALL","UDP","UDP","UDP","UDP","UDP","ALL","UDP"};
 int dp(int v){return(int)(v*getResources().getDisplayMetrics().density);}
 GradientDrawable bg(String c,int r){GradientDrawable g=new GradientDrawable();g.setColor(Color.parseColor(c));g.setCornerRadius(dp(r));return g;}
 GradientDrawable bd(String c,int r,String s){GradientDrawable g=bg(c,r);g.setStroke(dp(1),Color.parseColor(s));return g;}
 TextView t(String s,int z,String c){TextView v=new TextView(this);v.setText(s);v.setTextSize(z);v.setTextColor(Color.parseColor(c));return v;}
 LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
 LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 JSONArray customs(){
  try{return new JSONArray(sp.getString("customScenes","[]"));}
  catch(Exception e){return new JSONArray();}
 }
 String valsString(JSONArray a){
  StringBuilder sb=new StringBuilder();
  for(int i=0;i<12;i++){if(i>0)sb.append(",");
   sb.append(a!=null&&i<a.length()?a.optInt(i):0);}
  return sb.toString();
 }
 void reloadVpn(){
  Intent reload=new Intent(this,PingVpnService.class);
  reload.putExtra("reload",true);startService(reload);
 }
 LinearLayout sceneCard(String icon,String name,String desc,boolean sel,Runnable click,Runnable dotsClick){
  LinearLayout c=col();c.setBackground(bd("#121E29",16,sel?"#FF073A":"#263645"));
  c.setPadding(dp(14),dp(14),dp(14),dp(14));
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,0,0,dp(12));
  c.setLayoutParams(p);
  LinearLayout r=row();
  TextView ic=t(icon,18,"#FFFFFF");ic.setGravity(Gravity.CENTER);
  ic.setBackground(bg(sel?"#FF073A":"#2A3947",10));
  ic.setLayoutParams(new LinearLayout.LayoutParams(dp(48),dp(48)));r.addView(ic);
  TextView n=t(name+"  ♛",18,"#E8F1F8");n.setPadding(dp(12),0,0,0);
  n.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));r.addView(n);
  if(sel)r.addView(t("✓",18,"#FF073A"));
  TextView dots=t("⋮",24,"#B9CBD8");dots.setGravity(Gravity.CENTER);
  dots.setPadding(dp(10),dp(6),dp(4),dp(6));
  dots.setOnClickListener(v->dotsClick.run());r.addView(dots);c.addView(r);
  TextView d=t(desc,15,"#63798C");d.setPadding(dp(60),dp(4),0,0);c.addView(d);
  c.setOnClickListener(v->click.run());return c;
 }
 void showList(){
  root.removeAllViews();
  LinearLayout head=row();
  TextView back=t("‹",32,"#FFFFFF");back.setOnClickListener(v->finish());head.addView(back);
  LinearLayout titles=col();titles.setPadding(dp(10),0,0,0);
  titles.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
  titles.addView(t("Scene Settings",24,"#FFFFFF"));
  titles.addView(t("Floating Button 1",17,"#8FA6B5"));head.addView(titles);
  TextView plus=t("＋",22,"#FFFFFF");plus.setGravity(Gravity.CENTER);
  plus.setBackground(bd("#0A1622",24,"#63798C"));
  plus.setLayoutParams(new LinearLayout.LayoutParams(dp(44),dp(44)));
  plus.setOnClickListener(v->showAdd());head.addView(plus);root.addView(head);
  LinearLayout tabs=row();tabs.setPadding(0,dp(18),0,dp(14));
  String[] names={"All","System","Custom"};
  for(int i=0;i<3;i++){final int idx=i;
   TextView v=t(names[i],16,tab==i?"#FFFFFF":"#B9CBD8");v.setGravity(Gravity.CENTER);
   v.setPadding(dp(18),dp(8),dp(18),dp(8));
   v.setBackground(bd(tab==i?"#FF073A":"#141E28",9,tab==i?"#FF073A":"#33424F"));
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,-2);p.setMargins(0,0,dp(10),0);
   v.setLayoutParams(p);v.setOnClickListener(x->{tab=idx;showList();});tabs.addView(v);
  }
  root.addView(tabs);
  String active=sp.getString("activeVals","");
  if(tab!=2){
   for(int i=0;i<scenes.length;i++){final int idx=i;
    root.addView(sceneCard(scenes[i][0],scenes[i][1],scenes[i][2],
     active.isEmpty()&&selected==i,
     ()->{selected=idx;
      sp.edit().putInt("selectedScene",idx).putString("activeVals","").apply();
      reloadVpn();showList();},
     ()->showAdd(scenes[idx][1],scenes[idx][2],sceneVals[idx],sceneProtos[idx],-1)));
   }
  }
  if(tab!=1){
   JSONArray arr=customs();
   for(int i=0;i<arr.length();i++){final int idx=i;
    try{JSONObject o=arr.getJSONObject(i);
     String vs=valsString(o.optJSONArray("vals"));
     root.addView(sceneCard("★",o.optString("name"),o.optString("desc"),
      vs.equals(active),
      ()->{sp.edit().putString("activeVals",vs).apply();reloadVpn();
       Toast.makeText(this,o.optString("name")+" selected",Toast.LENGTH_SHORT).show();
       showList();},
      ()->{
       int[] v2=new int[12];
       JSONArray a=o.optJSONArray("vals");
       if(a!=null)for(int j=0;j<12&&j<a.length();j++)v2[j]=a.optInt(j);
       showAdd(o.optString("name"),o.optString("desc"),v2,
        o.optString("protocol","ALL"),idx);
      }));
    }catch(Exception e){}
   }
   if(tab==2&&arr.length()==0){
    TextView p2=t("＋",22,"#FFFFFF");p2.setGravity(Gravity.CENTER);
    p2.setBackground(bd("#141E28",26,"#33424F"));
    LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(dp(52),dp(52));
    pp.gravity=Gravity.CENTER_HORIZONTAL;pp.setMargins(0,dp(24),0,dp(14));
    p2.setLayoutParams(pp);p2.setOnClickListener(v->showAdd());root.addView(p2);
    TextView a=t("Add Custom Scene",21,"#E8F1F8");a.setGravity(Gravity.CENTER);root.addView(a);
    TextView b=t("You haven't created any custom scenes yet. Create your own test scene for a more accurate network simulation experience.",15,"#63798C");
    b.setGravity(Gravity.CENTER);b.setPadding(dp(24),dp(8),dp(24),0);root.addView(b);
   }
  }
 }
 EditText field(String hint){
  EditText e=new EditText(this);e.setHint(hint);
  e.setHintTextColor(Color.parseColor("#63798C"));
  e.setTextColor(Color.WHITE);e.setTextSize(17);
  e.setBackground(bd("#0A1622",10,"#263645"));
  e.setPadding(dp(14),dp(12),dp(14),dp(12));
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(6),0,dp(12));
  e.setLayoutParams(p);return e;
 }
 int nextVal(){return editVals!=null&&valPos<editVals.length?editVals[valPos++]:0;}
 void numField(LinearLayout parent,String label,String unit){
  parent.addView(t(label,16,"#B9CBD8"));
  LinearLayout r=row();r.setBackground(bd("#0A1622",10,"#263645"));
  r.setPadding(dp(14),dp(4),dp(14),dp(4));
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(6),0,dp(12));
  r.setLayoutParams(p);
  EditText e=new EditText(this);e.setText(""+nextVal());
  e.setTextColor(Color.WHITE);e.setTextSize(20);
  e.setBackground(null);e.setInputType(InputType.TYPE_CLASS_NUMBER);
  e.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));r.addView(e);
  r.addView(t(unit,15,"#63798C"));numFields.add(e);parent.addView(r);
 }
 LinearLayout section(String title){
  LinearLayout c=col();c.setBackground(bd("#121E29",16,"#263645"));
  c.setPadding(dp(14),dp(12),dp(14),dp(12));
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,0,0,dp(12));
  c.setLayoutParams(p);
  LinearLayout head=row();
  TextView h=t(title+"  ⓘ",18,"#E8F1F8");
  h.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));head.addView(h);
  TextView arrow=t("⌄",22,"#B9CBD8");head.addView(arrow);c.addView(head);
  LinearLayout fields=col();fields.setPadding(0,dp(10),0,0);c.addView(fields);
  head.setOnClickListener(v->{
   boolean show=fields.getVisibility()!=View.VISIBLE;
   fields.setVisibility(show?View.VISIBLE:View.GONE);
   arrow.setText(show?"⌄":"›");});
  root.addView(c);return fields;
 }
 void showAdd(){showAdd("","",null,"ALL",-1);}
 void showAdd(String preName,String preDesc,int[] vals,String proto,int editIdx){
  editVals=vals;valPos=0;numFields.clear();
  root.removeAllViews();
  LinearLayout head=row();
  TextView back=t("‹",32,"#FFFFFF");back.setOnClickListener(v->{tab=2;showList();});head.addView(back);
  TextView title=t(editIdx>=0||vals!=null?"  Scene Config":"  Add Scene",24,"#FFFFFF");
  title.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));head.addView(title);
  TextView floppy=t("💾",20,"#FFFFFF");head.addView(floppy);root.addView(head);
  TextView nameLabel=t("* Scene Name",17,"#E8F1F8");nameLabel.setPadding(0,dp(18),0,0);
  root.addView(nameLabel);
  EditText name=field("Enter scene name");name.setText(preName);root.addView(name);
  LinearLayout descHead=row();
  TextView dl=t("Description",17,"#E8F1F8");
  dl.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));descHead.addView(dl);
  TextView count=t("0/80",14,"#63798C");descHead.addView(count);root.addView(descHead);
  EditText desc=field("Please enter the description of the current scene");
  desc.setFilters(new InputFilter[]{new InputFilter.LengthFilter(80)});
  desc.addTextChangedListener(new TextWatcher(){
   public void afterTextChanged(Editable e){count.setText(e.length()+"/80");}
   public void beforeTextChanged(CharSequence s,int a,int b,int c){}
   public void onTextChanged(CharSequence s,int a,int b,int c){}});
  desc.setText(preDesc);root.addView(desc);
  LinearLayout bw=section("🌐 Bandwidth");
  numField(bw,"Uplink Bandwidth","kbps");numField(bw,"Downlink Bandwidth","kbps");
  LinearLayout lat=section("⇌ Latency");
  numField(lat,"Uplink Latency","ms");numField(lat,"Downlink Latency","ms");
  LinearLayout jit=section("≋ Jitter");
  numField(jit,"Uplink Jitter","ms");numField(jit,"Downlink Jitter","ms");
  LinearLayout loss=section("% Random Packet Loss");
  numField(loss,"Uplink Random Packet Loss (0-100)","%");
  numField(loss,"Downlink Random Packet Loss (0-100)","%");
  LinearLayout up=section("↑ Uplink Continuous Loss");
  up.addView(t("Please configure both fields to enable this feature",14,"#63798C"));
  numField(up,"Uplink Continuous Loss(Drop)","ms");
  numField(up,"Uplink Continuous Loss(Release)","ms");
  LinearLayout down=section("↓ Downlink Continuous Loss");
  down.addView(t("Please configure both fields to enable this feature",14,"#63798C"));
  numField(down,"Downlink Continuous Loss(Drop)","ms");
  numField(down,"Downlink Continuous Loss(Release)","ms");
  root.addView(t("Network Control Protocol  ⓘ",17,"#E8F1F8"));
  Spinner protocol=new Spinner(this);
  protocol.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,
   new String[]{"ALL","TCP","UDP","ICMP"}));
  protocol.setBackground(bd("#0A1622",10,"#263645"));
  LinearLayout.LayoutParams spp=new LinearLayout.LayoutParams(-1,dp(52));
  spp.setMargins(0,dp(8),0,dp(16));protocol.setLayoutParams(spp);
  root.addView(protocol);
  String[] protos={"ALL","TCP","UDP","ICMP"};
  for(int i=0;i<4;i++)if(protos[i].equals(proto))protocol.setSelection(i);
  Button save=new Button(this);save.setText("Save");save.setTextSize(18);
  save.setTextColor(Color.WHITE);save.setAllCaps(false);
  save.setBackground(bg("#FF073A",12));save.setPadding(0,dp(14),0,dp(14));
  save.setOnClickListener(v->{
   String n=name.getText().toString().trim();
   if(n.isEmpty()){Toast.makeText(this,"Enter scene name",Toast.LENGTH_SHORT).show();return;}
   try{JSONArray arr=customs();JSONObject o=new JSONObject();
    o.put("name",n);o.put("desc",desc.getText().toString());
    o.put("protocol",protocol.getSelectedItem().toString());
    JSONArray vs=new JSONArray();
    for(EditText e:numFields){
     String s=e.getText().toString().trim();
     vs.put(s.isEmpty()?0:Integer.parseInt(s));
    }
    o.put("vals",vs);
    if(editIdx>=0)arr.put(editIdx,o);else arr.put(o);
    sp.edit().putString("customScenes",arr.toString())
     .putString("activeVals",valsString(vs)).apply();
    reloadVpn();
   }catch(Exception e){}
   Toast.makeText(this,"Scene saved",Toast.LENGTH_SHORT).show();
   tab=2;showList();
  });
  floppy.setOnClickListener(v->save.performClick());
  root.addView(save);
 }
 protected void onCreate(Bundle b){super.onCreate(b);
  sp=getSharedPreferences("float",MODE_PRIVATE);
  selected=sp.getInt("selectedScene",0);
  ScrollView sc=new ScrollView(this);sc.setBackgroundColor(Color.parseColor("#06121C"));
  root=col();root.setPadding(dp(14),dp(12),dp(14),dp(26));sc.addView(root);
  if(getIntent().hasExtra("name"))
   showAdd(getIntent().getStringExtra("name"),
    getIntent().getStringExtra("desc"),
    getIntent().getIntArrayExtra("vals"),
    getIntent().getStringExtra("protocol"),-1);
  else showList();
  setContentView(sc);
 }
}
