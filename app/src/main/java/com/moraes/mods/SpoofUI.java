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
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/** Painel de spoof: mostra o dispositivo atual, gera novo, copia, aplica e limpa dados. */
public class SpoofUI {

    static final int ACCENT = 0xFF0099FF;
    static final int ACCENT2 = 0xFF00E5FF;
    static final int CARD = 0xFF0A1429;
    static final int TXT = 0xFFFFFFFF;
    static final int SUB = 0xFF94A8C4;
    static final int OK = 0xFF00E676;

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

    static TextView txt(Context c, String s, int size, int cor, boolean bold) {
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
        b.setTextSize(10);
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
        TextView r = txt(c, rotulo, 11, SUB, false);
        TextView v = txt(c, valor, 11, TXT, true);
        v.setGravity(Gravity.END);
        l.addView(r, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        l.addView(v, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.3f));
        return l;
    }

    public static void montar(final Context ctx, LinearLayout destino, final Runnable aoMudar) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(ctx, 10), dp(ctx, 10), dp(ctx, 10), dp(ctx, 10));
        card.setBackground(box(0xFF071224, 0x660099FF, dp(ctx, 14)));
        LinearLayout.LayoutParams pc = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pc.topMargin = dp(ctx, 8);
        destino.addView(card, pc);
        preencher(ctx, card, aoMudar);
    }

    static void preencher(final Context ctx, final LinearLayout card, final Runnable aoMudar) {
        card.removeAllViews();
        final Spoof.Perfil p = Spoof.atual(ctx);
        boolean tem = p.numero > 0;

        LinearLayout topo = new LinearLayout(ctx);
        topo.setOrientation(LinearLayout.HORIZONTAL);
        topo.setGravity(Gravity.CENTER_VERTICAL);
        TextView num = txt(ctx, "DISPOSITIVO #" + (tem ? p.numero : 0), 14, ACCENT2, true);
        num.setLetterSpacing(0.06f);
        TextView chip = txt(ctx, tem ? "\u25CF  PRONTO" : "\u25CB  VAZIO", 10, tem ? OK : SUB, true);
        chip.setGravity(Gravity.END);
        topo.addView(num, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        topo.addView(chip, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(topo);

        TextView quando = txt(ctx, tem ? "Gerado em " + p.data : "Toque em GERAR NOVO DISPOSITIVO", 10, SUB, false);
        quando.setPadding(0, dp(ctx, 3), 0, dp(ctx, 6));
        card.addView(quando);

        if (tem) {
            card.addView(item(ctx, "Aparelho", p.marca + " " + p.nome));
            card.addView(item(ctx, "Modelo", p.modelo));
            card.addView(item(ctx, "Android", p.android + " (SDK " + p.sdk + ")"));
            card.addView(item(ctx, "Android ID", Spoof.mascarado(p.androidId)));
            card.addView(item(ctx, "IMEI", Spoof.mascarado(p.imei)));
            card.addView(item(ctx, "MAC Wi-Fi", p.mac));
        }

        Button gerar = botao(ctx, "\uD83C\uDD95  GERAR NOVO DISPOSITIVO", true);
        gerar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Spoof.Perfil novo = Spoof.gerar(ctx);
                preencher(ctx, card, aoMudar);
                Toast.makeText(ctx, "Dispositivo #" + novo.numero + " gerado: " + novo.marca + " " + novo.nome,
                        Toast.LENGTH_SHORT).show();
                if (aoMudar != null) aoMudar.run();
            }
        });
        card.addView(linha(ctx, 8, gerar));

        Button ciclo = botao(ctx, "\u267B  CICLO P\u00D3S-BAN", false);
        ciclo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Spoof.Perfil novo = Spoof.gerar(ctx);
                preencher(ctx, card, aoMudar);
                if (aoMudar != null) aoMudar.run();
                Toast.makeText(ctx, "Novo dispositivo #" + novo.numero + " \u2014 abrindo dados do jogo",
                        Toast.LENGTH_SHORT).show();
                if (Spoof.pacoteJogo(ctx) == null) {
                    Toast.makeText(ctx, "Rio Rise n\u00E3o encontrado neste aparelho", Toast.LENGTH_LONG).show();
                    return;
                }
                Spoof.abrirDadosJogo(ctx);
            }
        });
        card.addView(linha(ctx, 6, ciclo));

        Button copiar = botao(ctx, "\uD83D\uDCCB  COPIAR", false);
        copiar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Spoof.Perfil atual = Spoof.atual(ctx);
                if (atual.numero <= 0) {
                    Toast.makeText(ctx, "Gere um dispositivo primeiro", Toast.LENGTH_SHORT).show();
                    return;
                }
                ClipboardManager cm = (ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("spoof", Spoof.textoCompleto(atual)));
                Toast.makeText(ctx, "Dados do dispositivo #" + atual.numero + " copiados", Toast.LENGTH_SHORT).show();
            }
        });

        Button espaco = botao(ctx, "\uD83E\uDDE9  ESPA\u00C7O VIRTUAL", false);
        espaco.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                List<String[]> clones = Spoof.clonesInstalados(ctx);
                if (clones.isEmpty()) {
                    Toast.makeText(ctx, "Nenhum espa\u00E7o virtual instalado \u2014 abrindo a Play Store",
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
                        public void onClick(View v) {
                            Spoof.abrirPacote(ctx, c[0]);
                        }
                    });
                    lista.addView(b);
                }
                dialogo(ctx, "ESPA\u00C7O VIRTUAL", lista);
            }
        });
        card.addView(linha(ctx, 6, copiar, espaco));

        boolean root = Spoof.temRoot();
        Button aplicar = botao(ctx, root ? "\u2705  APLICAR NO APARELHO" : "\uD83D\uDD12  APLICAR (PRECISA ROOT)", false);
        aplicar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Spoof.Perfil atual = Spoof.atual(ctx);
                if (atual.numero <= 0) {
                    Toast.makeText(ctx, "Gere um dispositivo primeiro", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (!Spoof.temRoot()) {
                    Toast.makeText(ctx, "Sem root o Android n\u00E3o deixa trocar o ID. Use ESPA\u00C7O VIRTUAL.",
                            Toast.LENGTH_LONG).show();
                    return;
                }
                boolean ok = Spoof.aplicarRoot(atual);
                Toast.makeText(ctx, ok ? "Android ID aplicado. Reinicie o jogo." : "N\u00E3o consegui aplicar (root negado)",
                        Toast.LENGTH_LONG).show();
            }
        });

        Button limpar = botao(ctx, "\uD83E\uDDF9  LIMPAR DADOS DO JOGO", false);
        limpar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (Spoof.pacoteJogo(ctx) == null) {
                    Toast.makeText(ctx, "Rio Rise n\u00E3o encontrado neste aparelho", Toast.LENGTH_LONG).show();
                    return;
                }
                if (Spoof.temRoot()) {
                    boolean ok = Spoof.limparDadosRoot(ctx);
                    Toast.makeText(ctx, ok ? "Dados do jogo limpos" : "N\u00E3o consegui limpar (root negado)",
                            Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(ctx, "Abrindo dados do jogo \u2014 toque em Armazenamento \u203A Limpar dados",
                            Toast.LENGTH_LONG).show();
                    Spoof.abrirDadosJogo(ctx);
                }
            }
        });
        card.addView(linha(ctx, 6, aplicar, limpar));

        TextView nota = txt(ctx, root
                ? "Root detectado: o ID novo pode ser gravado no sistema."
                : "Sem root: use um espa\u00E7o virtual para o jogo ver outro aparelho.", 9, SUB, false);
        nota.setPadding(0, dp(ctx, 6), 0, 0);
        card.addView(nota);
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
