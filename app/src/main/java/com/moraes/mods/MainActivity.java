package com.moraes.mods;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MainActivity extends Activity {
    // ===== EDITE AQUI: seus links =====
    static final String YOUTUBE_URL = "https://youtube.com/@moraes-mods?si=F9PZUVod4DH61NR9";
    static final String DISCORD_URL = "https://discord.gg/SrDyGZAM9W";
    static final String VERSAO = "1.0";
    // ==================================

    static final int ACCENT = 0xFFF44B33;
    static final int BG = 0xFF121212;
    static final int CARD = 0xFF262626;
    static final int TXT = 0xFFFFFFFF;
    static final int SUB = 0xFFB0B0B0;

    SharedPreferences sp;
    String chave = "";
    boolean mostrar = false;
    TextView jogoValor;

    int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    GradientDrawable shape(int fill, int stroke, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(radius);
        if (stroke != 0) g.setStroke(dp(2), stroke);
        return g;
    }

    TextView txt(String s, int size, int cor, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(cor);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    Button btn(String t, boolean cheio, View.OnClickListener c) {
        Button b = new Button(this);
        b.setText(t);
        b.setTextSize(13);
        b.setAllCaps(true);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextColor(TXT);
        b.setMinHeight(dp(52));
        b.setBackground(shape(cheio ? ACCENT : 0xFF161616, ACCENT, dp(14)));
        b.setOnClickListener(c);
        return b;
    }

    LinearLayout linha(int topDp, Button... bs) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < bs.length; i++) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) p.leftMargin = dp(10);
            r.addView(bs[i], p);
        }
        r.setLayoutParams(mw(topDp));
        return r;
    }

    LinearLayout.LayoutParams mw(int topDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(topDp);
        return p;
    }

    LinearLayout coluna() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(20), dp(24), dp(20), dp(32));
        return l;
    }

    void tela(LinearLayout l) {
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(BG);
        sv.setFillViewport(true);
        sv.addView(l);
        setContentView(sv);
    }

    LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(18), dp(10), dp(18), dp(10));
        c.setBackground(shape(CARD, 0xFF333333, dp(16)));
        return c;
    }

    LinearLayout item(String rotulo, String valor) {
        LinearLayout i = new LinearLayout(this);
        i.setOrientation(LinearLayout.VERTICAL);
        i.setPadding(0, dp(8), 0, dp(8));
        i.addView(txt(rotulo, 14, SUB, false));
        i.addView(txt(valor, 18, TXT, true));
        return i;
    }

    TextView secao(String s) {
        TextView t = txt(s, 14, ACCENT, true);
        t.setLetterSpacing(0.05f);
        t.setPadding(dp(4), dp(22), 0, 0);
        return t;
    }

    String nomeJogo() {
        String pkg = sp.getString("pkg", null);
        return pkg == null ? "(nenhum)" : sp.getString("label", pkg);
    }

    String mascara() {
        return mostrar ? chave : "\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022";
    }

    void abrirLink(String url) {
        if (url == null || url.isEmpty()) {
            Toast.makeText(this, "Link ainda não configurado", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            Toast.makeText(this, "Não foi possível abrir o link", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        sp = getSharedPreferences("k", MODE_PRIVATE);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        }
        String salva = sp.getString("key", null);
        if (salva != null && KeyCheck.diasRestantes(salva) >= 0) {
            chave = salva;
            mostrarPainel();
        } else {
            mostrarLogin(salva == null ? null : "Chave salva expirada ou inválida");
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!chave.isEmpty() && KeyCheck.diasRestantes(chave) < 0) {
            chave = "";
            sp.edit().remove("key").apply();
            mostrarLogin("Sua chave expirou");
            return;
        }
        if (jogoValor != null) jogoValor.setText(nomeJogo());
    }

    void mostrarLogin(String erro) {
        jogoValor = null;
        LinearLayout l = coluna();

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        LinearLayout.LayoutParams lpl = new LinearLayout.LayoutParams(dp(120), dp(120));
        lpl.gravity = Gravity.CENTER_HORIZONTAL;
        lpl.topMargin = dp(32);
        l.addView(logo, lpl);

        TextView t = txt("MORAES MODS", 28, ACCENT, true);
        t.setGravity(Gravity.CENTER);
        t.setLetterSpacing(0.2f);
        t.setPadding(0, dp(16), 0, 0);
        l.addView(t);

        TextView s = txt("ACESSO POR CHAVE", 13, SUB, false);
        s.setGravity(Gravity.CENTER);
        s.setLetterSpacing(0.3f);
        s.setPadding(0, dp(4), 0, dp(28));
        l.addView(s);

        final EditText campo = new EditText(this);
        campo.setHint("Cole sua chave aqui");
        campo.setHintTextColor(SUB);
        campo.setTextColor(TXT);
        campo.setSingleLine(true);
        campo.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        campo.setBackground(shape(CARD, 0, dp(14)));
        campo.setPadding(dp(18), dp(16), dp(18), dp(16));
        l.addView(campo, mw(0));

        final CheckBox salvar = new CheckBox(this);
        salvar.setText("Salvar acesso");
        salvar.setTextColor(SUB);
        salvar.setChecked(true);
        salvar.setButtonTintList(ColorStateList.valueOf(ACCENT));
        l.addView(salvar, mw(6));

        final TextView msg = txt(erro == null ? "" : erro, 14, ACCENT, true);
        msg.setGravity(Gravity.CENTER);
        l.addView(msg, mw(8));

        l.addView(linha(12, btn("ENTRAR", true, v -> {
            String k = campo.getText().toString().trim().toUpperCase();
            int d = KeyCheck.diasRestantes(k);
            if (d == KeyCheck.INVALID) {
                msg.setText("Chave inválida");
                return;
            }
            if (d == KeyCheck.EXPIRED) {
                msg.setText("Chave expirada");
                return;
            }
            chave = k;
            if (salvar.isChecked()) sp.edit().putString("key", k).apply();
            else sp.edit().remove("key").apply();
            mostrarPainel();
        })));

        l.addView(linha(14,
                btn("YOUTUBE", false, v -> abrirLink(YOUTUBE_URL)),
                btn("DISCORD", false, v -> abrirLink(DISCORD_URL))));

        tela(l);
    }

    void mostrarPainel() {
        mostrar = false;
        LinearLayout l = coluna();

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        LinearLayout.LayoutParams lpl = new LinearLayout.LayoutParams(dp(90), dp(90));
        lpl.gravity = Gravity.CENTER_HORIZONTAL;
        l.addView(logo, lpl);

        LinearLayout topo = new LinearLayout(this);
        topo.setOrientation(LinearLayout.HORIZONTAL);
        topo.setGravity(Gravity.CENTER_VERTICAL);
        final TextView chaveView = txt(mascara(), 16, TXT, true);
        final TextView ver = txt("VER", 15, ACCENT, true);
        ver.setPadding(dp(12), dp(8), 0, dp(8));
        ver.setOnClickListener(v -> {
            mostrar = !mostrar;
            chaveView.setText(mascara());
            ver.setText(mostrar ? "OCULTAR" : "VER");
        });
        topo.addView(chaveView, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        topo.addView(ver);
        l.addView(topo, mw(16));

        l.addView(secao("INFORMAÇÕES DA CHAVE"));
        LinearLayout c1 = card();
        c1.addView(item("Expiração", KeyCheck.dataExpiracao(chave)));
        c1.addView(item("Dias restantes", String.valueOf(KeyCheck.diasRestantes(chave))));
        c1.addView(item("Status", "Ativa"));
        l.addView(c1, mw(8));

        l.addView(secao("INFORMAÇÕES DO SOFTWARE"));
        LinearLayout c2 = card();
        c2.addView(item("Versão", VERSAO));
        LinearLayout ij = item("Jogo escolhido", nomeJogo());
        jogoValor = (TextView) ij.getChildAt(1);
        c2.addView(ij);
        l.addView(c2, mw(8));

        l.addView(linha(22, btn("ABRIR MENU FLUTUANTE", true, v -> abrirMenu())));
        l.addView(linha(10,
                btn("ESCOLHER JOGO", false, v -> pick()),
                btn("INICIAR VIGIA", false, v -> startVigia())));
        l.addView(linha(10,
                btn("PARAR VIGIA", false, v -> {
                    stopService(new Intent(this, KeeperService.class));
                    Toast.makeText(this, "Vigia parado", Toast.LENGTH_SHORT).show();
                }),
                btn("FECHAR MENU", false, v -> {
                    stopService(new Intent(this, FloatingMenuService.class));
                    Toast.makeText(this, "Menu fechado", Toast.LENGTH_SHORT).show();
                })));

        l.addView(secao("PERMISSÕES"));
        l.addView(linha(8,
                btn("USO", false, v -> startActivity(
                        new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))),
                btn("SOBREPOR", false, v -> startActivity(
                        new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:" + getPackageName())))),
                btn("BATERIA", false, v -> startActivity(
                        new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)))));

        l.addView(linha(18,
                btn("YOUTUBE", false, v -> abrirLink(YOUTUBE_URL)),
                btn("DISCORD", false, v -> abrirLink(DISCORD_URL))));

        l.addView(linha(10, btn("SAIR", false, v -> {
            sp.edit().remove("key").apply();
            chave = "";
            mostrarLogin(null);
        })));

        tela(l);
    }

    void pick() {
        PackageManager pm = getPackageManager();
        Intent i = new Intent(Intent.ACTION_MAIN);
        i.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = new ArrayList<>(pm.queryIntentActivities(i, 0));
        Collections.sort(apps, (a, c) -> a.loadLabel(pm).toString()
                .compareToIgnoreCase(c.loadLabel(pm).toString()));
        String[] names = new String[apps.size()];
        for (int n = 0; n < names.length; n++) names[n] = apps.get(n).loadLabel(pm).toString();
        new AlertDialog.Builder(this)
                .setTitle("Qual jogo manter aberto?")
                .setItems(names, (d, which) -> {
                    sp.edit().putString("pkg", apps.get(which).activityInfo.packageName)
                            .putString("label", names[which]).apply();
                    if (jogoValor != null) jogoValor.setText(nomeJogo());
                }).show();
    }

    void startVigia() {
        if (sp.getString("pkg", null) == null) {
            Toast.makeText(this, "Escolha o jogo primeiro", Toast.LENGTH_SHORT).show();
            return;
        }
        startForegroundService(new Intent(this, KeeperService.class));
        Toast.makeText(this, "Vigia iniciado", Toast.LENGTH_SHORT).show();
    }

    void abrirMenu() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Ative a permissão SOBREPOR primeiro", Toast.LENGTH_LONG).show();
            return;
        }
        startForegroundService(new Intent(this, FloatingMenuService.class));
        Toast.makeText(this, "Menu aberto. Vá para o jogo.", Toast.LENGTH_LONG).show();
    }
    }
