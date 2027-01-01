package com.moraes.mods;

import android.app.Application;
import android.content.Context;
import android.util.Log;
import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.app.configuration.ClientConfiguration;
import top.niunaijun.blackbox.core.system.user.BUserManagerService;
import top.niunaijun.blackbox.core.system.pm.BPackageManagerService;

public class App extends Application {
    private static final String TAG = "MoraesModsApp";

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);
        try {
            BlackBoxCore.get().doAttachBaseContext(base, new ClientConfiguration() {
                @Override
                public String getHostPackageName() {
                    return base.getPackageName();
                }

                @Override
                public boolean isEnableDaemonService() {
                    return true;
                }

                @Override
                public boolean isEnableGms() {
                    return true;
                }
            });
        } catch (Throwable e) {
            Log.e(TAG, "Erro no doAttachBaseContext", e);
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        try {
            BlackBoxCore.get().doCreate();
        } catch (Throwable e) {
            Log.e(TAG, "Erro no doCreate", e);
        }
        if (BlackBoxCore.get().isServerProcess()) {
            try {
                BUserManagerService.get().systemReady();
            } catch (Throwable e) {
                Log.e(TAG, "Erro no BUserManagerService.systemReady", e);
            }
            try {
                BPackageManagerService.get().systemReady();
            } catch (Throwable e) {
                Log.e(TAG, "Erro no BPackageManagerService.systemReady", e);
            }
            // Roda em segundo plano para nao travar a tela inicial do app.
            new Thread(() -> {
                try {
                    if (BlackBoxCore.get().isSupportGms() && !BlackBoxCore.get().isInstallGms(0)) {
                        BlackBoxCore.get().installGms(0);
                        Log.i(TAG, "GMS instalado no container");
                    }
                } catch (Throwable e) {
                    Log.e(TAG, "Erro no installGms", e);
                }
            }).start();
        }
    }
}
