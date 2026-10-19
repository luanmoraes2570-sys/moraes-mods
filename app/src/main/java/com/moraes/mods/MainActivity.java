package com.moraes.mods;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MainActivity extends Activity {
    static final int GREEN = 0xFF00FF78;
    static final int BG = 0xFF050A06;
    SharedPreferences sp;
    TextView status;

    int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        sp = getSharedPreferences("k", MODE_PRIVATE);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(24), dp(24), dp(24), dp(24));

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        LinearLayout.LayoutParams lpLogo = new LinearLayout.LayoutParams(dp(140), dp(140));
        lpLogo.gravity = Gravity.CENTER_HORIZONTAL;
        l.addView(logo, lpLogo);

        TextView title = new TextView(this);
        title.setText("> MORAES MODS_");
        title.setTextColor(GREEN);
        title.setTextSize(22);
        title.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(8), 0, dp(8));
        l.addView(title);

        status = new TextView(this);
        status.setTextColor(GREEN);
        status.setTextSize(15);
        status.setTypeface(Typeface.MONOSPACE);
        status.setGravity(Gravity.CENTER);
        l.addView(status);

        l.addView(btn("[1] Permitir acesso de uso",
                v -> startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))));
        l.addView(btn("[2] Permitir sobrepor apps",
                v -> startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())))));
        l.addView(btn("[3] Sem limite de bateria",
                v -> startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))));
        l.addView(btn("[4] Escolher o jogo", v -> pick()));
        l.addView(btn("[5] Iniciar vigia", v -> startVigia()));
        l.addView(btn("[6] ABRIR MENU FLUTUANTE", v -> openMenu()));
        l.addView(btn("Parar vigia", v -> {
            stopService(new Intent(this, KeeperService.class));
            Toast.makeText(this, "Vigia parado", Toast.LENGTH_SHORT).show();
        }));
        l.addView(btn("Fechar menu flutuante", v -> {
            stopService(new Intent(this, FloatingMenuService.class));
            Toast.makeText(this, "Menu fechado", Toast.LENGTH_SHORT).show();
        }));

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(BG);
        sv.addView(l);
        setContentView(sv);

        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        String pkg = sp.getString("pkg", null);
        status.setText("jogo: " + (pkg == null ? "(nenhum)" : sp.getString("label", pkg)));
    }

    Button btn(String t, View.OnClickListener c) {
        Button x = new Button(this);
        x.setText(t);
        x.setAllCaps(false);
        x.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        x.setTextColor(GREEN);
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFF0A140C);
        g.setStroke(dp(2), GREEN);
        g.setCornerRadius(dp(10));
        x.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        x.setLayoutParams(lp);
        x.setOnClickListener(c);
        return x;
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
                    onResume();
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

    void openMenu() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Ative a permissao [2] primeiro", Toast.LENGTH_LONG).show();
            return;
        }
        startForegroundService(new Intent(this, FloatingMenuService.class));
        Toast.makeText(this, "Menu aberto. Va para o jogo.", Toast.LENGTH_LONG).show();
    }
}
