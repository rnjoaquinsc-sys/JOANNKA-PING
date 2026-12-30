package com.joannka.ping;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.net.InetSocketAddress;
import java.net.Socket;

public class MainActivity extends Activity {

    private TextView pingText;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean running = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#0A0000"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 64, 48, 64);
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("JOANNKA PING");
        title.setTextColor(Color.parseColor("#FF1A1A"));
        title.setTextSize(34);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        title.setShadowLayer(24, 0, 0, Color.RED);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Monitor de ping en vivo");
        sub.setTextColor(Color.parseColor("#FF8080"));
        sub.setTextSize(15);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, 12, 0, 48);
        root.addView(sub);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(32, 56, 32, 56);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#1A0505"));
        bg.setCornerRadius(48);
        bg.setStroke(4, Color.parseColor("#FF1A1A"));
        card.setBackground(bg);
        root.addView(card);

        TextView label = new TextView(this);
        label.setText("PING ACTUAL");
        label.setTextColor(Color.WHITE);
        label.setTextSize(14);
        label.setGravity(Gravity.CENTER);
        card.addView(label);

        pingText = new TextView(this);
        pingText.setText("-- ms");
        pingText.setTextColor(Color.parseColor("#FF1A1A"));
        pingText.setTextSize(56);
        pingText.setTypeface(Typeface.DEFAULT_BOLD);
        pingText.setGravity(Gravity.CENTER);
        pingText.setShadowLayer(28, 0, 0, Color.RED);
        card.addView(pingText);

        String[] scenes = {"Escena 1", "Escena 2", "Escena 3", "Escena 4"};
        for (String scene : scenes) {
            Button b = new Button(this);
            b.setText(scene);
            b.setTextColor(Color.WHITE);
            b.setTextSize(17);
            GradientDrawable btnBg = new GradientDrawable();
            btnBg.setColor(Color.parseColor("#2A0606"));
            btnBg.setCornerRadius(36);
            btnBg.setStroke(3, Color.parseColor("#FF1A1A"));
            b.setBackground(btnBg);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 150);
            lp.setMargins(0, 36, 0, 0);
            b.setLayoutParams(lp);
            root.addView(b);
        }

        setContentView(scroll);
        startPingLoop();
    }

    private void startPingLoop() {
        new Thread(() -> {
            while (running) {
                long ms = measurePing();
                handler.post(() -> pingText.setText(ms < 0 ? "Sin red" : ms + " ms"));
                try { Thread.sleep(1000); } catch (InterruptedException e) { break; }
            }
        }).start();
    }

    private long measurePing() {
        long start = System.currentTimeMillis();
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("8.8.8.8", 53), 2000);
            return System.currentTimeMillis() - start;
        } catch (Exception e) {
            return -1;
        }
    }

    @Override
    protected void onDestroy() {
        running = false;
        super.onDestroy();
    }
}
