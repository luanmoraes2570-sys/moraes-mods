package com.moraes.mods;

import android.content.Context;

public final class NativeSec {
    static {
        System.loadLibrary("moraessec");
    }

    private NativeSec() {}

    public static native String getApiBase();
    public static native boolean verifySignature(Context context);
    public static native boolean isBeingDebugged();
    public static native void enforce(Context context);
}
