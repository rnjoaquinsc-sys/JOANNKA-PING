package com.joannka.ping;

import android.app.*;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.util.*;

public class MainActivity extends Activity {
    TextView status, pingText, jitterText, serverText, ipText, regionText;
    LinearLayout root;
    Handler handler = new Handler(Looper.getMainLooper());
    boolean running = false;
    List<Integer> pings = new ArrayList<>();

    GradientDrawable round(String c, int r) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.parseColor(c));
        g.setCornerRadius(r);
        return g;
    }

    TextView text(String s, int size, String color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(Color.parseColor(color));
        if (bold) t.setTypeface(null, android.graphics.Typeface.BOLD);
        t.setPadding(20, 12, 20, 12);
        return t;
    }

    LinearLayout card() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(round("#14202B", 35));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT);
        p.setMargins(0, 0, 0, 25);
        l.setLayoutParams(p);
        l.setPadding(20, 20, 20, 20);
        return l;
    }

    protected void onCreate(Bundle b) {
        super.onCreate(b);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#0B141D"));
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(35, 45, 35, 35);
        scroll.addView(root);

        TextView title = text("JOANNKA PING", 30, "#18C94E", true);
        title.setGravity(Gravity.CENTER);
        root.addView(title);
        TextView sub = text("FREE FIRE LATAM", 15, "#8FA6B5", false);
        sub.setGravity(Gravity.CENTER);
        root.addView(sub);

        LinearLayout main = card();
        status = text("● LISTO PARA MEDIR", 16, "#FFC107", true);
        status.setGravity(Gravity.CENTER);
        main.addView(status);

        pingText = text("-- ms", 58, "#FFFFFF", true);
        pingText.setGravity(Gravity.CENTER);
        main.addView(pingText);

        jitterText = text("Jitter: --    Pérdida: --", 16, "#8FA6B5", false);
        jitterText.setGravity(Gravity.CENTER);
        main.addView(jitterText);
        root.addView(main);

        LinearLayout info = card();
        serverText = text("Servidor:  freefiremobile.com", 16, "#FFFFFF", false);
        ipText = text("IP:  --", 16, "#FFFFFF", false);
        regionText = text("Región:  Detectando...", 16, "#FFFFFF", false);
        info.addView(serverText);
        info.addView(ipText);
        info.addView(regionText);
        root.addView(info);

        Button start = new Button(this);
        start.setText("▶  INICIAR MEDICIÓN");
        start.setTextSize(19);
        start.setTextColor(Color.WHITE);
        start.setBackground(round("#18C94E", 45));
        start.setPadding(20, 35, 20, 35);
        root.addView(start);

        TextView space = text("", 10, "#FFFFFF", false);
        root.addView(space);

        LinearLayout fw = card();
        fw.addView(text("◎  Floating Style Setting        ›", 19, "#FFFFFF", false));
        fw.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(new Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
                Toast.makeText(this,
                    "Activa Permitir mostrar encima y regresa",
                    Toast.LENGTH_LONG).show();
            } else {
                startService(new Intent(this, FloatingService.class));
                Toast.makeText(this,
                    "Botón flotante activado",
                    Toast.LENGTH_SHORT).show();
            }
        });
        root.addView(fw);

        LinearLayout scenes = card();
        scenes.addView(text("Escenas", 20, "#FFFFFF", true));
        scenes.addView(text("Login and Matchmaking", 16, "#C7D5DE", false));
        scenes.addView(text("Skill Cast Stability", 16, "#C7D5DE", false));
        scenes.addView(text("High-Latency Duel", 16, "#C7D5DE", false));
        scenes.addView(text("Movement and Positioning", 16, "#C7D5DE", false));
        root.addView(scenes);

        start.setOnClickListener(v -> {
            if (running) {
                running = false;
                start.setText("▶  INICIAR MEDICIÓN");
                status.setText("● DETENIDO");
                status.setTextColor(Color.parseColor("#FFC107"));
            } else {
                running = true;
                pings.clear();
                start.setText("■  DETENER");
                status.setText("● MIDIENDO...");
                status.setTextColor(Color.parseColor("#18C94E"));
                measure();
            }
        });

        setContentView(scroll);
    }

    void measure() {
        if (!running) return;
        new Thread(() -> {
            try {
                InetAddress addr = InetAddress.getByName("freefiremobile.com");
                String ip = addr.getHostAddress();
                long t0 = System.nanoTime();
                Socket s = new Socket();
                s.connect(new InetSocketAddress(addr, 443), 3000);
                long ms = (System.nanoTime() - t0) / 1000000;
                s.close();
                pings.add((int) ms);
                if (pings.size() > 20) pings.remove(0);

                int min = Collections.min(pings);
                int max = Collections.max(pings);
                int jitter = max - min;
                String quality = ms < 80 ? "EXCELENTE" :
                                 ms < 130 ? "BUENO" :
                                 ms < 200 ? "REGULAR" : "ALTO";

                handler.post(() -> {
                    pingText.setText(ms + " ms");
                    pingText.setTextColor(Color.parseColor(
                        ms < 130 ? "#18C94E" :
                        ms < 200 ? "#FFC107" : "#FF5252"));
                    status.setText("● " + quality);
                    jitterText.setText("Jitter: " + jitter + " ms    Min: " + min + "    Max: " + max);
                    ipText.setText("IP:  " + ip);
                    regionText.setText("Región:  LATAM / Garena");
                });
            } catch (Exception e) {
                handler.post(() -> {
                    pingText.setText("-- ms");
                    status.setText("● SIN CONEXIÓN");
                    status.setTextColor(Color.parseColor("#FF5252"));
                });
            }
            handler.postDelayed(this::measure, 1000);
        }).start();
    }
}
