package com.moraes.mods;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class FloatingMenuService extends Service {
    static final int GREEN = 0xFF00FF78;
    WindowManager wm;
    LinearLayout root;
    LinearLayout panel;
    WindowManager.LayoutParams lp;

    int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    GradientDrawable box(int fill, int stroke, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setStroke(dp(2), stroke);
        g.setCornerRadius(radius);
        return g;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (root != null) return START_STICKY;
        NotificationChannel ch = new NotificationChannel("menu", "Menu flutuante",
                NotificationManager.IMPORTANCE_LOW);
        getSystemService(NotificationManager.class).createNotificationChannel(ch);
        Notification n = new Notification.Builder(this, "menu")
                .setContentTitle("Moraes Mods: menu aberto")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .build();
        startForeground(2, n);
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        build();
        return START_STICKY;
    }

    TextView label(String t, int size) {
        TextView x = new TextView(this);
        x.setText(t);
        x.setTextColor(GREEN);
        x.setTextSize(size);
        x.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        return x;
    }

    Button button(String t) {
        Button b = new Button(this);
        b.setText(t);
        b.setAllCaps(false);
        b.setTextColor(GREEN);
        b.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        b.setBackground(box(0xFF0A140C, GREEN, dp(8)));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(6);
        b.setLayoutParams(p);
        return b;
    }

    void build() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        ImageView bubble = new ImageView(this);
        bubble.setImageResource(R.drawable.logo);
        root.addView(bubble, new LinearLayout.LayoutParams(dp(56), dp(56)));

        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(14), dp(14), dp(14), dp(14));
        panel.setBackground(box(0xF0050A06, GREEN, dp(14)));
        panel.setVisibility(View.GONE);

        panel.addView(label("> MORAES MODS_", 16));

        Switch vigia = new Switch(this);
        vigia.setText("Vigia do jogo");
        vigia.setTextColor(GREEN);
        vigia.setTypeface(Typeface.MONOSPACE);
        vigia.setOnCheckedChangeListener((btn, on) -> {
            if (on) {
                String pkg = getSharedPreferences("k", MODE_PRIVATE).getString("pkg", null);
                if (pkg == null) {
                    Toast.makeText(this, "Escolha o jogo no app Moraes Mods primeiro",
                            Toast.LENGTH_LONG).show();
                    btn.setChecked(false);
                    return;
                }
                startForegroundService(new Intent(this, KeeperService.class));
            } else {
                stopService(new Intent(this, KeeperService.class));
            }
        });
        panel.addView(vigia);

        Switch tela = new Switch(this);
        tela.setText("Manter tela ligada");
        tela.setTextColor(GREEN);
        tela.setTypeface(Typeface.MONOSPACE);
        tela.setOnCheckedChangeListener((btn, on) -> {
            if (on) lp.flags |= WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
            else lp.flags &= ~WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
            wm.updateViewLayout(root, lp);
        });
        panel.addView(tela);

        Button abrir = button("Abrir Moraes Mods");
        abrir.setOnClickListener(v -> {
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        });
        panel.addView(abrir);

        Button fechar = button("Fechar menu");
        fechar.setOnClickListener(v -> stopSelf());
        panel.addView(fechar);

        root.addView(panel, new LinearLayout.LayoutParams(dp(240),
                LinearLayout.LayoutParams.WRAP_CONTENT));

        lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = dp(8);
        lp.y = dp(200);

        bubble.setOnTouchListener(new View.OnTouchListener() {
            int startX, startY;
            float touchX, touchY;
            boolean moved;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        startX = lp.x;
                        startY = lp.y;
                        touchX = e.getRawX();
                        touchY = e.getRawY();
                        moved = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        int dx = (int) (e.getRawX() - touchX);
                        int dy = (int) (e.getRawY() - touchY);
                        if (Math.abs(dx) > dp(6) || Math.abs(dy) > dp(6)) moved = true;
                        if (moved) {
                            lp.x = startX + dx;
                            lp.y = startY + dy;
                            wm.updateViewLayout(root, lp);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!moved) {
                            panel.setVisibility(panel.getVisibility() == View.VISIBLE
                                    ? View.GONE : View.VISIBLE);
                        }
                        return true;
                }
                return false;
            }
        });

        wm.addView(root, lp);
    }

    @Override
    public void onDestroy() {
        if (root != null) wm.removeView(root);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}
