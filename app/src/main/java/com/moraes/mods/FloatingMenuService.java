package com.moraes.mods;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class FloatingMenuService extends Service {
    static final int ACCENT = 0xFF0099FF;
    static final int ACCENT2 = 0xFF00E5FF;
    static final int FUNDO = 0xF5030712;
    static final int CARD = 0xFF0A1429;
    static final int TXT = 0xFFFFFFFF;
    static final int SUB = 0xFF94A8C4;
    static final int LARGURA = 270;

    WindowManager wm;
    LinearLayout root;
    ScrollView panel;
    LinearLayout conteudo;
    WindowManager.LayoutParams lp;
    TextView infoVendedor;
    TextView infoDias;
    TextView statusBarra;
    ObjectAnimator pulso;

    int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    GradientDrawable box(int fill, int stroke, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(radius);
        if (stroke != 0) g.setStroke(Math.max(2, dp(1)), stroke);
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

    void avisarStatus(String nome, boolean ligado) {
        if (statusBarra == null) return;
        statusBarra.setText((ligado ? "\u2714  " : "\u2716  ") + nome + (ligado ? " : ATIVADO" : " : DESATIVADO"));
        statusBarra.setTextColor(ligado ? ACCENT2 : SUB);
        statusBarra.setBackground(box(ligado ? 0x220099FF : 0x22708099, ligado ? ACCENT : 0x55708099, dp(10)));
        statusBarra.setVisibility(View.VISIBLE);
        statusBarra.setAlpha(0f);
        statusBarra.animate().alpha(1f).setDuration(180).start();
        reajustar();
    }

    Switch opcao(String nome) {
        Switch sw = new Switch(this);
        sw.setText(nome);
        sw.setTextColor(TXT);
        sw.setTextSize(14);
        sw.setPadding(dp(6), dp(8), dp(4), dp(8));
        int[][] estados = {{android.R.attr.state_checked}, {}};
        sw.setThumbTintList(new ColorStateList(estados, new int[]{ACCENT2, 0xFF708099}));
        sw.setTrackTintList(new ColorStateList(estados, new int[]{0x660099FF, 0x44708099}));
        sw.setOnCheckedChangeListener((btn, ligado) -> avisarStatus(nome, ligado));
        return sw;
    }

    LinearLayout opcaoNivel(String nome) {
        LinearLayout bloco = new LinearLayout(this);
        bloco.setOrientation(LinearLayout.VERTICAL);

        final LinearLayout extra = new LinearLayout(this);
        extra.setOrientation(LinearLayout.VERTICAL);
        extra.setPadding(dp(6), 0, dp(6), dp(6));
        extra.setVisibility(View.GONE);

        final TextView nivel = texto("Nível: 3 / 5", 12, ACCENT2, true);
        extra.addView(nivel);

        SeekBar barra = new SeekBar(this);
        barra.setMax(4);
        barra.setProgress(2);
        barra.setProgressTintList(ColorStateList.valueOf(ACCENT));
        barra.setThumbTintList(ColorStateList.valueOf(ACCENT2));
        barra.setProgressBackgroundTintList(ColorStateList.valueOf(0x55708099));
        barra.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int p, boolean doUsuario) {
                nivel.setText("Nível: " + (p + 1) + " / 5");
            }

            @Override
            public void onStartTrackingTouch(SeekBar sb) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar sb) {
            }
        });
        barra.setOnTouchListener((v, e) -> {
            boolean solto = e.getAction() == MotionEvent.ACTION_UP
                    || e.getAction() == MotionEvent.ACTION_CANCEL;
            v.getParent().requestDisallowInterceptTouchEvent(!solto);
            return false;
        });
        extra.addView(barra);

        Switch sw = opcao(nome);
        sw.setOnCheckedChangeListener((btn, ligado) -> {
            avisarStatus(nome, ligado);
            extra.setVisibility(ligado ? View.VISIBLE : View.GONE);
            reajustar();
        });
        bloco.addView(sw);
        bloco.addView(extra);
        return bloco;
            }
         Button botao(String t) {
        Button b = new Button(this);
        b.setText(t);
        b.setAllCaps(true);
        b.setTextSize(11);
        b.setTextColor(TXT);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setMinHeight(dp(42));
        b.setMinimumHeight(dp(42));
        b.setStateListAnimator(null);
        b.setPadding(dp(4), 0, dp(4), 0);
        b.setBackground(box(CARD, 0x990099FF, dp(12)));
        return b;
    }

    LinearLayout linhaBotoes(int topDp, Button... bs) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < bs.length; i++) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) p.leftMargin = dp(6);
            r.addView(bs[i], p);
        }
        LinearLayout.LayoutParams pr = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pr.topMargin = dp(topDp);
        r.setLayoutParams(pr);
        return r;
    }

    void grupo(final String titulo, String... opcoes) {
        final TextView cab = texto("\u25B8  " + titulo, 12, ACCENT2, true);
        cab.setLetterSpacing(0.06f);
        cab.setPadding(dp(12), dp(11), dp(12), dp(11));
        cab.setBackground(box(CARD, 0x660099FF, dp(12)));
        LinearLayout.LayoutParams pc = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pc.topMargin = dp(8);

        final LinearLayout corpo = new LinearLayout(this);
        corpo.setOrientation(LinearLayout.VERTICAL);
        corpo.setVisibility(View.GONE);
        for (String o : opcoes) {
            if (o.endsWith("#")) corpo.addView(opcaoNivel(o.substring(0, o.length() - 1)));
            else corpo.addView(opcao(o));
        }

        cab.setOnClickListener(v -> {
            boolean abrir = corpo.getVisibility() != View.VISIBLE;
            corpo.setVisibility(abrir ? View.VISIBLE : View.GONE);
            cab.setText((abrir ? "\u25BE  " : "\u25B8  ") + titulo);
            reajustar();
        });
        conteudo.addView(cab, pc);
        conteudo.addView(corpo);
    }

    void atualizarInfo() {
        SharedPreferences sp = getSharedPreferences("k", MODE_PRIVATE);
        infoVendedor.setText("Vendedor: " + sp.getString("seller", "-"));
        String dias = "-";
        try {
            long d = ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(sp.getString("exp", "")));
            dias = String.valueOf(Math.max(d, 0));
        } catch (Exception ignored) {
        }
        infoDias.setText("Dias restantes: " + dias);
    }

    void reajustar() {
        int largura = getResources().getDisplayMetrics().widthPixels;
        int altura = getResources().getDisplayMetrics().heightPixels;
        conteudo.measure(
                View.MeasureSpec.makeMeasureSpec(dp(LARGURA), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int h = Math.min(conteudo.getMeasuredHeight(), (int) (altura * 0.7f));
        panel.setLayoutParams(new LinearLayout.LayoutParams(dp(LARGURA), h));
        int maxX = largura - dp(LARGURA) - dp(8);
        if (lp.x > maxX) lp.x = Math.max(maxX, 0);
        int maxY = altura - dp(56) - h - dp(24);
        if (lp.y > maxY) lp.y = Math.max(maxY, 0);
        wm.updateViewLayout(root, lp);
    }

    void build() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        final ImageView bolinha = new ImageView(this);
        bolinha.setImageResource(R.drawable.logo);
        root.addView(bolinha, new LinearLayout.LayoutParams(dp(56), dp(56)));

        pulso = ObjectAnimator.ofFloat(bolinha, "alpha", 1f, 0.8f, 1f);
        pulso.setDuration(2600);
        pulso.setRepeatCount(ValueAnimator.INFINITE);
        pulso.setInterpolator(new AccelerateDecelerateInterpolator());
        pulso.start();

        conteudo = new LinearLayout(this);
        conteudo.setOrientation(LinearLayout.VERTICAL);
        conteudo.setPadding(dp(14), dp(14), dp(14), dp(14));

        panel = new ScrollView(this);
        panel.setBackground(box(FUNDO, ACCENT, dp(20)));
        panel.addView(conteudo);
        panel.setVisibility(View.GONE);

        TextView titulo = texto("MORAES MODS", 17, ACCENT, true);
        titulo.setLetterSpacing(0.15f);
        conteudo.addView(titulo);

        TextView faixa = texto("MOD MENU", 10, ACCENT2, true);
        faixa.setLetterSpacing(0.15f);
        faixa.setPadding(dp(10), dp(3), dp(10), dp(3));
        faixa.setBackground(box(0x220099FF, 0x660099FF, dp(10)));
        LinearLayout.LayoutParams pf = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pf.topMargin = dp(6);
        conteudo.addView(faixa, pf);

        infoVendedor = texto("", 13, SUB, false);
        infoDias = texto("", 13, SUB, false);
        infoVendedor.setPadding(0, dp(10), 0, 0);
        conteudo.addView(infoVendedor);
        conteudo.addView(infoDias);

        statusBarra = texto("", 11, ACCENT2, true);
        statusBarra.setPadding(dp(10), dp(7), dp(10), dp(7));
        statusBarra.setVisibility(View.GONE);
        LinearLayout.LayoutParams ps = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ps.topMargin = dp(8);
        conteudo.addView(statusBarra, ps);

      //  TextView cabSpoof = texto("\uD83C\uDFAD  SPOOF \u00B7 DISPOSITIVO", 12, ACCENT2, true);
     //   cabSpoof.setLetterSpacing(0.06f);
     //   cabSpoof.setPadding(dp(12), dp(11), dp(12), dp(11));
    //    cabSpoof.setBackground(box(CARD, 0x660099FF, dp(12)));
    //    LinearLayout.LayoutParams pcs = new LinearLayout.LayoutParams(
      //          LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    //    pcs.topMargin = dp(10);
     //   conteudo.addView(cabSpoof, pcs);
       // SpoofUI.montar(this, conteudo, this::reajustar);

        grupo("\u25C8 FARMS AUTOMÁTICOS", "Farm Mina", "Farm Fazenda", "Farm iFood#");
        grupo("\u2699 AJUSTES DE FARM", "Corrida automática", "Remover colisão");
        grupo("\u25A3 FARMS SEMI-AUTOMATICO", "Farm caminhão", "Farm lixeiro");
        grupo("\u25C9 COMBATE / PLAYER", "Aimbot (mira automática)", "NoClip", "Speed");
        grupo("\u25C9 VISUAL / ESP", "Linha nos jogadores", "Caixa nos jogadores",
                "Esqueleto dos players", "Campo de visão do Aimbot");

        TextView aviso = texto("Demonstração visual: Funções teste.", 11, SUB, false);
        aviso.setPadding(dp(4), dp(10), 0, dp(2));
        conteudo.addView(aviso);

        Switch tela = opcao("Manter tela ligada");
        tela.setOnCheckedChangeListener((btn, ligado) -> {
            avisarStatus("Manter tela ligada", ligado);
            if (ligado) lp.flags |= WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
            else lp.flags &= ~WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
            wm.updateViewLayout(root, lp);
        });
        conteudo.addView(tela);

        Button fechar = botao("Fechar menu");
        fechar.setOnClickListener(v -> stopSelf());
        conteudo.addView(linhaBotoes(12, fechar));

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
                                wm.updateViewLayout(root, lp);
                            } else {
                                atualizarInfo();
                                panel.setAlpha(0f);
                                panel.setVisibility(View.VISIBLE);
                                reajustar();
                                panel.animate().alpha(1f).setDuration(160).start();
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
        if (pulso != null) {
            pulso.cancel();
            pulso = null;
        }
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
                      
            
