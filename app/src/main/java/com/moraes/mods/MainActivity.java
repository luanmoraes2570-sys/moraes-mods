package com.moraes.mods;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Intent;
import android.content.Context;
import android.media.projection.MediaProjectionManager;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.ColorStateList; 
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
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
    static final String API = NativeSec.getApiBase();
    static final String YOUTUBE_URL = "https://youtube.com/@moraes-mods?si=F9PZUVod4DH61NR9";
    static final String DISCORD_URL = "https://discord.gg/SrDyGZAM9W";
    static final String DISCORD_URL2 = "https://discord.gg/8QKs8xRH6W";
    static final String LOJA_URL = "https://minhaloja-5hj6iftp.manus.space/";
    static final String VERSAO = BuildConfig.VERSION_NAME;
    static final String UPDATE_URL = "https://raw.githubusercontent.com/luanmoraes2570-sys/moraes-updates/main/versao.json";
    
    
    
    
    // ======================

       static final int ACCENT = 0xFF0099FF;
    static final int ACCENT2 = 0xFF00E5FF;
    static final int BG0 = 0xFF02040A;
    static final int BG1 = 0xFF050C1C;
    static final int BG2 = 0xFF0A1936;
    static final int CARD = 0xFF0A1429;
    static final int TXT = 0xFFFFFFFF;
    static final int SUB = 0xFF94A8C4;
    static final int OK = 0xFF00E676;
    

    SharedPreferences sp;
    String chave = "";
    String vendedor = "-";
    String expira = "";
    int diasRestantes = 0;
    boolean mostrar = false;
    TextView jogoValor;
    ObjectAnimator flutuar;

    boolean tempoOk = false;
    boolean jaAvancou = false;
    boolean verificandoSalva = false;
    JSONObject resultadoSalva = null;
    String salvaChave = null;

    // ---------- utilidades visuais ----------
    int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    GradientDrawable forma(int fill, int stroke, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(radius);
        if (stroke != 0) g.setStroke(Math.max(2, dp(1)), stroke);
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

    void gradiente(final TextView t) {
        t.post(() -> {
            float tw = t.getPaint().measureText(t.getText().toString());
            float x0 = (t.getWidth() - tw) / 2f;
            t.getPaint().setShader(new LinearGradient(x0, 0, x0 + tw, 0,
                    ACCENT, ACCENT2, Shader.TileMode.CLAMP));
            t.invalidate();
        });
    }

    void efeitoToque(View v) {
        v.setOnTouchListener((x, e) -> {
            switch (e.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    x.animate().scaleX(0.96f).scaleY(0.96f).setDuration(90).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    x.animate().scaleX(1f).scaleY(1f).setDuration(140).start();
                    break;
                default:
                    break;
            }
            return false;
        });
    }

    Button btn(String t, boolean cheio, final View.OnClickListener c) {
        Button b = new Button(this);
        b.setText(t);
        b.setTextSize(13);
        b.setAllCaps(true);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextColor(TXT);
        b.setLetterSpacing(0.05f);
        b.setMinHeight(dp(54));
        b.setStateListAnimator(null);
        if (cheio) {
            GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[]{0xFF0066FF, ACCENT2});
            g.setCornerRadius(dp(16));
            b.setBackground(g);
        } else {
            b.setBackground(forma(CARD, 0x99B46BFF, dp(16)));
        }
        efeitoToque(b);
        b.setOnClickListener(x -> {
            x.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            if (c != null) c.onClick(x);
        });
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
        l.setPadding(dp(20), dp(28), dp(20), dp(32));
        return l;
    }

    void entrada(LinearLayout l) {
        for (int i = 0; i < l.getChildCount(); i++) {
            View c = l.getChildAt(i);
            c.setAlpha(0f);
            c.setTranslationY(dp(24));
            c.animate().alpha(1f).translationY(0f)
                    .setStartDelay(60L * i).setDuration(380)
                    .setInterpolator(new DecelerateInterpolator()).start();
        }
    }

    void tela(LinearLayout l) {
        ScrollView sv = new ScrollView(this);
        sv.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{BG0, BG1, BG2}));
        sv.setFillViewport(true);
        sv.addView(l);
        setContentView(sv);
        entrada(l);
    }

    void pararFlutuar() {
        if (flutuar != null) {
            flutuar.cancel();
            flutuar = null;
        }
    }

    FrameLayout logoBrilho(int logoDp) {
        int caixa = logoDp + 90;
        FrameLayout f = new FrameLayout(this);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        g.setGradientRadius(dp(caixa) / 2f);
        g.setColors(new int[]{0x66B46BFF, 0x00B46BFF});
        f.setBackground(g);

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        f.addView(logo, new FrameLayout.LayoutParams(dp(logoDp), dp(logoDp), Gravity.CENTER));

        flutuar = ObjectAnimator.ofFloat(logo, "translationY", 0f, (float) -dp(7), 0f);
        flutuar.setDuration(2800);
        flutuar.setRepeatCount(ValueAnimator.INFINITE);
        flutuar.setInterpolator(new AccelerateDecelerateInterpolator());
        flutuar.start();

        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(caixa), dp(caixa));
        p.gravity = Gravity.CENTER_HORIZONTAL;
        f.setLayoutParams(p);
        return f;
    }

    LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(18), dp(10), dp(18), dp(10));
        c.setBackground(forma(CARD, 0x44B46BFF, dp(20)));
        return c;
    }

    View divisor() {
        View v = new View(this);
        v.setBackgroundColor(0x22B46BFF);
        v.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(1) / 2)));
        return v;
    }

    LinearLayout item(String rotulo, String valor) {
        LinearLayout i = new LinearLayout(this);
        i.setOrientation(LinearLayout.VERTICAL);
        i.setPadding(0, dp(10), 0, dp(10));
        i.addView(txt(rotulo, 13, SUB, false));
        i.addView(txt(valor, 18, TXT, true));
        return i;
    }

    TextView secao(String s) {
        TextView t = txt(s, 13, ACCENT, true);
        t.setLetterSpacing(0.12f);
        t.setPadding(dp(4), dp(24), 0, 0);
        return t;
    }

    String nomeJogo() {
        String pkg = sp.getString("pkg", null);
        return pkg == null ? Lang.t(this, "(nenhum)", "(none)", "(ninguno)", "(aucun)", "(tidak ada)") : sp.getString("label", pkg);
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
                 HttpURLConnection c = (HttpURLConnection) SecureEndpoint.validate(API + "/api/check").openConnection();
                c.setRequestMethod("POST");
                c.setConnectTimeout(10000);
                c.setReadTimeout(10000);
                c.setRequestProperty("Content-Type", "application/json");
                c.setRequestProperty("User-Agent", "MoraesMods/2.0");
                c.setDoOutput(true);
                JSONObject corpo = new JSONObject();
                corpo.put("key", key);
                corpo.put("device", aparelho());
                corpo.put("app_signature", SecurityCheck.getSignatureSha256(this));
                corpo.put("model", android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL);
                corpo.put("android", android.os.Build.VERSION.RELEASE);
                corpo.put("appVer", VERSAO);
                IntegrityCheck.attach(this, corpo);
                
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
           case "banned": return "Acesso bloqueado por alteração no app";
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
                String sess = r.optString("session", "");
        if (!sess.isEmpty()) sp.edit().putString("session", sess).apply();
        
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
        sp.edit().clear().apply();
        chave = "";
        mostrarLogin(null);
    }

    // ---------- ciclo de vida ----------
    String novaVersao = null;
    String linkUpdate = null;
    String novidadesUpdate = null;

    void checarUpdate(Runnable depois) {
        new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(UPDATE_URL + "?t=" + System.currentTimeMillis()).openConnection();
                c.setConnectTimeout(6000);
                c.setReadTimeout(6000);
                InputStream in = c.getInputStream();
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[2048];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                JSONObject j = new JSONObject(out.toString("UTF-8"));
                String v = j.optString("versao", "").trim();
                String l = j.optString("link", "").trim();
                if (!v.isEmpty() && !v.equals(VERSAO) && !l.isEmpty()) {
                    novaVersao = v;
                    linkUpdate = l;
                    novidadesUpdate = j.optString("novidades", "Nova versão disponível!");
                }
            } catch (Exception ignored) {
            }
            runOnUiThread(depois);
        }).start();
    }

    void mostrarAtualizacao() {
        pararFlutuar();
        jogoValor = null;
        LinearLayout l = coluna();

        l.addView(logoBrilho(110));

        TextView t = txt("ATUALIZAÇÃO DISPONÍVEL", 22, ACCENT2, true);
        t.setGravity(Gravity.CENTER);
        t.setLetterSpacing(0.12f);
        gradiente(t);
        l.addView(t);

        TextView sub = txt("VERSÃO " + VERSAO + "  \u2794  " + novaVersao, 13, SUB, true);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dp(8), 0, dp(20));
        l.addView(sub);

        LinearLayout c = card();
        c.addView(item("O QUE MUDOU", novidadesUpdate));
        l.addView(c, mw(0));

        final TextView status = txt("", 13, ACCENT2, true);
        status.setGravity(Gravity.CENTER);
        l.addView(status, mw(14));

        final Button[] bAtualizar = new Button[1];
        bAtualizar[0] = btn("ATUALIZAR AGORA", true, v -> {
            bAtualizar[0].setEnabled(false);
            status.setText("Iniciando download...");
            baixarEInstalar(linkUpdate, status, bAtualizar[0]);
        });
        l.addView(linha(14, bAtualizar[0]));

        tela(l);
    }

      void baixarEInstalar(final String urlApk, final TextView status, final Button botao) {
        new Thread(() -> {
            try {
                String atual = urlApk;
                HttpURLConnection c = null;
                for (int redir = 0; redir < 6; redir++) {
                    c = (HttpURLConnection) new URL(atual).openConnection();
                    c.setInstanceFollowRedirects(false);
                    c.setConnectTimeout(15000);
                    c.setReadTimeout(30000);
                    c.setRequestProperty("User-Agent", "Mozilla/5.0");
                    int code = c.getResponseCode();
                    if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                        atual = c.getHeaderField("Location");
                        c.disconnect();
                        continue;
                    }
                    break;
                }
                int total = c.getContentLength();
                InputStream in = c.getInputStream();
                java.io.File outFile = new java.io.File(getCacheDir(), "update.apk");
                java.io.FileOutputStream out = new java.io.FileOutputStream(outFile);
                byte[] buf = new byte[4096];
                int n;
                long baixado = 0;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                    baixado += n;
                                        final int pct = total > 0 ? (int) ((baixado * 100L) / total) : -1;
                    final long kb = baixado / 1024;
                    runOnUiThread(() -> status.setText(pct >= 0
                            ? "Baixando atualização: " + pct + "%"
                            : "Baixando atualização: " + kb + " KB"));
                }
                    
                out.flush();
                out.close();
                in.close();

                if (outFile.length() < 100000) {
                    throw new Exception("Arquivo incompleto");
                }

                runOnUiThread(() -> {
                    status.setText("Abrindo instalador...");
                    botao.setEnabled(true);
                    try {
                        Uri uri = Uri.parse("content://" + getPackageName() + ".apkprovider/update.apk");
                        Intent i = new Intent(Intent.ACTION_VIEW);
                        i.setDataAndType(uri, "application/vnd.android.package-archive");
                        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(i);
                    } catch (Exception e) {
                        status.setText("Erro ao abrir instalador. Abrindo link...");
                        abrirLink(urlApk);
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    status.setText("Falha ao baixar. Tentando pelo navegador...");
                    botao.setEnabled(true);
                    abrirLink(urlApk);
                });
            }
        }).start();
      }
                        

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        NativeSec.enforce(this);
        sp = getSharedPreferences("k", MODE_PRIVATE);
        getWindow().setStatusBarColor(BG0);
        getWindow().setNavigationBarColor(BG0);

        mostrarAbertura();

        verificandoSalva = true;
        checarUpdate(() -> {
            if (novaVersao != null) {
                verificandoSalva = false;
                avancar();
                return;
            }
            salvaChave = sp.getString("key", null);
            if (salvaChave != null) {
                verificar(salvaChave, r -> {
                    resultadoSalva = r;
                    verificandoSalva = false;
                    avancar();
                });
            } else {
                verificandoSalva = false;
                avancar();
            }
        });

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            tempoOk = true;
            avancar();
        }, 1300);
    }

    void avancar() {
        if (jaAvancou || !tempoOk || verificandoSalva || isFinishing()) return;
        jaAvancou = true;
        if (novaVersao != null) {
            mostrarAtualizacao();
            return;
        }
        if (salvaChave == null) {
            mostrarLogin(null);
            return;
        }
        JSONObject r = resultadoSalva;
        if (r != null && r.optBoolean("ok")) {
            aplicar(salvaChave, r);
            mostrarPainel();
            return;
        }
        String erro = r == null ? "network" : r.optString("error", "");
        if (erro.equals("network")) {
            String exp = sp.getString("exp", "");
            if (!exp.isEmpty() && diasLocal(exp) >= 0) {
                chave = salvaChave;
                vendedor = sp.getString("seller", "-");
                expira = exp;
                diasRestantes = diasLocal(exp);
                mostrarPainel();
                return;
            }
        }
        sp.edit().clear().apply();
        mostrarLogin(msgErro(erro));
    }
    

    @Override
    protected void onResume() {
        super.onResume();
        if (!chave.isEmpty() && !expira.isEmpty() && diasLocal(expira) < 0) {
            stopService(new Intent(this, FloatingMenuService.class));
            sp.edit().clear().apply();
            chave = "";
            mostrarLogin("Sua chave expirou");
            return;
        }
        if (jogoValor != null) jogoValor.setText(nomeJogo());
    }

    @Override
    protected void onDestroy() {
        pararFlutuar();
        super.onDestroy();
    }
        @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 9001) {
            Intent svc = new Intent(this, FloatingMenuService.class);
            if (resultCode == RESULT_OK && data != null) {
                svc.putExtra("proj_code", resultCode);
                svc.putExtra("proj_data", data);
            }
            startForegroundService(svc);
            instalarJogoEmbutido();
        }
    }

    // ---------- telas ----------
    void mostrarAbertura() {
        pararFlutuar();
        jogoValor = null;
        LinearLayout l = coluna();
        l.setGravity(Gravity.CENTER_HORIZONTAL);

        FrameLayout logo = logoBrilho(150);
        LinearLayout.LayoutParams pl = (LinearLayout.LayoutParams) logo.getLayoutParams();
        pl.topMargin = dp(110);
        logo.setScaleX(0.6f);
        logo.setScaleY(0.6f);
        logo.animate().scaleX(1f).scaleY(1f).setDuration(800)
                .setInterpolator(new OvershootInterpolator()).start();
        l.addView(logo);

        TextView t = txt("MORAES MODS", 28, ACCENT, true);
        t.setGravity(Gravity.CENTER);
        t.setLetterSpacing(0.2f);
        t.setPadding(0, dp(18), 0, 0);
        gradiente(t);
        l.addView(t);

        TextView s = txt("CARREGANDO...", 12, SUB, false);
        s.setGravity(Gravity.CENTER);
        s.setLetterSpacing(0.3f);
        s.setPadding(0, dp(10), 0, 0);
        l.addView(s);

        tela(l);
    }

    void mostrarLogin(String erro) {
        pararFlutuar();
        jogoValor = null;
        LinearLayout l = coluna();

        l.addView(logoBrilho(110));

        TextView t = txt("MORAES MODS", 28, ACCENT, true);
        t.setGravity(Gravity.CENTER);
        t.setLetterSpacing(0.2f);
        gradiente(t);
        l.addView(t);

        TextView s = txt(Lang.t(this, "ACESSO POR CHAVE", "LICENSE ACCESS", "ACCESO POR CLAVE", "ACCÈS PAR CLÉ", "AKSES LISENSI"), 12, SUB, false);
        s.setGravity(Gravity.CENTER);
        s.setLetterSpacing(0.3f);
        s.setPadding(0, dp(6), 0, dp(26));
        l.addView(s);

        final EditText campo = new EditText(this);
        campo.setHint(Lang.t(this, "Cole sua chave aqui", "Paste your key here", "Pega tu clave aquí", "Collez votre clé ici", "Tempel lisensi di sini"));
        campo.setHintTextColor(SUB);
        campo.setTextColor(TXT);
        campo.setSingleLine(true);
        campo.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        campo.setBackground(forma(CARD, 0x55B46BFF, dp(16)));
        campo.setPadding(dp(18), dp(16), dp(18), dp(16));
        campo.setOnFocusChangeListener((x, foco) ->
                campo.setBackground(forma(CARD, foco ? ACCENT : 0x55B46BFF, dp(16))));
        l.addView(campo, mw(0));

        final CheckBox salvar = new CheckBox(this);
        salvar.setText(Lang.t(this, "Salvar acesso", "Save access", "Guardar acceso", "Enregistrer l'accès", "Simpan akses"));
        salvar.setTextColor(SUB);
        salvar.setChecked(true);
        salvar.setButtonTintList(ColorStateList.valueOf(ACCENT));
        l.addView(salvar, mw(6));

        final TextView msg = txt(erro == null ? "" : erro, 14, ACCENT2, true);
        msg.setGravity(Gravity.CENTER);
        l.addView(msg, mw(8));

        final Button[] entrar = new Button[1];
        entrar[0] = btn(Lang.t(this, "ENTRAR", "SIGN IN", "ENTRAR", "SE CONNECTER", "MASUK"), true, v -> {
            final String k = campo.getText().toString().trim().toUpperCase();
            if (k.isEmpty()) {
                msg.setText(Lang.t(this, "Cole sua chave", "Paste your key", "Pega tu clave", "Collez votre clé", "Tempel lisensi"));
                return;
            }
            entrar[0].setEnabled(false);
            msg.setText(Lang.t(this, "Verificando...", "Checking...", "Verificando...", "Vérification...", "Memeriksa..."));
            verificar(k, r -> {
                entrar[0].setEnabled(true);
                if (!r.optBoolean("ok")) {
                    String err = r.optString("error", "");
                    if ("banned".equals(err) || "revoked".equals(err) || "expired".equals(err)) {
                        sp.edit().clear().apply();
                    }
                    msg.setText(msgErro(err));
                    return;
                }
                aplicar(k, r);
                if (!salvar.isChecked()) sp.edit().remove("key").apply();
                mostrarPainel();
            });
        });
        l.addView(linha(12, entrar[0]));

        l.addView(linha(14,
                btn("\u25B6 YOUTUBE", false, v -> abrirLink(YOUTUBE_URL)),
                btn("\uD83D\uDCAC DISCORD", false, v -> abrirLink(DISCORD_URL))));
        l.addView(linha(10,
                btn("\uD83D\uDCAC DISCORD 2", false, v -> abrirLink(DISCORD_URL2))));

        tela(l);
    }

    void mostrarPainel() {
        pararFlutuar();
        mostrar = false;
        LinearLayout l = coluna();

        l.addView(logoBrilho(84));

        LinearLayout langBar = new LinearLayout(this);
        langBar.setOrientation(LinearLayout.HORIZONTAL);
        langBar.setGravity(Gravity.CENTER);
        String[][] langs = {
            {"pt", "\uD83C\uDDE7\uD83C\uDDF7"},
            {"en", "\uD83C\uDDFA\uD83C\uDDF8"},
            {"es", "\uD83C\uDDEA\uD83C\uDDF8"},
            {"fr", "\uD83C\uDDEB\uD83C\uDDF7"},
            {"id", "\uD83C\uDDEE\uD83C\uDDE9"}
        };
        String curLang = Lang.get(this);
        for (final String[] lg : langs) {
            boolean act = curLang.equals(lg[0]);
            TextView tv = txt(lg[1], 18, TXT, act);
            tv.setPadding(dp(10), dp(6), dp(10), dp(6));
            tv.setBackground(forma(act ? 0x3300C8FF : 0x111E293B, act ? ACCENT : 0x33475569, dp(10)));
            tv.setOnClickListener(v -> { Lang.set(this, lg[0]); mostrarPainel(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.leftMargin = dp(4);
            lp.rightMargin = dp(4);
            langBar.addView(tv, lp);
        }
        l.addView(langBar, mw(10));

        LinearLayout topo = new LinearLayout(this);
        topo.setOrientation(LinearLayout.HORIZONTAL);
        topo.setGravity(Gravity.CENTER_VERTICAL);
        final TextView chaveView = txt(mascara(), 16, TXT, true);
        final TextView ver = txt(Lang.t(this, "VER", "SHOW", "VER", "VOIR", "LIHAT"), 15, ACCENT, true);
        ver.setPadding(dp(12), dp(8), 0, dp(8));
        ver.setOnClickListener(v -> {
            mostrar = !mostrar;
            chaveView.setText(mascara());
            ver.setText(mostrar ? Lang.t(this, "OCULTAR", "HIDE", "OCULTAR", "CACHER", "TUTUP") : Lang.t(this, "VER", "SHOW", "VER", "VOIR", "LIHAT"));
        });
        topo.addView(chaveView, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        topo.addView(ver);
        l.addView(topo, mw(4));

        LinearLayout hero = card();
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(dp(18), dp(22), dp(18), dp(22));
        TextView dias = txt(String.valueOf(diasRestantes), 56, TXT, true);
        dias.setGravity(Gravity.CENTER);
        gradiente(dias);
        hero.addView(dias);
        TextView rot = txt(diasRestantes == 1 ? Lang.t(this, "DIA RESTANTE", "DAY LEFT", "DÍA RESTANTE", "JOUR RESTANT", "SISA HARI") : Lang.t(this, "DIAS RESTANTES", "DAYS LEFT", "DÍAS RESTANTES", "JOURS RESTANTS", "SISA HARI"), 12, SUB, true);
        rot.setLetterSpacing(0.25f);
        rot.setGravity(Gravity.CENTER);
        hero.addView(rot);
        TextView chip = txt("\u25CF  " + Lang.t(this, "ATIVA", "ACTIVE", "ACTIVA", "ACTIVE", "AKTIF"), 12, OK, true);
        chip.setPadding(dp(14), dp(6), dp(14), dp(6));
        chip.setBackground(forma(0x224ADE80, 0x554ADE80, dp(20)));
        LinearLayout.LayoutParams pc = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pc.topMargin = dp(14);
        pc.gravity = Gravity.CENTER_HORIZONTAL;
        hero.addView(chip, pc);
        TextView exp = txt(Lang.t(this, "Expira em ", "Expires on ", "Expira el ", "Expire le ", "Berakhir ") + dataBonita(expira), 13, SUB, false);
        exp.setGravity(Gravity.CENTER);
        exp.setPadding(0, dp(12), 0, 0);
        hero.addView(exp);
        l.addView(hero, mw(14));

        l.addView(secao(Lang.t(this, "INFORMAÇÕES", "INFORMATION", "INFORMACIÓN", "INFORMATIONS", "INFORMASI")));
        LinearLayout c2 = card();
        c2.addView(item(Lang.t(this, "Vendedor", "Seller", "Vendedor", "Vendeur", "Penjual"), vendedor));
        c2.addView(divisor());
        c2.addView(item(Lang.t(this, "Versão", "Version", "Versión", "Version", "Versi"), VERSAO));
        c2.addView(divisor());
        LinearLayout ij = item(Lang.t(this, "Jogo escolhido", "Selected game", "Juego elegido", "Jeu choisi", "Game dipilih"), nomeJogo());
        jogoValor = (TextView) ij.getChildAt(1);
        c2.addView(ij);
        l.addView(c2, mw(8));

                l.addView(linha(22, btn("\u25B6  " + Lang.t(this, "COMEÇAR JOGO", "START GAME", "EMPEZAR JUEGO", "LANCER LE JEU", "MULAI GAME"), true, v -> {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Ative \"Permitir sobrepor a outros apps\"", Toast.LENGTH_LONG).show();
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())));
                return;
            }
                    MediaProjectionManager mpm = (MediaProjectionManager) getSystemService(Context.MEDIA_PROJECTION_SERVICE);
        if (mpm != null) {
            startActivityForResult(mpm.createScreenCaptureIntent(), 9001);
        } else {
            startForegroundService(new Intent(this, FloatingMenuService.class));
            instalarJogoEmbutido();
        }
                    
        })));

        l.addView(linha(14,
                btn("\uD83C\uDF10 " + Lang.t(this, "ÁREA DO CLIENTE", "CUSTOMER AREA", "ÁREA CLIENTE", "ESPACE CLIENT", "AREA PELANGGAN"), false, v -> abrirLink(API + "/cliente?key=" + android.net.Uri.encode(chave == null ? "" : chave))),
                btn("\uD83C\uDFAD SPOOF", true, v -> mostrarSpoof())));
        l.addView(linha(10,
                btn("GOOGLE", false, v -> abrirContasGoogle())));


        l.addView(linha(10, btn(Lang.t(this, "SAIR", "SIGN OUT", "SALIR", "QUITTER", "KELUAR"), false, v -> sair())));

        tela(l);
    }

    /** tela do Multi-Profile Spoofer (abre pelo botao SPOOF, do lado do DISCORD) */
    void mostrarSpoof() {
        pararFlutuar();
        mostrar = false;
        LinearLayout l = coluna();

        l.addView(logoBrilho(64));

        TextView t = txt("MULTI-PROFILE", 26, TXT, true);
        t.setGravity(Gravity.CENTER);
        gradiente(t);
        l.addView(t);

        TextView s = txt("spoofer de dispositivo", 12, SUB, false);
        s.setGravity(Gravity.CENTER);
        l.addView(s);

        LinearLayout bloco = card();
        SpoofUI.montar(this, bloco, () -> { });
        l.addView(bloco, mw(10));

        l.addView(linha(16, btn("\u2190 VOLTAR", false, v -> mostrarPainel())));

        tela(l);
    }
    /**
     * Instala o Google Play Services dentro do container virtual (se ainda nao existir).
     * E o que faz o botao "Entrar com Google" do jogo funcionar no clone.
     * Roda em thread separada — na primeira vez copia varios APKs do GMS e demora um pouco.
     */

    void abrirContasGoogle() {
        try {
            android.accounts.AccountManager am = android.accounts.AccountManager.get(this);
            android.accounts.Account[] contas = null;
            try { contas = am.getAccountsByType("com.google"); } catch (Throwable ignored) {}

            java.util.ArrayList<String> opcoes = new java.util.ArrayList<>();
            opcoes.add("+ " + Lang.t(this, "Adicionar conta Google", "Add Google account", "Añadir cuenta Google", "Ajouter un compte Google", "Tambah akun Google"));
            opcoes.add(Lang.t(this, "Ver contas Google do celular", "View Google accounts on device", "Ver cuentas Google del dispositivo", "Voir les comptes Google de l'appareil", "Lihat akun Google di perangkat"));
            if (contas != null) {
                for (android.accounts.Account ac : contas) {
                    if (ac != null && ac.name != null && !ac.name.isEmpty()) {
                        opcoes.add("G  " + ac.name);
                    }
                }
            }

            CharSequence[] items = opcoes.toArray(new CharSequence[0]);
            new android.app.AlertDialog.Builder(this)
                    .setTitle(Lang.t(this, "Contas Google", "Google Accounts", "Cuentas Google", "Comptes Google", "Akun Google"))
                    .setItems(items, (d, which) -> {
                        try {
                            if (which == 0) {
                                android.content.Intent it = new android.content.Intent(android.provider.Settings.ACTION_ADD_ACCOUNT);
                                it.putExtra(android.provider.Settings.EXTRA_ACCOUNT_TYPES, new String[]{"com.google"});
                                startActivity(it);
                            } else if (which == 1) {
                                android.content.Intent choose = android.accounts.AccountManager.newChooseAccountIntent(
                                        null, null, new String[]{"com.google"}, null, null, null, null);
                                startActivityForResult(choose, 9012);
                            } else {
                                Toast.makeText(this, items[which], Toast.LENGTH_SHORT).show();
                            }
                        } catch (Throwable e) {
                            Toast.makeText(this, "Não foi possível abrir contas do Google", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton(Lang.t(this, "FECHAR", "CLOSE", "CERRAR", "FERMER", "TUTUP"), null)
                    .show();
        } catch (Throwable e) {
            Toast.makeText(this, "Não foi possível abrir contas do Google", Toast.LENGTH_SHORT).show();
        }
    }

        void garantirGms() {
        try {
            var core = top.niunaijun.blackbox.BlackBoxCore.get();
            boolean suporte = core.isSupportGms();
            boolean instalado = core.isInstallGms(0);
            if (!suporte) {
                runOnUiThread(() -> Toast.makeText(this, "GMS: não suportado neste aparelho", Toast.LENGTH_LONG).show());
                return;
            }
            if (!instalado) {
                var res = core.installGms(0);
                boolean ok = res != null && res.success;
                String msg = ok ? "GMS instalado!" : "Falha GMS: " + (res != null ? res.msg : "null");
                runOnUiThread(() -> Toast.makeText(this, msg, Toast.LENGTH_LONG).show());
            } else {
                runOnUiThread(() -> Toast.makeText(this, "GMS: já instalado (user 0)", Toast.LENGTH_SHORT).show());
            }
        } catch (Throwable e) {
            runOnUiThread(() -> Toast.makeText(this, "Erro GMS: " + e.getMessage(), Toast.LENGTH_LONG).show());
        }
    }


                    void instalarJogoEmbutido() {
        var core = top.niunaijun.blackbox.BlackBoxCore.get();
        android.content.SharedPreferences sp = getSharedPreferences("jogo_cfg", MODE_PRIVATE);
        String pkgSalvo = sp.getString("pkg", null);
        String verSalva = sp.getString("jogo_ver", "");
        boolean precisaAtualizar = !VERSAO.equals(verSalva);

        // Atalho rápido: se já estiver instalado NA MESMA versão, abre direto sem demora
        if (!precisaAtualizar && pkgSalvo != null && core.isInstalled(pkgSalvo, 0)) {
            new Thread(() -> {
                garantirGms();
                runOnUiThread(() -> core.launchApk(pkgSalvo, 0));
            }).start();
            return;
        }

        // Primeira vez ou atualização: mostra aviso escuro e extrai/instala em segundo plano
        android.widget.LinearLayout boxLoad = new android.widget.LinearLayout(this);
        boxLoad.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        boxLoad.setGravity(android.view.Gravity.CENTER_VERTICAL);
        boxLoad.setBackgroundColor(0xFF101216);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        boxLoad.setPadding(pad, pad, pad, pad);

        android.widget.ProgressBar pb = new android.widget.ProgressBar(this);
        boxLoad.addView(pb);

        android.widget.TextView txtLoad = new android.widget.TextView(this);
        txtLoad.setText(precisaAtualizar ? Lang.t(this, "  Atualizando jogo embutido...", "  Updating built-in game...", "  Actualizando juego integrado...", "  Mise à jour du jeu intégré...", "  Memperbarui game bawaan...") : Lang.t(this, "  Preparando jogo pela primeira vez...", "  Preparing game for first launch...", "  Preparando juego por primera vez...", "  Préparation du jeu (1er lancement)...", "  Menyiapkan game pertama kali..."));
        txtLoad.setTextColor(0xFFFFFFFF);
        txtLoad.setTextSize(14);
        boxLoad.addView(txtLoad);

        final android.app.AlertDialog loading = new android.app.AlertDialog.Builder(this)
                .setView(boxLoad)
                .setCancelable(false)
                .show();

        new Thread(() -> {
            try {
                java.io.File outFile = new java.io.File(getCacheDir(), "jogo.apk");
                if (precisaAtualizar || !outFile.exists() || outFile.length() < 1000000) {
                    try (InputStream in = getAssets().open("jogo.apk");
                         java.io.FileOutputStream out = new java.io.FileOutputStream(outFile, false)) {
                        byte[] buf = new byte[8192];
                        int n;
                        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                    }
                }
                android.content.pm.PackageInfo info = getPackageManager()
                        .getPackageArchiveInfo(outFile.getAbsolutePath(), 0);
                if (info == null) {
                    runOnUiThread(() -> {
                        loading.dismiss();
                        Toast.makeText(this, "APK base inválido", Toast.LENGTH_LONG).show();
                    });
                    return;
                }
                String pkg = info.packageName;
                if (precisaAtualizar || !core.isInstalled(pkg, 0)) {
                    var res = core.installPackageAsUser(outFile, 0);
                    if (res == null || !res.success) {
                        String erro = (res != null && res.msg != null) ? res.msg : "Falha na sandbox";
                        runOnUiThread(() -> {
                            loading.dismiss();
                            new android.app.AlertDialog.Builder(this)
                                    .setTitle("Erro completo")
                                    .setMessage(erro)
                                    .setPositiveButton("OK", null).show();
                        });
                        return;
                    }
                }
                garantirGms();
                sp.edit().putString("pkg", pkg).putString("jogo_ver", VERSAO).apply();
                runOnUiThread(() -> {
                    loading.dismiss();
                    core.launchApk(pkg, 0);
                });
            } catch (Throwable e) {
                runOnUiThread(() -> {
                    loading.dismiss();
                    Toast.makeText(this, "Erro interno: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }

}
