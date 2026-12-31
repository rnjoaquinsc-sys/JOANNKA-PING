package com.joannka.ping;

import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.IBinder;
import android.view.*;
import android.widget.*;

public class FloatingService extends Service {
    WindowManager wm;
    LinearLayout panel;
    TextView ghost;
    boolean open = false;

    public IBinder onBind(Intent i) { return null; }

    public int onStartCommand(Intent intent, int flags, int startId) {
        if (ghost != null) return START_STICKY;
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);

        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(25,25,25,25);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#14202B")); bg.setCornerRadius(35);
        panel.setBackground(bg);

        ghost = new TextView(this);
        ghost.setText("👻"); ghost.setTextSize(30); ghost.setGravity(Gravity.CENTER);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(Color.parseColor("#18C94E"));
        ghost.setBackground(circle);
        ghost.setLayoutParams(new LinearLayout.LayoutParams(140,140));
        panel.addView(ghost);

        TextView scenes = new TextView(this);
        scenes.setText("Login and Matchmaking\nSkill Cast Stability\nHigh-Latency Duel\nMovement and Positioning");
        scenes.setTextColor(Color.WHITE); scenes.setTextSize(16);
        scenes.setPadding(10,25,10,10); scenes.setVisibility(View.GONE);
        panel.addView(scenes);

        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.START; p.x = 30; p.y = 300;

        ghost.setOnTouchListener(new View.OnTouchListener() {
            int startX,startY; float touchX,touchY; boolean moved;
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction()==MotionEvent.ACTION_DOWN) {
                    startX=p.x; startY=p.y; touchX=e.getRawX(); touchY=e.getRawY(); moved=false; return true;
                }
                if (e.getAction()==MotionEvent.ACTION_MOVE) {
                    int dx=(int)(e.getRawX()-touchX), dy=(int)(e.getRawY()-touchY);
                    if (Math.abs(dx)>10||Math.abs(dy)>10) moved=true;
                    p.x=startX+dx; p.y=startY+dy; wm.updateViewLayout(panel,p); return true;
                }
                if (e.getAction()==MotionEvent.ACTION_UP && !moved) {
                    open=!open; scenes.setVisibility(open?View.VISIBLE:View.GONE);
                }
                return true;
            }
        });

        wm.addView(panel,p);
        return START_STICKY;
    }

    public void onDestroy() {
        if (panel!=null) wm.removeView(panel);
        super.onDestroy();
    }
}
