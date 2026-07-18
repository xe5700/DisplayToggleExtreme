package com.displaytoggle.extreme;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.IBinder;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import rikka.shizuku.Shizuku;

public class MainActivity extends Activity implements View.OnClickListener {

    private TextView statusText, instructionText;
    private Button btnGrant, btnTestOff, btnTestOn;
    private Shizuku.UserServiceArgs serviceArgs;

    private static final int REQUEST_CODE_PERMISSION = 100;
    private void onRequestPermissionsResult(int requestCode, int grantResult) {
        boolean granted = grantResult == PackageManager.PERMISSION_GRANTED;
        // Do stuff based on the result and the request code
    }

    private final Shizuku.OnRequestPermissionResultListener REQUEST_PERMISSION_RESULT_LISTENER = this::onRequestPermissionsResult;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Shizuku.addRequestPermissionResultListener(REQUEST_PERMISSION_RESULT_LISTENER);
        setContentView(R.layout.activity_main);

        statusText = findViewById(R.id.statusText);
        instructionText = findViewById(R.id.instructionText);
        btnGrant = findViewById(R.id.btnGrant);
        btnTestOff = findViewById(R.id.btnTestOff);
        btnTestOn = findViewById(R.id.btnTestOn);

        btnGrant.setOnClickListener(this);
        btnTestOff.setOnClickListener(this);
        btnTestOn.setOnClickListener(this);

        serviceArgs = new Shizuku.UserServiceArgs(
                new ComponentName(this, DisplayToggleService.class))
                .daemon(false)
                .processNameSuffix("display_toggle");

        updateStatus();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Shizuku.removeRequestPermissionResultListener(REQUEST_PERMISSION_RESULT_LISTENER);
    }

    private boolean checkPermission(int code) {
        if (Shizuku.isPreV11()) {
            // Pre-v11 is unsupported
            return false;
        }

        if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            // Granted
            return true;
        } else if (Shizuku.shouldShowRequestPermissionRationale()) {
            // Users choose "Deny and don't ask again"
            return false;
        } else {
            // Request the permission
            Shizuku.requestPermission(code);
            return false;
        }
    }
    @Override
    protected void onResume() {
        super.onResume();
        updateStatus();
    }

    private void updateStatus() {
        boolean running = Shizuku.pingBinder();
        boolean granted = running && Shizuku.checkSelfPermission() == 0;

        if (running && granted) {
            statusText.setText(R.string.status_ready);
            statusText.setTextColor(0xFF4CAF50);
            instructionText.setText(R.string.instruction_ready);
            btnGrant.setEnabled(false);
            btnTestOff.setEnabled(true);
            btnTestOn.setEnabled(true);
        } else {
            statusText.setText(R.string.status_not_ready);
            statusText.setTextColor(0xFFFF5722);
            instructionText.setText(R.string.instruction_setup);
            btnGrant.setEnabled(true);
            btnTestOff.setEnabled(false);
            btnTestOn.setEnabled(false);
        }
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.btnGrant) {
            requestShizuku();
        } else if (id == R.id.btnTestOff) {
            executeToggle(0, null);
        } else if (id == R.id.btnTestOn) {
            executeToggle(2, null);
        }
    }

    private void requestShizuku() {
        if (!checkPermission(0)) {
            new android.app.AlertDialog.Builder(this)
                    .setTitle(R.string.shizuku_not_running_title)
                    .setMessage(R.string.shizuku_not_running_msg)
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
            return;
        }
        // Open Shizuku app so user can grant permission manually
//        try {
//            Intent intent = getPackageManager().getLaunchIntentForPackage("moe.shizuku.manager");
//            if (intent != null) {
//                startActivity(intent);
//            } else {
//                android.widget.Toast.makeText(this, "Please open Shizuku app to grant permission",
//                        android.widget.Toast.LENGTH_LONG).show();
//            }
//        } catch (Exception e) {
//            android.widget.Toast.makeText(this, "Please open Shizuku app to grant permission",
//                    android.widget.Toast.LENGTH_LONG).show();
//        }
    }

    void executeToggle(int mode, int[] whitelist) {
        if (!Shizuku.pingBinder()) {
            android.widget.Toast.makeText(this, R.string.shizuku_not_running,
                    android.widget.Toast.LENGTH_SHORT).show();
            return;
        }

        if (whitelist == null) {
            whitelist = new int[0];
        }
        final int[] finalWhitelist = whitelist;

        android.os.Handler mainHandler = new android.os.Handler(getMainLooper());

        Shizuku.bindUserService(serviceArgs, new ServiceConnection() {
            @Override
            public void onServiceConnected(ComponentName name, IBinder service) {
                IDisplayToggleService proxy = IDisplayToggleService.Stub.asInterface(service);
                try {
                    int result = proxy.toggleDisplays(mode, finalWhitelist);
                    final String msg = (result == 0) ?
                            ((mode == 0) ? "Screen OFF" : "Screen ON") :
                            "Toggle failed (code " + result + ")";
                    mainHandler.post(() ->
                            android.widget.Toast.makeText(MainActivity.this, msg,
                                    android.widget.Toast.LENGTH_SHORT).show());
                } catch (Exception e) {
                    mainHandler.post(() ->
                            android.widget.Toast.makeText(MainActivity.this,
                                    "Error: " + e.getMessage(),
                                    android.widget.Toast.LENGTH_LONG).show());
                }
            }

            @Override
            public void onServiceDisconnected(ComponentName name) {
                // ignored
            }
        });
    }
}
