package com.moraes.mods;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.ComponentName;
import android.content.Context;
import android.graphics.Path;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.accessibility.AccessibilityEvent;

public class FarmAccess extends AccessibilityService {

    private static FarmAccess instance;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Não precisa processar eventos de texto/janela
    }

    @Override
    public void onInterrupt() {
        instance = null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        instance = null;
    }

    // Verifica se o serviço está ativado nas configurações do Android/BlackBox
    public static boolean isEnabled(Context context) {
        ComponentName expected = new ComponentName(context, FarmAccess.class);
        String enabledServices = Settings.Secure.getString(
                context.getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        );
        if (enabledServices == null) return false;

        TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter(':');
        splitter.setString(enabledServices);
        while (splitter.hasNext()) {
            ComponentName enabled = ComponentName.unflattenFromString(splitter.next());
            if (enabled != null && enabled.equals(expected)) {
                return true;
            }
        }
        return false;
    }

    // Executa um toque simples na coordenada (x, y)
    public static void click(int x, int y) {
        if (instance == null) return;
        Path path = new Path();
        path.moveTo(x, y);
        GestureDescription.StrokeDescription stroke =
                new GestureDescription.StrokeDescription(path, 0, 50);
        GestureDescription.Builder builder = new GestureDescription.Builder();
        builder.addStroke(stroke);
        instance.dispatchGesture(builder.build(), null, null);
    }

    // Executa um deslize (ou toque segurado se x1==x2 e y1==y2)
    public static void swipe(int x1, int y1, int x2, int y2, int durationMs) {
        if (instance == null) return;
        Path path = new Path();
        path.moveTo(x1, y1);
        if (x1 != x2 || y1 != y2) {
            path.lineTo(x2, y2);
        }
        GestureDescription.StrokeDescription stroke =
                new GestureDescription.StrokeDescription(path, 0, Math.max(durationMs, 50));
        GestureDescription.Builder builder = new GestureDescription.Builder();
        builder.addStroke(stroke);
        instance.dispatchGesture(builder.build(), null, null);
    }
}
