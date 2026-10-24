package com.moraes.mods;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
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
import android.widget.ScrollView;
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
    ScrollView panel;
    LinearLayout conteudo;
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
        NotificationChannel ch = new NotificationChannel(
                "menu",
                "Menu flutuante",
                NotificationManager.IMPORTANCE_LOW
        );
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
                Toast.makeText(
                        this,
                        "Ative a permissão de sobrepor outros apps",
                        Toast.LENGTH_LONG
                ).show();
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
        if (bold) {
            x.setTypeface(Typeface.DEFAULT_BOLD);
        }
        return x;
    }

    Switch opcao(String nome) {
        Switch sw = new Switch(this);
        sw.setText(nome);
        sw.setTextColor(TXT);
        sw.setTextSize(14);
        sw.setPadding(0, dp(6), 0, dp(6));

        int[][] estados = {
                {android.R.attr.state_checked},
                {}
        };

        sw.setThumbTintList(new ColorStateList(
                estados,
                new int[]{ACCENT, 0xFF888888}
        ));
        sw.setTrackTintList(new ColorStateList(
                estados,
                new int[]{0x66B46BFF, 0x44888888}
        ));

        return sw;
    }

    TextView secao(String nome) {
        TextView t = texto(nome, 12, ACCENT, true);
        t.setLetterSpacing(0.08f);
        t.setPadding(0, dp(14), 0, dp(2));
        return t;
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
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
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
        android.content.SharedPreferences sp =
                getSharedPreferences("k", MODE_PRIVATE);

        infoVendedor.setText("Vendedor: " + sp.getString("seller", "-"));

        String dias = "-";
        try {
            long d = ChronoUnit.DAYS.between(
                    LocalDate.now(),
                    LocalDate.parse(sp.getString("exp", ""))
            );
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

        conteudo = new LinearLayout(this);
        conteudo.setOrientation(LinearLayout.VERTICAL);
        conteudo.setPadding(dp(14), dp(14), dp(14), dp(14));

        panel = new ScrollView(this);
        panel.setBackground(box(FUNDO, ACCENT, dp(16)));
        panel.addView(conteudo);
        panel.setVisibility(View.GONE);

        conteudo.addView(texto("MORAES MODS", 16, ACCENT, true));

        infoVendedor = texto("", 13, SUB, false);
        infoDias = texto("", 13, SUB, false);
        infoVendedor.setPadding(0, dp(8), 0, 0);

        conteudo.addView(infoVendedor);
        conteudo.addView(infoDias);

        conteudo.addView(secao("\u25C8 FARMS AUTOMÁTICOS"));
        conteudo.addView(opcao("Farm Mina"));
        conteudo.addView(opcao("Farm Fazenda"));
        conteudo.addView(opcao("Farm iFood"));

        conteudo.addView(secao("\u2699 AJUSTES DE FARM"));
        conteudo.addView(opcao("Corrida automática"));
        conteudo.addView(opcao("Remover colisão"));

        Switch tela = new Switch(this);
        tela.setText("Manter tela ligada");
        tela.setTextColor(TXT);
        tela.setPadding(0, dp(10), 0, dp(4));
        tela.setOnCheckedChangeListener((btn, ligado) -> {
            if (ligado) {
                lp.flags |= WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
            } else {
                lp.flags &= ~WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
            }
            wm.updateViewLayout(root, lp);
        });
        conteudo.addView(tela);

        Button discord = botao("Discord");
        discord.setOnClickListener(v -> abrirLink(MainActivity.DISCORD_URL));
        conteudo.addView(discord);

        Button discord2 = botao("Discord 2");
        discord2.setOnClickListener(v -> abrirLink(MainActivity.DISCORD_URL2));
        conteudo.addView(discord2);

        Button youtube = botao("YouTube");
        youtube.setOnClickListener(v -> abrirLink(MainActivity.YOUTUBE_URL));
        conteudo.addView(youtube);

        Button abrir = botao("Abrir Moraes Mods");
        abrir.setOnClickListener(v -> {
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        });
        conteudo.addView(abrir);

        Button fechar = botao("Fechar menu");
        fechar.setOnClickListener(v -> stopSelf());
        conteudo.addView(fechar);

        root.addView(panel, new LinearLayout.LayoutParams(
                dp(LARGURA),
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
        );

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

                        if (Math.abs(dx) > dp(6) || Math.abs(dy) > dp(6)) {
                            moveu = true;
                        }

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

                                int largura = getResources()
                                        .getDisplayMetrics().widthPixels;
                                int altura = getResources()
                                        .getDisplayMetrics().heightPixels;

                                conteudo.measure(
                                        View.MeasureSpec.makeMeasureSpec(
                                                dp(LARGURA),
                                                View.MeasureSpec.EXACTLY
                                        ),
                                        View.MeasureSpec.makeMeasureSpec(
                                                0,
                                                View.MeasureSpec.UNSPECIFIED
                                        )
                                );

                                int h = Math.min(
                                        conteudo.getMeasuredHeight(),
                                        (int) (altura * 0.7)
                                );

                                panel.setLayoutParams(
                                        new LinearLayout.LayoutParams(dp(LARGURA), h)
                                );

                                int maxX = largura - dp(LARGURA) - dp(8);
                                if (lp.x > maxX) {
                                    lp.x = Math.max(maxX, 0);
                                }

                                int maxY = altura - dp(56) - h - dp(24);
                                if (lp.y > maxY) {
                                    lp.y = Math.max(maxY, 0);
                                }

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
                                        
