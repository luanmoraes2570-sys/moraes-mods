package com.moraes.mods;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;

public class KeeperService extends Service {
    static final long INTERVALO = 30_000; // confere a cada 30 segundos
    Handler h = new Handler(Looper.getMainLooper());
    PowerManager.WakeLock wl;

    Runnable loop = new Runnable() {
        @Override
        public void run() {
            check();
            h.postDelayed(this, INTERVALO);
        }
    };

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        NotificationChannel ch = new NotificationChannel("keeper", "Vigia do jogo",
                NotificationManager.IMPORTANCE_LOW);
        getSystemService(NotificationManager.class).createNotificationChannel(ch);
        Notification n = new Notification.Builder(this, "keeper")
                .setContentTitle("Moraes Mods: vigia ativo")
                .setContentText("Mantendo o jogo aberto")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .build();
        startForeground(1, n);

        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        if (wl == null) {
            wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "moraesmods:wl");
            wl.acquire();
        }
        h.removeCallbacks(loop);
        h.post(loop);
        return START_STICKY;
    }

    void check() {
        String pkg = getSharedPreferences("k", MODE_PRIVATE).getString("pkg", null);
        if (pkg == null) return;
        if (!estaNaFrente(pkg)) {
            Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
            if (i != null) {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try { startActivity(i); } catch (Exception ignored) { }
            }
        }
    }

    boolean estaNaFrente(String pkg) {
        UsageStatsManager um = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
        long agora = System.currentTimeMillis();
        UsageEvents ev = um.queryEvents(agora - 6 * 3600_000L, agora);
        UsageEvents.Event e = new UsageEvents.Event();
        String atual = null;
        while (ev.hasNextEvent()) {
            ev.getNextEvent(e);
            if (e.getEventType() == UsageEvents.Event.ACTIVITY_RESUMED) {
                atual = e.getPackageName();
            } else if (e.getEventType() == UsageEvents.Event.ACTIVITY_PAUSED
                    && e.getPackageName().equals(atual)) {
                atual = null;
            }
        }
        return pkg.equals(atual);
    }

    @Override
    public void onDestroy() {
        h.removeCallbacks(loop);
        if (wl != null && wl.isHeld()) wl.release();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}
