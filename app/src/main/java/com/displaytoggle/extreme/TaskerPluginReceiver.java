package com.displaytoggle.extreme;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.IBinder;
import android.util.Log;

import rikka.shizuku.Shizuku;

public class TaskerPluginReceiver extends android.content.BroadcastReceiver {

    private static final String TAG = "DisplayToggleTasker";
    private static final String ACTION_FIRE_SETTING = "com.twofortyfouram.locale.intent.action.FIRE_SETTING";
    private static final String EXTRA_BUNDLE = "com.twofortyfouram.locale.intent.extra.BUNDLE";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!ACTION_FIRE_SETTING.equals(intent.getAction())) return;

        Bundle bundle = intent.getBundleExtra(EXTRA_BUNDLE);
        if (bundle == null) {
            Log.e(TAG, "No bundle in intent");
            return;
        }

        int mode = bundle.getInt(EditActivity.KEY_MODE, 0);
        String whitelistStr = bundle.getString(EditActivity.KEY_WHITELIST, "");
        int[] whitelist = EditActivity.parseWhitelist(whitelistStr);

        Log.d(TAG, "Fire: mode=" + mode + " whitelist=" + whitelistStr);

        executeToggle(context, mode, whitelist);
    }

    private static void executeToggle(final Context context, final int mode, final int[] whitelist) {
        if (!Shizuku.pingBinder()) {
            Log.e(TAG, "Shizuku not running");
            return;
        }

        Shizuku.UserServiceArgs args = new Shizuku.UserServiceArgs(
                new ComponentName(context, DisplayToggleService.class))
                .daemon(false)
                .processNameSuffix("display_toggle");

        Shizuku.bindUserService(args, new ServiceConnection() {
            public void onServiceConnected(ComponentName name, IBinder service) {
                try {
                    IDisplayToggleService proxy = IDisplayToggleService.Stub.asInterface(service);
                    int result = proxy.toggleDisplays(mode, whitelist);
                    Log.d(TAG, "Result: " + result);
                } catch (Exception e) {
                    Log.e(TAG, "Service call failed", e);
                }
            }

            public void onServiceDisconnected(ComponentName name) {
                Log.d(TAG, "Service disconnected");
            }
        });
    }
}
