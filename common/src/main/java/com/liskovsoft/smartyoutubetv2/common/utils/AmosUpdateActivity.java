package com.liskovsoft.smartyoutubetv2.common.utils;

import android.app.Activity;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Button;
import android.widget.ProgressBar;
import android.view.Gravity;

public final class AmosUpdateActivity extends Activity {
    private TextView status;
    private ProgressBar progress;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        int pad = (int)(24 * getResources().getDisplayMetrics().density);
        root.setPadding(pad,pad,pad,pad);
        root.setBackgroundColor(0xff202124);
        status = new TextView(this);
        status.setTextColor(0xffffffff);
        status.setTextSize(20);
        status.setGravity(Gravity.CENTER);
        root.addView(status);
        progress = new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setVisibility(android.view.View.GONE);
        root.addView(progress,new LinearLayout.LayoutParams(-1,-2));
        Button back = new Button(this);
        back.setText("cs".equals(java.util.Locale.getDefault().getLanguage()) ? "Zavřít" : "Close");
        back.setOnClickListener(v -> finish());
        root.addView(back);
        setContentView(root);
        if (state == null) AmosGithubUpdater.check(this);
        else showStatus("AmosTube: restart update check", -1);
    }
    public void showStatus(String message, int percent) {
        if (isFinishing() || status == null) return;
        status.setText(message);
        progress.setVisibility(percent >= 0 ? android.view.View.VISIBLE : android.view.View.GONE);
        if (percent >= 0) progress.setProgress(percent);
    }
}
