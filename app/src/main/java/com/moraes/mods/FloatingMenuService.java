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
import android.net.Uri;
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

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class FloatingMenuService extends Service {
    static final int ACCENT = 0xFFB46BFF;
    static final int FUNDO = 0xF2000000;
    static final int CARD = 0xFF140E22;
    static final int TXT = 0xFFFFFFFF;
    static final int SUB = 0xFFB0B0B0;
    static final int LARGURA = 250;

    WindowManager wm;
    LinearLayout root;
    LinearLayout panel;
    WindowManager.LayoutParams lp;
    TextView infoVendedor;
    TextView infoDias;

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
        NotificationChannel ch = new NotificationChannel("menu", "Menu flutuante",
                NotificationManager.IMPORTANCE_LOW);
        getSystemService(NotificationManager.class).createNotificationChannel(ch);
        Notification n = new Notification.Builder(this, "menu")
                .setContentTitle("Moraes Mods: menu ativo")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .build();
        startForeground(2, n);

        if (root == null) {
            wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
            try {
                build();
            } catch (Exception e) {
                Toast.makeText(this, "Ative a permissão de sobrepor outros apps",
                        Toast.LENGTH_LONG).show();
                root = null;
                stopSelf();
            }
        }
        return START_STICKY;
    }

    TextView texto(String t, int size, int cor, boolean bold) {
        TextView x = new TextView(this);
        x.setText(t);
        x.setTextColor(cor);
        x.setTextSize(size);
        if (bold) x.setTypeface(Typeface.DEFAULT_BOLD);
        return x;
    }

    Button botao(String t) {
        Button b = new Button(this);
        b.setText(t);
        b.setAllCaps(true);
        b.setTextSize(12);
        b.setTextColor(TXT);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setMinHeight(dp(44));
        b.setBackground(box(CARD, ACCENT, dp(10)));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(6);
        b.setLayoutParams(p);
        return b;
    }

    void abrirLink(String url) {
        if (url == null || url.isEmpty()) {
            Toast.makeText(this, "Link ainda não configurado", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, "Não foi possível abrir o link", Toast.LENGTH_SHORT).show();
        }
    }

    void atualizarInfo() {
        android.content.SharedPreferences sp = getSharedPreferences("k", MODE_PRIVATE);
        infoVendedor.setText("Vendedor: " + sp.getString("seller", "-"));
        String dias = "-";
        try {
            long d = ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(sp.getString("exp", "")));
            dias = String.valueOf(Math.max(d, 0));
        } catch (Exception ignored) {
        }
        infoDias.setText("Dias restantes: " + dias);
    }

    void build() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        ImageView bolinha = new ImageView(this);
        bolinha.setImageResource(R.drawable.logo);
        root.addView(bolinha, new LinearLayout.LayoutParams(dp(56), dp(56)));

        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(14), dp(14), dp(14), dp(14));
        panel.setBackground(box(FUNDO, ACCENT, dp(16)));
        panel.setVisibility(View.GONE);

        panel.addView(texto("MORAES MODS", 16, ACCENT, true));
        infoVendedor = texto("", 13, SUB, false);
        infoDias = texto("", 13, SUB, false);
        panel.addView(infoVendedor);
        panel.addView(infoDias);

        Switch tela = new Switch(this);
        tela.setText("Manter tela ligada");
        tela.setTextColor(TXT);
        tela.setPadding(0, dp(10), 0, dp(4));
        tela.setOnCheckedChangeListener((btn, ligado) -> {
            if (ligado) lp.flags |= WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
            else lp.flags &= ~WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
            wm.updateViewLayout(root, lp);
        });
        panel.addView(tela);

        Button discord = botao("Discord");
        discord.setOnClickListener(v -> abrirLink(MainActivity.DISCORD_URL));
        panel.addView(discord);

        Button discord2 = botao("Discord 2");
        discord2.setOnClickListener(v -> abrirLink(MainActivity.DISCORD_URL2));
        panel.addView(discord2);

        Button youtube = botao("YouTube");
        youtube.setOnClickListener(v -> abrirLink(MainActivity.YOUTUBE_URL));
        panel.addView(youtube);

        Button abrir = botao("Abrir Moraes Mods");
        abrir.setOnClickListener(v -> {
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        });
        panel.addView(abrir);

        Button fechar = botao("Fechar menu");
        fechar.setOnClickListener(v -> stopSelf());
        panel.addView(fechar);

        root.addView(panel, new LinearLayout.LayoutParams(dp(LARGURA),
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

        bolinha.setOnTouchListener(new View.OnTouchListener() {
            int inicioX, inicioY;
            float toqueX, toqueY;
            boolean moveu;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        inicioX = lp.x;
                        inicioY = lp.y;
                        toqueX = e.getRawX();
                        toqueY = e.getRawY();
                        moveu = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        int dx = (int) (e.getRawX() - toqueX);
                        int dy = (int) (e.getRawY() - toqueY);
                        if (Math.abs(dx) > dp(6) || Math.abs(dy) > dp(6)) moveu = true;
                        if (moveu) {
                            lp.x = inicioX + dx;
                            lp.y = inicioY + dy;
                            wm.updateViewLayout(root, lp);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!moveu) {
                            if (panel.getVisibility() == View.VISIBLE) {
                                panel.setVisibility(View.GONE);
                            } else {
                                atualizarInfo();
                                int largura = getResources().getDisplayMetrics().widthPixels;
                                int maxX = largura - dp(LARGURA) - dp(8);
                                if (lp.x > maxX) lp.x = Math.max(maxX, 0);
                                panel.setVisibility(View.VISIBLE);
                                wm.updateViewLayout(root, lp);
                            }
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
        if (root != null) {
            try {
                wm.removeView(root);
            } catch (Exception ignored) {
            }
            root = null;
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
