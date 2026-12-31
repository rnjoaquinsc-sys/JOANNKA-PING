package com.joannka.ping;

import android.app.*;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.Gravity;
import android.widget.*;

public class MainActivity extends Activity {
    TextView selected,status,ping;
    Button startBtn;
    Handler handler=new Handler();
    boolean running=false;

    GradientDrawable bg(String c,int r){GradientDrawable d=new GradientDrawable();d.setColor(Color.parseColor(c));d.setCornerRadius(r);return d;}
    GradientDrawable border(String c){GradientDrawable d=bg("#0E2A22",35);d.setStroke(3,Color.parseColor(c));return d;}
    TextView text(String s,int size,String c,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(Color.parseColor(c));if(bold)t.setTypeface(null,1);return t;}
    LinearLayout card(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);l.setPadding(40,35,40,35);l.setBackground(bg("#14202B",35));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,14,0,14);l.setLayoutParams(p);return l;}
    ScrollView page(LinearLayout root){ScrollView s=new ScrollView(this);s.setBackgroundColor(Color.parseColor("#07131D"));root.setOrientation(LinearLayout.VERTICAL);root.setPadding(45,55,45,60);s.addView(root);return s;}
    Button greenBtn(String s){Button b=new Button(this);b.setText(s);b.setTextColor(Color.WHITE);b.setTextSize(18);b.setBackground(bg("#18C94E",30));b.setPadding(20,32,20,32);return b;}

    Runnable task=new Runnable(){public void run(){if(!running)return;
        new Thread(()->{long st=System.currentTimeMillis();String r;
            try{java.net.Socket sock=new java.net.Socket();sock.connect(new java.net.InetSocketAddress("8.8.8.8",53),2000);sock.close();r=(System.currentTimeMillis()-st)+" ms";}
            catch(Exception e){r="Sin conexión";}
            String fr=r;runOnUiThread(()->{if(ping!=null)ping.setText("Ping: "+fr);});
        }).start();handler.postDelayed(this,1000);}};

    protected void onCreate(Bundle b){super.onCreate(b);showHome();}

    void showHome(){
        LinearLayout root=new LinearLayout(this);
        root.addView(text("☰   ◉ JOANNKA PING        ♛",22,"#2EE66B",true));
        root.addView(text("Select Games",30,"#FFFFFF",true));
        LinearLayout sel=card();selected=text("Toca pa' elegir una app",18,"#B8C4CE",false);selected.setGravity(Gravity.CENTER);sel.addView(selected);
        sel.setOnClickListener(v->{String[] a={"Free Fire","TikTok","Facebook","WhatsApp"};
            new AlertDialog.Builder(this).setTitle("Select Games").setItems(a,(d,w)->selected.setText(a[w]+"\n1 app selected")).show();});
        root.addView(sel);

        LinearLayout row=new LinearLayout(this);row.addView(text("Game Control",30,"#FFFFFF",true));
        status=text("  ● Stopped",16,"#FF4444",false);row.addView(status);root.addView(row);

        LinearLayout control=card();startBtn=greenBtn("Start Ping Monitor");
        ping=text("Ping: -- ms",17,"#B8C4CE",false);ping.setPadding(0,28,0,0);
        startBtn.setOnClickListener(v->{running=!running;
            startBtn.setText(running?"Stop Ping Monitor":"Start Ping Monitor");
            startBtn.setBackground(bg(running?"#E63B3B":"#18C94E",30));
            status.setText(running?"  ● Running":"  ● Stopped");
            status.setTextColor(Color.parseColor(running?"#2EE66B":"#FF4444"));
            if(running)handler.post(task);});
        control.addView(startBtn);control.addView(ping);root.addView(control);

        root.addView(text("Game Scenes",30,"#FFFFFF",true));
        addSceneCard(root,"♡  Login and Matchmaking ♛","Simulates a slow network during login...",true);
        addSceneCard(root,"ϟ  Skill Cast Stability ♛","Adds light jitter and ...",false);
        addSceneCard(root,"➤  High-Latency Duel ♛","Simulates a high-latency...",false);

        LinearLayout more=card();TextView mt=text("More Scenes",20,"#FFFFFF",false);mt.setGravity(Gravity.CENTER);more.addView(mt);
        more.setOnClickListener(v->showScenes());root.addView(more);

        root.addView(text("Floating Window",28,"#FFFFFF",true));
        LinearLayout fw=card();fw.addView(text("◎  Floating Style Setting        ›",19,"#FFFFFF",false));root.addView(fw);

        root.addView(text("Advanced Settings",28,"#FFFFFF",true));
        LinearLayout a1=card();a1.addView(text("🔊  Quick Trigger Method        ›",18,"#FFFFFF",false));root.addView(a1);
        LinearLayout a2=card();a2.addView(text("⚙  Custom Scene        ›",18,"#FFFFFF",false));
        a2.setOnClickListener(v->showAddScene());root.addView(a2);

        setContentView(page(root));
    }

    void addSceneCard(LinearLayout root,String title,String desc,boolean selectedCard){
        LinearLayout c=card();if(selectedCard)c.setBackground(border("#2EE66B"));
        c.addView(text(title,20,"#FFFFFF",true));
        c.addView(text(desc,15,"#8FA1AF",false));
        c.setOnClickListener(v->showScenes());root.addView(c);
    }

    void showScenes(){
        LinearLayout root=new LinearLayout(this);
        TextView back=text("‹  Scene Settings",28,"#FFFFFF",true);
        back.setOnClickListener(v->showHome());root.addView(back);
        root.addView(text("Floating Button 1",18,"#8FA1AF",false));

        LinearLayout tabs=new LinearLayout(this);tabs.setPadding(0,25,0,10);
        String[] names={"All","System","Custom"};
        for(int i=0;i<names.length;i++){
            Button t=new Button(this);t.setText(names[i]);t.setTextColor(Color.WHITE);
            t.setBackground(bg(i==0?"#18C94E":"#1B2A36",25));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,-2);p.setMargins(0,0,18,0);t.setLayoutParams(p);
            String n=names[i];
            t.setOnClickListener(v->{if(n.equals("Custom"))showCustom();else showScenes();});
            tabs.addView(t);
        }
        root.addView(tabs);

        String[][] scenes={
            {"♡  Login and Matchmaking ♛","Simulates a slow network during login, authentication, list loading, and queue entry to test lobby flows."},
            {"ϟ  Skill Cast Stability ♛","Adds light jitter and slight packet loss to test cast timing, interrupts, and hit feedback consistency."},
            {"➤  High-Latency Duel ♛","Simulates a high-latency firefight to validate pre-aiming, target tracking, and leading shots."},
            {"🏃  Movement and Positioning ♛","Simulates moderate latency and obvious jitter to verify movement, mobility skills, and position judgment."},
            {"≋  Teamfight High Jitter ♛","Simulates heavy jitter and sustained packet loss during teamfights to test combat control and state synchronization."},
            {"◎  Looting and Angle Holding ♛","Simulates light stutter and fluctuation during tactical rotation to test camera switching, scouting, and angle holding."},
            {"🏆  Final Circle Stress Test ♛","Simulates extreme late-game latency, jitter, and burst loss to validate stability in chaotic final-circle fights."},
            {"➤  MOBA Teamfight Combo ♛","Designed to test combo timing, crowd-control chains, and skill feedback during MOBA teamfights."}
        };
        for(int i=0;i<scenes.length;i++)addSceneCard(root,scenes[i][0],scenes[i][1],i==0);
        setContentView(page(root));
    }

    void showCustom(){
        LinearLayout root=new LinearLayout(this);
        TextView back=text("‹  Scene Settings",28,"#FFFFFF",true);
        back.setOnClickListener(v->showHome());root.addView(back);
        root.addView(text("Floating Button 1",18,"#8FA1AF",false));
        LinearLayout c=card();
        TextView t=text("＋\nAdd Custom Scene\nYou haven't created any custom scenes yet.",17,"#B8C4CE",false);
        t.setGravity(Gravity.CENTER);c.addView(t);
        c.setOnClickListener(v->showAddScene());root.addView(c);
        setContentView(page(root));
    }

    void field(LinearLayout root,String label,String hint){
        root.addView(text(label,17,"#FFFFFF",false));
        EditText e=new EditText(this);e.setHint(hint);e.setTextColor(Color.WHITE);
        e.setHintTextColor(Color.parseColor("#667788"));e.setBackground(bg("#0B1824",20));
        e.setPadding(30,25,30,25);root.addView(e);
    }

    void showAddScene(){
        LinearLayout root=new LinearLayout(this);
        TextView back=text("‹  Add Scene                         💾",26,"#FFFFFF",true);
        back.setOnClickListener(v->showScenes());root.addView(back);

        field(root,"* Scene Name","Enter scene name");
        field(root,"Description","Please enter the description of the current scene  0/80");

        String[][] groups={
            {"🌐 Bandwidth","Uplink Bandwidth (kbps)","Downlink Bandwidth (kbps)"},
            {"⇄ Latency","Uplink Latency (ms)","Downlink Latency (ms)"},
            {"≋ Jitter","Uplink Jitter (ms)","Downlink Jitter (ms)"},
            {"% Random Packet Loss","Uplink Random Packet Loss (0-100) %","Downlink Random Packet Loss (0-100) %"},
            {"↑ Uplink Continuous Loss","Uplink Continuous Loss (Drop) ms","Uplink Continuous Loss (Release) ms"},
            {"↓ Downlink Continuous Loss","Downlink Continuous Loss (Drop) ms","Downlink Continuous Loss (Release) ms"}
        };
        for(String[] g:groups){
            LinearLayout c=card();c.addView(text(g[0]+"  ⓘ                         ⌄",19,"#FFFFFF",true));
            root.addView(c);field(root,g[1],"0");field(root,g[2],"0");
        }
        field(root,"Network Control Protocol","ALL  ⌄");
        Button save=greenBtn("Save");
        save.setOnClickListener(v->{Toast.makeText(this,"Scene saved",Toast.LENGTH_SHORT).show();showScenes();});
        root.addView(save);
        setContentView(page(root));
    }
}
