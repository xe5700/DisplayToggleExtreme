package com.displaytoggle.extreme;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.os.IBinder;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

public class EditActivity extends Activity implements View.OnClickListener {

    private RadioGroup modeGroup;
    private RadioButton radioOff, radioOn;
    private EditText whitelistInput;
    private TextView whitelistHint;

    static final String KEY_MODE = "mode";
    static final String KEY_WHITELIST = "whitelist";

    private static final String EXTRA_BUNDLE = "com.twofortyfouram.locale.intent.extra.BUNDLE";
    private static final String EXTRA_BLURB = "com.twofortyfouram.locale.intent.extra.BLURB";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit);

        modeGroup = findViewById(R.id.modeGroup);
        radioOff = findViewById(R.id.radioOff);
        radioOn = findViewById(R.id.radioOn);
        whitelistInput = findViewById(R.id.whitelistInput);
        whitelistHint = findViewById(R.id.whitelistHint);

        Bundle previous = getIntent().getBundleExtra(EXTRA_BUNDLE);
        if (previous != null) {
            int mode = previous.getInt(KEY_MODE, 0);
            if (mode == 2) radioOn.setChecked(true); else radioOff.setChecked(true);
            whitelistInput.setText(previous.getString(KEY_WHITELIST, ""));
        }

        findViewById(R.id.btnSave).setOnClickListener(this);
        findViewById(R.id.btnCancel).setOnClickListener(this);

        updateHint();
        whitelistInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { updateHint(); }
        });
    }

    private void updateHint() {
        String text = whitelistInput.getText().toString().trim();
        if (text.isEmpty()) {
            whitelistHint.setText(R.string.whitelist_hint_empty);
        } else {
            whitelistHint.setText("Will skip display ID(s): " + text);
        }
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.btnSave) {
            save();
        } else if (id == R.id.btnCancel) {
            finish();
        }
    }

    private void save() {
        int mode = radioOn.isChecked() ? 2 : 0;
        String whitelistStr = whitelistInput.getText().toString().trim();

        Bundle bundle = new Bundle();
        bundle.putInt(KEY_MODE, mode);
        bundle.putString(KEY_WHITELIST, whitelistStr);

        StringBuilder blurb = new StringBuilder();
        blurb.append(mode == 2 ? "ON" : "OFF");
        if (!whitelistStr.isEmpty()) {
            blurb.append(" (skip: ").append(whitelistStr).append(")");
        }

        Intent result = new Intent();
        result.putExtra(EXTRA_BUNDLE, bundle);
        result.putExtra(EXTRA_BLURB, blurb.toString());
        setResult(Activity.RESULT_OK, result);
        finish();
    }

    /**
     * Parse whitelist string into an int array.
     */
    static int[] parseWhitelist(String str) {
        if (str == null || str.trim().isEmpty()) return new int[0];
        String[] parts = str.split(",");
        java.util.ArrayList<Integer> list = new java.util.ArrayList<>();
        for (String p : parts) {
            try {
                list.add(Integer.parseInt(p.trim()));
            } catch (NumberFormatException ignored) {}
        }
        int[] result = new int[list.size()];
        for (int i = 0; i < list.size(); i++) result[i] = list.get(i);
        return result;
    }
}
