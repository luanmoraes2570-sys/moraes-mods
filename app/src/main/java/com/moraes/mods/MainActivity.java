package com.moraes.mods;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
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

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.function.Consumer;

public class MainActivity extends Activity {
    // ===== EDITE AQUI =====
    static final String API = "https://moraes-keys.luanmoraes2570.workers.dev";
    static final String YOUTUBE_URL = "https://youtube.com/@moraes-mods?si=F9PZUVod4DH61NR9";
    static final String DISCORD_URL = "https://discord.gg/SrDyGZAM9W";
    static final String DISCORD_URL2 = "https://discord.gg/8QKs8xRH6W";
    static final String VERSAO = "1.0";
    // ======================

    static final int ACCENT = 0xFFB46BFF;
    static final int BG = 0xFF000000;
    static final int CARD = 0xFF140E22;
    static final int TXT = 0xFFFFFFFF;
    static final int SUB = 0xFFB0B0B0;

    SharedPreferences sp;
    String chave = "";
    String vendedor = "-";
    String expira = "";
    int diasRestantes = 0;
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

    // ---------- servidor ----------
    String aparelho() {
        String id = Settings.Secure.getString(getContentResolver(), Settings.Secure.ANDROID_ID);
        return id == null ? "desconhecido" : id;
    }

    void verificar(final String key, final Consumer<JSONObject> depois) {
        new Thread(() -> {
            JSONObject r;
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(API + "/api/check").openConnection();
                c.setRequestMethod("POST");
                c.setConnectTimeout(10000);
                c.setReadTimeout(10000);
                c.setRequestProperty("Content-Type", "application/json");
                c.setRequestProperty("User-Agent", "MoraesMods/1.0");
                c.setDoOutput(true);
                JSONObject corpo = new JSONObject();
                corpo.put("key", key);
                corpo.put("device", aparelho());
                c.getOutputStream().write(corpo.toString().getBytes("UTF-8"));
                int code = c.getResponseCode();
                InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[2048];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                r = new JSONObject(out.toString("UTF-8"));
            } catch (Exception e) {
                r = new JSONObject();
                try {
                    r.put("ok", false);
                    r.put("error", "network");
                } catch (Exception ignored) {
                }
            }
            final JSONObject resultado = r;
            runOnUiThread(() -> {
                if (!isFinishing()) depois.accept(resultado);
            });
        }).start();
    }

    String msgErro(String e) {
        switch (e) {
            case "invalid": return "Chave inválida";
            case "revoked": return "Chave revogada";
            case "expired": return "Chave expirada";
            case "other_device": return "Essa chave já está em uso em outro aparelho";
            case "network": return "Sem conexão com o servidor";
            default: return "Não foi possível entrar";
        }
    }

    void aplicar(String key, JSONObject r) {
        chave = key;
        vendedor = r.optString("seller", "-");
        expira = r.optString("expires", "");
        diasRestantes = r.optInt("days", 0);
        sp.edit().putString("key", key).putString("seller", vendedor)
                .putString("exp", expira).apply();
    }

    int diasLocal(String exp) {
        try {
            return (int) ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(exp));
        } catch (Exception e) {
            return -1;
        }
    }

    String dataBonita(String exp) {
        try {
            return LocalDate.parse(exp).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        } catch (Exception e) {
            return exp;
        }
    }

    void sair() {
        stopService(new Intent(this, FloatingMenuService.class));
        sp.edit().remove("key").remove("seller").remove("exp").apply();
        chave = "";
        mostrarLogin(null);
    }

    // ---------- telas ----------
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        sp = getSharedPreferences("k", MODE_PRIVATE);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        final String salva = sp.getString("key", null);
        if (salva == null) {
            mostrarLogin(null);
            return;
        }
        mostrarCarregando();
        verificar(salva, r -> {
            if (r.optBoolean("ok")) {
                aplicar(salva, r);
                mostrarPainel();
                return;
            }
            String erro = r.optString("error", "");
            if (erro.equals("network")) {
                // sem internet: usa o ultimo vencimento conhecido
                String exp = sp.getString("exp", "");
                if (!exp.isEmpty() && diasLocal(exp) >= 0) {
                    chave = salva;
                    vendedor = sp.getString("seller", "-");
                    expira = exp;
                    diasRestantes = diasLocal(exp);
                    mostrarPainel();
                    return;
                }
            }
            sp.edit().remove("key").remove("seller").remove("exp").apply();
            mostrarLogin(msgErro(erro));
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!chave.isEmpty() && !expira.isEmpty() && diasLocal(expira) < 0) {
            stopService(new Intent(this, FloatingMenuService.class));
            sp.edit().remove("key").remove("seller").remove("exp").apply();
            chave = "";
            mostrarLogin("Sua chave expirou");
            return;
        }
        if (jogoValor != null) jogoValor.setText(nomeJogo());
    }

    void mostrarCarregando() {
        jogoValor = null;
        LinearLayout l = coluna();
        l.setGravity(Gravity.CENTER_HORIZONTAL);

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        LinearLayout.LayoutParams lpl = new LinearLayout.LayoutParams(dp(120), dp(120));
        lpl.gravity = Gravity.CENTER_HORIZONTAL;
        lpl.topMargin = dp(120);
        l.addView(logo, lpl);

        TextView t = txt("Verificando acesso...", 16, SUB, false);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(24), 0, 0);
        l.addView(t);

        tela(l);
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

        final Button entrar = btn("ENTRAR", true, null);
        entrar.setOnClickListener(v -> {
            final String k = campo.getText().toString().trim().toUpperCase();
            if (k.isEmpty()) {
                msg.setText("Cole sua chave");
                return;
            }
            entrar.setEnabled(false);
            msg.setText("Verificando...");
            verificar(k, r -> {
                entrar.setEnabled(true);
                if (!r.optBoolean("ok")) {
                    msg.setText(msgErro(r.optString("error", "")));
                    return;
                }
                aplicar(k, r);
                if (!salvar.isChecked()) sp.edit().remove("key").apply();
                mostrarPainel();
            });
        });
        l.addView(linha(12, entrar));

        l.addView(linha(14,
                btn("YOUTUBE", false, v -> abrirLink(YOUTUBE_URL)),
                btn("DISCORD", false, v -> abrirLink(DISCORD_URL))));
        l.addView(linha(10,
                btn("DISCORD 2", false, v -> abrirLink(DISCORD_URL2))));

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
        c1.addView(item("Vendedor", vendedor));
        c1.addView(item("Expiração", dataBonita(expira)));
        c1.addView(item("Dias restantes", String.valueOf(diasRestantes)));
        c1.addView(item("Status", "Ativa"));
        l.addView(c1, mw(8));

        l.addView(secao("INFORMAÇÕES DO SOFTWARE"));
        LinearLayout c2 = card();
        c2.addView(item("Versão", VERSAO));
        LinearLayout ij = item("Jogo escolhido", nomeJogo());
        jogoValor = (TextView) ij.getChildAt(1);
        c2.addView(ij);
        l.addView(c2, mw(8));

        l.addView(linha(22, btn("COMEÇAR JOGO", true, v -> {
            PackageManager pm = getPackageManager();
            Intent q = new Intent(Intent.ACTION_MAIN);
            q.addCategory(Intent.CATEGORY_LAUNCHER);
            for (ResolveInfo r : pm.queryIntentActivities(q, 0)) {
                String nome = r.loadLabel(pm).toString();
                if (nome.toLowerCase().replace(" ", "").contains("riorise")) {
                    sp.edit().putString("pkg", r.activityInfo.packageName)
                            .putString("label", nome).apply();
                    if (jogoValor != null) jogoValor.setText(nome);
                    break;
                }
            }
            String pkg = sp.getString("pkg", null);
            Intent i = pkg == null ? null : pm.getLaunchIntentForPackage(pkg);
            if (i == null) {
                Toast.makeText(this, "Rio Rise não encontrado", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Ative \"Permitir sobre outros apps\" e toque em COMEÇAR JOGO de novo",
                        Toast.LENGTH_LONG).show();
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())));
                return;
            }
            startForegroundService(new Intent(this, FloatingMenuService.class));
            startActivity(i);
        })));

        l.addView(linha(18,
                btn("YOUTUBE", false, v -> abrirLink(YOUTUBE_URL)),
                btn("DISCORD", false, v -> abrirLink(DISCORD_URL))));
        l.addView(linha(10,
                btn("DISCORD 2", false, v -> abrirLink(DISCORD_URL2))));

        l.addView(linha(10, btn("SAIR", false, v -> sair())));

        tela(l);
    }
    }
            
