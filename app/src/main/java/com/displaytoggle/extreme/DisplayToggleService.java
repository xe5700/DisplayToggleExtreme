package com.displaytoggle.extreme;

import android.annotation.SuppressLint;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import java.lang.reflect.Method;

/**
 * Runs inside Shizuku's privileged process.
 * Uses reflection to call SurfaceControl / DisplayControl APIs.
 */
public class DisplayToggleService extends IDisplayToggleService.Stub {

    private static final String TAG = "DisplayToggleSvc";
    private static final Class<?> SURFACE_CONTROL_CLASS;

    static {
        Class<?> cls = null;
        try {
            cls = Class.forName("android.view.SurfaceControl");
        } catch (Exception e) {
            Log.e(TAG, "Failed to load SurfaceControl", e);
        }
        SURFACE_CONTROL_CLASS = cls;
    }

    @Override
    public int toggleDisplays(int mode, int[] whitelistDisplayIds) {
        try {
            java.util.Set<Long> whitelist = new java.util.HashSet<>();
            if (whitelistDisplayIds != null) {
                for (int id : whitelistDisplayIds) {
                    whitelist.add((long) id);
                }
            }
            Log.d(TAG, "toggleDisplays: mode=" + mode + " whitelist=" + whitelist);

            java.util.List<Pair> displayTokens = getDisplayTokens();
            for (Pair p : displayTokens) {
                long displayId = p.displayId;
                if (whitelist.contains(displayId)) {
                    Log.d(TAG, "Skipping whitelisted display #" + displayId);
                    continue;
                }
                setDisplayPowerMode(p.token, mode);
                Log.d(TAG, "Display #" + displayId + " -> mode=" + mode);
            }
            return 0;
        } catch (Exception e) {
            Log.e(TAG, "toggleDisplays failed", e);
            return -1;
        }
    }

    private java.util.List<Pair> getDisplayTokens() throws Exception {
        java.util.List<Pair> result = new java.util.ArrayList<>();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            // Android 14+: Use DisplayControl from services.jar
            Class<?> classLoaderFactoryClass = Class.forName("com.android.internal.os.ClassLoaderFactory");
            @SuppressLint("BlockedPrivateApi") Method createClassLoader = classLoaderFactoryClass.getDeclaredMethod(
                    "createClassLoader",
                    String.class, String.class, String.class,
                    ClassLoader.class, int.class, boolean.class, String.class);
            ClassLoader cl = (ClassLoader) createClassLoader.invoke(null,
                    "/system/framework/services.jar", null, null,
                    ClassLoader.getSystemClassLoader(), 0, true, null);

            Class<?> displayControlClass = cl.loadClass("com.android.server.display.DisplayControl");

            // Load native library
            @SuppressLint("BlockedPrivateApi") Method loadLib = Runtime.class.getDeclaredMethod("loadLibrary0", Class.class, String.class);
            loadLib.setAccessible(true);
            loadLib.invoke(Runtime.getRuntime(), displayControlClass, "android_servers");

            Method getIds = displayControlClass.getMethod("getPhysicalDisplayIds");
            Method getToken = displayControlClass.getMethod("getPhysicalDisplayToken", long.class);

            long[] ids = (long[]) getIds.invoke(null);
            if (ids != null) {
                for (long id : ids) {
                    IBinder token = (IBinder) getToken.invoke(null, id);
                    result.add(new Pair(id, token));
                }
            }
            return result;
        }

        // Android < 14: Single built-in display
        IBinder token = getBuiltInDisplay();
        if (token != null) {
            result.add(new Pair(0L, token));
        }
        return result;
    }

    private IBinder getBuiltInDisplay() throws Exception {
        if (SURFACE_CONTROL_CLASS == null) return null;

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            Method method = SURFACE_CONTROL_CLASS.getMethod("getBuiltInDisplay", int.class);
            return (IBinder) method.invoke(null, 0);
        } else {
            Method method = SURFACE_CONTROL_CLASS.getMethod("getInternalDisplayToken");
            return (IBinder) method.invoke(null);
        }
    }

    private void setDisplayPowerMode(IBinder token, int mode) throws Exception {
        if (SURFACE_CONTROL_CLASS == null) return;
        Method method = SURFACE_CONTROL_CLASS.getMethod(
                "setDisplayPowerMode", IBinder.class, int.class);
        method.invoke(null, token, mode);
    }

    private static class Pair {
        final long displayId;
        final IBinder token;
        Pair(long displayId, IBinder token) {
            this.displayId = displayId;
            this.token = token;
        }
    }
}
