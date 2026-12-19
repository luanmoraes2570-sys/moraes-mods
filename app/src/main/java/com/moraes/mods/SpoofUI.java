package com.moraes.mods;

import android.app.AlertDialog;
import android.app.Service;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/**
 * Painel do Multi-Profile Spoofer.
 *
 * Mostra as 5 camadas (build.prop / serial / android_id / GAID / IMEI+MAC) e
 * deixa escolher o modelo real, gerar, aplicar no sistema ou em modo stealth.
 */
public class SpoofUI {

    static final int ACCENT = 0xFF0099FF;
    static final int ACCENT2 = 0xFF00E5FF;
    static final int CARD = 0xFF0A1429;
    static final int TXT = 0xFFFFFFFF;
    static final int SUB = 0xFF94A8C4;
    static final int OK = 0xFF00E676;
    static final int WARN = 0xFFFFB74D;
    static final int MONO_BG = 0xFF071224;

    static int dp(Context c, int v) {
        return (int) (v * c.getResources().getDisplayMetrics().density);
    }

    static GradientDrawable box(int fill, int stroke, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(radius);
        if (stroke != 0) g.setStroke(2, stroke);
        return g;
    }

    static TextView txt(Context c, String s, float size, int cor, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(cor);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    static Button botao(Context c, String s, boolean destaque) {
        Button b = new Button(c);
        b.setText(s);
        b.setAllCaps(true);
        b.setTextSize(9.5f);
        b.setTextColor(TXT);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setMinHeight(dp(c, 40));
        b.setMinimumHeight(dp(c, 40));
        b.setStateListAnimator(null);
        b.setPadding(dp(c, 2), 0, dp(c, 2), 0);
        b.setBackground(box(destaque ? 0x330099FF : CARD, destaque ? ACCENT : 0x660099FF, dp(c, 12)));
        return b;
    }

    static LinearLayout linha(Context c, int topDp, View... vs) {
        LinearLayout r = new LinearLayout(c);
        r.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < vs.length; i++) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) p.leftMargin = dp(c, 6);
            r.addView(vs[i], p);
        }
        LinearLayout.LayoutParams pr = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pr.topMargin = dp(c, topDp);
        r.setLayoutParams(pr);
        return r;
    }

    static LinearLayout item(Context c, String rotulo, String valor) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setPadding(0, dp(c, 3), 0, dp(c, 3));
        TextView r = txt(c, rotulo, 10, SUB, false);
        TextView v = txt(c, valor, 10, TXT, true);
        v.setGravity(Gravity.END);
        v.setMaxLines(1);
        l.addView(r, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        l.addView(v, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.4f));
        return l;
    }

    static TextView secao(Context c, String s) {
        TextView t = txt(c, s.toUpperCase(), 10, ACCENT2, true);
        t.setLetterSpacing(0.12f);
        t.setPadding(dp(c, 4), dp(c, 14), 0, dp(c, 4));
        return t;
    }

    /* ================================================================== */

    static LinearLayout cardSpoof;
    static LinearLayout cardLog;
    static TextView logView;
    static final StringBuilder LOG = new StringBuilder();
    static Button bRot;

    public static void montar(final Context ctx, LinearLayout destino, final Runnable aoMudar) {
        LOG.setLength(0);

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(ctx, 10), dp(ctx, 10), dp(ctx, 10), dp(ctx, 10));
        card.setBackground(box(MONO_BG, 0x660099FF, dp(ctx, 14)));
        LinearLayout.LayoutParams pc = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pc.topMargin = dp(ctx, 8);
        destino.addView(card, pc);

        cardSpoof = card;

        LinearLayout cardL = new LinearLayout(ctx);
        cardL.setOrientation(LinearLayout.VERTICAL);
        cardL.setPadding(dp(ctx, 10), dp(ctx, 8), dp(ctx, 10), dp(ctx, 8));
        cardL.setBackground(box(0xFF050C18, 0x330099FF, dp(ctx, 12)));
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pl.topMargin = dp(ctx, 8);
        destino.addView(cardL, pl);
        cardLog = cardL;

        logView = txt(ctx, "pronto.", 9, SUB, false);
        logView.setTypeface(Typeface.MONOSPACE);
        logView.setPadding(0, dp(ctx, 4), 0, dp(ctx, 4));
        cardL.addView(logView);

        preencher(ctx, aoMudar);
    }

    static void log(String s) {
        LOG.append(Spoof.hora2()).append("  ").append(s).append('\n');
        if (logView != null) logView.setText(LOG.toString());
    }

    static void preencher(final Context ctx, final Runnable aoMudar) {
        cardSpoof.removeAllViews();
        final Spoof.Perfil p = Spoof.atual(ctx);
        final boolean tem = p.numero > 0;
        final boolean root = Spoof.temRoot();

        /* ---------- topo ---------- */
        LinearLayout topo = new LinearLayout(ctx);
        topo.setOrientation(LinearLayout.HORIZONTAL);
        topo.setGravity(Gravity.CENTER_VERTICAL);
        TextView num = txt(ctx, "DISPOSITIVO #" + (tem ? p.numero : 0), 14, ACCENT2, true);
        num.setLetterSpacing(0.06f);
        TextView chip = txt(ctx, tem ? "\u25CF  PRONTO" : "\u25CB  VAZIO", 10, tem ? OK : SUB, true);
        chip.setGravity(Gravity.END);
        topo.addView(num, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        topo.addView(chip, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        cardSpoof.addView(topo);

        TextView quando = txt(ctx, tem
                ? "Gerado em " + p.data
                : "Toque em GERAR NOVO DISPOSITIVO", 9, SUB, false);
        quando.setPadding(0, dp(ctx, 3), 0, dp(ctx, 4));
        cardSpoof.addView(quando);

        /* ---------- camadas ---------- */
        if (tem) {
            cardSpoof.addView(secao(ctx, "1 \u00B7 build.prop"));

            LinearLayout c1 = new LinearLayout(ctx);
            c1.setOrientation(LinearLayout.VERTICAL);
            c1.addView(item(ctx, "Marca", p.marca));
            c1.addView(item(ctx, "Fabricante", p.fabricante));
            c1.addView(item(ctx, "Modelo", p.modelo + "  \u00B7  " + p.nome));
            c1.addView(item(ctx, "Device", p.device));
            c1.addView(item(ctx, "Product", p.produto));
            c1.addView(item(ctx, "Board", p.board));
            c1.addView(item(ctx, "Hardware", p.hardware));
            c1.addView(item(ctx, "Android", p.android + "  (SDK " + p.sdk + ")"));
            c1.addView(item(ctx, "Build ID", p.buildId));
            c1.addView(item(ctx, "Incremental", p.incremental));
            c1.addView(item(ctx, "Patch", p.patch));
            c1.addView(item(ctx, "Density", p.density + " dpi"));

            TextView fp = txt(ctx, p.fingerprint, 8.5f, SUB, false);
            fp.setTypeface(Typeface.MONOSPACE);
            fp.setPadding(0, dp(ctx, 4), 0, 0);
            c1.addView(fp);
            cardSpoof.addView(c1);

            cardSpoof.addView(secao(ctx, "2 \u00B7 serial"));
            cardSpoof.addView(item(ctx, "ro.serialno", p.serial));

            cardSpoof.addView(secao(ctx, "3 \u00B7 android_id"));
            cardSpoof.addView(item(ctx, "settings_ssaid", p.androidId));

            cardSpoof.addView(secao(ctx, "4 \u00B7 GAID"));
            cardSpoof.addView(item(ctx, "Advertising ID", Spoof.mascarado(p.gaid)));

            cardSpoof.addView(secao(ctx, "5 \u00B7 IMEI / MAC"));
            cardSpoof.addView(item(ctx, "IMEI", Spoof.mascarado(p.imei)));
            cardSpoof.addView(item(ctx, "MAC Wi-Fi", p.mac));

            TextView props = txt(ctx, "\u2713 " + p.props.size() + " propriedades no perfil",
                    9, OK, false);
            props.setPadding(0, dp(ctx, 8), 0, 0);
            cardSpoof.addView(props);
        }

        /* ---------- botoes ---------- */
        Button gerar = botao(ctx, "\uD83C\uDD95  GERAR NOVO", true);
        gerar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Spoof.Perfil novo = Spoof.gerar(ctx);
                preencher(ctx, aoMudar);
                log("dispositivo #" + novo.numero + " \u2192 " + novo.marca + " " + novo.nome);
                Toast.makeText(ctx, "#" + novo.numero + "  " + novo.fabricante + " " + novo.modelo,
                        Toast.LENGTH_SHORT).show();
            }
        });

        Button escolher = botao(ctx, "\uD83C\uDF9B  ESCOLHER MODELO", false);
        escolher.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialogoModelos(ctx, aoMudar);
            }
        });
        cardSpoof.addView(linha(ctx, 10, gerar, escolher));

        Button aplicar = botao(ctx, root
                ? "\u2705  APLICAR NO SISTEMA"
                : "\uD83D\uDD12  APLICAR (PRECISA ROOT)", false);
        aplicar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!Spoof.temPerfil(ctx)) {
                    Toast.makeText(ctx, "Gere um dispositivo primeiro", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (!Spoof.temRoot()) {
                    Toast.makeText(ctx, "Sem root o Android nao deixa trocar o ID",
                            Toast.LENGTH_LONG).show();
                    return;
                }
                log("aplicando no sistema (resetprop)...");
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        Spoof.aplicarSistema(ctx, Spoof.atual(ctx), new Spoof.Log() {
                            @Override
                            public void linha(final String s) {
                                if (ctx instanceof android.app.Activity) {
                                    ((android.app.Activity) ctx).runOnUiThread(
                                            new Runnable() {
                                                @Override
                                                public void run() { log(s); }
                                            });
                                } else {
                                    log(s);
                                }
                            }
                        });
                    }
                }).start();
            }
        });

        Button stealth = botao(ctx, "\uD83E\uDD77  MODO STEALTH", false);
        stealth.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!Spoof.temPerfil(ctx)) {
                    Toast.makeText(ctx, "Gere um dispositivo primeiro", Toast.LENGTH_SHORT).show();
                    return;
                }
                log("gravando perfil pro modulo...");
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        Spoof.gravarParaHook(ctx, Spoof.atual(ctx), new Spoof.Log() {
                            @Override
                            public void linha(final String s) {
                                if (ctx instanceof android.app.Activity) {
                                    ((android.app.Activity) ctx).runOnUiThread(new Runnable() {
                                        @Override
                                        public void run() { log(s); }
                                    });
                                } else {
                                    log(s);
                                }
                            }
                        });
                    }
                }).start();
                Toast.makeText(ctx, "Ative o modulo no LSPosed (escopo: Rio Rise)",
                        Toast.LENGTH_LONG).show();
            }
        });
        cardSpoof.addView(linha(ctx, 6, aplicar, stealth));

        bRot = botao(ctx, "\u23F1  ROT " + Spoof.textoRotacao(ctx), false);
        bRot.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int m = Spoof.rotacao(ctx);
                int novo = m == 0 ? 30 : (m == 30 ? 60 : (m == 60 ? 15 : 0));
                Spoof.definirRotacao(ctx, novo);
                bRot.setText("\u23F1  ROT " + (novo == 0 ? "OFF" : novo + "min"));
                Toast.makeText(ctx, novo == 0
                        ? "Rotacao desligada"
                        : "Troca sozinho a cada " + novo + " min", Toast.LENGTH_SHORT).show();
            }
        });

        Button copiar = botao(ctx, "\uD83D\uDCCB  COPIAR", false);
        copiar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Spoof.Perfil atual = Spoof.atual(ctx);
                if (atual.numero <= 0) {
                    Toast.makeText(ctx, "Gere um dispositivo primeiro", Toast.LENGTH_SHORT).show();
                    return;
                }
                ClipboardManager cm = (ClipboardManager)
                        ctx.getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("spoof",
                        Spoof.textoCompleto(atual)));
                Toast.makeText(ctx, "Perfil #" + atual.numero + " copiado",
                        Toast.LENGTH_SHORT).show();
            }
        });
        cardSpoof.addView(linha(ctx, 6, bRot, copiar));

        Button restaurar = botao(ctx, "\u21A9  RESTAURAR ORIGINAL", false);
        restaurar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                log("restaurando...");
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        Spoof.restaurar(ctx, new Spoof.Log() {
                            @Override
                            public void linha(final String s) {
                                if (ctx instanceof android.app.Activity) {
                                    ((android.app.Activity) ctx).runOnUiThread(new Runnable() {
                                        @Override
                                        public void run() { log(s); }
                                    });
                                } else {
                                    log(s);
                                }
                            }
                        });
                        if (ctx instanceof android.app.Activity) {
                            ((android.app.Activity) ctx).runOnUiThread(new Runnable() {
                                @Override
                                public void run() { preencher(ctx, aoMudar); }
                            });
                        }
                    }
                }).start();
            }
        });

        Button limpar = botao(ctx, "\uD83E\uDDF9  LIMPAR DADOS", false);
        limpar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (Spoof.pacoteJogo(ctx) == null) {
                    Toast.makeText(ctx, "Rio Rise nao encontrado", Toast.LENGTH_LONG).show();
                    return;
                }
                if (Spoof.temRoot()) {
                    boolean ok = Spoof.limparDadosRoot(ctx);
                    Toast.makeText(ctx, ok ? "Dados do jogo limpos" : "Root negado",
                            Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(ctx, "Abrindo dados \u2014 toque em Limpar dados",
                            Toast.LENGTH_LONG).show();
                    Spoof.abrirDadosJogo(ctx);
                }
            }
        });
        cardSpoof.addView(linha(ctx, 6, restaurar, limpar));

        Button espaco = botao(ctx, "\uD83E\uDDE9  ESPA\u00C7O VIRTUAL", false);
        espaco.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                List<String[]> clones = Spoof.clonesInstalados(ctx);
                if (clones.isEmpty()) {
                    Toast.makeText(ctx, "Nenhum espaco virtual \u2014 abrindo Play Store",
                            Toast.LENGTH_LONG).show();
                    Spoof.abrirPlayStore(ctx, "Parallel Space");
                    return;
                }
                if (clones.size() == 1) {
                    Spoof.abrirPacote(ctx, clones.get(0)[0]);
                    return;
                }
                LinearLayout lista = new LinearLayout(ctx);
                lista.setOrientation(LinearLayout.VERTICAL);
                lista.setPadding(dp(ctx, 12), dp(ctx, 8), dp(ctx, 12), dp(ctx, 8));
                for (final String[] c : clones) {
                    Button b = botao(ctx, c[1], false);
                    b.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) { Spoof.abrirPacote(ctx, c[0]); }
                    });
                    lista.addView(b);
                }
                dialogo(ctx, "ESPA\u00C7O VIRTUAL", lista);
            }
        });
        cardSpoof.addView(linha(ctx, 6, espaco));

        TextView nota = txt(ctx, root
                ? "Root OK \u2014 APLICAR grava no sistema (resetprop) e STEALTH grava no processo do jogo."
                : "Sem root: use ESPA\u00C7O VIRTUAL ou o modo STEALTH com LSPosed.",
                8.5f, SUB, false);
        nota.setPadding(0, dp(ctx, 8), 0, 0);
        cardSpoof.addView(nota);
    }

    /* ================================================================== */

    static void dialogoModelos(final Context ctx, final Runnable aoMudar) {
        LinearLayout lista = new LinearLayout(ctx);
        lista.setOrientation(LinearLayout.VERTICAL);
        lista.setPadding(dp(ctx, 8), dp(ctx, 4), dp(ctx, 8), dp(ctx, 4));

        for (int i = 0; i < Spoof.MODELOS.length; i++) {
            final int indice = i;
            Spoof.Modelo m = Spoof.MODELOS[i];
            Button b = botao(ctx, m.manufacturer + "  " + m.modelo + "\n"
                    + m.nome + "  \u00B7  Android " + m.android, false);
            b.setTextSize(9);
            b.setAllCaps(false);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Spoof.Perfil novo = Spoof.gerar(ctx, indice);
                    preencher(ctx, aoMudar);
                    log("modelo escolhido: " + novo.fabricante + " " + novo.modelo);
                }
            });
            lista.addView(b);
        }

        ScrollView sv = new ScrollView(ctx);
        sv.addView(lista);
        dialogo(ctx, "ESCOLHER MODELO REAL", sv);
    }

    static void dialogo(Context ctx, String titulo, View corpo) {
        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle(titulo);
        b.setView(corpo);
        b.setNegativeButton("FECHAR", null);
        AlertDialog d = b.create();
        if (ctx instanceof Service && d.getWindow() != null) {
            d.getWindow().setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY);
        }
        d.show();
    }
}
