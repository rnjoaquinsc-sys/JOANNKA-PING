package com.joannka.ping;
import android.app.*;import android.content.*;import android.graphics.*;
import android.graphics.drawable.*;import android.os.*;import android.view.*;import android.widget.*;
import org.json.*;
public class SceneSettingsActivity extends Activity{
 SharedPreferences sp;
 int[] vals={0,0,60,60,25,25,1,1,0,0,0,0};
 String[] labels={"Upload Bandwidth kbps","Download Bandwidth kbps",
  "Upload Latency ms","Download Latency ms",
  "Upload Jitter ms","Download Jitter ms",
  "Upload Packet Loss %","Download Packet Loss %",
  "Upload Lag Spike ms","Upload Spike Every ms",
  "Download Lag Spike ms","Download Spike Every ms"};
 int[] maxs={1024,1024,500,500,200,200,50,50,1000,10000,1000,10000};
 int dp(int v){return(int)(v*getResources().getDisplayMetrics().density);}
 GradientDrawable bg(String c,int r){GradientDrawable g=new GradientDrawable();g.setColor(Color.parseColor(c));g.setCornerRadius(dp(r));return g;}
 GradientDrawable bd(String c,int r,String s){GradientDrawable g=bg(c,r);g.setStroke(dp(1),Color.parseColor(s));return g;}
 TextView t(String s,int z,String c){TextView v=new TextView(this);v.setText(s);v.setTextSize(z);v.setTextColor(Color.parseColor(c));v.setPadding(dp(6),dp(6),dp(6),dp(6));return v;}
 LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
 LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 EditText field(String hint){
  EditText e=new EditText(this);e.setHint(hint);
  e.setHintTextColor(Color.parseColor("#63798C"));
  e.setTextColor(Color.WHITE);e.setTextSize(17);
  e.setBackground(bd("#121E29",12,"#263645"));
  e.setPadding(dp(14),dp(12),dp(14),dp(12));
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
  p.setMargins(0,0,0,dp(10));e.setLayoutParams(p);
  return e;
 }
 String valsString(){
  StringBuilder sb=new StringBuilder();
  for(int i=0;i<12;i++){if(i>0)sb.append(",");sb.append(vals[i]);}
  return sb.toString();
 }
 protected void onCreate(Bundle b){
  super.onCreate(b);
  sp=getSharedPreferences("float",MODE_PRIVATE);
  LinearLayout root=col();root.setBackgroundColor(Color.parseColor("#0A1622"));
  root.setPadding(dp(16),dp(16),dp(16),dp(16));
  TextView title=t("🔥 Create Custom Scene",20,"#FF073A");
  title.setTypeface(null,Typeface.BOLD);root.addView(title);
  ScrollView scroll=new ScrollView(this);
  scroll.setLayoutParams(new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout body=col();scroll.addView(body);root.addView(scroll);
  EditText name=field("Scene name");body.addView(name);
  EditText desc=field("Description");body.addView(desc);
  for(int i=0;i<12;i++){final int idx=i;
   LinearLayout r=row();
   TextView lab=t(labels[i],16,"#FFFFFF");
   lab.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));r.addView(lab);
   TextView num=t(vals[i]+"",16,"#8FA6B5");r.addView(num);
   body.addView(r);
   SeekBar s=new SeekBar(this);s.setMax(maxs[i]);s.setProgress(vals[i]);
   s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
    public void onProgressChanged(SeekBar sb,int p,boolean u){
     vals[idx]=p;num.setText(p+"");}
    public void onStartTrackingTouch(SeekBar sb){}
    public void onStopTrackingTouch(SeekBar sb){}});
   body.addView(s);
  }
  body.addView(t("Bandwidth en 0 = sin límite. Spike Every en 0 = sin picos.",14,"#63798C"));
  Button save=new Button(this);save.setText("Save Scene");
  save.setTextColor(Color.WHITE);save.setTextSize(18);
  save.setBackground(bg("#FF073A",14));
  save.setOnClickListener(v->{
   String nm=name.getText().toString().trim();
   if(nm.isEmpty())nm="Custom Scene";
   String ds=desc.getText().toString().trim();
   try{
    JSONArray arr=new JSONArray(sp.getString("customScenes","[]"));
    JSONObject o=new JSONObject();
    o.put("name",nm);o.put("desc",ds);o.put("vals",valsString());
    arr.put(o);
    sp.edit().putString("customScenes",arr.toString())
     .putString("activeVals",valsString()).apply();
    Intent reload=new Intent(this,PingVpnService.class);
    reload.putExtra("reload",true);startService(reload);
    Toast.makeText(this,"Escena guardada: "+nm,Toast.LENGTH_SHORT).show();
    finish();
   }catch(Exception e){
    Toast.makeText(this,"Error al guardar",Toast.LENGTH_SHORT).show();
   }
  });
  root.addView(save);
  setContentView(root);
 }
}
