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
import android.content.res.Configuration;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.IBinder;
import android.provider.Settings;
import android.text.TextUtils;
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
    static final int ACCENT = 0xFF00A8FF;
    static final int ACCENT2 = 0xFF4CD6FF;
    static final int FUNDO = 0xF00B0B0E;
    static final int CARD = 0xFF15161B;
    static final int BORDA = 0xFF2B2E38;
    static final int TXT = 0xFFFFFFFF;
    static final int SUB = 0xFF9AA3B2;

    WindowManager wm;
    LinearLayout root;
    ImageView bolinha;
    ScrollView panel;
    LinearLayout conteudo;
    WindowManager.LayoutParams lp;
    TextView infoVendedor;
    TextView infoDias;
    TextView statusBarra;
    TextView tituloTopo;
    TextView faixaTopo;
    ObjectAnimator pulso;
    int projCode = 0;
    Intent projData = null;
    RioRiseAutoNavigator autoNav;
    ScreenCapture screenCap;
    int farmsAtivos = 0;
    int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    int larguraPainelPx() {
        int larguraTela = getResources().getDisplayMetrics().widthPixels;
        int alturaTela = getResources().getDisplayMetrics().heightPixels;
        boolean deitado = larguraTela > alturaTela;
        int alvo = deitado ? Math.min(dp(320), (int) (larguraTela * 0.45f)) : dp(260);
        return Math.max(dp(220), Math.min(alvo, larguraTela - dp(16)));
    }

    int tamanhoBolinhaPx() {
        int larguraTela = getResources().getDisplayMetrics().widthPixels;
        int alturaTela = getResources().getDisplayMetrics().heightPixels;
        return larguraTela > alturaTela ? dp(46) : dp(52);
    }

    GradientDrawable box(int fill, int stroke, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(radius);
        if (stroke != 0) g.setStroke(Math.max(1, dp(1)), stroke);
        return g;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
                if (intent != null && intent.hasExtra("proj_data")) {
            projCode = intent.getIntExtra("proj_code", 0);
            projData = intent.getParcelableExtra("proj_data");
                }
        NativeSec.enforce(this);
        NotificationChannel ch = new NotificationChannel("menu",
                T("Menu flutuante", "Floating menu", "Menú flotante", "Menu flottant", "Menu mengambang"),
                NotificationManager.IMPORTANCE_LOW);
        getSystemService(NotificationManager.class).createNotificationChannel(ch);
        Notification n = new Notification.Builder(this, "menu")
                .setContentTitle(T("Moraes Mods: menu ativo", "Moraes Mods: menu active",
                        "Moraes Mods: menú activo", "Moraes Mods : menu actif", "Moraes Mods: menu aktif"))
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .build();
        startForeground(2, n);

        if (root == null) {
            wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
            try {
                build();
            } catch (Exception e) {
                Toast.makeText(this, T("Ative a permissão de sobrepor outros apps",
                        "Enable the overlay permission", "Activa el permiso de superposición",
                        "Activez la permission de superposition", "Aktifkan izin tampil di atas aplikasi lain"),
                        Toast.LENGTH_LONG).show();
                root = null;
                stopSelf();
            }
        }
        return START_STICKY;
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (root != null && lp != null) {
            int b = tamanhoBolinhaPx();
            bolinha.setLayoutParams(new LinearLayout.LayoutParams(b, b));
            reajustar();
        }
    }

    TextView texto(String t, int size, int cor, boolean bold) {
        TextView x = new TextView(this);
        x.setText(t);
        x.setTextColor(cor);
        x.setTextSize(size);
        if (bold) x.setTypeface(Typeface.DEFAULT_BOLD);
        return x;
    }

    String T(String pt, String en, String es, String fr, String id) {
        return Lang.t(this, pt, en, es, fr, id);
    }

    String nomeFuncao(String chave) {
        switch (chave) {
            case "farm_mina":
                return T("Farm Mina", "Mine Farm", "Farm Mina", "Farm Mine", "Farm Tambang");
            case "farm_fazenda":
                return T("Farm Fazenda", "Field Farm", "Farm Granja", "Farm Ferme", "Farm Ladang");
            case "farm_ifood":
                return T("Farm iFood", "iFood Farm", "Farm iFood", "Farm iFood", "Farm iFood");
            case "corrida_auto":
                return T("Corrida automática", "Auto race", "Carrera automática", "Course auto", "Balap otomatis");
            case "remover_colisao":
                return T("Remover colisão", "Remove collision", "Quitar colisión", "Supprimer collision", "Hapus tabrakan");
            case "farm_caminhao":
                return T("Farm caminhão", "Truck farm", "Farm camión", "Farm camion", "Farm truk");
            case "farm_lixeiro":
                return T("Farm lixeiro", "Garbage truck farm", "Farm basurero", "Farm éboueur", "Farm pengangkut sampah");
            case "aimbot":
                return T("Aimbot (mira automática)", "Aimbot (auto aim)", "Aimbot (puntería automática)", "Aimbot (visée auto)", "Aimbot (bidik otomatis)");
            case "noclip":
                return T("NoClip", "NoClip", "NoClip", "NoClip", "NoClip");
            case "speed":
                return T("Velocidade", "Speed", "Velocidad", "Vitesse", "Kecepatan");
            case "linha_jogadores":
                return T("Linha nos jogadores", "Line on players", "Línea en los jugadores", "Ligne sur les joueurs", "Garis pada pemain");
            case "caixa_jogadores":
                return T("Caixa nos jogadores", "Box on players", "Caja en los jugadores", "Boîte sur les joueurs", "Kotak pada pemain");
            case "esqueleto_jogadores":
                return T("Esqueleto dos players", "Player skeleton", "Esqueleto de los jugadores", "Squelette des joueurs", "Kerangka pemain");
            case "campo_visao":
                return T("Campo de visão do Aimbot", "Aimbot field of view", "Campo de visión del Aimbot", "Champ de vision de l'Aimbot", "Bidang pandang Aimbot");
            default:
                return chave;
        }
    }

    void avisarStatus(String nome, boolean ligado) {
        if (statusBarra == null) return;
        statusBarra.setText((ligado ? "\u2714  " : "\u2716  ") + nome + (ligado
                ? T(" : ATIVADO", " : ON", " : ACTIVADO", " : ACTIVÉ", " : AKTIF")
                : T(" : DESATIVADO", " : OFF", " : DESACTIVADO", " : DÉSACTIVÉ", " : NONAKTIF")));
        statusBarra.setTextColor(ligado ? ACCENT2 : SUB);
        statusBarra.setBackground(box(ligado ? 0x2200A8FF : 0x221E2028, ligado ? ACCENT : BORDA, dp(8)));
        statusBarra.setVisibility(View.VISIBLE);
        statusBarra.setAlpha(0f);
        statusBarra.animate().alpha(1f).setDuration(160).start();
        reajustar();
    }

    Switch opcao(String nome) {
        Switch sw = new Switch(this);
        sw.setText(nome);
        sw.setTextColor(TXT);
        sw.setTextSize(12);
        sw.setPadding(dp(6), dp(6), dp(4), dp(6));
        int[][] estados = {{android.R.attr.state_checked}, {}};
        sw.setThumbTintList(new ColorStateList(estados, new int[]{ACCENT2, 0xFF6B7280}));
        sw.setTrackTintList(new ColorStateList(estados, new int[]{0x6600A8FF, 0x552B2E38}));
        sw.setOnCheckedChangeListener((btn, ligado) -> avisarStatus(nome, ligado));
        return sw;
    }

    LinearLayout opcaoNivel(String nome) {
        LinearLayout bloco = new LinearLayout(this);
        bloco.setOrientation(LinearLayout.VERTICAL);

        final LinearLayout extra = new LinearLayout(this);
        extra.setOrientation(LinearLayout.VERTICAL);
        extra.setPadding(dp(6), 0, dp(6), dp(4));
        extra.setVisibility(View.GONE);

        final TextView nivel = texto(T("Nível: ", "Level: ", "Nivel: ", "Niveau : ", "Level: ") + "3 / 5", 11, ACCENT2, true);
        extra.addView(nivel);

        SeekBar barra = new SeekBar(this);
        barra.setMax(4);
        barra.setProgress(2);
        barra.setProgressTintList(ColorStateList.valueOf(ACCENT));
        barra.setThumbTintList(ColorStateList.valueOf(ACCENT2));
        barra.setProgressBackgroundTintList(ColorStateList.valueOf(BORDA));
        barra.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int p, boolean doUsuario) {
                nivel.setText(T("Nível: ", "Level: ", "Nivel: ", "Niveau : ", "Level: ") + (p + 1) + " / 5");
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
        b.setMinHeight(dp(36));
        b.setMinimumHeight(dp(36));
        b.setStateListAnimator(null);
        b.setPadding(dp(4), 0, dp(4), 0);
        b.setBackground(box(CARD, BORDA, dp(10)));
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
        final TextView cab = texto("\u25B8  " + titulo, 11, TXT, true);
        cab.setLetterSpacing(0.05f);
        cab.setPadding(dp(10), dp(8), dp(10), dp(8));
        cab.setBackground(box(CARD, BORDA, dp(10)));
        LinearLayout.LayoutParams pc = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pc.topMargin = dp(6);

        final LinearLayout corpo = new LinearLayout(this);
        corpo.setOrientation(LinearLayout.VERTICAL);
        corpo.setPadding(dp(4), dp(2), dp(4), dp(2));
        corpo.setVisibility(View.GONE);
                for (final String o : opcoes) {
            if (o.endsWith("#")) {
                corpo.addView(opcaoNivel(nomeFuncao(o.substring(0, o.length() - 1))));
            } else {
                final Switch sw = opcao(nomeFuncao(o));
                if (o.startsWith("farm_")) {
                    sw.setOnCheckedChangeListener((btn, ligado) -> {
                        if (ligado) {
                            if (!acessibilidadeAtiva()) {
                                sw.setChecked(false);
                                Toast.makeText(this, "Ative o Moraes Mods na Acessibilidade!", Toast.LENGTH_LONG).show();
                                Intent i = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
                                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                startActivity(i);
                                return;
                            }
                            if (projData == null) {
                                sw.setChecked(false);
                                Toast.makeText(this, "Reinicie pelo app e aceite a captura de tela!", Toast.LENGTH_LONG).show();
                                return;
                            }
                            farmsAtivos++;
                            if (farmsAtivos == 1) {
                                if (autoNav == null) autoNav = new RioRiseAutoNavigator(this);
                                if (screenCap == null) screenCap = new ScreenCapture(this, autoNav);
                                screenCap.start(projCode, projData);
                            }
                        } else {
                            if (farmsAtivos > 0) farmsAtivos--;
                            if (farmsAtivos == 0 && screenCap != null) {
                                screenCap.stop();
                            }
                        }
                        avisarStatus(nomeFuncao(o), ligado);
                    });
                }
                corpo.addView(sw);
            }
        }


        cab.setOnClickListener(v -> {
            boolean abrir = corpo.getVisibility() != View.VISIBLE;
            corpo.setVisibility(abrir ? View.VISIBLE : View.GONE);
            cab.setText((abrir ? "\u25BE  " : "\u25B8  ") + titulo);
            cab.setTextColor(abrir ? ACCENT2 : TXT);
            cab.setBackground(box(CARD, abrir ? ACCENT : BORDA, dp(10)));
            reajustar();
        });
        conteudo.addView(cab, pc);
        conteudo.addView(corpo);
    }

    void atualizarInfo() {
        SharedPreferences sp = getSharedPreferences("k", MODE_PRIVATE);
        infoVendedor.setText(Lang.t(this, "Vendedor: ", "Seller: ", "Vendedor: ", "Vendeur : ", "Penjual: ") + sp.getString("seller", "-"));
        String dias = "-";
        try {
            long d = ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(sp.getString("exp", "")));
            dias = String.valueOf(Math.max(d, 0));
        } catch (Exception ignored) {
        }
        infoDias.setText(Lang.t(this, "Dias: ", "Days: ", "Días: ", "Jours : ", "Hari: ") + dias);
                validarSessaoServidor();
        
    }
    private long ultimaChecagemMs = 0L;
private final android.os.Handler secHandler = new android.os.Handler(android.os.Looper.getMainLooper());
private final Runnable revalidarLoop = this::validarSessaoServidor;

void validarSessaoServidor() {
    long agora = System.currentTimeMillis();
    if (agora - ultimaChecagemMs < 30_000L) return;
    ultimaChecagemMs = agora;

    NativeSec.enforce(this);

    final SharedPreferences sp = getSharedPreferences("k", MODE_PRIVATE);
    final String sess = sp.getString("session", "");
    if (sess == null || sess.isEmpty()) {
        sp.edit().clear().apply();
        stopForeground(true);
        stopSelf();
        return;
    }

    final String devId = android.provider.Settings.Secure.getString(
            getContentResolver(), android.provider.Settings.Secure.ANDROID_ID);
    final String dev = devId == null ? "desconhecido" : devId;
    final String sig = SecurityCheck.getSignatureSha256(this);

    byte[] nonceBytes = new byte[16];
    new java.security.SecureRandom().nextBytes(nonceBytes);
    StringBuilder nonceSb = new StringBuilder(32);
    for (byte nb : nonceBytes) nonceSb.append(String.format("%02x", nb));
    final String nonce = nonceSb.toString();

    new Thread(() -> {
        boolean recusadoServidor = false;
        boolean ok = false;
        String srvTitle = "";
        String srvBadge = "";
        long nextDelayMs = 120_000L;
        try {
            java.net.HttpURLConnection c = (java.net.HttpURLConnection)
                    new java.net.URL(NativeSec.getApiBase() + "/api/verifySession").openConnection();
            c.setRequestMethod("POST");
            c.setConnectTimeout(10000);
            c.setReadTimeout(10000);
            c.setRequestProperty("Content-Type", "application/json");
            c.setDoOutput(true);
            org.json.JSONObject corpo = new org.json.JSONObject();
            corpo.put("session", sess);
            corpo.put("device", dev);
            corpo.put("app_signature", sig);
            corpo.put("nonce", nonce);
            corpo.put("model", android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL);
            corpo.put("android", android.os.Build.VERSION.RELEASE);
            corpo.put("appVer", BuildConfig.VERSION_NAME);
            IntegrityCheck.attach(this, corpo);
            c.getOutputStream().write(corpo.toString().getBytes("UTF-8"));
            int code = c.getResponseCode();
            java.io.InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[1024];
            int n;
            while (in != null && (n = in.read(buf)) > 0) out.write(buf, 0, n);
            org.json.JSONObject resp = new org.json.JSONObject(out.toString("UTF-8"));
            boolean okResp = resp.optBoolean("ok", false);
            String echo = resp.optString("nonceEcho", "");
            String proof = resp.optString("proof", "");
            org.json.JSONObject cfg = resp.optJSONObject("serverConfig");
            String t = cfg != null ? cfg.optString("title", "").trim() : "";
            String bg = cfg != null ? cfg.optString("badge", "").trim() : "";
            if (okResp && nonce.equals(echo) && !proof.isEmpty() && !t.isEmpty() && !bg.isEmpty()) {
                ok = true;
                srvTitle = t;
                srvBadge = bg;
                int sec = cfg.optInt("checkEverySec", 120);
                if (sec >= 30 && sec <= 300) nextDelayMs = sec * 1000L;
            } else {
                ok = false;
                recusadoServidor = true;
            }
        } catch (Exception e) {
            ok = false;
        }

        final boolean limparLocal = recusadoServidor;
        final boolean sucesso = ok;
        final String fTitle = srvTitle;
        final String fBadge = srvBadge;
        final long fDelay = nextDelayMs;
        secHandler.post(() -> {
            if (!sucesso) {
                secHandler.removeCallbacks(revalidarLoop);
                if (limparLocal) {
                    sp.edit().clear().apply();
                }
                stopForeground(true);
                stopSelf();
                return;
            }
            if (tituloTopo != null && !fTitle.isEmpty()) {
                tituloTopo.setText(fTitle);
            }
            if (faixaTopo != null && !fBadge.isEmpty()) {
                faixaTopo.setText(fBadge);
                faixaTopo.setVisibility(View.VISIBLE);
            }
            secHandler.removeCallbacks(revalidarLoop);
            secHandler.postDelayed(revalidarLoop, fDelay);
        });
    }).start();
}


    void reajustar() {
        int largura = getResources().getDisplayMetrics().widthPixels;
        int altura = getResources().getDisplayMetrics().heightPixels;
        boolean deitado = largura > altura;
        int w = larguraPainelPx();
        int tamBola = tamanhoBolinhaPx();

        if (panel.getVisibility() == View.VISIBLE) {
            conteudo.measure(
                    View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            float fracaoAltura = deitado ? 0.78f : 0.65f;
            int maxAltura = Math.max(dp(140), (int) (altura * fracaoAltura) - tamBola);
            int h = Math.min(conteudo.getMeasuredHeight(), maxAltura);
            LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(w, h);
            pp.topMargin = dp(6);
            panel.setLayoutParams(pp);

            int maxX = largura - w - dp(8);
            if (lp.x > maxX) lp.x = Math.max(maxX, 0);
            int maxY = altura - tamBola - h - dp(16);
            if (lp.y > maxY) lp.y = Math.max(maxY, 0);
        } else {
            int maxX = largura - tamBola - dp(8);
            if (lp.x > maxX) lp.x = Math.max(maxX, 0);
            int maxY = altura - tamBola - dp(16);
            if (lp.y > maxY) lp.y = Math.max(maxY, 0);
        }
        wm.updateViewLayout(root, lp);
    }

    void build() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        int tamBola = tamanhoBolinhaPx();
        bolinha = new ImageView(this);
        bolinha.setImageResource(R.drawable.logo);
        bolinha.setScaleType(ImageView.ScaleType.CENTER_CROP);
        GradientDrawable circulo = new GradientDrawable();
        circulo.setShape(GradientDrawable.OVAL);
        circulo.setColor(CARD);
        circulo.setStroke(dp(2), ACCENT);
        bolinha.setBackground(circulo);
        bolinha.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override
            public void getOutline(View v, android.graphics.Outline o) {
                o.setOval(0, 0, v.getWidth(), v.getHeight());
            }
        });
        bolinha.setClipToOutline(true);

        root.addView(bolinha, new LinearLayout.LayoutParams(tamBola, tamBola));

        pulso = ObjectAnimator.ofFloat(bolinha, "alpha", 1f, 0.82f, 1f);
        pulso.setDuration(2600);
        pulso.setRepeatCount(ValueAnimator.INFINITE);
        pulso.setInterpolator(new AccelerateDecelerateInterpolator());
        pulso.start();

        conteudo = new LinearLayout(this);
        conteudo.setOrientation(LinearLayout.VERTICAL);
        conteudo.setPadding(dp(10), dp(10), dp(10), dp(10));

        panel = new ScrollView(this);
        panel.setBackground(box(FUNDO, BORDA, dp(14)));
        panel.addView(conteudo);
        panel.setVisibility(View.GONE);

        LinearLayout cabTopo = new LinearLayout(this);
        cabTopo.setOrientation(LinearLayout.HORIZONTAL);
        cabTopo.setGravity(Gravity.CENTER_VERTICAL);

        tituloTopo = texto(T("CARREGANDO...", "LOADING...", "CARGANDO...", "CHARGEMENT...", "MEMUAT..."), 14, TXT, true);
        tituloTopo.setLetterSpacing(0.12f);
        LinearLayout.LayoutParams pt = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        cabTopo.addView(tituloTopo, pt);

        faixaTopo = texto("", 9, ACCENT2, true);
        faixaTopo.setLetterSpacing(0.12f);
        faixaTopo.setPadding(dp(8), dp(2), dp(8), dp(2));
        faixaTopo.setBackground(box(0x2200A8FF, ACCENT, dp(8)));
        faixaTopo.setVisibility(View.GONE);
        cabTopo.addView(faixaTopo);
        conteudo.addView(cabTopo);

        LinearLayout linhaInfo = new LinearLayout(this);
        linhaInfo.setOrientation(LinearLayout.HORIZONTAL);
        linhaInfo.setPadding(0, dp(6), 0, dp(2));
        infoVendedor = texto("", 11, SUB, false);
        infoDias = texto("", 11, ACCENT2, true);
        infoDias.setGravity(Gravity.END);
        linhaInfo.addView(infoVendedor, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        linhaInfo.addView(infoDias, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        conteudo.addView(linhaInfo);

        statusBarra = texto("", 10, ACCENT2, true);
        statusBarra.setPadding(dp(8), dp(5), dp(8), dp(5));
        statusBarra.setVisibility(View.GONE);
        LinearLayout.LayoutParams ps = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ps.topMargin = dp(6);
        conteudo.addView(statusBarra, ps);

        grupo("\u25C8 " + T("FARMS AUTOMÁTICOS", "AUTO FARMS", "GRANJAS AUTOMÁTICAS", "FARMES AUTOMATIQUES", "FARM OTOMATIS"),
                "farm_mina", "farm_fazenda", "farm_ifood#");
        grupo("\u2699 " + T("AJUSTES DE FARM", "FARM SETTINGS", "AJUSTES DE FARM", "RÉGLAGES DE FARM", "PENGATURAN FARM"),
                "corrida_auto", "remover_colisao");
        grupo("\u25A3 " + T("FARMS SEMI-AUTOMÁTICO", "SEMI-AUTO FARMS", "GRANJAS SEMIAUTOMÁTICAS", "FARMES SEMI-AUTOMATIQUES", "FARM SEMI-OTOMATIS"),
                "farm_caminhao", "farm_lixeiro");
        grupo("\u25C9 " + T("COMBATE / PLAYER", "COMBAT / PLAYER", "COMBATE / JUGADOR", "COMBAT / JOUEUR", "TEMPUR / PEMAIN"),
                "aimbot", "noclip", "speed");
        grupo("\u25C9 " + T("VISUAL / ESP", "VISUAL / ESP", "VISUAL / ESP", "VISUEL / ESP", "VISUAL / ESP"),
                "linha_jogadores", "caixa_jogadores", "esqueleto_jogadores", "campo_visao");

        TextView aviso = texto(T("Demonstração visual: Funções teste.",
                "Visual demo: Test functions.", "Demostración visual: Funciones de prueba.",
                "Démonstration visuelle : Fonctions de test.", "Demo visual: Fungsi uji."), 10, SUB, false);
        aviso.setPadding(dp(4), dp(8), 0, dp(2));
        conteudo.addView(aviso);

        Switch tela = opcao(Lang.t(this, "Manter tela ligada", "Keep screen on", "Mantener pantalla encendida", "Garder l'écran allumé", "Layar tetap menyala"));
        tela.setOnCheckedChangeListener((btn, ligado) -> {
            avisarStatus(Lang.t(this, "Manter tela ligada", "Keep screen on", "Mantener pantalla encendida", "Garder l'écran allumé", "Layar tetap menyala"), ligado);
            if (ligado) lp.flags |= WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
            else lp.flags &= ~WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
            wm.updateViewLayout(root, lp);
        });
        conteudo.addView(tela);

                Button fechar = botao(T("Fechar tudo", "Close all", "Cerrar todo", "Tout fermer", "Tutup semua"));
        fechar.setOnClickListener(v -> {
            try {
                SharedPreferences spJogo = getSharedPreferences("jogo_cfg", MODE_PRIVATE);
                String pkg = spJogo.getString("pkg", "com.riorise.game");
                top.niunaijun.blackbox.BlackBoxCore.get().stopPackage(pkg, 0);
            } catch (Throwable ignored) {
            }
            stopForeground(true);
            stopSelf();
            android.os.Process.killProcess(android.os.Process.myPid());
        });

        conteudo.addView(linhaBotoes(8, fechar));

        LinearLayout.LayoutParams ppInit = new LinearLayout.LayoutParams(
                larguraPainelPx(), LinearLayout.LayoutParams.WRAP_CONTENT);
        ppInit.topMargin = dp(6);
        root.addView(panel, ppInit);

        lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = dp(10);
        lp.y = dp(16);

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
        if (screenCap != null) screenCap.stop();
        secHandler.removeCallbacks(revalidarLoop);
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
        boolean acessibilidadeAtiva() {
        String esperado = getPackageName() + "/" + FarmAccess.class.getName();
        int ligado = 0;
        try {
            ligado = Settings.Secure.getInt(getContentResolver(), Settings.Secure.ACCESSIBILITY_ENABLED);
        } catch (Settings.SettingNotFoundException ignored) {}
        if (ligado != 1) return false;
        String ativos = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (ativos == null) return false;
        TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter(':');
        splitter.setString(ativos);
        while (splitter.hasNext()) {
            if (splitter.next().equalsIgnoreCase(esperado)) return true;
        }
        return false;
    }
}
