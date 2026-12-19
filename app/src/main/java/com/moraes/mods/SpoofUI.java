package com.moraes.mods;

import android.app.*;
import android.content.*;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;

public class SpoofUI {
    static TextView statusTxt, infoTxt;

    public static void montar(final Context c, LinearLayout dest, final Runnable cb) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(24, 24, 24, 24);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF071224);
        bg.setCornerRadius(28);
        bg.setStroke(2, 0x660099FF);
        box.setBackground(bg);

        statusTxt = new TextView(c);
        statusTxt.setTextColor(0xFF00E5FF);
        statusTxt.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(statusTxt);

        infoTxt = new TextView(c);
        infoTxt.setTextColor(0xFFFFFFFF);
        infoTxt.setPadding(0, 12, 0, 20);
        box.addView(infoTxt);

        Button bAutoLs = criarBtn(c, "AUTO LSPOSED", 0x330099FF);
        bAutoLs.setOnClickListener(v -> ativarAuto(c, false, cb));
        box.addView(bAutoLs);

        Button bAutoRt = criarBtn(c, "AUTO ROOT", 0xFF0A1429);
        bAutoRt.setOnClickListener(v -> ativarAuto(c, true, cb));
        box.addView(bAutoRt);

        Button bRest = criarBtn(c, "RESTAURAR", 0xFF0A1429);
        bRest.setOnClickListener(v -> new Thread(() -> Spoof.restaurar(c, s -> {})).start());
        box.addView(bRest);

        dest.addView(box);
        atualizarTela(c);
    }

    static void ativarAuto(Context c, boolean usarRoot, Runnable cb) {
        Spoof.Perfil p = Spoof.gerar(c);
        atualizarTela(c);
        new Thread(() -> {
            if (usarRoot && Spoof.temRoot()) Spoof.aplicarSistema(c, p, s -> {});
            else Spoof.gravarParaHook(c, p, s -> {});
        }).start();
        Toast.makeText(c, (usarRoot ? "Root: " : "LSPosed: ") + p.modelo, Toast.LENGTH_SHORT).show();
        if (cb != null) cb.run();
    }

    static void atualizarTela(Context c) {
        Spoof.Perfil p = Spoof.atual(c);
        statusTxt.setText("PERFIL #" + p.numero);
        infoTxt.setText(p.numero > 0 ? p.fabricante + " " + p.modelo + "\nSerial: " + p.serial + "\nID: " + p.androidId : "Toque em um modo auto");
    }

    static Button criarBtn(Context c, String t, int cor) {
        Button b = new Button(c);
        b.setText(t);
        b.setTextColor(0xFFFFFFFF);
        b.setBackgroundColor(cor);
        return b;
    }
}
